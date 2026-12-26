package vn.bepnha.desktop;

import static vn.bepnha.desktop.Ui.*;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.*;
import java.util.*;
import java.util.function.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;

final class MealScreenHandler {
  final HomeScreenHandler h;
  final List<String> codes = List.of("AM", "NOON", "PM");
  final String[] names = {"Bữa sáng", "Bữa trưa", "Bữa tối"};
  int servings = 2;
  final Deque<String> recent = new ArrayDeque<>();

  MealScreenHandler(HomeScreenHandler h) {
    this.h = h;
  }

  void recipes() {
    var q = new TextField();
    q.setPromptText("Tìm món hoặc nguyên liệu");
    q.setPrefWidth(195);
    Runnable draw =
        () -> {
          h.rows.getChildren().clear();
          for (var r : h.recipes)
            if (r.path("published").asBoolean() && matches(s(r, "name") + " " + ingredients(r, null), q))
              display(r, null);
          h.empty("Không có công thức phù hợp.");
        };
    h.tools
        .getChildren()
        .setAll(
            q, gap(), btn("Tất cả", this::recipes), btn("Gợi ý món ăn", this::suggest),
            btn("Gemini sáng tạo", this::creative, "primary"));
    q.textProperty().addListener((o, a, b) -> draw.run());
    draw.run();
  }

  void creative() {
    var count = new TextField(String.valueOf(servings));
    var excluded = new ArrayList<Long>();
    var options = new FlowPane(12, 10);
    options.setPrefWrapLength(425);
    var ids = new HashSet<Long>();
    for (var lot : h.lots) {
      long food = h.foodId(lot);
      if (lot.path("remaining").asDouble() <= 0
          || s(lot, "expiry").compareTo(h.day) < 0 || !ids.add(food)) continue;
      var box = new CheckBox(h.food(lot));
      options.getChildren().add(box);
      box.setOnAction(e -> {
        if (box.isSelected()) excluded.add(food);
        else excluded.remove(Long.valueOf(food));
      });
    }
    if (ids.isEmpty()) {
      h.app.alert("Tủ chưa có thực phẩm còn hạn cho ngày này. Hãy thêm thực phẩm hoặc tải lại.");
      return;
    }
    var body = new VBox(12, field("Số suất", count),
        label("Đánh dấu nguyên liệu cần tránh", "strong"), options,
        label("Gemini sẽ nhận tên, đơn vị và lượng thực phẩm phù hợp để tạo một món mới. "
            + "Mỗi lần tạo dùng hạn mức Gemini. Tủ lạnh không bị trừ.", "muted"));
    h.form("Sáng tạo từ tủ lạnh   •   " + date(h.day), "Tạo món", body, () -> {
      int n = Integer.parseInt(text(count));
      if (n < 1) throw new IllegalArgumentException("Cần ít nhất 1 suất.");
      return () -> generate(n, excluded);
    });
  }

  void generate(int n, List<Long> excluded) {
    var query = Map.of("day", h.day, "servings", n, "excludedFoodIds", excluded,
        "avoidNames", List.copyOf(recent));
    h.run(() -> h.api.post("recipes/create-with-gemini", query), r -> {
      servings = n;
      recent.addFirst(s(r, "name"));
      if (recent.size() > 12) recent.removeLast();
      var body = new VBox(12,
          label(s(r, "name") + "   ·   " + n + " suất", "strong"),
          label(ingredients(r, null), "muted"),
          label("Cách làm", "strong"), label(s(r, "steps"), "muted"),
          label("Công thức do Gemini tạo. Hãy kiểm tra thành phần và cách làm trước khi nấu.", "warn"));
      var save = btn("Lưu vào món của tôi", () ->
          h.run(() -> h.api.post("recipes/personal", Map.of("query", query, "recipe", r)),
              saved -> {
                h.recipes.add(saved);
                recipes();
                h.status.setText("Đã lưu riêng   •   " + s(saved, "name"));
                detail(saved, null, n, ingredients(saved, null));
              }), "primary");
      body.getChildren().add(row(btn("Tạo món khác", () -> generate(n, excluded)), gap(), save));
      h.rows.getChildren().setAll(card(body));
      HBox.setHgrow(body, Priority.ALWAYS);
      h.status.setText("Gemini sáng tạo   •   Chưa lưu   •   " + date(h.day));
    });
    h.status.setText("Gemini đang tạo món từ nguyên liệu trong tủ…");
  }

