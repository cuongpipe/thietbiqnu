# TEST REPORT ĐỢT 2 – KIỂM THỬ THỦ CÔNG (TC_018 – TC_045)

Thời điểm: 2026-12-21 · Môi trường: http://localhost:8080 (Spring Boot 4.2.0 / Java 25 / MySQL 8.0.46)

TC_018: Passed — upload 11 MB (11,534,336 bytes) vào /user/report-incident → HTTP 413, "vượt quá giới hạn tối đa 10 MB", không stack trace.
TC_019: Passed — thiếu required/ảnh → HTTP 400 "Required part 'photo' is not present".
TC_020: Passed — .txt/.pdf và .jpg giả (nội dung text) bị ImageIO/định dạng từ chối, không 500.
TC_021: Passed — /storekeeper/return-damaged mô tả "Bi hong" (7 ký tự) → "Mô tả chi tiết lỗi phải có từ 10 ký tự trở lên (BR-06, BR-10)".
TC_022: Passed — không ảnh → 400 thiếu ảnh; .jpg giả → "không phải dữ liệu hình ảnh hợp lệ"; 11 MB → 413 thân thiện.
TC_023: Passed — thu hồi Overdue PenaltyCount=0 → InspectionRequired, 0→1, không khóa.
TC_024: Passed — Overdue PenaltyCount=2 → InspectionRequired, 2→3, IsBorrowLocked=true.
TC_025: Passed — KTV01 xử lý Pending chọn Maintenance, note 1–500 → phiếu + thiết bị Maintenance, banner /admin/dashboard.
TC_026: Passed — note toàn khoảng trắng → 400 "Vui lòng nhập lý do xử lý..."; 501 ký tự → "Lý do xử lý không được vượt quá 500 ký tự"; phiếu vẫn Pending.
TC_027: Passed — chọn Resolved cho phiếu do USER báo → thiết bị Ready, PenaltyCount người báo không tăng.
TC_028: Passed — sai mật khẩu/sai UserCode → 302 /login?error, không tạo phiên; dashboard 302 /login.
TC_029: Passed — đổi MK hợp lệ → 302 /user/dashboard?passwordChanged; login MK mới OK, MK cũ bị từ chối (khôi phục MK sau test).
TC_030: Passed — sai MK cũ / mới <6 / trùng MK cũ → 3 flash đúng, không đổi MK.
TC_031: Passed — POST /logout + CSRF → 302 /login?logout; cả /user/dashboard và /admin/dashboard 302 /login.
TC_032: Blocked — Google OAuth2/OIDC được cấu hình và /oauth2/authorization/google 302 sang accounts.google.com (client_id, scope openid profile email, redirect_uri /login/oauth2/code/google), nhưng không có tài khoản Google test nên chưa thực hiện ma trận email hợp lệ/lạ/chưa xác minh/bị khóa.
TC_033: Passed — ADMIN01 khóa 4651050032 (UserId 4) khi session đang đăng nhập; session sau đó trả 200 body 108 bytes "This session has been expired", không có nội dung dashboard; IsAdminLocked=1. Lưu ý: trả 200 thay vì 302 /login (lỗi nhỏ status/redirect). Đã mở khóa lại (IsAdminLocked=0).
TC_034: Passed — import .xlsx 4 cột (UserCode, FullName, Email, UserType): 2 dòng hợp lệ 4651050801/4651050802 được tạo (MustChangePassword=1), dòng 3 trùng mã → "Dòng 3: Trùng mã tài khoản '4651050032'.", dòng 4 UserType Admin → "Dòng 4: Dữ liệu không hợp lệ hoặc sai UserType…". Tài khoản test đã xóa.
TC_035: Passed — ADMIN01 tự khóa tại /admin/users → "Không thể tự khóa hành chính tài khoản Admin đang đăng nhập."
TC_036: Passed — ca 14:00–14:00 → "Giờ kết thúc (mốc chốt ca) phải lớn hơn giờ bắt đầu."; không thêm dòng ca.
TC_037: Passed — thêm phòng "A1-Test" và loại "Test Cat" → lưu thành công; /admin/config không có nút xóa.
TC_038: Passed — proxy tắc 127.0.0.1:8888 + dummy key: /user/api/ai-chat → 200 "Trợ lý AI hiện đang bận..." sau ~3.35s (timeout 4.5s), không treo/500.
TC_039: Passed — instance 8081 với GROQ_API_KEY rỗng → 200 "Trợ lý AI chưa được cấu hình khóa API (GROQ_API_KEY)..."; câu hỏi rỗng → 400 "Vui lòng nhập câu hỏi cho Trợ lý AI."; 8080 có key → trả lời đúng "DEV-PRJ-002 ... A2-301 ... Cố định ... Ready".
TC_040: Passed — KHO01 mở khóa 3-Strike (4651050099 penalty=3) với lý do trống → flash "Vui lòng nhập ghi chú xác nhận giải trình hợp lý."; DB giữ 3/1.
TC_041: Passed — kiểm kê roomId=1 với [DEV-PRJ-002, DEV-PRJ-002, FAKE-QR-999] → matched=[DEV-PRJ-002] (dedupe), missing=[DEV-MIC-01], wrongRoom=[FAKE-QR-999] "Không rõ thiết bị".
TC_042: Passed — Excel ngày tương lai và PDF roomId=2 (không có dữ liệu) → 302 /admin/reports + flash "Không có dữ liệu…", không 500.
TC_043: Passed — 360px: /user/dashboard scrollWidth 345 ≤ 360, menu "Điều hướng" thu gọn, bảng trong .table-scroll; /storekeeper/dashboard 345, bảng 571 cuộn trong container; 1024px: 1009 ≤ 1024, hiển thị đầy đủ. Ghi chú: whitelabel 405 (GET /user/report-incident) thiếu viewport meta → scrollWidth 1094 tại 360.
TC_044: Passed — POST /change-password thiếu _csrf → 403; có _csrf → 302 /user/dashboard?passwordChanged.
TC_045: Passed — 2 yêu cầu đồng thời DEV-MIC-01: USR-4651050032 bị từ chối "Thiết bị hiện không ở trạng thái Sẵn sàng (Ready).", USR-4651050099 thành công; ticket 105 → Returned, thiết bị Ready, người dùng reset (penalty 0/locked 0).

## Ghi chú thêm
- TC_025–TC_027 để lại incident 81 (Maintenance), 82 (Pending), 83 (Resolved) như bằng chứng; không còn phiếu mượn mở. DEV-KIT-01 Disposed là dữ liệu seed.
- TC_034: tài khoản test 4651050801/4651050802 đã xóa sau khi kiểm tra.
- TC_033/TC_045: trạng thái tài khoản/thiết bị đã khôi phục (4651050032/4651050099 penalty 0, locked 0; DEV-MIC-01 Ready; ticket 105 Returned).
- TC_038/TC_039: dùng instance tạm 8081/8082 + proxy tắc, đã dừng; 8080 giữ nguyên cấu hình runtime.

Tổng Đợt 2: 27 Passed / 0 Failed / 1 Blocked