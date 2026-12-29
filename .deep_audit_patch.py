from docx import Document
from pathlib import Path
from docx.oxml.ns import qn
p=Path('Bao_cao_THCN_v12.docx'); d=Document(p)
def clean_para(par,text):
    for child in list(par._p):
        if child.tag != qn('w:pPr'): par._p.remove(child)
    par.add_run(text)
def replace_in_para(par,old,new):
    if old in par.text: clean_para(par,par.text.replace(old,new))
def replace_in_cell(cell,old,new):
    for para in cell.paragraphs: replace_in_para(para,old,new)
def all_replace(old,new):
    for para in d.paragraphs: replace_in_para(para,old,new)
    for table in d.tables:
        for row in table.rows:
            for cell in row.cells: replace_in_cell(cell,old,new)

# Align the MySQL version with the project's current configuration comment and draw.io v17 (8.4).
all_replace('MySQL Server 8.0','MySQL Server 8.4')
all_replace('MySQL 8.0.46','MySQL 8.4')
all_replace('MySQL 8.0','MySQL 8.4')
# Repoint the bibliography entry to the corresponding official manual.
for para in d.paragraphs:
    if para.text.startswith('[8] The MySQL Team'):
        clean_para(para,'[8] The MySQL Team (n.d.), MySQL 8.4 Reference Manual, https://dev.mysql.com/doc/refman/8.4/en/ .')

# Fix an incorrect state summary: the code has five incident-ticket states.
for table in d.tables:
    if table.cell(0,0).text=='Thuật ngữ':
        for row in table.rows:
            if row.cells[0].text=='Trạng thái phiếu sự cố (IncidentTicket.Status)':
                row.cells[1].text='Trong mã nguồn, phiếu sự cố đi qua 05 trạng thái: Pending (chờ xử lý), Processing (Kỹ thuật viên đã nhận xử lý), Resolved (đã khắc phục), Maintenance (đề xuất ngừng sử dụng) và Cancelled (người báo rút phiếu khi còn Pending).'
            if row.cells[0].text=='Trạng thái phiếu mượn (BorrowTicket.Status)':
                row.cells[1].text='Gồm 05 trạng thái: Borrowing, Overdue, Completed, InspectionRequired và Lost (báo mất thiết bị).'

# Complete UC07's Lost restriction and UC10's actual take-over step.
for para in d.paragraphs:
    if para.text.startswith('UC07 – Mở khóa tài khoản:'):
        clean_para(para,para.text+' Nếu người mượn còn phiếu Lost chưa được tìm lại hoặc thanh lý, thao tác mở khóa bị từ chối.')
    elif para.text.startswith('UC10 – Xử lý sự cố:'):
        clean_para(para,para.text.replace('xem danh sách phiếu sự cố trên bảng điều khiển và cập nhật kết quả kiểm tra thực tế','xem danh sách phiếu sự cố, nhận phiếu Pending để chuyển sang Processing/gán Kỹ thuật viên, rồi cập nhật kết quả kiểm tra thực tế'))
    elif para.text.startswith('Biểu đồ trạng thái trên Hình 2.13 cần thể hiện'):
        clean_para(para,para.text.replace('cần thể hiện đủ','mô tả đủ'))

# Add SMTP as UC15's supporting actor.
for table in d.tables:
    if len(table.rows)>2 and table.cell(1,0).text=='Mã & Tên Use Case' and table.cell(1,1).text.startswith('UC15'):
        cell=table.cell(2,1)
        clean_para(cell.paragraphs[0],cell.text+'\nTác nhân phụ: Máy chủ Email (SMTP) phục vụ nhánh đặt lại mật khẩu.')

# UC07 specification and FR-06/BR-04 must reject manual unlock while a Lost ticket is unresolved.
for table in d.tables:
    if len(table.rows)>2 and table.cell(1,0).text=='Mã & Tên Use Case' and table.cell(1,1).text.startswith('UC07'):
        for row in table.rows:
            if row.cells[0].text=='Luồng thay thế / lỗi':
                cell=row.cells[1]
                clean_para(cell.paragraphs[0],cell.text+'\n3c. Người mượn còn phiếu Lost chưa được tìm lại hoặc thanh lý: hệ thống từ chối mở khóa và giữ nguyên IsBorrowLocked/PenaltyCount.')
    if len(table.rows)>1 and table.cell(0,0).text=='Mã FR':
        for row in table.rows:
            if row.cells[0].text=='FR-06':
                cell=row.cells[2]
                clean_para(cell.paragraphs[0],cell.text+'\nFR-06.3: Nếu người mượn còn phiếu Lost chưa được tìm lại hoặc thanh lý, hệ thống PHẢI từ chối mở khóa 3-Strike và giữ nguyên trạng thái tài khoản.')
    if len(table.rows)>1 and table.cell(0,0).text=='Mã BR':
        for row in table.rows:
            if row.cells[0].text=='BR-04':
                cell=row.cells[2]
                clean_para(cell.paragraphs[0],cell.text+' Cán bộ không được mở khóa thủ công khi tài khoản còn phiếu Lost chưa được tìm lại hoặc thanh lý; việc khôi phục sau khi tìm lại thiết bị tuân theo BR-15.')

