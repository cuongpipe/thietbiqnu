# thietbiqnu — Hệ thống quản lý thiết bị phòng học QNU bằng mã QR

Ứng dụng web server-rendered quản lý thiết bị phòng học tại QNU: tra cứu qua mã QR, mượn/trả theo ca học, báo hỏng/xử lý sự cố, thống kê/xuất báo cáo và phân quyền theo 4 vai trò. Xây dựng bằng Spring Boot 4.2.0 (Java 21), Thymeleaf và MySQL 8.4.

## 1. Chức năng chính

- **Tra cứu bằng QR:** quét mã QR trên thiết bị hoặc mã QR tài khoản cá nhân; tra cứu theo phòng, nhóm thiết bị, trạng thái và từ khóa. Kết quả tra cứu thiết bị ẩn thông tin người mượn (BR-14).
- **Mượn/trả theo ca:** hạn trả là mốc kết thúc ca học đã đăng ký, không áp dụng ân hạn; quá hạn được tự động đánh dấu. Hỗ trợ trả thiết bị, báo mất thiết bị luân chuyển và khóa quyền mượn sau 3 vi phạm (3-strike).
- **Báo hỏng/xử lý sự cố:** thiết bị cố định báo tại chỗ kèm ảnh chụp từ camera; thiết bị luân chuyển cần trực tiếp đến Phòng trực để Cán bộ kho tiếp nhận. Kỹ thuật viên xử lý, Admin duyệt/ghi chú và có thể yêu cầu kiểm tra lại; người dùng thu hồi phiếu khi đang Pending.
- **Thống kê/xuất báo cáo:** dashboard theo vai trò, báo cáo mượn/trả theo phòng và khoảng thời gian, tìm kiếm AuditLogs; xuất Excel báo cáo mượn/trả và PDF biên bản sự cố/thu hồi thiết bị.
- **Phân quyền:** ADMIN, STOREKEEPER, TECHNICIAN, USER với quy tắc RBAC theo route; trang 403 riêng khi vượt quyền.
- **Tích hợp:** QR (ZXing), cập nhật thời gian thực (SSE), Telegram, Groq AI, Google OAuth2 (tắt mặc định), mail đặt lại mật khẩu.

## 2. Tech stack

| Lĩnh vực | Công nghệ |
|---|---|
| Backend | Java 21, Spring Boot 4.2.0 (Spring MVC, Spring Data JPA, Spring Security, OAuth2 Client, Spring Mail, Validation), Maven, Lombok |
| Frontend | Thymeleaf + extras Spring Security 6; Bootstrap 5.3.3, Google Fonts (Barlow Condensed, IBM Plex Sans/Mono), html5-qrcode 2.3.8 qua CDN; CSS nội bộ `static/css/app.css` |
| Database | MySQL 8.4, `utf8mb4_unicode_ci`, database `thietbiqnu`, `ddl-auto=none` |
| Build | Maven, wrapper `mvnw`/`mvnw.cmd`, plugin Spring Boot |
| Thư viện | ZXing 3.5.3 (QR), Apache POI 5.4.0 (Excel .xlsx; CSV parser riêng), openhtmltopdf 1.0.10 (PDF), MySQL Connector/J |

### Tích hợp và trạng thái bật/tắt

- **Google OAuth2:** mặc định **tắt**. Bật bằng `GOOGLE_LOGIN_ENABLED=true` kèm `GOOGLE_CLIENT_ID` và `GOOGLE_CLIENT_SECRET`. Chỉ đăng nhập được nếu email đã verify và đã có trong bảng `Users`; không tự tạo user; tài khoản đang bị khóa hành chính bị từ chối.
- **SSE:** tính năng nền, không cần key/bật riêng. Đăng nhập ở `/sse/events`; các sự kiện `connected`, `borrow-update`, `device-update`, `incident-update`.
- **Telegram Bot:** tùy chọn. Cần `TELEGRAM_BOT_TOKEN` và `TELEGRAM_CHAT_ID`. Chỉ gửi cảnh báo sự cố kèm ảnh và yêu cầu kiểm tra lại; nếu thiếu cấu hình thì log cảnh báo và bỏ qua, không làm gián đoạn lưu phiếu.
- **Groq AI:** tùy chọn. Cần `GROQ_API_KEY`; model mặc định `openai/gpt-oss-20b`, timeout 4500ms. Câu hỏi tối đa 500 ký tự, tối đa 5 yêu cầu/phút mỗi tài khoản. Không có key thì trả lời thay thế và không gọi API.
- **Mail/JavaMail:** tùy chọn. Dùng SMTP để gửi link đặt lại mật khẩu (hiệu lực 30 phút). Nếu chưa cấu hình SMTP thì log cảnh báo và không gửi.
- **QR/Excel/CSV/PDF:** ZXing sinh mã QR; POI nhập/xuất Excel `.xlsx`, CSV parser riêng cho tài khoản; openhtmltopdf xuất PDF tem mã QR A4 và PDF báo cáo sự cố/thu hồi.

