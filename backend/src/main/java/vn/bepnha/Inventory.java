package vn.bepnha;

import static vn.bepnha.Rule.*;
import static vn.bepnha.Security.uid;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
class Inventory {
  final Store s;
  final JdbcTemplate db;
  final Catalog catalog;

  Inventory(Store s, Catalog c) {
    this.s = s;
    db = s.db;
    catalog = c;
  }

  record Lot(
      long id, long foodId, BigDecimal remaining, LocalDate expiry, String location, int version) {}

  record Entry(
      long foodId,
      BigDecimal qty,
      long unitId,
      @NotNull LocalDate expiry,
      @NotBlank @Size(max = 80) String location) {}

  record Edit(
      @NotNull Integer version,
      @NotNull @DecimalMin("0") BigDecimal remaining,
      @NotNull LocalDate expiry,
      @NotBlank @Size(max = 80) String location) {}

  record Line(long lotId, @NotNull Integer version, @NotNull BigDecimal qty) {}

  record Out(
      @NotNull @Pattern(regexp = "USE|WASTE") String kind,
      @NotEmpty List<@Valid @NotNull Line> lines,
      Long mealId) {}

  record Alert(long id, long lotId, LocalDate expiry, BigDecimal remaining, boolean read) {}

  List<Lot> owned() {
    return db.query(
        "select l.*,b.remaining from stock_lot l join lot_balance b on l.id=b.lot_id where"
            + " owner_id=? and not archived order by expiry,l.id",
        (r, i) ->
            new Lot(
                r.getLong("id"),
                r.getLong("food_id"),
                r.getBigDecimal("remaining"),
                r.getDate("expiry").toLocalDate(),
                r.getString("location"),
                r.getInt("version")),
        uid());
  }

  Lot lot(long id) {
    return owned().stream().filter(x -> x.id() == id).findFirst().orElseThrow(Rule::missing);
  }

