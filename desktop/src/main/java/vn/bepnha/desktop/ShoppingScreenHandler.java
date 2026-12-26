package vn.bepnha.desktop;

import static vn.bepnha.desktop.Ui.*;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.*;
import java.util.*;
import java.util.function.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;

final class ShoppingScreenHandler {
  final HomeScreenHandler h;
  final JsonNode basket;
  final String path;
  final List<JsonNode> pending;

  ShoppingScreenHandler(HomeScreenHandler h) {
    this.h = h;
    basket = h.basket;
    path = "lists/" + id(basket);
    pending =
        list(basket.path("items")).stream().filter(i -> s(i, "state").equals("BOUGHT")).toList();
  }

  void show() {
    h.tools.getChildren().addAll(btn("+ Thêm mặt hàng", () -> edit(null)), gap());
    if (!pending.isEmpty())
      h.tools
          .getChildren()
          .add(btn("Nhập kho (" + pending.size() + ")", this::checkout, "primary"));
    boolean manual = true;
    // Giữ thứ tự nhóm theo lần xuất hiện đầu tiên, không thay đổi mã dòng mua.
    Map<String, List<Node>> groups = new LinkedHashMap<>();
    for (var i : basket.path("items")) {
      String state = s(i, "state");
      boolean open = state.equals("OPEN"), own = s(i, "origin").equals("MANUAL");
      String url = path + "/items/" + id(i);
      var r =
          card(
              info(
                  h.food(i) + "   ·   " + h.amount(i, open ? "planned" : "actual"),
                  own ? "Thêm thủ công" : "Từ thực đơn"));
      if (own && open)
        r.getChildren()
            .addAll(
                btn("Sửa", () -> edit(i)),
                btn(
                    "Xóa",
                    () -> h.confirm("Xóa mặt hàng?", h.food(i), () -> save("DELETE", url, null))));
      else manual = false;
      r.getChildren()
          .add(
              state.equals("POSTED")
                  ? label("Đã nhập kho", "muted")
                  : open
                      ? btn("Đánh dấu", () -> mark(i, url), "primary")
                      : btn(
                          "Bỏ đánh dấu",
                          () -> save("PUT", url + "/mark", Map.of("bought", false))));
      String category = s(find(h.foods, h.foodId(i)), "category");
      groups.computeIfAbsent(category.isBlank() ? "Khác" : category, k -> new ArrayList<>()).add(r);
    }
    groups.forEach(
        (name, items) -> {
          h.rows.getChildren().add(label(name, "strong"));
          h.rows.getChildren().addAll(items);
        });
    if (manual && id(basket) > 0) {
      h.tools
          .getChildren()
          .addAll(
              btn(
                  "Đổi ngày",
                  () -> {
                    var d = picker(LocalDate.parse(h.day));
                    h.form(
                        "Chuyển danh sách",
                        "Lưu",
                        d,
                        () ->
                            () ->
                                h.run(
                                    () ->
                                        h.api.request(
                                            "PUT",
                                            path,
                                            Map.of("day", d.getValue().toString()),
                                            version(basket)),
                                    r -> {
                                      h.date.setValue(d.getValue());
                                      h.reload();
                                    }));
                  }),
              btn(
                  "Xóa danh sách",
                  () ->
                      h.confirm(
                          "Xóa danh sách?",
                          "Tất cả dòng thủ công của ngày này sẽ bị xóa.",
                          () -> save("DELETE", path, null))));
    }
    h.empty("Chưa có hàng cần mua. Thêm mặt hàng hoặc lên thực đơn để tính lượng còn thiếu.");
  }

  void save(String method, String url, Object body) {
    h.write(method, url, body, version(basket), 3);
  }

  void edit(JsonNode i) {
    var f = options(h.foods, "name", i == null ? 0 : h.foodId(i));
    var q = new TextField(i == null ? "1" : num(i.path("planned")));
    var unit = new Label();
    Runnable update =
        () -> {
          if (f.getValue() != null) unit.setText(s(find(h.units, h.unitId(selected(f))), "symbol"));
        };
    update.run();
    f.setOnAction(e -> update.run());
    h.form(
        "Mặt hàng cần mua",
        "Lưu",
        new VBox(12, field("Thực phẩm", f), field("Số lượng", row(q, unit))),
        () -> {
          var body = Map.of("foodId", selected(f), "unitId", h.unitId(selected(f)), "qty", qty(q));
          return () ->
              h.run(
                  () -> {
                    var b = id(basket) == 0 ? h.api.post("lists", Map.of("day", h.day)) : basket;
                    return h.api.request(
                        i == null ? "POST" : "PUT",
                        "lists/" + id(b) + "/items" + (i == null ? "" : "/" + id(i)),
                        body,
                        version(b));
                  },
                  v -> h.reload());
        });
  }

  void mark(JsonNode i, String url) {
    var q = new TextField(num(i.path("planned")));
    h.form(
        h.food(i),
        "Đã mua",
        field("Lượng mua thực tế (" + h.unit(i) + ")", q),
        () -> {
          var actual = qty(q);
          return () -> save("PUT", url + "/mark", Map.of("bought", true, "actual", actual));
        });
  }

  void checkout() {
    var box = new VBox(14);
    var lines = new ArrayList<Supplier<Object>>();
    for (var i : pending) {
      var loc = new TextField("Ngăn mát");
      var exp = picker(today().plusDays(3));
      box.getChildren()
          .addAll(
              label(h.food(i) + "   ·   " + h.amount(i, "actual"), "strong"),
              row(field("Vị trí", loc), field("Hạn sử dụng", exp)));
      lines.add(
          () ->
              Map.of("itemId", id(i), "location", text(loc), "expiry", exp.getValue().toString()));
    }
    h.form(
        "Xác nhận hàng đã mua",
        "Nhập kho",
        box,
        () -> {
          var data = lines.stream().map(Supplier::get).toList();
          return () -> save("POST", path + "/checkout", Map.of("lines", data));
        });
  }
}
