package vn.bepnha.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.concurrent.*;
import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.stage.*;
import javax.imageio.ImageIO;

public class FxCheck {
  static App app;

  static Parent root() {
    return Window.getWindows().stream()
        .filter(w -> w.isShowing() && w instanceof Stage)
        .toList()
        .getLast()
        .getScene()
        .getRoot();
  }

  static <T> T fx(Callable<T> c) throws Exception {
    FutureTask<T> t = new FutureTask<>(c);
    Platform.runLater(t);
    return t.get(8, TimeUnit.SECONDS);
  }

  static Button button(String title) {
    for (Node n : root().lookupAll(".button"))
      if (n instanceof Button b
          && b.isVisible()
          && !b.isDisabled()
          && b.getText() != null
          && b.getText().startsWith(title)) return b;
    return null;
  }

  static void waitFor(String name) throws Exception {
    for (int i = 0; i < 300; i++) {
      Thread.sleep(180);
      if (fx(() -> button(name) != null)) return;
    }
    throw new Exception("Missing " + name);
  }

  static void click(String name) throws Exception {
    waitFor(name);
    System.out.println(name);
    Platform.runLater(() -> button(name).fire());
    Thread.sleep(380);
  }

  static void snap(String name) throws Exception {
    fx(
        () -> {
          WritableImage wi = root().snapshot(null, null);
          int w = (int) wi.getWidth(), h = (int) wi.getHeight();
          var b = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
          for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) b.setRGB(x, y, wi.getPixelReader().getArgb(x, y));
          ImageIO.write(b, "png", new File("desktop/target/fx-" + name + ".png"));
          return true;
        });
  }

  static void requireLabel(String expected) throws Exception {
    if (!fx(
        () ->
            root().lookupAll(".label").stream()
                .anyMatch(n -> n instanceof Label l && expected.equals(l.getText()))))
      throw new AssertionError("Không thấy " + expected);
  }

  static void manualPurchase() throws Exception {
    click("Chưa có");
    fx(
        () -> {
          ((TextField) root().lookup("#email")).setText("fx-" + UUID.randomUUID() + "@example.org");
          ((PasswordField) root().lookup("#password")).setText(UUID.randomUUID().toString());
          return true;
        });
    click("Tạo tài khoản");
    click("Đi chợ");
    if (fx(() -> button("Quản trị") != null)) throw new AssertionError("USER có nút quản trị");
    click("+ Thêm mặt hàng");
    click("Lưu");
    waitFor("Đánh dấu");
    requireLabel("Thêm thủ công");
    requireLabel("Trứng");
    click("Đánh dấu");
    click("Đã mua");
    waitFor("Nhập kho (1)");
    snap("manual");
    click("Tủ lạnh");
    waitFor("+ Thêm");
    if (fx(() -> button("Sử dụng") != null)) throw new AssertionError("Nhập kho quá sớm");
    click("Đi chợ");
    click("Nhập kho (1)");
    click("Nhập kho");
    waitFor("+ Thêm mặt hàng");
    requireLabel("Đã nhập kho");
    click("Tủ lạnh");
    waitFor("Sử dụng");
    requireLabel("Trứng gà   ·   1 quả");
    click("Nhắc hạn (1)");
    click("Đã đọc");
    waitFor("Nhắc hạn (0)");
    snap("read");
    click("Đăng xuất");
    waitFor("Đăng nhập");
    System.out.println("PASS E02");
  }

  static void recipesTab() throws Exception {
    waitFor("+ Thêm mới");
    fx(
        () -> {
          var selector = (ComboBox<?>) root().lookup("#tools").lookup(".combo-box");
          selector.getSelectionModel().select(2);
          return true;
        });
    requireLabel("Trứng rán");
  }

  static void rowAction(String title, String action) throws Exception {
    var b =
        fx(
            () -> {
              var name =
                  root().lookupAll(".label").stream()
                      .filter(n -> n instanceof Label l && title.equals(l.getText()))
                      .findFirst()
                      .orElseThrow();
              return name.getParent().getParent().getChildrenUnmodifiable().stream()
                  .filter(n -> n instanceof Button btn && action.equals(btn.getText()))
                  .map(Button.class::cast)
                  .findFirst()
                  .orElseThrow();
            });
    Platform.runLater(b::fire);
  }

  static void adminRecipe() throws Exception {
    var title = "D4-" + UUID.randomUUID().toString().substring(0, 8);
    var adminPass = app.api.json.readTree(new File(".local/config.json")).get("admin").asText();
    fx(
        () -> {
          ((TextField) root().lookup("#email")).setText("admin@bepnha.local");
          ((PasswordField) root().lookup("#password")).setText(adminPass);
          return true;
        });
    click("Đăng nhập");
    click("Quản trị");
    recipesTab();
    click("+ Thêm mới");
    waitFor("Lưu");
    fx(
        () -> {
          var fields =
              root().lookupAll(".text-field").stream()
                  .filter(TextField.class::isInstance)
                  .map(TextField.class::cast)
                  .toList();
          fields.getFirst().setText(title);
          ((TextArea) root().lookup(".text-area")).setText("Luộc trứng.");
          fields.get(3).setText("2");
          return true;
        });
    click("Lưu");
    recipesTab();
    rowAction(title, "Sửa");
    waitFor("Lưu");
    fx(
        () -> {
          var name = (TextField) root().lookup(".text-field");
          if (!name.getText().equals(title)) throw new AssertionError("Sai dòng");
          name.setText(title + "-edit");
          ((CheckBox) root().lookup(".check-box")).setSelected(false);
          return true;
        });
    click("Lưu");
    recipesTab();
    requireLabel("2 suất   •   Đang ẩn");
    rowAction(title + "-edit", "Xóa");
    waitFor("Xác nhận");
    requireLabel(title + "-edit");
    click("Xác nhận");
    recipesTab();
    if (fx(
        () ->
            root().lookupAll(".label").stream()
                .anyMatch(n -> n instanceof Label l && l.getText().startsWith(title))))
      throw new AssertionError("Chưa xóa");
    click("Đăng xuất");
    waitFor("Đăng nhập");
    System.out.println("PASS E03");
  }

  public static void main(String[] args) throws Exception {
    Thread.setDefaultUncaughtExceptionHandler(
        (thread, error) -> {
          error.printStackTrace();
          System.exit(1);
        });
    Platform.startup(
        () -> {
          app = new App();
          app.start(new Stage());
        });
    try {
      waitFor("Đăng nhập");
      snap("login");
      click("Chưa có");
      fx(
          () -> {
            ((TextField) root().lookup("#email"))
                .setText("fx-" + UUID.randomUUID() + "@example.org");
            ((PasswordField) root().lookup("#password")).setText(UUID.randomUUID().toString());
            return true;
          });
      click("Tạo tài khoản");
      waitFor("+ Thêm");
      snap("empty");
      click("+ Thêm");
      snap("entry");
      click("Lưu");
      waitFor("Sử dụng");
      snap("home");
      click("Món ăn");
      waitFor("Xem công thức");
      snap("recipes");
      click("Gợi ý món ăn");
      click("Tìm món");
      click("Xem công thức");
      snap("detail");
      click("Thêm vào thực đơn");
      waitFor("Xác nhận và lưu");
      snap("preview");
      click("Xác nhận và lưu");
      waitFor("Đánh dấu");
      requireLabel("Từ thực đơn");
      snap("planned");
      requireLabel("Trứng");
      requireLabel("Gia vị");
      click("Đánh dấu");
      click("Đã mua");
      click("Nhập kho (");
      snap("checkout");
      click("Nhập kho");
      click("Thực đơn");
      waitFor("Ghi sử dụng");
      requireLabel("Trứng rán");
      snap("plan");
      click("Tủ lạnh");
      click("Sử dụng");
      click("Xác nhận");
      waitFor("Tải lại");
      fx(
          () -> {
            if (root().lookupAll(".label").stream()
                .noneMatch(n -> n instanceof Label l && l.getText().equals("Đã hết")))
              throw new AssertionError("Expected depleted lot");
            return true;
          });
      click("Đăng xuất");
      waitFor("Đăng nhập");
      System.out.println("PASS E01");
      manualPurchase();
      adminRecipe();
      System.out.println("PASS FX");
      System.exit(0);
    } catch (Throwable e) {
      e.printStackTrace();
      snap("error");
      fx(
          () -> {
            for (Node n : root().lookupAll(".label"))
              if (n instanceof Label l) System.out.println(l.getText());
            return true;
          });
      System.exit(1);
    }
  }
}
