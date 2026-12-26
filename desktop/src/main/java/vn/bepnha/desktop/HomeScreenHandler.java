package vn.bepnha.desktop;

import static vn.bepnha.desktop.Ui.*;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.*;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.function.*;
import javafx.fxml.FXML;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;

final class HomeScreenHandler {
  final App app;
  final Api api;
  final List<String> pages = List.of("Tủ lạnh", "Món ăn", "Thực đơn", "Đi chợ", "Quản trị");
  @FXML VBox nav, rows;
  @FXML HBox tools;
  @FXML Label account, heading, status;
  @FXML DatePicker date;
  int page;
  String day;
  List<JsonNode> foods = List.of(), units, recipes, lots, alerts;
  JsonNode plan, basket;

  HomeScreenHandler(App app) {
    this.app = app;
    api = app.api;
  }

  @FXML
  void initialize() {
    account.setText(api.email);
    date.setValue(today());
    date.setOnAction(e -> reload());
    for (int i = 0; i < (api.admin ? 5 : 4); i++) {
      int n = i;
      var button =
          btn(
              pages.get(i),
              () -> {
                page = n;
                reload();
              },
              "nav");
      button.setMaxWidth(Double.MAX_VALUE);
      nav.getChildren().add(button);
    }
  }

  @FXML
  void logout() {
    app.task(() -> api.post("auth/logout", Map.of()), r -> app.login(), msg -> app.login());
  }

  <T> void run(Callable<T> work, Consumer<T> done) {
    status.setText("Đang xử lý…");
    app.task(
        work,
        v -> {
          status.setText("");
          done.accept(v);
        },
        msg -> {
          status.setText(msg);
          if (api.token.isBlank()) app.login();
          app.alert(msg);
        });
  }

  @FXML
  void reload() {
    var chosen = date.getValue();
    if (chosen == null) {
      date.setValue(today());
      chosen = today();
    }
    day = chosen.toString();
    tools.getChildren().clear();
    rows.getChildren().clear();
    heading.setText(pages.get(page));
    date.setVisible(page >= 1 && page <= 3);
    for (int i = 0; i < nav.getChildren().size(); i++) {
      var styles = nav.getChildren().get(i).getStyleClass();
      styles.remove("active");
      if (i == page) styles.add("active");
    }
    run(
        () -> {
          units = list(api.get("units"));
          foods = list(api.get("foods"));
          recipes = list(api.get("recipes"));
          lots = list(api.get("lots"));
          alerts = list(api.get("alerts"));
          plan = api.get("plans/" + day);
          basket = api.get("lists?day=" + day).path(0);
          return true;
        },
        v -> {
          status.setText("Đã cập nhật   •   " + api.email);
          switch (page) {
            case 0 -> new InventoryScreenHandler(this).show();
            case 1 -> new MealScreenHandler(this).recipes();
            case 2 -> new MealScreenHandler(this).plan();
            case 3 -> new ShoppingScreenHandler(this).show();
            case 4 -> new AdminScreenHandler(this).show();
          }
        });
  }

  void write(String method, String path, Object body, Integer ver, int next) {
    run(
        () -> api.request(method, path, body, ver),
        v -> {
          page = next;
          reload();
        });
  }

  void form(String title, String ok, Node content, Supplier<Runnable> prepare) {
    var d = new Dialog<ButtonType>();
    d.initOwner(app.stage);
    d.setTitle("Bếp Nhà");
    d.setHeaderText(title);
    var pane = d.getDialogPane();
    pane.getStylesheets().addAll(app.stage.getScene().getStylesheets());
    var scroll = new ScrollPane(content);
    scroll.setFitToWidth(true);
    scroll.setMaxHeight(410);
    scroll.setPrefViewportWidth(480);
    scroll.setPrefViewportHeight(
        content instanceof VBox v && v.getChildren().size() > 1 ? 380 : 124);
    var error = label("", "danger");
    pane.setContent(new VBox(5, scroll, error));
    var confirm = new ButtonType(ok, ButtonBar.ButtonData.OK_DONE);
    pane.getButtonTypes()
        .addAll(new ButtonType("Quay lại", ButtonBar.ButtonData.CANCEL_CLOSE), confirm);
    var b = (Button) pane.lookupButton(confirm);
    b.getStyleClass().add("primary");
    Runnable[] action = new Runnable[1];
    b.addEventFilter(
        javafx.event.ActionEvent.ACTION,
        e -> {
          try {
            action[0] = prepare.get();
          } catch (Exception ex) {
            e.consume();
            error.setText(
                ex instanceof NumberFormatException
                    ? "Nhập số hợp lệ."
                    : Objects.toString(ex.getMessage(), "Kiểm tra thông tin còn thiếu."));
          }
        });
    if (d.showAndWait().orElse(null) == confirm && action[0] != null) action[0].run();
  }

  void confirm(String title, String body, Runnable action) {
    form(title, "Xác nhận", label(body, "muted"), () -> action);
  }

  long foodId(JsonNode x) {
    return x.path("foodId").asLong();
  }

  String food(JsonNode x) {
    return s(find(foods, foodId(x)), "name");
  }

  long unitId(long food) {
    return find(foods, food).path("baseUnitId").asLong();
  }

  String unit(JsonNode x) {
    return s(find(units, unitId(foodId(x))), "symbol");
  }

  String amount(JsonNode x, String key) {
    return num(x.path(key)) + " " + unit(x);
  }

  void empty(String msg) {
    if (rows.getChildren().isEmpty()) rows.getChildren().add(card(label(msg, "muted")));
  }
}