  String ingredients(JsonNode r, JsonNode pick) {
    var j = new StringJoiner("   •   ");
    // Máy chủ đã quy đổi và làm tròn theo đơn vị. "missing" chỉ là phần cần mua.
    var items = pick == null ? r.path("ingredients") : pick.path("needs");
    String quantity = pick == null ? "qty" : "required";
    for (var x : items) j.add(h.food(x) + " " + h.amount(x, quantity));
    return j.toString();
  }

  void display(JsonNode r, JsonNode pick) {
    int portions = pick == null ? r.path("servings").asInt() : servings;
    String amounts = ingredients(r, pick);
    var v = info(s(r, "name") + "   ·   Công thức cho " + portions + " suất", amounts);
    if (pick != null) v.getChildren().add(label(s(pick, "reason"), "strong"));
    h.rows.getChildren().add(card(v, btn("Xem công thức", () -> detail(r, pick, portions, amounts))));
  }

  void suggest() {
    var count = new TextField("" + servings);
    var body = new VBox(10, field("Số suất", count), label("Nguyên liệu cần tránh", "strong"));
    var excluded = new ArrayList<Long>();
    var tags = new ArrayList<String>();
    var foods = new FlowPane(12, 10);
    foods.setPrefWrapLength(425);
    for (var f : h.foods) {
      var c = new CheckBox(s(f, "name"));
      foods.getChildren().add(c);
      c.setOnAction(
          e -> {
            if (c.isSelected()) excluded.add(id(f));
            else excluded.remove(Long.valueOf(id(f)));
          });
    }
    body.getChildren().addAll(foods, label("Yêu cầu món ăn", "strong"));
    var tagBox = new FlowPane(12, 10);
    tagBox.setPrefWrapLength(425);
    body.getChildren().add(tagBox);
    var all = new TreeSet<String>();
    for (var r : h.recipes) for (var t : r.path("tags")) all.add(t.asText());
    for (var name : all) {
      var c = new CheckBox(name);
      tagBox.getChildren().add(c);
      c.setOnAction(
          e -> {
            if (c.isSelected()) tags.add(name);
            else tags.remove(name);
          });
    }
    h.form(
        "Gợi ý cho ngày " + date(h.day),
        "Tìm món",
        body,
        () -> {
          int n = Integer.parseInt(text(count));
          if (n <= 0) throw new IllegalArgumentException("Cần ít nhất 1 suất.");
          var query =
              Map.of(
                  "day", h.day, "servings", n, "excludedFoodIds", excluded, "requiredTags", tags);
          return () ->
              h.run(
                  () -> h.api.post("suggestions", query),
                  result -> {
                    servings = n;
                    h.rows.getChildren().clear();
                    h.status.setText(
                        (s(result, "source").equals("GEMINI")
                                ? "Gợi ý từ Gemini"
                                : "Gợi ý từ công thức nội bộ")
                            + "   •   "
                            + n
                            + " suất. Kiểm tra thành phần trước khi nấu.");
                    for (var p : result.path("picks"))
                      display(find(h.recipes, p.path("recipeId").asLong()), p);
                    h.empty("Chưa có món phù hợp với điều kiện đã chọn.");
                  });
        });
  }

  void detail(JsonNode r, JsonNode pick, int portions, String amounts) {
    var slot = choose(names);
    slot.getSelectionModel().select(1);
    var count = new TextField("" + portions);
    count.setPrefWidth(100);
    var body =
        new VBox(
            12,
            label("Nguyên liệu cho " + portions + " suất", "strong"),
            label(amounts, "muted"),
            label("Cách làm", "strong"),
            label(s(r, "steps"), "muted"));
    if (pick != null) {
      body.getChildren().add(label("Cần mua thêm cho " + portions + " suất", "strong"));
      int n = 0;
      for (var item : pick.path("needs"))
        if (item.path("missing").asDouble() > 0) {
          body.getChildren().add(new Label(h.food(item) + "   " + h.amount(item, "missing")));
          n++;
        }
      if (n == 0) body.getChildren().add(new Label("Đã đủ nguyên liệu."));
    }
    body.getChildren().add(row(field(date(h.day), slot), field("Số suất muốn nấu", count)));
    h.form(
        s(r, "name"),
        "Thêm vào thực đơn",
        body,
        () -> {
          var choices = choices(null);
          int n = Integer.parseInt(text(count));
          if (n < 1) throw new IllegalArgumentException("Cần ít nhất 1 suất.");
          String code = codes.get(slot.getSelectionModel().getSelectedIndex());
          choices.removeIf(c -> c.get("slot").equals(code) && c.get("recipeId").equals(id(r)));
          choices.add(Map.of("slot", code, "recipeId", id(r), "servings", n));
          return () -> preview(choices);
        });
  }

