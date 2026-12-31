# Bếp Nhà · IT4490

**Trần Tiến Đức · 20204643** · Đồ án cá nhân, học kỳ 20261

Ứng dụng JavaFX quản lý thực phẩm theo lô, lập thực đơn và tính lượng cần mua. Máy chủ Spring Boot và MySQL chạy trên cùng máy Windows x64. Không cần IDE, Docker, Node.js, tài khoản có sẵn hoặc Gemini để thử luồng chính.

## Từ GitHub đến lần chạy đầu

1. Cài [Microsoft Visual C++ Redistributable x64](https://aka.ms/vs/17/release/vc_redist.x64.exe). Khởi động lại nếu được yêu cầu.
2. Chọn **Code → Download ZIP** trên [GitHub](https://github.com/tienduc28/IT4490-Bep-Nha). Trong Properties của ZIP, chọn Unblock nếu có rồi giải nén. Đặt thư mục chứa README.md ở đường dẫn ngắn, có quyền ghi, không dấu và không khoảng trắng, ví dụ C:\BepNha.
3. Mở PowerShell trong thư mục này và chạy `mkdir .tools`. Tải ba bản ZIP dưới đây và giải nén từng thư mục phiên bản trực tiếp vào `.tools`. Dấu * là phần phiên bản còn lại.

| Công cụ | Chọn bản tải | Đường dẫn cần có |
|---|---|---|
| [Temurin JDK 21](https://adoptium.net/temurin/releases/?version=21) | Windows x64 JDK, ZIP | `.tools/jdk-21*/bin/javac.exe` |
| [Apache Maven](https://maven.apache.org/download.cgi) | 3.9.x Binary zip archive | `.tools/apache-maven-3.9*/bin/mvn.cmd` |
| [MySQL Community Server](https://dev.mysql.com/downloads/mysql/8.4.html) | 8.4 LTS Windows x86 64-bit ZIP Archive | `.tools/mysql-8.4*/bin/mysqld.exe` |

4. Kiểm tra cổng 8080 và 33316 đang trống. Nhấp đúp **Cai-Dat-Bep-Nha.cmd**. Giữ kết nối mạng để Maven tải thư viện. Script tự đặt PATH và JAVA_HOME cho phiên này, biên dịch JavaFX, tạo MySQL riêng và chạy Spring Boot. Flyway tự tạo bảng, 16 thực phẩm và 8 công thức. Không nhập SQL thủ công.
5. Kiểm tra [ready.txt](http://127.0.0.1:8080/ready.txt) trả về BepNha. Trên JavaFX chọn **Đăng ký ngay**, dùng demo20204643@example.com và tự đặt mật khẩu mới (gợi ý 12–32 ký tự ASCII). Tủ lạnh mới sẽ trống. Tìm **Sinh tố chuối** trong Món ăn.
6. Quản trị viên dùng admin@bepnha.local. Người cài đặt mở tệp .local/config.json tại máy mới và dùng trường admin. Mỗi máy tự sinh thông tin riêng. Giữ kín toàn bộ tệp này.

Lần sau mở **Mo-Bep-Nha-Desktop.cmd**. Nếu thấy MISSING, kiểm tra có bị lồng thêm thư mục khi giải nén hay không. Nếu cổng bận, xác định dịch vụ đang dùng cổng trước khi chạy. Nếu Maven báo lỗi, kiểm tra mạng và chạy lại Cai-Dat-Bep-Nha.cmd.

## Dùng thử

1. Trong **Tủ lạnh**, thêm thực phẩm kèm số lượng và hạn dùng.
2. Trong **Món ăn**, chọn ngày, mở **Gợi ý món ăn** và nhập số suất. Nếu Gemini không khả dụng, máy chủ dùng cách xếp hạng nội bộ.
3. Để sáng tạo món mới, mở **Cau-Hinh-Gemini.cmd**, chọn 1 và nhập khóa vào ô ẩn. Công cụ khởi động lại máy chủ. Chọn **Gemini sáng tạo** để tạo món từ tủ, kiểm tra cách làm và chọn **Lưu vào món của tôi** nếu muốn giữ.
4. **Thêm vào thực đơn**, kiểm tra lượng thiếu rồi **Xác nhận và lưu**. Trong **Đi chợ**, đánh dấu thực mua rồi nhập kho. Ghi sử dụng sau khi nấu để trừ lượng đã dùng.

Mỗi lần gọi Gemini có thể dùng hạn mức. Khi sáng tạo, dịch vụ nhận danh sách thực phẩm phù hợp, đơn vị, lượng, số suất và tên món vừa tạo. Hãy kiểm tra lại nội dung do AI sinh ra.

## Bảo trì

- [desktop](desktop/README.md) chứa giao diện. Sau khi sửa, đóng cửa sổ và chạy lại Cai-Dat-Bep-Nha.cmd. Lệnh này tạo lại desktop/target.
- [backend](backend/src/main/java/vn/bepnha) chứa nghiệp vụ. Sau khi sửa, chạy lại Cai-Dat-Bep-Nha.cmd. Máy chủ khởi động lại và backend/target được tạo lại.
- Các tệp điều khiển trong [scripts](scripts) tự chuẩn bị cấu hình. Đóng JavaFX vẫn giữ dịch vụ nền. Để dừng cả hai, chạy lệnh PowerShell sau.

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\stop.ps1
```

Giữ .local/db và .local/config.json cùng nhau. Không đưa .local, nhật ký hay khóa cá nhân vào Git hoặc gói nộp. Nếu không mở được cửa sổ, kiểm tra .tools/desktop-start.log, .local/server.log và .local/mysql.log.

