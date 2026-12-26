package vn.bepnha.desktop;

import static vn.bepnha.desktop.FxCheck.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/** Kiểm tra JavaFX bằng dữ liệu mẫu, không gọi dịch vụ hoặc ghi vào kho. */
public class ServingCheck {
  public static void main(String[] args) throws Exception {
    Platform.startup(() -> {});
    try {
      var json = new ObjectMapper();
      var recipe = json.readTree("""
          {"name":"Sinh tố chuối","servings":2,"ingredients":[
            {"foodId":14,"qty":2},{"foodId":13,"qty":300}]}
          """);
      var pick = json.readTree("""
          {"needs":[{"foodId":14,"required":4,"available":1,"missing":3},
                    {"foodId":13,"required":600,"available":600,"missing":0}]}
          """);
      var meals = fx(() -> {
        var app = new App();
        app.stage = new Stage();
        var home = new HomeScreenHandler(app);
        home.rows = new VBox();
        home.day = "2026-12-25";
        home.foods = List.of(
            json.readTree("{\"id\":14,\"name\":\"Chuối\",\"baseUnitId\":5}"),
            json.readTree("{\"id\":13,\"name\":\"Sữa tươi\",\"baseUnitId\":3}"));
        home.units = List.of(
            json.readTree("{\"id\":5,\"symbol\":\"quả\"}"),
            json.readTree("{\"id\":3,\"symbol\":\"ml\"}"));
        var handler = new MealScreenHandler(home);
        handler.servings = 4;
        handler.display(recipe, pick);
        app.stage.setScene(new Scene(home.rows, 700, 180));
        app.stage.show();
        return handler;
      });
      requireLabel("Sinh tố chuối   ·   Công thức cho 4 suất");
      requireLabel("Chuối 4 quả   •   Sữa tươi 600 ml");
      click("Xem công thức");
      waitFor("Quay lại");
      requireLabel("Nguyên liệu cho 4 suất");
      requireLabel("Chuối 4 quả   •   Sữa tươi 600 ml");
      requireLabel("Cần mua thêm cho 4 suất");
      requireLabel("Chuối   3 quả");
      if (!fx(() -> ((TextField) root().lookup(".text-field")).getText().equals("4")))
        throw new AssertionError("Sai số suất muốn nấu");
      click("Quay lại");
      fx(() -> {
        meals.h.rows.getChildren().clear();
        meals.display(recipe, null);
        return null;
      });
      requireLabel("Sinh tố chuối   ·   Công thức cho 2 suất");
      requireLabel("Chuối 2 quả   •   Sữa tươi 300 ml");
      System.out.println("PASS ServingCheck");
    } finally {
      Platform.exit();
    }
  }
}
