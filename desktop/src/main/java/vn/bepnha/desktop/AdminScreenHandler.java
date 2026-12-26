package vn.bepnha.desktop;

import static vn.bepnha.desktop.Ui.*;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.*;
import java.util.*;
import java.util.function.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;

final class AdminScreenHandler {
  final HomeScreenHandler h;
  final String[] types = {"foods", "units", "recipes"};
  int index;

  AdminScreenHandler(HomeScreenHandler h) {
    this.h = h;
  }

  void show() {
    var select = choose("Thực phẩm", "Đơn vị", "Công thức");
    select.setOnAction(
        e -> {
          index = select.getSelectionModel().getSelectedIndex();
          draw();
        });
    h.tools.getChildren().addAll(select, gap(), btn("+ Thêm mới", () -> edit(null), "primary"));
    draw();
  }

  void draw() {
    h.rows.getChildren().clear();
    for (var x : List.of(h.foods, h.units, h.recipes).get(index)) {
      String name = s(x, index == 1 ? "symbol" : "name");
      var detail =
          switch (index) {
            case 0 -> s(x, "category");
            case 1 -> s(x, "dimension");
            default -> s(x, "servings") + " suất";
          };
      h.rows
          .getChildren()
          .add(
              card(
                  info(
                      name,
                      detail
                          + (x.path(index == 2 ? "published" : "active").asBoolean()
                              ? ""
                              : "   •   Đang ẩn")),
                  btn("Sửa", () -> edit(x)),
                  btn(
                      "Xóa",
                      () ->
                          h.confirm(
                              "Xóa khỏi danh mục?",
                              name,
                              () ->
                                  h.write(
                                      "DELETE",
                                      "admin/" + types[index] + "/" + id(x),
                                      null,
                                      null,
                                      4)))));
    }
  }

  List<String> csv(String val) {
    return Arrays.stream(val.split(","))
        .map(String::strip)
        .filter(t -> !t.isEmpty())
        .distinct()
        .toList();
  }

  void edit(JsonNode current) {
    boolean add = current == null;
    var x = add ? h.api.json.createObjectNode() : current;
    var name = new TextField(s(x, index == 1 ? "symbol" : "name"));
    var box = new VBox(10, field(index == 1 ? "Ký hiệu" : "Tên", name));
    var enabled = new CheckBox(index == 2 ? "Công bố" : "Hoạt động");
    enabled.setSelected(add || x.path(index == 2 ? "published" : "active").asBoolean());
    box.getChildren().add(enabled);
    var category = new TextField(s(x, "category"));
    var dimension = choose("COUNT", "MASS", "VOLUME");
    var factor = new TextField(add ? "1" : num(x.path("factor")));
    var base =
        options(
            h.units.stream().filter(u -> u.path("factor").asDouble() == 1).toList(),
            "symbol",
            x.path("baseUnitId").asLong());
    var verified = new CheckBox("Đã xác minh");
    verified.setSelected(x.path("verified").asBoolean());
    var keywords =
        new TextField(
            String.join(
                ", ",
                list(x.path(index == 0 ? "aliases" : "tags")).stream()
                    .map(JsonNode::asText)
                    .toList()));
    var servings = new TextField(add ? "2" : s(x, "servings"));
    var steps = new TextArea(s(x, "steps"));
    steps.setWrapText(true);
    steps.setPrefRowCount(3);
    var portions = new ArrayList<Supplier<Object>>();
    if (index == 0) {
      base.setDisable(!add);
      box.getChildren()
          .addAll(
              field("Nhóm", category),
              field("Đơn vị gốc", base),
              field("Tên khác, cách nhau bằng dấu phẩy", keywords),
              verified);
    }
    if (index == 1) {
      if (!add) dimension.setValue(s(x, "dimension"));
      dimension.setDisable(!add);
      factor.setDisable(!add);
      box.getChildren().addAll(field("Loại đơn vị", dimension), field("Hệ số quy đổi", factor));
    }
    if (index == 2) {
      box.getChildren()
          .addAll(
              field("Số suất", servings),
              field("Nhãn, cách nhau bằng dấu phẩy", keywords),
              field("Cách làm", steps),
              label("Định lượng theo đơn vị gốc. Bỏ trống nếu không dùng.", "muted"));
      for (var f : h.foods) {
        var q = new TextField();
        q.setPrefWidth(100);
        for (var p : x.path("ingredients")) if (h.foodId(p) == id(f)) q.setText(num(p.path("qty")));
        box.getChildren()
            .add(
                row(
                    new Label(s(f, "name")),
                    gap(),
                    q,
                    new Label(s(find(h.units, h.unitId(id(f))), "symbol"))));
        portions.add(() -> q.getText().isBlank() ? null : Map.of("foodId", id(f), "qty", qty(q)));
      }
    }
    h.form(
        add ? "Thêm danh mục" : "Sửa danh mục",
        "Lưu",
        box,
        () -> {
          var body =
              switch (index) {
                case 0 ->
                    Map.of(
                        "name",
                        text(name),
                        "category",
                        text(category),
                        "baseUnitId",
                        selected(base),
                        "aliases",
                        csv(keywords.getText()),
                        "verified",
                        verified.isSelected(),
                        "active",
                        enabled.isSelected());
                case 1 ->
                    Map.of(
                        "symbol",
                        text(name),
                        "factor",
                        qty(factor),
                        "dimension",
                        dimension.getValue(),
                        "active",
                        enabled.isSelected());
                default ->
                    Map.of(
                        "name",
                        text(name),
                        "servings",
                        Integer.parseInt(text(servings)),
                        "steps",
                        text(steps),
                        "tags",
                        csv(keywords.getText()),
                        "ingredients",
                        portions.stream().map(Supplier::get).filter(Objects::nonNull).toList(),
                        "published",
                        enabled.isSelected());
              };
          return () ->
              h.write(
                  add ? "POST" : "PUT",
                  "admin/" + types[index] + (add ? "" : "/" + id(x)),
                  body,
                  null,
                  4);
        });
  }
}
