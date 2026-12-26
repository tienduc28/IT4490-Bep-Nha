package vn.bepnha.desktop;

import java.nio.file.*;
import java.util.concurrent.*;
import java.util.function.*;
import javafx.application.*;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.Stage;

public class App extends Application {
  Stage stage;
  Api api = new Api();

  @Override
  public void start(Stage primary) {
    java.util.Locale.setDefault(java.util.Locale.forLanguageTag("vi-VN"));
    stage = primary;
    stage.setTitle("Bếp Nhà   •   Trợ lý đi chợ");
    stage.setMinWidth(990);
    stage.setMinHeight(690);
    show("splash", null);
    stage.show();
    connect();
  }

  void connect() {
    task(
        () -> {
          Path root = Path.of("").toAbsolutePath();
          while (root != null && !Files.isRegularFile(root.resolve("scripts/start.ps1")))
            root = root.getParent();
          if (root == null)
            throw new Exception("Hãy đặt Working directory về IT4490 hoặc IT4490/desktop.");
          var process =
              new ProcessBuilder(
                      "powershell.exe",
                      "-NoProfile",
                      "-ExecutionPolicy",
                      "RemoteSigned",
                      "-File",
                      root.resolve("scripts/start.ps1").toString())
                  .directory(root.toFile())
                  .redirectErrorStream(true)
                  .redirectOutput(root.resolve(".tools/desktop-start.log").toFile())
                  .start();
          if (!process.waitFor(180, TimeUnit.SECONDS) || process.exitValue() != 0)
            throw new Exception(
                "Không khởi động được máy chủ. Xem .tools/desktop-start.log trong IT4490.");
          return true;
        },
        v -> login(),
        msg -> {
          alert(msg);
          Platform.exit();
        });
  }

  void login() {
    api = new Api();
    show("login", new LoginScreenHandler(this));
  }

  void show(String name, Object handler) {
    try {
      var loader = new FXMLLoader(getClass().getResource("/views/" + name + ".fxml"));
      if (handler != null) loader.setController(handler);
      Parent view = loader.load();
      if (stage.getScene() == null) {
        Scene scene = new Scene(view, 1100, 735);
        scene.getStylesheets().add(getClass().getResource("/views/theme.css").toExternalForm());
        stage.setScene(scene);
      } else stage.getScene().setRoot(view);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  void alert(String msg) {
    var a = new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK);
    a.initOwner(stage);
    a.setTitle("Bếp Nhà");
    a.setHeaderText("Cần kiểm tra lại");
    a.showAndWait();
  }

  <T> void task(Callable<T> work, Consumer<T> done, Consumer<String> fail) {
    var root = stage.getScene().getRoot();
    root.setDisable(true);
    stage.getScene().setCursor(Cursor.WAIT);
    Thread.startVirtualThread(
        () -> {
          try {
            T value = work.call();
            Platform.runLater(
                () -> {
                  ready(root);
                  done.accept(value);
                });
          } catch (Exception e) {
            Platform.runLater(
                () -> {
                  ready(root);
                  fail.accept(
                      e.getMessage() == null
                          ? "Máy chủ chưa phản hồi. Hãy thử lại."
                          : e.getMessage());
                });
          }
        });
  }

  void ready(Parent root) {
    root.setDisable(false);
    stage.getScene().setCursor(Cursor.DEFAULT);
  }
}