Route AI chính: `POST /user/api/ai-chat` (JSON `{ "question": "..." }`) và tra cứu nhanh `GET /user/api/devices/lookup?code=...` (không lộ người mượn).

**CI:** GitHub Actions `.github/workflows/maven.yml` chạy trên push/PR vào `main` với JDK 21 (Temurin) và `mvn -B package`.

File `.env` (tùy chọn, được nạp tự động nếu tồn tại) dùng để override cấu hình; file này nằm trong `.gitignore`. Không commit token, mật khẩu hay client secret.

## 3. Cấu trúc thư mục chính

```
thietbiqnu/
├── pom.xml, mvnw, mvnw.cmd
├── .github/workflows/maven.yml
├── database/
│   ├── scheme.sql   (09 bảng)
│   └── data.sql     (dữ liệu mẫu)
├── src/main/java/vn/qnu/edu/thietbiqnu/
│   ├── config/       Security, Google OAuth, filter/interceptor
│   ├── controller/   Auth, User, Admin, Storekeeper, Technician, Report, SSE
│   ├── service/      Business logic, AI, QR, PDF, Excel/CSV, SSE, Telegram
│   ├── repository/   Spring Data JPA repositories
│   └── entity/       Entities (Roles, Users, Categories, Rooms, Devices, ...)
├── src/main/resources/
│   ├── application.properties
│   ├── static/css/app.css
│   └── templates/    (23 file .html theo từng role/error/fragment)
├── src/test/java/    (25 class test .java)
├── uploads/          (runtime, gitignored; ảnh sự cố lưu trực tiếp trong uploads/)
└── .env              (optional, gitignored; không commit)
```

`target/` là thư mục build của Maven, không nằm trong nguồn. `.env` chỉ cần khi muốn override giá trị trong `application.properties`.

## 4. Cài đặt, cấu hình, chạy, test

### 4.1 Cơ sở dữ liệu

Cài MySQL 8.4, tạo user/DB nếu cần, rồi import `database\scheme.sql` và `database\data.sql`. `scheme.sql` tạo DB (nếu chưa có) và 09 bảng: `Roles`, `Users`, `Categories`, `Rooms`, `Devices`, `ShiftConfigs`, `BorrowTickets`, `IncidentTickets`, `AuditLogs`. `data.sql` nạp 04 role, 7 tài khoản mẫu, 03 ca học, phòng, danh mục, thiết bị mẫu.

PowerShell:

```powershell
Get-Content database\scheme.sql | mysql -u root -p thietbiqnu
Get-Content database\data.sql | mysql -u root -p thietbiqnu
```

Nếu dùng `cmd`, có thể dùng `mysql -u root -p thietbiqnu < database\scheme.sql` và tương tự cho `data.sql`.

`spring.jpa.hibernate.ddl-auto=none` nên **phải** import schema và dữ liệu trước khi chạy; Hibernate không tự tạo bảng. `createDatabaseIfNotExist=true` trong URL chỉ tự tạo database, không tạo bảng.

### 4.2 Cấu hình

`src/main/resources/application.properties` mặc định:

- Database: `jdbc:mysql://localhost:3306/thietbiqnu`, user/password `root/root` (chỉ dùng cho môi trường dev). Nên thay mật khẩu MySQL trước khi triển khai production.
- Port: `80` (`SERVER_PORT`).
- Upload: tối đa 10MB/file và 12MB/request; thư mục `uploads` (`UPLOAD_DIR`).
- Groq: model `openai/gpt-oss-20b`, timeout 4500ms.
- Google OAuth: tắt (`GOOGLE_LOGIN_ENABLED=false`).
- `APP_BASE_URL=mặc định http://localhost:80` (dùng cho link đặt lại mật khẩu).

Bảng biến môi trường / cấu hình chính:

| Biến | Mặc định | Ghi chú |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/thietbiqnu?...` | Kết nối MySQL; có thể bỏ tham số tạo DB nếu đã import schema |
| `DB_USERNAME`, `DB_PASSWORD` | `root`, `root` | Đổi mật khẩu trong production |
| `DB_DIALECT` | `org.hibernate.dialect.MySQLDialect` | Dialect Hibernate |
| `SERVER_PORT` | `80` | Đổi nếu port 80 bị chiếm |
| `UPLOAD_DIR` | `uploads` | Thư mục lưu ảnh sự cố |
| `TELEGRAM_BOT_TOKEN`, `TELEGRAM_CHAT_ID` | trống | Bật/tắt Telegram |
| `GROQ_API_KEY`, `GROQ_MODEL` | trống, `openai/gpt-oss-20b` | Bật/tắt trợ lý AI |
| `GOOGLE_LOGIN_ENABLED`, `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | `false`, trống, trống | Bật Google OAuth2 |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | trống, `587`, trống, trống, trống | SMTP đặt lại mật khẩu |
| `APP_BASE_URL` | `http://localhost:80` | Base URL trong mail/link |

