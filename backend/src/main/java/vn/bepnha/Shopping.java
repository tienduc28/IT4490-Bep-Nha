package vn.bepnha;

import static org.springframework.http.HttpStatus.*;
import static vn.bepnha.Rule.*;
import static vn.bepnha.Security.uid;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/lists")
class Shopping {
  final Store s;
  final JdbcTemplate db;
  final Inventory stock;

  Shopping(Store s, Inventory stock) {
    this.s = s;
    this.db = s.db;
    this.stock = stock;
  }

  record Item(
      long id, long foodId, String origin, BigDecimal planned, BigDecimal actual, String state) {}

  record Basket(long id, LocalDate day, int version, List<Item> items) {}

  record DateInput(@NotNull LocalDate day) {}

  record Manual(long foodId, BigDecimal qty, long unitId) {}

  record Mark(@NotNull Boolean bought, BigDecimal actual) {}

  record PostLine(
      long itemId, @NotNull LocalDate expiry, @NotBlank @Size(max = 80) String location) {}

  record Checkout(@NotEmpty List<@Valid @NotNull PostLine> lines) {}

  List<Item> items(long id) {
    return db.query(
        "select * from shopping_item where list_id=? order by id",
        (r, i) ->
            new Item(
                r.getLong("id"),
                r.getLong("food_id"),
                r.getString("origin"),
                r.getBigDecimal("planned"),
                r.getBigDecimal("actual"),
                r.getString("state")),
        id);
  }

  @GetMapping
  List<Basket> lists(@RequestParam(required = false) LocalDate day) {
    return db.query(
        "select * from shopping_list where owner_id=? and (? is null or shop_day=?) order by"
            + " shop_day desc",
        (r, i) ->
            new Basket(
                r.getLong("id"),
                r.getDate("shop_day").toLocalDate(),
                r.getInt("version"),
                items(r.getLong("id"))),
        uid(),
        day,
        day);
  }

  Basket current(long id) {
    var b = lists(null).stream().filter(x -> x.id() == id).findFirst().orElseThrow(Rule::missing);
    s.check(b.version());
    return b;
  }

  Basket bump(long id) {
    db.update("update shopping_list set version=version+1 where id=?", id);
    return lists(null).stream().filter(x -> x.id() == id).findFirst().orElseThrow();
  }

  long create(LocalDate d) {
    return s.insert("insert into shopping_list(owner_id,shop_day,version) values(?,?,1)", uid(), d);
  }

  @PostMapping
  @ResponseStatus(CREATED)
  Object add(@Valid @RequestBody DateInput date) {
    return s.write(
        date,
        () -> {
          create(date.day());
          return lists(date.day()).getFirst();
        });
  }

  boolean editable(Item i) {
    return i.origin().equals("MANUAL") && i.state().equals("OPEN");
  }

  @PutMapping("/{id}")
  Object change(@PathVariable long id, @Valid @RequestBody DateInput date) {
    return s.write(
        date,
        () -> {
          conflict(
              current(id).items().stream().allMatch(this::editable),
              "Chỉ đổi ngày danh sách thủ công chưa mua.");
          db.update("update shopping_list set shop_day=? where id=?", date.day(), id);
          return bump(id);
        });
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(NO_CONTENT)
  void remove(@PathVariable long id) {
    s.write(
        id,
        () -> {
          conflict(
              current(id).items().stream().allMatch(this::editable),
              "Danh sách đang liên kết với lịch hoặc đã mua.");
          db.update("delete from shopping_item where list_id=?", id);
          db.update("delete from shopping_list where id=?", id);
          return true;
        });
  }

  Item item(long id, long item) {
    return current(id).items().stream()
        .filter(i -> i.id() == item)
        .findFirst()
        .orElseThrow(Rule::missing);
  }

  void line(long id, long food, BigDecimal n, String origin) {
    db.update(
        "insert into shopping_item(list_id,food_id,origin,planned,state) values(?,?,?,?,'OPEN')",
        id,
        food,
        origin,
        n);
  }

  BigDecimal qty(Manual m) {
    return stock.catalog.convert(m.foodId(), m.unitId(), m.qty());
  }

  @PostMapping("/{id}/items")
  @ResponseStatus(CREATED)
  Object append(@PathVariable long id, @RequestBody Manual m) {
    return s.write(
        m,
        () -> {
          current(id);
          line(id, m.foodId(), qty(m), "MANUAL");
          return bump(id);
        });
  }

  @PutMapping("/{id}/items/{itemId}")
  Object edit(@PathVariable long id, @PathVariable long itemId, @RequestBody Manual m) {
    return s.write(
        m,
        () -> {
          conflict(editable(item(id, itemId)), "Không sửa được dòng này.");
          db.update(
              "update shopping_item set food_id=?,planned=? where id=?",
              m.foodId(),
              qty(m),
              itemId);
          return bump(id);
        });
  }

  @DeleteMapping("/{id}/items/{itemId}")
  Object delete(@PathVariable long id, @PathVariable long itemId) {
    return s.write(
        itemId,
        () -> {
          conflict(editable(item(id, itemId)), "Không xóa được dòng này.");
          db.update("delete from shopping_item where id=?", itemId);
          return bump(id);
        });
  }

  @PutMapping("/{id}/items/{itemId}/mark")
  Object mark(@PathVariable long id, @PathVariable long itemId, @Valid @RequestBody Mark m) {
    return s.write(
        m,
        () -> {
          var it = item(id, itemId);
          conflict(!it.state().equals("POSTED"), "Dòng này đã nhập kho.");
          if (m.bought())
            stock.catalog.convert(
                it.foodId(), stock.catalog.food(it.foodId()).baseUnitId(), m.actual());
          db.update(
              "update shopping_item set state=?,actual=? where id=?",
              m.bought() ? "BOUGHT" : "OPEN",
              m.bought() ? m.actual() : null,
              itemId);
          return bump(id);
        });
  }

  @PostMapping("/{id}/checkout")
  Object checkout(@PathVariable long id, @Valid @RequestBody Checkout c) {
    return s.write(
        c,
        () -> {
          var pending = new HashMap<Long, Item>();
          for (var i : current(id).items()) if (i.state().equals("BOUGHT")) pending.put(i.id(), i);
          var result = new ArrayList<Inventory.Lot>();
          for (var line : c.lines()) {
            var i = pending.remove(line.itemId());
            conflict(i != null, "Dòng đã nhập hoặc chưa đánh dấu.");
            var lot = stock.receive(i.foodId(), i.actual(), line.expiry(), line.location());
            db.update("insert into receipt(item_id,lot_id) values(?,?)", i.id(), lot.id());
            db.update("update shopping_item set state='POSTED' where id=?", i.id());
            result.add(lot);
          }
          need(pending.isEmpty(), "Cần xác nhận mọi dòng đã mua.");
          bump(id);
          return result;
        });
  }

  Basket replace(LocalDate day, List<ShortageCalculator.Need> needs) {
    var found = lists(day);
    if (found.isEmpty() && needs.stream().noneMatch(n -> n.missing().signum() > 0)) return null;
    long id = found.isEmpty() ? create(day) : found.getFirst().id();
    conflict(
        items(id).stream().noneMatch(i -> i.state().equals("BOUGHT")),
        "Hãy nhập kho hoặc bỏ đánh dấu hàng đã mua trước.");
    db.update("delete from shopping_item where list_id=? and origin='PLAN' and state='OPEN'", id);
    for (var n : needs) if (n.missing().signum() > 0) line(id, n.foodId(), n.missing(), "PLAN");
    return bump(id);
  }
}
