package vn.bepnha;

import static vn.bepnha.Rule.*;
import static vn.bepnha.Security.uid;

import com.fasterxml.jackson.databind.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.*;
import java.math.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import java.util.function.Supplier;
import org.springframework.dao.*;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.*;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

class Rule extends RuntimeException {
  final int status;
  final String code;

  Rule(int s, String c, String m) {
    super(m);
    status = s;
    code = c;
  }

  static void need(boolean ok, String msg) {
    if (!ok) throw new Rule(422, "INVALID", msg);
  }

  static void conflict(boolean ok, String msg) {
    if (!ok) throw new Rule(409, "CONFLICT", msg);
  }

  static Rule missing() {
    return new Rule(404, "NOT_FOUND", "Không tìm thấy dữ liệu trong tài khoản.");
  }

  static void version(int current, Integer sent) {
    conflict(sent != null && sent == current, "Dữ liệu đã thay đổi. Hãy tải lại và thử lại.");
  }

  static LocalDate today() {
    return LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
  }

  static void positive(BigDecimal n) {
    need(
        n != null && n.signum() > 0 && n.scale() <= 3 && n.precision() - n.scale() <= 12,
        "Số lượng phải dương, tối đa 3 chữ số thập phân.");
  }
}

@RestControllerAdvice
class Errors {
  @ExceptionHandler(Rule.class)
  ResponseEntity<?> error(Rule r) {
    return ResponseEntity.status(r.status).body(Map.of("code", r.code, "message", r.getMessage()));
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  ResponseEntity<?> duplicate() {
    return error(new Rule(409, "CONFLICT", "Dữ liệu đã tồn tại hoặc đang được sử dụng."));
  }

  @ExceptionHandler({
    IllegalArgumentException.class,
    MethodArgumentNotValidException.class,
    HttpMessageNotReadableException.class,
    org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class
  })
  ResponseEntity<?> bad() {
    return error(new Rule(400, "INVALID", "Hãy kiểm tra định dạng và các trường bắt buộc."));
  }
}

@Component
class Store {
  final JdbcTemplate db;
  final TransactionTemplate tx;
  final HttpServletRequest request;
  final ObjectMapper mapper;

  Store(JdbcTemplate db, TransactionTemplate tx, HttpServletRequest request, ObjectMapper mapper) {
    this.db = db;
    this.tx = tx;
    this.request = request;
    this.mapper = mapper;
    tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
  }

  long insert(String sql, Object... args) {
    db.update(sql, args);
    return db.queryForObject("select last_insert_id()", Long.class);
  }

  int count(String sql, Object... args) {
    return db.queryForObject(sql, Integer.class, args);
  }

  static String hash(String s) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  String json(Object v) {
    try {
      return mapper.writeValueAsString(v);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  // Khóa theo tài khoản trước khi đọc phiên bản để tránh hai lần ghi cùng lúc.
  Object write(Object payload, Supplier<Object> action) {
    long owner = uid();
    String key = request.getHeader("Idempotency-Key");
    need(
        key != null && UUID.fromString(key).toString().equalsIgnoreCase(key),
        "Thiếu mã thao tác hợp lệ.");
    String op = request.getMethod() + " " + request.getRequestURI();
    String digest = hash(op + "|" + request.getHeader("X-Version") + "|" + json(payload));
    return tx.execute(
        status -> {
          db.queryForObject("select id from account where id=? for update", Long.class, owner);
          var rows =
              db.queryForList(
                  "select payload_digest,result_json from operation_log where owner_id=? and"
                      + " request_key=?",
                  owner,
                  key);
          if (!rows.isEmpty()) {
            var r = rows.getFirst();
            conflict(
                digest.equals(r.get("payload_digest")), "Mã thao tác đã dùng cho dữ liệu khác.");
            try {
              return mapper.readTree(r.get("result_json").toString());
            } catch (Exception e) {
              throw new IllegalStateException(e);
            }
          }
          Object result = action.get();
          db.update(
              "insert into"
                  + " operation_log(owner_id,request_key,operation,payload_digest,result_json,created_at)"
                  + " values (?,?,?,?,?,utc_timestamp(6))",
              owner,
              key,
              op,
              digest,
              json(result));
          return result;
        });
  }

  void check(int current) {
    version(current, Integer.valueOf(request.getHeader("X-Version")));
  }
}