  List<Map<String, Object>> choices(JsonNode skip) {
    var l = new ArrayList<Map<String, Object>>();
    for (var m : h.plan.path("meals"))
      if (!m.path("cooked").asBoolean() && m != skip)
        l.add(
            Map.of(
                "slot",
                s(m, "slot"),
                "recipeId",
                m.path("recipeId").asLong(),
                "servings",
                m.path("servings").asInt()));
    return l;
  }

  void preview(List<Map<String, Object>> choices) {
    var path = "plans/" + h.day;
    h.run(
        () -> h.api.post(path + "/preview", Map.of("choices", choices)),
        p -> {
          var v = new VBox(10, label("Món chưa nấu   •   " + date(h.day), "strong"));
          for (var c : choices)
            v.getChildren()
                .add(
                    new Label(
                        names[codes.indexOf(c.get("slot"))]
                            + "   ·   "
                            + s(find(h.recipes, (long) c.get("recipeId")), "name")
                            + "   ·   "
                            + c.get("servings")
                            + " suất"));
          v.getChildren().add(label("Tổng cần  /  Có sẵn  /  Cần mua", "strong"));
          for (var x : p.path("needs"))
            v.getChildren()
                .add(
                    row(
                        new Label(h.food(x)),
                        gap(),
                        new Label(
                            h.amount(x, "required")
                                + "   /   "
                                + h.amount(x, "available")
                                + "   /"),
                        label(h.amount(x, "missing"), "strong")));
          v.getChildren()
              .add(
                  label(
                      "Lưu sẽ cập nhật các dòng cần mua từ thực đơn. Các dòng thêm thủ công được"
                          + " giữ lại.",
                      "muted"));
          h.form(
              "Xem trước thực đơn",
              "Xác nhận và lưu",
              v,
              () ->
                  () ->
                      h.write(
                          "PUT",
                          path,
                          Map.of("choices", choices, "previewId", s(p, "previewId")),
                          version(h.plan),
                          3));
        });
  }

  void plan() {
    h.tools
        .getChildren()
        .addAll(
            btn(
                "+ Chọn món",
                () -> {
                  h.page = 1;
                  h.reload();
                },
                "primary"),
            gap(),
            btn("Tính lại lượng cần mua", () -> preview(choices(null))));
    for (var m : h.plan.path("meals")) {
      var r = find(h.recipes, m.path("recipeId").asLong());
      var line =
          card(
              info(
                  s(r, "name"),
                  names[codes.indexOf(s(m, "slot"))] + "   •   " + s(m, "servings") + " suất"));
      if (m.path("cooked").asBoolean()) line.getChildren().add(label("Đã nấu", "muted"));
      else
        line.getChildren()
            .addAll(
                btn("Ghi sử dụng", () -> cook(m, r), "primary"),
                btn("Bỏ món", () -> preview(choices(m))));
      h.rows.getChildren().add(line);
    }
    h.empty("Chọn món từ kho công thức để lên thực đơn cho ngày này.");
  }

  void cook(JsonNode m, JsonNode recipe) {
    var body =
        new VBox(
            12, label("Nhập lượng thực tế đã dùng ở từng lô. Để trống các lô chưa dùng.", "muted"));
    var lines = new ArrayList<Supplier<Object>>();
    for (var l : h.lots)
      if (l.path("remaining").asDouble() > 0
          && !LocalDate.parse(s(l, "expiry")).isBefore(today())) {
        var q = new TextField();
        q.setPromptText("0");
        q.setPrefWidth(95);
        body.getChildren()
            .add(
                row(
                    info(
                        h.food(l) + "   ·   " + h.amount(l, "remaining"),
                        s(l, "location") + "   •   " + date(s(l, "expiry"))),
                    q));
        lines.add(
            () ->
                q.getText().isBlank()
                    ? null
                    : Map.of("lotId", id(l), "version", version(l), "qty", qty(q)));
      }
    if (lines.isEmpty()) {
      h.app.alert("Tủ lạnh chưa có lô còn hạn để sử dụng.");
      return;
    }
    h.form(
        "Đã nấu " + s(recipe, "name"),
        "Ghi sử dụng",
        body,
        () -> {
          var values = lines.stream().map(Supplier::get).filter(Objects::nonNull).toList();
          if (values.isEmpty()) throw new IllegalArgumentException("Nhập lượng đã dùng.");
          return () ->
              h.write(
                  "POST",
                  "stock-outs",
                  Map.of("mealId", id(m), "kind", "USE", "lines", values),
                  null,
                  2);
        });
  }
}
