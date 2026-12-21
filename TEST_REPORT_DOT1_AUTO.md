# BÁO CÁO TEST TỰ ĐỘNG — thietbiqnu (DOT1_AUTO)

- **Project:** `thietbiqnu` (Spring Boot 4.2.0 / Java 25 / Thymeleaf / MySQL 8.0.46)
- **Lệnh chạy:** `.\mvnw.cmd clean test -Dtest=ThietbiqnuApplicationTests`
- **Thời điểm chạy:** 2026-12-21 ~14:13–14:14 (+07:00)
- **JVM:** IBM Semeru OpenJ9 25.0.4.1 (Windows 11 amd64)
- **Test class:** `vn.qnu.edu.thietbiqnu.ThietbiqnuApplicationTests` — 9 method, `@SpringBootTest` + `@Transactional` (rollback sau mỗi method), MockMvc + Spring Security.

## Tóm tắt kết quả lần chạy THẬT

```
[INFO] Running vn.qnu.edu.thietbiqnu.ThietbiqnuApplicationTests
[INFO] Tests run: 9, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 30.89 s -- in vn.qnu.edu.thietbiqnu.ThietbiqnuApplicationTests
[INFO] Tests run: 9, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

- Tổng: **9/9 Passed**, 0 Failure, 0 Error, 0 Skipped. `target/surefire-reports/*.xml` **không** chứa element `<failure>`/`<error>`.
- File TXT: `target\surefire-reports\vn.qnu.edu.thietbiqnu.ThietbiqnuApplicationTests.txt` -> `Tests run: 9, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 30.89 s`.
- Khác biệt so với bảng ánh xạ: file test thực tế chỉ có **9 method** (không phải 17). 17 case TC_001–TC_017 được map lên 9 method này (một method có thể gộp nhiều TC).
- Không có ca nào Failed/Error -> **không có dòng lỗi/assertion nào để trích nguyên văn** (yêu cầu 4 không kích hoạt).

## Bảng ánh xạ TC_001 -> TC_017 (kết quả từ lần chạy thật)

| Test case ID | Test Objective | Tên hàm test thực tế | Thời gian chạy | Kết quả thực tế (Actual result) | Post-condition | State (Passed/Failed/Blocked) | Note |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| TC_001 | Điều hướng chưa đăng nhập & đăng nhập hợp lệ (UC15) | `ch1AuthAndRbacChecks` | 1.599 s | PASS: chưa login `/user/dashboard` -> 3xx về `/login`; login `TEST_SV_01`/`QNU@TEST_SV_01` -> 3xx về `/user/dashboard` | Không có session; sau login ở `/user/dashboard` | Passed | Dữ liệu thực tế là `TEST_SV_01` (tạo trong test), không phải tài khoản cố định. |
| TC_002 | Ép đổi mật khẩu lần đầu (UC15) | `ch1AuthAndRbacChecks` | 1.599 s | PASS: login `TEST_FIRST_01` (mustChangePassword=true) -> 3xx về `/change-password?firstLogin` | Bắt buộc vào trang đổi mật khẩu | Passed | Dữ liệu thực tế trong test là `TEST_FIRST_01`, KHÔNG phải `4651050099` như bảng ánh xạ gợi ý. |
| TC_003 | Từ chối tài khoản bị khóa hành chính (UC15) | `ch1AuthAndRbacChecks` | 1.599 s | PASS: login `TEST_LOCK_01` (adminLocked=true) -> 3xx về `/login?locked` | Không đăng nhập được, ở `/login?locked` | Passed | Dữ liệu thực tế `TEST_LOCK_01` (tạo trong test). |
| TC_004 | Phân quyền RBAC giữa các vai trò (UC15) | `ch1AuthAndRbacChecks` | 1.599 s | PASS: USER `/admin/dashboard` -> HTTP 403; USER `/user/dashboard` -> 200; STOREKEEPER `/storekeeper/dashboard` -> 200; ADMIN `/admin/reports` -> 200 | RBAC chặn USER vào /admin, cho phép dashboard theo vai trò | Passed | Test chỉ assert USER -> /admin/dashboard = 403; không assert STOREKEEPER vào /admin/reports hoặc /dispose như bảng gợi ý. |
| TC_005 | Tra cứu thiết bị bằng mã QR / URL & ẩn Disposed (UC01) | `uc01LookupSupportsRawIdAndUrlAndHidesDisposed` | 0.039 s | PASS: GET `/user/api/devices/lookup?code=https://qnu.edu.vn/devices/DEV-PRJ-002` (USER) -> 200, `deviceId=DEV-PRJ-002`, `groupType=FIXED` | Trả dữ liệu thiết bị FIXED qua URL | Passed | Method này chỉ assert URL->DEV-PRJ-002 (FIXED, 200). Case "DEV-TEST-99 Disposed -> 404" KHÔNG nằm trong method này; được assert ở `uc09AndUc11DeviceLifecycleAndQrPdfExport` (cuối test, sau dispose) -> 404. |
| TC_006 | Cấp phát thiết bị luân chuyển hợp lệ (UC04) | `ch3BorrowReturnScheduledOverdueAnd3StrikeLifecycle` | 0.412 s | PASS: `borrowDeviceAt("DEV-MIC-01","USR-4651050032","KHO01", 08:00)` -> ticket `Borrowing`, deadline `11:50`, device `InUse` | Phiếu mượn Borrowing, thiết bị InUse | Passed | Dùng giờ 08:00 trong ca Sáng (06:00-11:50). |
| TC_007 | Từ chối cấp phát ngoài ca / FIXED / quá 1 phiếu / sai tiền tố USR- (UC04) | `ch3BorrowReturnScheduledOverdueAnd3StrikeLifecycle` | 0.412 s | PASS: 23:30 -> `BR-09`; `DEV-PRJ-002` (FIXED) -> `BR-07`; `DEV-REM-02` sau khi đã có phiếu mở -> `BR-05`; user code `"4651050032"` (thiếu `USR-`) -> lỗi chứa `USR-` | Từ chối đúng các điều kiện BR-05/BR-07/BR-09/kiểm tra tiền tố | Passed | "Sai tiền tố USR-" được test bằng `borrowDeviceAt(...,"4651050032",...)` và assert message chứa `USR-`. |
| TC_008 | Tự động đánh dấu quá hạn & Quy tắc 3-Strike (UC05, UC07) | `ch3BorrowReturnScheduledOverdueAnd3StrikeLifecycle` | 0.412 s | PASS: `markOverdueTicketsAt(11:51)` -> marked=1, ticket `Overdue`; trả 11:55/18:00/22:05 -> penalty 1/2/3, lượt 3 `borrowLocked=true`; lượt 4 bị chặn chứa `3-Strike` | Quá hạn tự động; phạt cum đến 3 -> khóa mượn | Passed | 3 lần trả trễ tại 11:55, 18:00, 22:05 (đều sau deadline 11:50). |
| TC_009 | Báo hỏng thiết bị cố định & kiểm tra dữ liệu đầu vào (UC02) | `ch4IncidentsSseAndTechnicianWorkflow` | 1.378 s | PASS: mô tả "Ngắn" trên `DEV-PRJ-002` (FIXED) -> flash `errorMessage` (validate); `DEV-MIC-01` (ROTATING) -> `errorMessage` (BR); `DEV-PRJ-002` mô tả dài -> `successMessage`, device `UnderInspection` | Chặn mô tả ngắn & thiết bị ROTATING; chấp nhận FIXED hợp lệ | Passed | Xác thực qua flash attribute + trạng thái device sau khi ghi nhận. |
| TC_010 | Ghi nhận hư hỏng lúc thu hồi & KTV xử lý sự cố (UC06, UC10) | `ch4IncidentsSseAndTechnicianWorkflow` | 1.378 s | PASS: mượn `DEV-MIC-01` 08:00 rồi `recordDamagedReturnAt(...,09:00)` -> ticket `InspectionRequired`, device `UnderInspection`, `PenaltyCount=0`; KTV01 resolve `inc1` (`DEV-PRJ-002`) -> `DEV-PRJ-002` = `Ready` | Hư hỏng lúc thu hồi sang InspectionRequired; KTV resolve -> Ready | Passed | "KTV01 Resolved -> Ready" trong test apply cho `DEV-PRJ-002` (inc1), KHÔNG phải `DEV-MIC-01`; `DEV-MIC-01` ở `InspectionRequired` (chưa resolve trong method này). |
| TC_011 | Vòng đời thiết bị, chặn sửa khi InUse/UnderInspection & duyệt Disposed (UC09, UC11) | `uc09AndUc11DeviceLifecycleAndQrPdfExport` (chính) + `cannotChangeDeviceCategoryOrRoomWhileInUseOrUnderInspection` + `rejectingDisposeWithoutIncidentDoesNotChangeDeviceStatus` | 1.861 s (chính); 1.966 s; 0.066 s | PASS: tạo `DEV-TEST-99` -> export PDF `%PDF`; STOREKEEPER dispose -> 403; ADMIN dispose chưa Maintenance -> `errorMessage`; sau set Maintenance + có incident, reject-dispose -> `UnderInspection` + incident `Pending` (giữ imagePath/adminReviewNote); ADMIN dispose -> success; lookup `DEV-TEST-99` -> 404 (Đã Disposed). Method 2: `DEV-MIC-01` update khi `InUse` và `UnderInspection` -> `IllegalArgumentException` "Không thể thay đổi nhóm quản lý hoặc phòng học". Method 3: `DEV-TEST-NO-INC` Maintenance reject-dispose -> `IllegalArgumentException` "chưa có phiếu sự cố", status giữ `Maintenance` | Sửa cấm khi InUse/UnderInspection; chỉ dispose qua đúng luồng; Disposed ẩn với USER (404) | Passed | TC_011 được cover bởi 3 method; thời gian là method chính kèm 2 method phụ. "Duyệt Disposed" xác nhận gián tiếp qua lookup 404 (không assert trực tiếp status=Disposed). |
| TC_012 | Import CSV người dùng & chặn ca học chồng chéo (UC12, UC13) | `uc12ImportCsvAndUc13ShiftOverlapValidation` | 0.403 s | PASS: import CSV `4651050777` -> flash `successMessage`, user tồn tại, `isMustChangePassword()=true`, password `QNU@4651050777` khớp; tạo ca 10:00-12:30 -> flash `errorMessage` (chồng chéo) | Import đúng & MustChangePassword=true; chặn ca chồng chéo | Passed | CSV: `4651050777,Nguyen Thi Test,4651050777@st.qnu.edu.vn,Student`. |
| TC_013 | Phân quyền kết nối SSE (Real-time) | `ch4IncidentsSseAndTechnicianWorkflow` | 1.378 s | PASS: `/sse/events` chưa login -> 3xx redirect; USER `/sse/events` -> 200; TECHNICIAN `/sse/events` -> 200 | SSE chặn chưa login, cho phép USER/TECHNICIAN | Passed | Phân quyền đồng nhất với SecurityConfig (/sse/** cần authenticated + role). |
| TC_014 | Trợ lý AI QNU & bảo mật ẩn danh người mượn (UC03) | `ch5AiInventoryAndReportsWorkflow` | 7.917 s | PASS: `buildRealtimeDatabaseContext()` chứa `DEV-PRJ-002` và KHÔNG chứa `Long Quốc Cường`; POST `/user/api/ai-chat` (USER) -> 200, `$.answer` không rỗng | Bỏ sót tên người mượn trong context AI; AI chat trả lời 200 | Passed | Method lâu nhất (~7.9 s) do gọi dịch vụ AI ngoài. |
| TC_015 | Kiểm kê phòng học theo mã QR (UC08) | `ch5AiInventoryAndReportsWorkflow` | 7.917 s | PASS: mượn `DEV-MIC-01` 08:00; reconcile A2-301 với `["DEV-PRJ-002","DEV-TV-001"]` -> `matched[0]=DEV-PRJ-002`, `missing[0]=DEV-MIC-01` (note "Đang cho mượn trong ca"), `wrongRoom[0]=DEV-TV-001`; save -> `successMessage` | 3 nhóm Khớp/Thiếu/Sai phòng đúng | Passed | Dữ liệu quét: `DEV-PRJ-002`, `DEV-TV-001`; phòng A2-301. |
| TC_016 | Xuất báo cáo Excel (.xlsx) và Biên bản sự cố PDF (UC14) | `ch5AiInventoryAndReportsWorkflow` | 7.917 s | PASS: `GET /admin/reports` KHO01 -> 403, ADMIN01 -> 200; `/admin/reports/excel` -> 200, đầu băng `PK` (zip/xlsx); `/admin/reports/pdf` -> 200, `%PDF` | Export Excel & PDF hợp lệ, RBAC /admin | Passed | Kiểm tra magic byte: xlsx bắt đầu bằng `P`,`K`; PDF bắt đầu `%PDF`. |
| TC_017 | Chặn STOREKEEPER mở khóa tài khoản bị khóa hành chính | `ch3BorrowReturnScheduledOverdueAnd3StrikeLifecycle` | 0.412 s | PASS: KHO01 unlock `4651050088` (adminLocked) -> flash `errorMessage` (không phải success) | Không mở khóa được tài khoản bị khóa hành chính | Passed | `4651050088` có `IsAdminLocked=true` từ data.sql; KHO01 không được bỏ khóa hành chính. |

## Bảng thời gian theo method (từ surefire XML)

| # | Test method | Thời gian (s) | Kết quả |
| :--- | :--- | :--- | :--- |
| 1 | `cannotChangeDeviceCategoryOrRoomWhileInUseOrUnderInspection` | 1.966 | Passed |
| 2 | `ch5AiInventoryAndReportsWorkflow` | 7.917 | Passed |
| 3 | `uc01LookupSupportsRawIdAndUrlAndHidesDisposed` | 0.039 | Passed |
| 4 | `uc12ImportCsvAndUc13ShiftOverlapValidation` | 0.403 | Passed |
| 5 | `uc09AndUc11DeviceLifecycleAndQrPdfExport` | 1.861 | Passed |
| 6 | `ch1AuthAndRbacChecks` | 1.599 | Passed |
| 7 | `ch4IncidentsSseAndTechnicianWorkflow` | 1.378 | Passed |
| 8 | `rejectingDisposeWithoutIncidentDoesNotChangeDeviceStatus` | 0.066 | Passed |
| 9 | `ch3BorrowReturnScheduledOverdueAnd3StrikeLifecycle` | 0.412 | Passed |
| - | **Tổng class** (gồm startup ~14.5 s) | **30.89** | **9 run / 0 fail / 0 error / 0 skip** |

## Ghi chú kỹ thuật

- Toàn bộ test chạy `@Transactional` -> dữ liệu tạo trong test (`TEST_SV_01`, `TEST_FIRST_01`, `TEST_LOCK_01`, `DEV-TEST-99`, `DEV-TEST-NO-INC`, import `4651050777`, các phiếu mượn/phạt của `4651050032`) được rollback sau mỗi method; DB hồi về trạng thái seed (`data.sql`).
- `ch5AiInventoryAndReportsWorkflow` gọi dịch vụ AI ngoài (Groq) qua `/user/api/ai-chat`; method chạy ổn định (~7.9 s) trong lần chạy này.
- Test tự dọn file ảnh tạm trong `uploads/` (inc1/inc2) ở cuối `ch4...`.
- Không có ca Failed/Error, không có assertion failure cần trích nguyên văn.