# UC10's detailed spec must reflect the required Pending -> Processing -> outcome path.
uc10=next(t for t in d.tables if len(t.rows)>1 and t.cell(1,1).text.startswith('UC10 – Xử lý sự cố'))
for row in uc10.rows:
    if row.cells[0].text=='Luồng sự kiện chính':
        clean_para(row.cells[1].paragraphs[0],
            '1. Hệ thống hiển thị các phiếu sự cố và chi tiết thiết bị, phòng, mô tả, ảnh hiện trường cùng ghi chú Admin nếu có. '
            '2. Kỹ thuật viên chọn phiếu Pending và bấm [Nhận xử lý]; hệ thống chuyển phiếu sang Processing, gán TechnicianId và cập nhật thời gian thực. '
            '3. Kỹ thuật viên nhập ResolutionNote bắt buộc (1–500 ký tự), chọn kết quả và lưu: Resolved đưa phiếu sang Resolved, thiết bị về Ready; Maintenance đưa phiếu và thiết bị sang Maintenance để Admin xem xét theo UC11. '
            '4. Hệ thống lưu TechnicianId/ResolvedTime, AuditLogs và phát incident-update qua SSE.')
    if row.cells[0].text=='Luồng thay thế / lỗi':
        clean_para(row.cells[1].paragraphs[0],row.cells[1].text+'\n2a. Phiếu không còn Pending hoặc đã được Kỹ thuật viên khác nhận xử lý: hệ thống từ chối nhận lại phiếu. 3a. Phiếu chưa ở Processing, ghi chú rỗng/quá 500 ký tự hoặc kết quả không hợp lệ: từ chối cập nhật và giữ nguyên dữ liệu.')

# FR-09 must state the intermediate status explicitly.
for table in d.tables:
    if table.cell(0,0).text=='Mã FR':
        for row in table.rows:
            if row.cells[0].text=='FR-09':
                cell=row.cells[2]
                clean_para(cell.paragraphs[0],cell.text.replace('đang ở trạng thái Chờ xử lý (Pending), hệ thống PHẢI bắt buộc nhập','được Kỹ thuật viên nhận từ Pending sang Processing, hệ thống PHẢI chỉ cho phép cập nhật kết quả ở trạng thái Processing và bắt buộc nhập'))

# Correct default application port and keep the prior localhost:8080 manual test record explicitly historical.
for para in d.paragraphs:
    if para.text.startswith('Nút Máy chủ ứng dụng (thietbiqnu — Java 21 / Spring Boot):'):
        clean_para(para,para.text.replace('Vận hành mặc định tại cổng 8080','Vận hành mặc định tại cổng 80 (server.port=${SERVER_PORT:80}); có thể đổi bằng biến môi trường SERVER_PORT'))
    elif para.text.startswith('Biên dịch, kiểm thử tự động và khởi chạy máy chủ:'):
        clean_para(para,para.text.replace('địa chỉ http://localhost:8080','địa chỉ http://localhost/ theo cổng mặc định 80; nếu đặt SERVER_PORT=8080 thì dùng http://localhost:8080'))
    elif para.text.startswith('Kiểm thử đơn vị và tích hợp tự động: Thực thi trên máy trạm Windows'):
        clean_para(para,'Kiểm thử đơn vị và tích hợp tự động: Log mới nhất xác nhận chạy Maven trên Windows và BUILD SUCCESS. Mã nguồn cấu hình Java 21 trong pom.xml; log mới nhất không nêu phiên bản JDK hoặc MySQL Server.')
    elif para.text.startswith('Kiểm thử hệ thống và giao diện: Máy chủ chạy cục bộ tại http://localhost:8080'):
        clean_para(para,'Các ca kiểm thử giao diện được lưu ở Bảng 4.2 từng dùng http://localhost:8080; đây là cấu hình của đợt ghi nhận trước. Trong mã nguồn hiện tại, cổng mặc định là 80 và có thể ghi đè bằng SERVER_PORT.')
    elif para.text.startswith('Môi trường thực thi: Windows (chạy .\\mvnw.cmd test'):
        clean_para(para,'Môi trường thực thi theo log mới nhất: Windows PowerShell, chạy Maven test; BUILD SUCCESS, 116 tests, 0 failures, 0 errors, 0 skipped. Log không ghi phiên bản JDK hoặc MySQL Server.')

# Correct table numbering in the Chapter 1 technology overview (the two integration rows had duplicated numbers).
for table in d.tables:
    if table.cell(0,0).text=='STT' and table.cell(0,1).text=='Nhóm công nghệ':
        seen=[]
        for row in table.rows[1:]:
            if row.cells[1].text.strip(): seen.append(row)
        for i,row in enumerate(seen,1): row.cells[0].text=str(i)

# Add current SMTP configuration to the Chapter 3 configuration walkthrough.
for para in d.paragraphs:
    if para.text.startswith('Thiết lập cấu hình môi trường:'):
        clean_para(para,para.text.replace('và các biến cấu hình Google OAuth2 (nếu sử dụng)','các biến cấu hình Google OAuth2 (nếu sử dụng), và MAIL_HOST/MAIL_PORT/MAIL_USERNAME/MAIL_PASSWORD/MAIL_FROM cùng APP_BASE_URL nếu bật đặt lại mật khẩu qua email'))

# Correct any leftover statement saying the incident workflow has only three states.
for para in d.paragraphs:
    if 'IncidentTicket.Status' in para.text and 'Gồm 03 trạng thái' in para.text:
        clean_para(para,para.text.replace('Gồm 03 trạng thái','Trong mã nguồn có 05 trạng thái'))

d.save(p)
print('saved',p,'tables',len(d.tables),'paragraphs',len(d.paragraphs))
