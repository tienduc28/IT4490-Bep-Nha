package vn.bepnha.desktop;

import static vn.bepnha.desktop.Ui.*;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.*;
import java.util.*;
import java.util.function.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;

final class InventoryScreenHandler {
  final HomeScreenHandler h;

  InventoryScreenHandler(HomeScreenHandler h) {
    this.h = h;
  }

  void show() {
    var search = new TextField();
    search.setPromptText("Tên hoặc nhóm thực phẩm");
    search.setPrefWidth(230);
    var filter = choose("Tất cả", "Gần hạn", "Quá hạn", "Đã hết");
    Runnable draw =
        () -> {
          h.rows.getChildren().clear();
          for (var l : h.lots) {
            var expiry = LocalDate.parse(s(l, "expiry"));
            var used = l.path("remaining").asDouble() == 0;
            int type =
                used
                    ? 3
                    : expiry.isBefore(today()) ? 2 : !expiry.isAfter(today().plusDays(3)) ? 1 : 0;
            if (filter.getSelectionModel().getSelectedIndex() > 0
                && filter.getSelectionModel().getSelectedIndex() != type) continue;
            if (!matches(h.food(l) + " " + s(find(h.foods, h.foodId(l)), "category"), search))
              continue;
            var r =
                card(
                    info(
                        h.food(l) + "   ·   " + h.amount(l, "remaining"),
                        s(l, "location") + "   •   Hạn " + date(s(l, "expiry"))));
            if (type > 0) r.getChildren().add(label(filter.getItems().get(type), "warn"));
            if (type < 2) r.getChildren().add(btn("Sử dụng", () -> issue(l, false), "primary"));
            if (type == 2) r.getChildren().add(btn("Hủy bỏ", () -> issue(l, true)));
            r.getChildren()
                .addAll(
                    btn("Sửa", () -> edit(l)),
                    btn(
                        "Xóa",
                        () ->
                            h.confirm(
                                "Xóa lô thực phẩm?",
                                "Xóa lô " + h.food(l) + " khỏi tủ lạnh.",
                                () -> h.write("DELETE", "lots/" + id(l), null, version(l), 0))));
            h.rows.getChildren().add(r);
          }
          h.empty(
              h.lots.isEmpty()
                  ? "Tủ lạnh đang trống. Chọn “Thêm thực phẩm” để nhập lô đầu tiên."
                  : "Không có lô phù hợp.");
        };
    long count = h.alerts.stream().filter(a -> !a.path("read").asBoolean()).count();
    h.tools
        .getChildren()
        .addAll(
            search,
            filter,
            gap(),
            btn("Nhắc hạn (" + count + ")", this::reminders),
            btn("+ Thêm thực phẩm", () -> edit(null), "primary"));
    search.textProperty().addListener((o, a, b) -> draw.run());
    filter.setOnAction(e -> draw.run());
    draw.run();
  }

  void reminders() {
    h.rows.getChildren().clear();
    for (var a : h.alerts) {
      var l = find(h.lots, a.path("lotId").asLong());
      h.rows
          .getChildren()
          .add(
              card(
                  info(
                      h.food(l),
                      "Hạn " + date(s(a, "expiry")) + "   •   " + h.amount(l, "remaining")),
                  a.path("read").asBoolean()
                      ? label("Đã xem", "muted")
                      : btn(
                          "Đã đọc",
                          () -> h.write("PUT", "alerts/" + id(a) + "/read", Map.of(), null, 0))));
    }
    h.empty("Không có lô nào đến hạn trong 3 ngày tới.");
    h.tools.getChildren().setAll(btn("← Tất cả thực phẩm", this::back));
  }

  void back() {
    h.tools.getChildren().clear();
    show();
  }

  void edit(JsonNode l) {
    boolean add = l == null;
    var food = options(h.foods, "name", add ? 0 : h.foodId(l));
    food.setDisable(!add);
    var units = new ComboBox<Option>();
    Runnable update =
        () -> {
          if (food.getValue() == null) return;
          long base = h.unitId(selected(food));
          String dim = s(find(h.units, base), "dimension");
          units.getItems().clear();
          for (var u : h.units)
            if (s(u, "dimension").equals(dim)) {
              var opt = new Option(id(u), s(u, "symbol"));
              units.getItems().add(opt);
              if (id(u) == base) units.setValue(opt);
            }
        };
    food.setOnAction(e -> update.run());
    update.run();
    units.setDisable(!add);
    var q = new TextField(add ? "1" : num(l.path("remaining")));
    q.setPrefWidth(115);
    var loc = new TextField(add ? "Ngăn mát" : s(l, "location"));
    var exp = picker(add ? today().plusDays(3) : LocalDate.parse(s(l, "expiry")));
    h.form(
        add ? "Thêm thực phẩm" : "Điều chỉnh lô",
        "Lưu",
        new VBox(
            12,
            field("Thực phẩm", food),
            row(field("Số lượng", q), field("Đơn vị", units)),
            field("Vị trí", loc),
            field("Hạn sử dụng", exp)),
        () -> {
          var body =
              add
                  ? Map.of(
                      "foodId",
                      selected(food),
                      "unitId",
                      selected(units),
                      "qty",
                      qty(q),
                      "location",
                      text(loc),
                      "expiry",
                      exp.getValue().toString())
                  : Map.of(
                      "version",
                      version(l),
                      "remaining",
                      qty(q),
                      "location",
                      text(loc),
                      "expiry",
                      exp.getValue().toString());
          return () -> h.write(add ? "POST" : "PUT", add ? "lots" : "lots/" + id(l), body, null, 0);
        });
  }

  void issue(JsonNode l, boolean waste) {
    var q = new TextField(num(l.path("remaining")));
    h.form(
        (waste ? "Ghi hủy • " : "Ghi sử dụng • ") + h.food(l),
        "Xác nhận",
        field("Số lượng (" + h.unit(l) + ")", q),
        () -> {
          var line = Map.of("lotId", id(l), "version", version(l), "qty", qty(q));
          return () ->
              h.write(
                  "POST",
                  "stock-outs",
                  Map.of("kind", waste ? "WASTE" : "USE", "lines", List.of(line)),
                  null,
                  0);
        });
  }
}