Có thể đặt biến môi trường của OS hoặc file `.env` (được nạp qua `spring.config.import=optional:file:.env[.properties]`). Khi dùng production, dùng secret manager/biến môi trường, không commit `.env`. Nếu bật Google OAuth mà thiếu client id/secret, ứng dụng sẽ báo lỗi khởi động.

### 4.3 Chạy

```powershell
.\mvnw.cmd spring-boot:run
```

Hoặc:

```powershell
mvn spring-boot:run
```

Mở `http://localhost:80`. Nếu port 80 bị chiếm hoặc Windows yêu cầu quyền, đặt `SERVER_PORT=8080` (và cập nhật `APP_BASE_URL` nếu dùng mail đặt lại mật khẩu) rồi truy cập `http://localhost:8080`. Chạy ở port 80 trên Windows có thể cần quyền Administrator.

Có thể build và chạy jar:

```powershell
.\mvnw.cmd package
java -jar target\thietbiqnu-0.0.1-SNAPSHOT.jar
```

Không có Docker.

### 4.4 Test

```powershell
.\mvnw.cmd test
```

Hoặc:

```powershell
mvn test
```

Dự án có 25 class test .java (bao gồm test security, service, repository và template).

### 4.5 Tài khoản mẫu

Mật khẩu mẫu theo quy ước `QNU@<UserCode>`, đã băm BCrypt. Chỉ `4651050099` phải đổi mật khẩu ở lần đăng nhập đầu; `4651050088` bị khóa hành chính; các tài khoản còn lại không ép đổi mật khẩu.

| UserCode | Vai trò | Ghi chú |
|---|---|---|
| `ADMIN01` | ADMIN | Quản trị hệ thống |
| `KHO01` | STOREKEEPER | Cán bộ kho/phòng trực, tem QR |
| `KTV01` | TECHNICIAN | Kỹ thuật viên xử lý sự cố |
| `4651050032` | USER | Sinh viên, mượn/trả |
| `QNU0123` | USER | Giảng viên, mượn/trả |
| `4651050099` | USER | Sinh viên; `MustChangePassword=1`, phải đổi MK lần đầu |
| `4651050088` | USER | Sinh viên; `IsAdminLocked=1`, bị khóa hành chính và phiên bị thu hồi; Admin cần mở khóa |

Tài khoản import từ file `.xlsx`/`.csv` mặc định có `MustChangePassword=true` và mật khẩu khởi tạo `QNU@<UserCode>`.

## 5. Bảo mật & vận hành

- **CSRF** bật theo mặc định của Spring Security; **RBAC** 4 vai trò: `/admin/**` chỉ ADMIN, `/storekeeper/**` chỉ STOREKEEPER, `/technician/**` chỉ TECHNICIAN, `/user/**` chỉ USER; `/sse/**` và `/incident-images/**` cho các role phù hợp; request khác yêu cầu đăng nhập. Chặn quyền trả 403 bằng trang `/error/403`.
- **Phiên:** dùng `SessionRegistry` + `HttpSessionEventPublisher`; `maximumSessions=-1` (không giới hạn số phiên đồng thời theo người dùng). `ForcePasswordChangeInterceptor` chặn mọi request khi `MustChangePassword=true`, trừ `/change-password`, `/login`, `/logout`; tài khoản bị khóa hành chính thì thu hồi phiên và đưa về `/login?locked` (hoặc 401 cho `/api/` và `/sse/`).
- **Khóa đăng nhập:** 5 lần sai liên tiếp -> khóa 15 phút theo mã tài khoản, lưu trong RAM; đăng nhập đúng sẽ reset bộ đếm. Đây là khóa tạm, tách biệt với trạng thái khóa hành chính `IsAdminLocked`; trạng thái mất khi khởi động lại ứng dụng.
- **Scheduled:** `BorrowService` quét phiếu quá hạn mỗi 30 giây; `LoginAttemptService` dọn phiên đăng nhập sai quá hạn mỗi 60 giây (mỗi phiên lưu 30 phút).
- **SSE:** `/sse/events` cho tất cả 4 role đã đăng nhập, không gate bằng key; phát `connected`, `borrow-update`, `device-update`, `incident-update` theo cơ chế sau commit khi có transaction.
- **Cookie session:** `HttpOnly=true`, `SameSite=Lax`, chưa bật `Secure`; khi triển khai qua HTTPS nên bật `Secure` cho cookie session.
- **Lỗi:** tắt Whitelabel Error Page và không lộ stacktrace/message/exception; upload tối đa 10MB/file, 12MB/request.
- **Tích hợp tùy chọn:** Telegram/Groq/Mail/Google OAuth chỉ hoạt động khi cấu hình tương ứng; thiếu cấu hình thì log/bỏ qua hoặc trả lời thay thế, không làm hỏng luồng nghiệp vụ chính. SSE vẫn chạy bình thường.
- **Triển khai:** không có Docker; port 80 có thể cần Administrator trên Windows. Nên backup `thietbiqnu` sau mỗi lần import schema, đặt mật khẩu DB mạnh, cấu hình SMTP/Telegram/Groq/Google bằng secret và chạy HTTPS để bật cookie `Secure`.
