http://localhost:8080

# Hệ thống Thiết bị QNU

## Chạy dự án

```powershell
.\mvnw.cmd spring-boot:run
```

## Chạy thử nghiệm

```powershell
.\mvnw.cmd test
```

## Tài khoản mặc định (mật khẩu QNU@<MãTàiKhoản>)

| Mã tài khoản | Vai trò | Ghi chú |
|-------------|---------|---------|
| ADMIN01 | Admin | Quản trị hệ thống |
| KHO01 | Cán bộ quản lý thiết bị | Phòng trực, kho tem QR |
| KTV01 | Kỹ thuật viên | Xử lý sự cố thiết bị |
| 4651050032 | Sinh viên | Có thể mượn/trả thiết bị |
| 4651050099 | Sinh viên | Có thể mượn/trả thiết bị |
| 4651050088 | Sinh viên | IsAdminLocked = true (bị khóa hành chính) |
| QNU0123 | Giảng viên | Có thể mượn/trả thiết bị |

## Cấu hình

Cơ sở dữ liệu MySQL: `jdbc:mysql://localhost:3306/thietbiqnu` (root/root)
Cổng ứng dụng: 8080

## Đăng nhập Google

Để bật đăng nhập Google, tạo OAuth 2.0 Client ID loại Web trong Google Cloud Console,
thêm URI chuyển hướng `http://localhost:8080/login/oauth2/code/google`, rồi cấu hình:

```properties
GOOGLE_LOGIN_ENABLED=true
GOOGLE_CLIENT_ID=<client-id>
GOOGLE_CLIENT_SECRET=<client-secret>
```

Chỉ tài khoản có email Google đã xác minh và trùng email trong bảng `Users` mới đăng nhập được.
Ứng dụng không tự tạo tài khoản; vai trò và trạng thái khóa được lấy từ DB.

## Các tính năng chính

- **UC01**: Tra cứu ẩn danh thiết bị qua mã QR hoặc mã nhập tay, ẩn thiết bị Disposed.
- **UC02**: Báo hỏng tại chỗ cho thiết bị cố định kèm ảnh minh chứng.
- **UC03**: Trợ lý AI Chatbot tra cứu thiết bị và gợi ý phòng trống.
- **UC04/UC05/UC07**: Cấp phát, thu hồi và mở khóa 3-Strike thiết bị luân chuyển tại Phòng trực.
- **UC06**: Ghi nhận hư hỏng thiết bị khi thu hồi.
- **UC09/UC11**: Quản lý thiết bị, xuất tem QR PDF, ngừng sử dụng (Disposed) và duyệt lại.
- **UC10**: Xử lý sự cố (Pending → Processing → Resolved/Maintenance), KTV nhận xử lý phiếu.
- **UC12**: Quản lý người dùng, phân quyền RBAC, import danh sách SV/GV từ Excel/CSV.
- **UC13**: Cấu hình ca học, phòng học, loại thiết bị.
- **UC14**: Thống kê, tra cứu AuditLog, xuất báo cáo Excel/PDF.
- **UC15**: Đăng nhập, đổi mật khẩu, ép đổi lần đầu, khóa 5 lần sai (15 phút).

## Quy định bảo mật

- CSRF được bật cho tất cả yêu cầu POST.
- Đăng nhập sai 5 lần liên tiếp → khóa tạm 15 phút (thông báo tiếng Việt, riêng biệt với khóa hành chính).
- Tài khoản bắt buộc đổi mật khẩu khi đăng nhập lần đầu (MustChangePassword), bao gồm cả đăng nhập Google.
- Chỉ Kỹ thuật viên đã nhận xử lý phiếu sự cố mới được cập nhật kết quả Resolved/Maintenance.
- Chỉ người báo sự cố mới được thu hồi phiếu sự cố của mình (Pending → Cancelled).

## Cấu trúc thư mục

- `src/main/java/vn/qnu/edu/thietbiqnu/` - Mã nguồn Java (controller, service, entity, repository, config)
- `src/main/resources/templates/` - Giao diện Thymeleaf
- `src/main/resources/static/` - Tài nguyên tĩnh (CSS, JS, hình ảnh)
- `database/scheme.sql` - Cấu trúc cơ sở dữ liệu
- `database/data.sql` - Dữ liệu khởi tạo
