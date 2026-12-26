# Bếp Nhà · IT4490

Ứng dụng đi chợ trên Windows. JavaFX gọi Spring Boot tại 127.0.0.1:8080. Máy chủ sử dụng MySQL riêng tại 127.0.0.1:33316. Bản desktop chỉ cần Java, Maven và MySQL.

## Mở ứng dụng

Trên máy đã cài đặt, nhấp đúp **Mo-Bep-Nha-Desktop.cmd**. Đợi màn hình đăng nhập rồi dùng tài khoản hiện có hoặc chọn **Đăng ký ngay**. Nếu muốn chạy từ IntelliJ IDEA, mở desktop/pom.xml, chọn JDK 21 và chạy [Launcher.java](desktop/src/main/java/vn/bepnha/desktop/Launcher.java).

## Cài trên máy mới

Giải nén dự án vào đường dẫn ngắn không có khoảng trắng, ví dụ E:\IT4490. Tạo thư mục .tools ở gốc và giải nén JDK 21 cùng MySQL Community Server 8.4 bản ZIP cho Windows 64 bit. Kiểm tra cấu trúc sau, mỗi dấu * là phần còn lại của tên phiên bản.

```text
.tools/jdk-21*/bin/java.exe
.tools/jdk-21*/bin/javaw.exe
.tools/jdk-21*/bin/javac.exe
.tools/mysql-8.4*/bin/mysqld.exe
.tools/mysql-8.4*/bin/mysql.exe
.tools/mysql-8.4*/bin/mysqladmin.exe
```

Cài Maven 3.9, thêm thư mục bin vào PATH và đặt JAVA_HOME trỏ đến JDK 21. Lần đầu cần mạng để tải thư viện. Mở PowerShell tại thư mục chứa README.md, chạy lần lượt các lệnh sau. Dừng để kiểm tra nếu bước nào báo lỗi.

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\check-setup.ps1
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\start.ps1 -Build
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\build-desktop.ps1
.\Mo-Bep-Nha-Desktop.cmd
```

Flyway tự tạo cấu trúc và nạp 16 thực phẩm, 8 công thức chung cho cơ sở dữ liệu mới. Tủ lạnh của tài khoản mới sẽ trống. Vào **Món ăn** và tìm **Sinh tố chuối** để kiểm tra danh mục. Truy cập http://127.0.0.1:8080/ready.txt để kiểm tra máy chủ, kết quả mong đợi là BepNha.

## Dùng thử

1. Trong **Tủ lạnh**, thêm thực phẩm kèm số lượng và hạn dùng.
2. Trong **Món ăn**, chọn ngày, mở **Gợi ý món ăn** và nhập số suất. Nếu Gemini không khả dụng, máy chủ dùng cách xếp hạng nội bộ.
3. Để sáng tạo món mới, mở **Cau-Hinh-Gemini.cmd**, chọn 1 và nhập khóa vào ô ẩn. Công cụ khởi động lại máy chủ. Chọn **Gemini sáng tạo** để tạo món từ tủ, kiểm tra cách làm và chọn **Lưu vào món của tôi** nếu muốn giữ.
4. **Thêm vào thực đơn**, kiểm tra lượng thiếu rồi **Xác nhận và lưu**. Trong **Đi chợ**, đánh dấu thực mua rồi nhập kho. Ghi sử dụng sau khi nấu để trừ lượng đã dùng.

Mỗi lần gọi Gemini có thể dùng hạn mức. Khi sáng tạo, dịch vụ nhận danh sách thực phẩm phù hợp, đơn vị, lượng, số suất và tên món vừa tạo. Hãy kiểm tra lại nội dung do AI sinh ra.

## Bảo trì

- [desktop](desktop/README.md) chứa giao diện. Sau khi sửa, đóng cửa sổ rồi chạy lại lệnh build-desktop.ps1. Lệnh này tạo lại desktop/target.
- [backend](backend/src/main/java/vn/bepnha) chứa nghiệp vụ. Sau khi sửa, chạy lại start.ps1 -Build. Máy chủ khởi động lại và backend/target được tạo lại.
- Các tệp điều khiển trong [scripts](scripts) tự chuẩn bị cấu hình. Đóng JavaFX vẫn giữ dịch vụ nền. Để dừng cả hai, chạy lệnh PowerShell sau.

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\stop.ps1
```

Giữ .local/db và .local/config.json cùng nhau. Không đưa .local, nhật ký hay khóa cá nhân vào Git hoặc gói nộp. Nếu không mở được cửa sổ, kiểm tra .tools/desktop-start.log, .local/server.log và .local/mysql.log.
