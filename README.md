# Bếp Nhà • IT4490 • D3

Ứng dụng web cá nhân cho chủ đề 4, Hệ thống đi chợ tiện lợi. Bếp Nhà tính lượng cần mua từ thực đơn và lượng còn dùng được trong tủ. Bạn tự xác nhận số lượng thực tế khi mua, nấu hoặc bỏ đi.

**Trên máy đã cài đặt**, mở [Bếp Nhà](http://127.0.0.1:8080/) và chọn **Đăng ký ngay**. Dùng email và mật khẩu riêng cho bản thử nghiệm, từ 12 ký tự đến 72 byte UTF-8. Token đăng nhập nằm trong bộ nhớ của trang. Khi tải lại trang, bạn cần đăng nhập lại. Dữ liệu vẫn còn trong MySQL.

[Đọc hướng dẫn D3 cho người biết Unity](docs/D3.md) · [Xem hợp đồng API từ D2](backend/openapi.json)

## Chạy trên Windows

Mở PowerShell trong thư mục dự án. Mỗi lần bật lại máy, dùng hai lệnh sau.

```powershell
Set-Location E:\IT4490
.\scripts\start.ps1
```

Khi sửa mã, dùng `.\scripts\start.ps1 -Build` để đóng gói React, chạy kiểm thử Java và khởi động lại ứng dụng. Khi xong, dùng `.\scripts\stop.ps1` để dừng web và MySQL riêng của dự án. Nếu PowerShell chặn script cục bộ, chạy `Set-ExecutionPolicy -Scope Process RemoteSigned` trong cửa sổ hiện tại rồi thử lại.

- Web dùng cổng 8080. MySQL riêng dùng 33316. Xem nhật ký ở `.local/server.log`, `.local/server.err` và `.local/mysql.log` nếu có lỗi.
- Giữ nguyên `.local/db` và `.local/config.json` cùng nhau. Đây là dữ liệu và bí mật của máy này. Không gửi thư mục này khi nộp bài.
- Nếu lấy mã từ Git trên máy Windows khác, cần Node 24, Maven 3.9, JDK 21 và MySQL 8.4 bản ZIP. Giải nén để có `.tools/jdk-21…/bin/java.exe` và `.tools/mysql-8.4…/bin/mysqld.exe`. Đưa mvn.cmd vào PATH. Chạy với `-Build` lần đầu và có mạng để tải thư viện. Flyway tự tạo bảng và nạp công thức mẫu.
- Muốn thử quyền quản trị trên bản Windows, đăng nhập bằng `admin@bepnha.local`. Chạy lệnh dưới để sao chép mật khẩu tự sinh, dán vào ô đăng nhập rồi xóa khỏi clipboard. Không đưa mật khẩu vào ảnh báo cáo.

```powershell
(Get-Content .local/config.json -Raw | ConvertFrom-Json).admin | Set-Clipboard
```

## Bật Gemini khi có khóa

Bản mặc định dùng cách xếp hạng nội bộ. Để thử dịch vụ thật, nhập khóa của bạn tại máy cá nhân bằng PowerShell. Thao tác này sẽ gửi thông tin các món ứng viên tới Gemini và có thể sử dụng hạn mức API của bạn. Tránh gửi khóa qua tin nhắn, ghi vào mã hoặc đặt trong biến VITE.

```powershell
.\scripts\stop.ps1
$secret = Read-Host "Gemini API key" -AsSecureString
$env:GEMINI_API_KEY = [System.Net.NetworkCredential]::new("",$secret).Password
try { .\scripts\start.ps1 } finally { Remove-Item Env:GEMINI_API_KEY }
```

Tiến trình máy chủ giữ khóa cho lần chạy đó. Mở **Món ăn → Gợi ý món ăn**. Chỉ khi thấy **Gợi ý từ Gemini** mới tính là đã nhận được kết quả hợp lệ từ dịch vụ. Nếu hiện **Gợi ý từ công thức nội bộ**, kiểm tra mạng, khóa, hạn mức và quyền dùng model. Có thể đặt `$env:GEMINI_MODEL` trước khi khởi động. Mặc định dùng `gemini-3.1-flash-lite`.

## Tự kiểm tra

Khi ứng dụng đang chạy, thực hiện lần lượt từ thư mục gốc. Bài thử tạo tài khoản và dữ liệu mẫu trong MySQL. Chỉ dùng với cơ sở dữ liệu thử nghiệm. Bài thử trình duyệt cần Google Chrome. Bài quản trị dùng cấu hình Windows cục bộ.

```powershell
node scripts/smoke.mjs
node scripts/admin-check.mjs
Push-Location frontend
node check.mjs
Pop-Location
```

## Chạy bằng Docker Compose trên máy khác

Đã chuẩn bị cấu hình, chưa kiểm thử Docker trên máy này. Sao chép `.env.example` thành `.env`, đặt bốn giá trị riêng cho DB_PASSWORD, MYSQL_ROOT_PASSWORD, JWT_SECRET và ADMIN_PASSWORD. Dùng chuỗi ngẫu nhiên 64 ký tự hex cho mỗi giá trị. Khóa Gemini có thể để trống. Dừng bản Windows nếu đang dùng cổng 8080. Chạy `docker compose up --build`, sau đó mở cùng địa chỉ web. Dùng `docker compose down` để dừng. Docker dùng volume riêng và không đọc dữ liệu Windows.

## Quản lý phiên bản

Các nhánh feature/kitchen-api, feature/web và feature/local-run lưu các mốc phát triển. Quy ước commit gồm feat cho chức năng, fix cho sửa lỗi, docs cho tài liệu và chore cho cấu hình. Dùng `git log --oneline --decorate --all --graph` để xem lịch sử. Kho hiện ở máy cá nhân.
