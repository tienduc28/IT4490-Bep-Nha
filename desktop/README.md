# Bếp Nhà trên Windows • JavaFX

Bản desktop mở cửa sổ riêng. Dữ liệu nằm trong MySQL của dự án nên bạn có thể đăng nhập bằng tài khoản Bếp Nhà đã tạo trên web. JavaFX gọi Spring Boot qua địa chỉ nội bộ. Không cần nhập URL hay mở trình duyệt.

## Chạy từ IDE

1. Trong IntelliJ IDEA chọn **File → Open**, chọn `E:\IT4490\desktop\pom.xml`, mở dưới dạng dự án Maven. Đợi IDE nạp thư viện JavaFX và Jackson.
2. Đặt Project SDK là JDK 21. Trên máy hiện tại có thể chọn **Add JDK** và trỏ tới `E:\IT4490\.tools\jdk-21.0.13.1+2`. Đặt Maven dùng cùng JDK.
3. Mở [Launcher.java](src/main/java/vn/bepnha/desktop/Launcher.java) rồi bấm tam giác xanh bên cạnh hàm main. Lớp khởi chạy tách riêng khỏi App để chạy JavaFX bằng classpath Maven. Không cần khai báo đường dẫn JavaFX SDK của Media Store.
4. Working directory có thể là `E:\IT4490\desktop` hoặc `E:\IT4490`. Khi thấy màn hình đăng nhập, nhập tài khoản cũ hoặc tạo tài khoản mới. Nếu máy chủ chưa chạy, bước khởi động sẽ mất thêm thời gian.

**Mở không cần IDE** bằng cách nhấp đúp [Mo-Bep-Nha-Desktop.cmd](../Mo-Bep-Nha-Desktop.cmd) trong File Explorer. Tệp này dùng bản JAR gần nhất. Sau khi sửa mã JavaFX, đóng ứng dụng rồi chạy lệnh sau từ thư mục IT4490 để cập nhật JAR.

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\build-desktop.ps1
```

Bấm Run trong IDE sẽ dùng mã do IDE biên dịch. Nếu sửa mã backend, dùng `.\scripts\start.ps1 -Build` để cập nhật máy chủ. Đóng cửa sổ JavaFX vẫn để máy chủ và MySQL chạy cho bản web. Dùng `.\scripts\stop.ps1` khi muốn dừng cả hai.

Máy khác cần chuẩn bị môi trường Windows theo [README gốc](../README.md). Không chép riêng tệp JAR vì ứng dụng còn cần thư mục scripts, môi trường .tools và máy chủ. Khi khởi động lỗi, kiểm tra `.tools/desktop-start.log` và `.local/server.log`.

## Đọc mã theo dự án mẫu

| Cách tổ chức trong Media Store | Thành phần tương ứng của Bếp Nhà |
|---|---|
| App tạo Stage và nạp giao diện khởi động | [App.java](src/main/java/vn/bepnha/desktop/App.java) mở splash, tự khởi động dịch vụ nền rồi chuyển sang đăng nhập |
| views/fxml chứa bố cục | [login.fxml](src/main/resources/views/login.fxml) và [home.fxml](src/main/resources/views/home.fxml) định nghĩa màn hình chính. [theme.css](src/main/resources/views/theme.css) quy định màu, chữ và khoảng cách |
| FXMLScreenHandler liên kết bố cục với đối tượng Java | App.show gọi FXMLLoader.setController. Các trường @FXML nhận điều khiển theo fx:id |
| HomeScreenHandler điều phối thao tác | [HomeScreenHandler.java](src/main/java/vn/bepnha/desktop/HomeScreenHandler.java) quản lý thanh điều hướng, ngày, tải lại dữ liệu và hộp thoại. Các lớp Inventory, Meal, Shopping và Admin có hậu tố ScreenHandler tạo nội dung thay đổi theo dữ liệu |
| Controller, entity và SQLite | [Api.java](src/main/java/vn/bepnha/desktop/Api.java) gửi JSON đến [Spring Boot](../backend/src/main/java/vn/bepnha). JavaFX dùng chung nghiệp vụ và MySQL với React |

### Theo dấu một lần nhấn nút như trong Unity

Trong [login.fxml](src/main/resources/views/login.fxml), tìm `onAction="#signIn"`. Đây là chỗ nối nút với hàm xử lý, gần giống gán Button.onClick trong Inspector. Trường `fx:id="email"` được gán vào biến `@FXML TextField email` trong [LoginScreenHandler.java](src/main/java/vn/bepnha/desktop/LoginScreenHandler.java).

Khi bấm đăng nhập, signIn đọc hai ô nhập. App.task chạy yêu cầu mạng trên luồng nền để cửa sổ vẫn phản hồi. Platform.runLater đưa kết quả về luồng giao diện. Thành công thì HomeScreenHandler tải dữ liệu theo tài khoản. Token chỉ nằm trong bộ nhớ của ứng dụng.

Để hiểu nghiệp vụ, lần lượt mở [InventoryScreenHandler](src/main/java/vn/bepnha/desktop/InventoryScreenHandler.java), [MealScreenHandler](src/main/java/vn/bepnha/desktop/MealScreenHandler.java) và [ShoppingScreenHandler](src/main/java/vn/bepnha/desktop/ShoppingScreenHandler.java). Thử thêm 1 quả trứng, chọn Trứng rán cho 2 suất. Bản xem trước cần 3 quả, đã có 1 và còn thiếu 2. Chỉ sau khi đánh dấu đã mua rồi nhập kho, tủ mới tăng số lượng.

### Kiểm thử

Đóng bản desktop trước khi chạy. Thêm `-Check` cuối lệnh build để mở cửa sổ kiểm thử tự động [FxCheck](src/test/java/vn/bepnha/desktop/FxCheck.java). Bài thử tạo tài khoản và dữ liệu mẫu trong MySQL cục bộ, cần danh mục mặc định. Khi chạy thành công sẽ in `PASS FX`. Ảnh từng bước nằm ở desktop/target/fx-*.png và sẽ được tạo lại khi kiểm thử.

FxCheck chạy ba luồng. E01 mua theo thực đơn rồi ghi dùng, E02 mua thủ công và đọc nhắc hạn, E03 quản trị công thức thử. E03 cần tài khoản quản trị cục bộ khớp cấu hình trong .local. Chỉ thao tác trên dữ liệu thử. Xem [hướng dẫn D4](../README.md#tự-kiểm-tra) để chạy thêm JUnit và API. Nếu nguồn gợi ý hiển thị là nội bộ thì kết quả do bộ xếp hạng dự phòng tạo ra.
