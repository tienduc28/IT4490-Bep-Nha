package vn.bepnha.desktop;

import javafx.fxml.FXML;
import javafx.scene.control.*;

final class LoginScreenHandler {
  final App app;
  boolean create;
  @FXML Label title, error, help;
  @FXML Button submit, toggle;
  @FXML TextField email;
  @FXML PasswordField password;

  LoginScreenHandler(App app) {
    this.app = app;
  }

  @FXML
  void switchMode() {
    create = !create;
    title.setText(create ? "Tạo tài khoản" : "Chào bạn trở lại");
    submit.setText(create ? "Tạo tài khoản" : "Đăng nhập");
    help.setText(
        create ? "Mật khẩu từ 12 ký tự, tối đa 72 byte." : "Đăng nhập để mở căn bếp của bạn.");
    toggle.setText(create ? "Đã có tài khoản?  Đăng nhập" : "Chưa có tài khoản?  Đăng ký ngay");
    error.setText("");
    password.clear();
  }

  @FXML
  void signIn() {
    var mail = email.getText().strip();
    var pass = password.getText();
    if (mail.isBlank() || pass.isEmpty() || create && pass.length() < 12) {
      error.setText("Nhập email và mật khẩu" + (create ? " ít nhất 12 ký tự." : "."));
      return;
    }
    error.setText("Đang kết nối…");
    app.task(
        () -> {
          app.api.signIn(mail, pass, create);
          return true;
        },
        v -> {
          var home = new HomeScreenHandler(app);
          app.show("home", home);
          home.reload();
        },
        error::setText);
  }
}
