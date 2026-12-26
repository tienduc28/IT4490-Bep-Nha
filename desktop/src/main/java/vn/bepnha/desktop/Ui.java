package vn.bepnha.desktop;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.*;
import javafx.geometry.Pos;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;

class Ui {
  static LocalDate today() {
    return LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
  }

  static String date(String s) {
    return LocalDate.parse(s).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
  }

  static String s(JsonNode x, String key) {
    return x.path(key).asText("");
  }

  static long id(JsonNode x) {
    return x.path("id").asLong();
  }

  static int version(JsonNode x) {
    return x.path("version").asInt();
  }

  static String num(JsonNode v) {
    return v.decimalValue().stripTrailingZeros().toPlainString().replace('.', ',');
  }

  static BigDecimal qty(TextField field) {
    return new BigDecimal(field.getText().strip().replace(',', '.'));
  }

  static String text(TextInputControl t) {
    if (t.getText().isBlank()) throw new IllegalArgumentException("Vui lòng điền đủ thông tin.");
    return t.getText().strip();
  }

  static List<JsonNode> list(JsonNode data) {
    List<JsonNode> l = new ArrayList<>();
    data.forEach(l::add);
    return l;
  }

  static JsonNode find(List<JsonNode> values, long id) {
    return values.stream()
        .filter(x -> id(x) == id)
        .findFirst()
        .orElse(com.fasterxml.jackson.databind.node.MissingNode.getInstance());
  }

  static Label label(String value, String style) {
    var l = new Label(value);
    l.setWrapText(true);
    l.getStyleClass().add(style);
    return l;
  }

  static Button btn(String title, Runnable action, String... styles) {
    var b = new Button(title);
    b.setMinWidth(Region.USE_PREF_SIZE);
    b.getStyleClass().addAll(styles);
    b.setOnAction(e -> action.run());
    return b;
  }

  static Region gap() {
    var r = new Region();
    HBox.setHgrow(r, Priority.ALWAYS);
    return r;
  }

  static HBox row(Node... nodes) {
    var h = new HBox(9, nodes);
    h.setAlignment(Pos.CENTER_LEFT);
    return h;
  }

  static HBox card(Node... nodes) {
    var h = row(nodes);
    h.getStyleClass().add("card");
    return h;
  }

  static VBox info(String title, String sub) {
    var v = new VBox(5, label(title, "strong"), label(sub, "muted"));
    HBox.setHgrow(v, Priority.ALWAYS);
    return v;
  }

  static VBox field(String name, Node input) {
    var v = new VBox(5, new Label(name), input);
    HBox.setHgrow(v, Priority.ALWAYS);
    return v;
  }

  static DatePicker picker(LocalDate value) {
    var p = new DatePicker(value);
    p.setEditable(false);
    return p;
  }

  static ComboBox<String> choose(String... values) {
    var b = new ComboBox<String>();
    b.getItems().addAll(values);
    b.getSelectionModel().selectFirst();
    return b;
  }

  record Option(long id, String title) {
    public String toString() {
      return title;
    }
  }

  static ComboBox<Option> options(List<JsonNode> items, String name, long current) {
    var c = new ComboBox<Option>();
    for (var item : items) {
      var o = new Option(id(item), s(item, name));
      c.getItems().add(o);
      if (o.id() == current) c.setValue(o);
    }
    if (c.getValue() == null) c.getSelectionModel().selectFirst();
    c.setMaxWidth(245);
    return c;
  }

  static long selected(ComboBox<Option> c) {
    if (c.getValue() == null) throw new IllegalArgumentException("Chưa có lựa chọn.");
    return c.getValue().id();
  }

  static boolean matches(String a, TextField q) {
    return a.toLowerCase(Locale.ROOT).contains(q.getText().strip().toLowerCase(Locale.ROOT));
  }
}