  @GetMapping("/lots")
  List<Lot> lots(
      @RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "") String category) {
    var foods = catalog.foods(q, category).stream().map(Catalog.Food::id).toList();
    return owned().stream().filter(x -> foods.contains(x.foodId())).toList();
  }

  void move(long id, String kind, BigDecimal delta) {
    if (delta.signum() != 0)
      db.update(
          "insert into movement(lot_id,kind,delta,recorded_at) values (?,?,?,utc_timestamp(6))",
          id,
          kind,
          delta);
  }

  Lot receive(long food, BigDecimal qty, LocalDate expiry, String location) {
    long id =
        s.insert(
            "insert into stock_lot(owner_id,food_id,expiry,location,archived,version)"
                + " values(?,?,?,?,0,1)",
            uid(),
            food,
            expiry,
            location);
    move(id, "IN", qty);
    remind(id);
    return lot(id);
  }

  @PostMapping("/lots")
  @ResponseStatus(HttpStatus.CREATED)
  Object add(@Valid @RequestBody Entry e) {
    return s.write(
        e,
        () ->
            receive(
                e.foodId(),
                catalog.convert(e.foodId(), e.unitId(), e.qty()),
                e.expiry(),
                e.location()));
  }

  @PutMapping("/lots/{id}")
  Object edit(@PathVariable long id, @Valid @RequestBody Edit e) {
    return s.write(
        e,
        () -> {
          var l = lot(id);
          version(l.version(), e.version());
          if (e.remaining().signum() > 0)
            catalog.convert(l.foodId(), catalog.food(l.foodId()).baseUnitId(), e.remaining());
          move(id, "ADJUST", e.remaining().subtract(l.remaining()));
          db.update(
              "update stock_lot set expiry=?,location=?,version=version+1 where id=?",
              e.expiry(),
              e.location(),
              id);
          remind(id);
          return lot(id);
        });
  }

  @DeleteMapping("/lots/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void archive(@PathVariable long id) {
    s.write(
        id,
        () -> {
          var l = lot(id);
          s.check(l.version());
          conflict(
              s.count("select count(*) from receipt where lot_id=?", id)
                      + s.count(
                          "select count(*) from movement where lot_id=? and kind in"
                              + " ('USE','WASTE')",
                          id)
                  == 0,
              "Lô đã có lịch sử mua hoặc sử dụng.");
          move(id, "ADJUST", l.remaining().negate());
          db.update("update stock_lot set archived=true,version=version+1 where id=?", id);
          return true;
        });
  }

  @PostMapping("/stock-outs")
  Object issue(@Valid @RequestBody Out out) {
    return s.write(
        out,
        () -> {
          var ids = new TreeSet<Long>();
          for (var line : out.lines()) need(ids.add(line.lotId()), "Lô bị lặp.");
          for (long id : ids)
            if (db.queryForList(
                    "select id from stock_lot where id=? and owner_id=? for update", id, uid())
                .isEmpty()) throw missing();
          for (var line : out.lines()) {
            var l = lot(line.lotId());
            version(l.version(), line.version());
            need(
                l.expiry().isBefore(today()) == out.kind().equals("WASTE"),
                "Chỉ ghi bỏ lô quá hạn và chỉ nấu với lô còn hạn.");
            catalog.convert(l.foodId(), catalog.food(l.foodId()).baseUnitId(), line.qty());
            if (line.qty().compareTo(l.remaining()) > 0)
              throw new Rule(
                  409,
                  "INSUFFICIENT_STOCK",
                  "Lô "
                      + l.id()
                      + " chỉ còn "
                      + l.remaining().stripTrailingZeros().toPlainString()
                      + ".");
          }
          if (out.mealId() != null) {
            need(out.kind().equals("USE"), "Chỉ dùng cho bữa đã nấu.");
            conflict(
                db.update(
                        "update meal m join day_plan p on p.id=m.plan_id set"
                            + " m.cooked=true,p.version=p.version+1 where m.id=? and p.owner_id=?"
                            + " and not m.cooked",
                        out.mealId(),
                        uid())
                    > 0,
                "Bữa đã nấu hoặc không tồn tại.");
          }
          for (var line : out.lines()) {
            move(line.lotId(), out.kind(), line.qty().negate());
            db.update("update stock_lot set version=version+1 where id=?", line.lotId());
          }
          return ids.stream().map(this::lot).toList();
        });
  }

  @Scheduled(fixedDelay = 3600000)
  void scan() {
    remind(0);
  }

  void remind(long id) {
    db.update(
        "insert ignore into alert(lot_id,expiry,sent_at) select l.id,l.expiry,utc_timestamp() from"
            + " stock_lot l join lot_balance b on b.lot_id=l.id where (?=0 or l.id=?) and not"
            + " archived and b.remaining>0 and l.expiry between ? and ?",
        id,
        id,
        today(),
        today().plusDays(3));
  }

  @GetMapping("/alerts")
  List<Alert> alerts() {
    return db.query(
        "select a.*,b.remaining from alert a join stock_lot l on l.id=a.lot_id and"
            + " l.expiry=a.expiry join lot_balance b on l.id=b.lot_id where owner_id=? and not"
            + " archived and remaining>0 and a.expiry between ? and ? order by a.expiry",
        (r, i) ->
            new Alert(
                r.getLong("id"),
                r.getLong("lot_id"),
                r.getDate("expiry").toLocalDate(),
                r.getBigDecimal("remaining"),
                r.getTimestamp("read_at") != null),
        uid(),
        today(),
        today().plusDays(3));
  }

  @PutMapping("/alerts/{id}/read")
  Object read(@PathVariable long id) {
    return s.write(
        id,
        () -> {
          db.update(
              "update alert a join stock_lot l on a.lot_id=l.id set a.read_at=utc_timestamp() where"
                  + " a.id=? and l.owner_id=?",
              id,
              uid());
          return alerts().stream().filter(a -> a.id() == id).findFirst().orElseThrow(Rule::missing);
        });
  }
}
