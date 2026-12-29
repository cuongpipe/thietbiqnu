from docx import Document
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
p='Bao_cao_THCN_v12.docx';d=Document(p)
def set_cell(cell,text): cell.text=text

# Rebuild edited cells as complete values to remove stale field/formatted paragraphs left by earlier edits.
uc15=next(t for t in d.tables if t.cell(1,1).text.startswith('UC15 –'))
for row in uc15.rows:
    if row.cells[0].text=='Tác nhân':
        set_cell(row.cells[1],'Tác nhân chính: Người sử dụng thiết bị (Sinh viên, Giảng viên), Cán bộ quản lý thiết bị (Storekeeper), Kỹ thuật viên phòng học (Technician), Ban quản lý (Admin).\nTác nhân phụ: Dịch vụ xác thực Google (Google OAuth2 / OIDC) và Máy chủ Email (SMTP) phục vụ nhánh đặt lại mật khẩu.')

uc07=next(t for t in d.tables if t.cell(1,1).text.startswith('UC07 –'))
for row in uc07.rows:
    if row.cells[0].text=='Luồng thay thế / lỗi':
        set_cell(row.cells[1],'3a. Tài khoản đang bị khóa hành chính (IsAdminLocked = true): hệ thống từ chối thao tác mở khóa 3-Strike; cần Admin mở khóa hành chính.\n3b. Ghi chú giải trình trống hoặc tài khoản không có điểm vi phạm: hệ thống từ chối xử lý.\n3c. Người mượn còn phiếu Lost chưa được tìm lại hoặc thanh lý: hệ thống từ chối mở khóa và giữ nguyên IsBorrowLocked/PenaltyCount.')

uc10=next(t for t in d.tables if t.cell(1,1).text.startswith('UC10 –'))
for row in uc10.rows:
    if row.cells[0].text=='Luồng sự kiện chính':
        set_cell(row.cells[1],'1. Hệ thống hiển thị phiếu sự cố cùng thiết bị, phòng, mô tả, ảnh hiện trường và ghi chú Admin nếu có.\n2. Kỹ thuật viên chọn phiếu Pending và bấm [Nhận xử lý]; hệ thống chuyển phiếu sang Processing, gán TechnicianId và phát cập nhật thời gian thực.\n3. Kỹ thuật viên nhập ResolutionNote bắt buộc (1–500 ký tự), chọn kết quả và lưu: Resolved đưa phiếu sang Resolved, thiết bị về Ready; Maintenance đưa phiếu và thiết bị sang Maintenance để Admin xem xét theo UC11.\n4. Hệ thống lưu TechnicianId/ResolvedTime, ghi AuditLogs và phát incident-update qua SSE.')
    if row.cells[0].text=='Luồng thay thế / lỗi':
        set_cell(row.cells[1],'2a. Phiếu không còn Pending hoặc đã được Kỹ thuật viên khác nhận xử lý: hệ thống từ chối nhận lại phiếu.\n3a. Phiếu chưa ở Processing, ghi chú rỗng/quá 500 ký tự hoặc kết quả không hợp lệ: hệ thống từ chối cập nhật và giữ nguyên dữ liệu.\n3b. Nếu sau kiểm tra thiết bị vẫn hoạt động, Kỹ thuật viên ghi kết quả và chọn Resolved; thiết bị về Ready, người báo không bị phạt.')

for table in d.tables:
    if table.cell(0,0).text=='Mã FR':
        for row in table.rows:
            if row.cells[0].text=='FR-06':
                set_cell(row.cells[2],'FR-06.1: Khi Cán bộ quản lý thiết bị truy cập chức năng mở khóa 3-Strike, hệ thống PHẢI hiển thị tài khoản IsBorrowLocked = true hoặc PenaltyCount > 0 kèm lịch sử các lượt trả trễ.\nFR-06.2: Khi ghi chú giải trình hợp lệ và tài khoản không bị khóa hành chính, hệ thống PHẢI đặt PenaltyCount = 0, IsBorrowLocked = false, ghi MO_KHOA_3_STRIKE vào AuditLogs và phát borrow-update qua SSE.\nFR-06.3: Nếu người mượn còn phiếu Lost chưa được tìm lại hoặc thanh lý, hệ thống PHẢI từ chối mở khóa và giữ nguyên trạng thái tài khoản.')
            if row.cells[0].text=='FR-09':
                set_cell(row.cells[2],'FR-09.1: Kỹ thuật viên PHẢI nhận phiếu Pending để chuyển sang Processing trước khi cập nhật kết quả; hệ thống chỉ nhận kết quả cho phiếu Processing và bắt buộc ResolutionNote từ 1 đến 500 ký tự.\nFR-09.2: Nếu chọn Resolved, hệ thống chuyển phiếu sang Resolved và thiết bị về Ready.\nFR-09.3: Nếu chọn Maintenance, hệ thống chuyển phiếu và thiết bị sang Maintenance để đề xuất Admin xem xét theo UC11; thao tác được ghi AuditLogs và phát SSE.')
    if table.cell(0,0).text=='Mã BR':
        for row in table.rows:
            if row.cells[0].text=='BR-04':
                set_cell(row.cells[2],'Mỗi lần thu hồi sau mốc chốt ca, tài khoản người mượn bị cộng +1 PenaltyCount. Khi đạt 03 lần vi phạm, hệ thống đặt IsBorrowLocked = true; tài khoản vẫn được đăng nhập để tra cứu và xem lịch sử. Storekeeper có thể mở khóa và đặt PenaltyCount = 0 sau khi nhận giải trình hợp lý, trừ khi tài khoản còn phiếu Lost chưa được tìm lại hoặc thanh lý (BR-15). Không xóa vĩnh viễn tài khoản; Admin quản lý khóa hành chính IsAdminLocked.')

# Unmerge the two numbering cells that incorrectly shared one vertically merged cell.
t=d.tables[3]
for idx,number in [(8,'8'),(9,'9')]:
    tc=t.rows[idx]._tr.tc_lst[0]
    tcPr=tc.tcPr
    for node in list(tcPr):
        if node.tag==qn('w:vMerge'): tcPr.remove(node)
    t.rows[idx].cells[0].text=number

d.save(p)
print('cleaned')
