# Bếp Nhà • IT4490 • JavaFX và web

Ứng dụng cá nhân cho chủ đề 4, Hệ thống đi chợ tiện lợi. Bếp Nhà tính lượng cần mua từ thực đơn và lượng còn dùng được trong tủ. Bạn tự xác nhận số lượng thực tế khi mua, nấu hoặc bỏ đi.

**Bản Windows JavaFX** mở cửa sổ riêng khi bạn chạy [Launcher.java](desktop/src/main/java/vn/bepnha/desktop/Launcher.java) từ IDE hoặc nhấp đúp [Mo-Bep-Nha-Desktop.cmd](Mo-Bep-Nha-Desktop.cmd) trong File Explorer. [Xem hướng dẫn thiết lập IDE và đọc mã theo mẫu Media Store](desktop/README.md). Bản web bên dưới dùng chung tài khoản và dữ liệu với JavaFX.

**Trên máy đã cài đặt**, mở [Bếp Nhà](http://127.0.0.1:8080/) và chọn **Đăng ký ngay**. Dùng email và mật khẩu riêng cho bản thử nghiệm, từ 12 ký tự đến 72 byte UTF-8. Token đăng nhập nằm trong bộ nhớ của trang. Khi tải lại trang, bạn cần đăng nhập lại. Dữ liệu vẫn còn trong MySQL.

[Đọc hướng dẫn D3 cho người biết Unity](docs/D3.md) · [Xem hợp đồng API từ D2](backend/openapi.json)

## Cài đặt JavaFX trên Windows lần đầu

Đọc [D5 – Cài đặt, dữ liệu mẫu và hướng dẫn sử dụng](docs/D5.md). Chuẩn bị JDK 21 và MySQL 8.4 ZIP trong `.tools`, Node.js 24 và Maven 3.9 theo hướng dẫn. Dùng thư mục có đủ mã nguồn JavaFX và các script. Trong PowerShell tại thư mục gốc, chạy từng lệnh khi bước trước thành công.

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\check-setup.ps1
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\start.ps1 -Build
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\build-desktop.ps1
.\Mo-Bep-Nha-Desktop.cmd
```

Chọn **Chưa có tài khoản? Đăng ký ngay**. Trong **Món ăn**, tìm **Sinh tố chuối** để kiểm tra dữ liệu mẫu. Các lần sau chỉ cần mở **Mo-Bep-Nha-Desktop.cmd**. Windows tự tạo cấu hình cục bộ. [Tệp mẫu .env.example](.env.example) dành riêng cho Docker Compose.

## Chạy bản web trên Windows

Trong File Explorer, nhấp đúp **Mo-Bep-Nha.cmd** ở thư mục gốc. Đợi web khởi động và trình duyệt tự mở. Nếu web đã chạy, tệp này sẽ mở lại trang. Đóng tab vẫn giữ máy chủ chạy.

Nếu muốn chạy bằng lệnh, mở PowerShell và dùng hai lệnh sau.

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

## Bật Gemini trên Windows

1. Đóng Bếp Nhà và nhấp đúp [Cau-Hinh-Gemini.cmd](Cau-Hinh-Gemini.cmd). Chọn **1**, dán khóa từ [Google AI Studio](https://aistudio.google.com/apikey) vào ô nhập ẩn rồi nhấn Enter. Công cụ lưu khóa và khởi động lại máy chủ dùng chung cho JavaFX và web.
2. Mở **Mo-Bep-Nha-Desktop.cmd** như thường lệ. Vào **Món ăn → Gợi ý món ăn → Tìm món**. Chỉ khi thấy **Gợi ý từ Gemini** mới xác nhận dịch vụ trả về kết quả hợp lệ. Nếu thấy **Gợi ý từ công thức nội bộ**, kiểm tra khóa, mạng, hạn mức và quyền dùng model. Mặc định dùng `gemini-3.1-flash-lite`.
3. Những lần sau chỉ cần mở ứng dụng với cùng tài khoản Windows trên máy này. Muốn đổi khóa, chạy lại công cụ và chọn **1**. Muốn xóa bản lưu, chọn **2** và nhập **XOA**. Khóa trên Google vẫn còn hiệu lực.

Windows DPAPI mã hóa khóa tại `.local/gemini.dpapi`. Git bỏ qua thư mục này. Không gửi thư mục hoặc khóa khi nộp bài. Biến môi trường `GEMINI_API_KEY` do bạn đặt riêng sẽ được ưu tiên khi khởi động thông thường. Khi có khóa, chức năng gợi ý (kể cả khi chạy kiểm thử gọi gợi ý) có thể gửi dữ liệu món ứng viên tới Gemini và dùng hạn mức API.

### Tạo công thức mới từ tủ lạnh trên JavaFX

1. Vào **Tủ lạnh**, thêm thực phẩm và kiểm tra hạn dùng. Mở **Món ăn**, chọn hôm nay hoặc ngày dự kiến nấu.
2. Chọn **Gemini sáng tạo**, nhập số suất, đánh dấu thực phẩm cần tránh và bấm **Tạo món**. Mỗi lần tạo gửi danh sách thực phẩm phù hợp (mã, tên, lượng, đơn vị), số suất và tên các món vừa tạo trong màn hình này đến Gemini.
3. Đọc kỹ nguyên liệu và cách làm. Chọn **Tạo món khác** để thử lại hoặc **Lưu vào món của tôi** để lưu riêng. Sau khi lưu, bạn có thể chọn bữa và thêm vào thực đơn. Nếu chỉ muốn lưu công thức, chọn **Quay lại** trong hộp thoại. Thực phẩm chỉ bị trừ khi ghi sử dụng.

Máy chủ đối chiếu mã thực phẩm và định lượng với tồn kho còn hạn cho ngày đã chọn. Hãy tự kiểm tra phần hướng dẫn bằng chữ của AI, nhất là khi cần tránh nguyên liệu. Nếu dịch vụ không khả dụng, dùng **Gợi ý món ăn** để chọn từ các công thức đã có.

## Tự kiểm tra

**D4 trên Windows.** Đóng cửa sổ JavaFX rồi chạy lệnh sau trong thư mục IT4490 để kiểm tra JUnit, API, quyền quản trị và ba luồng JavaFX. Chỉ dùng môi trường thử nghiệm với danh mục mẫu mặc định. Mỗi lần chạy đủ tạo thêm 5 tài khoản thử và giữ dữ liệu kho của chúng trong MySQL. Chương trình sẽ tự thao tác trong cửa sổ JavaFX. Nếu vừa sửa backend, chạy `.\scripts\start.ps1 -Build` trước để cập nhật dịch vụ.

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\d4.ps1
```

Kết quả tự động cuối cùng cần có `PASS E01`, `PASS E02`, `PASS E03` và `D4 PASS`. Ca M01 xác minh Gemini thật cần được thực hiện riêng. Báo cáo Word, bảng Excel và nhật ký trên máy nằm trong `outputs/Bep-Nha-JavaFX`. Khi cần kiểm tra từng phần riêng lẻ hoặc chạy thêm bản web, dùng các lệnh dưới đây.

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
