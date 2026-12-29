from docx import Document
from docx.oxml.ns import qn
from pathlib import Path
p=Path('Bao_cao_THCN_v12.docx');d=Document(p)
# Separate the two STT cells that were vertically merged, then number all rows 1–11.
t=d.tables[3]
for idx,num in [(8,'8'),(9,'9')]:
    tc=t.rows[idx]._tr.tc_lst[0]
    for node in list(tc.tcPr):
        if node.tag==qn('w:vMerge'): tc.tcPr.remove(node)
    t.rows[idx].cells[0].text=num

# Include QR reissue as an explicit UC01 alternative, matching /user/qr/reset.
uc01=next(t for t in d.tables if t.cell(1,1).text.startswith('UC01 –'))
for row in uc01.rows:
    if row.cells[0].text=='Luồng thay thế / lỗi':
        current=row.cells[1].text
        row.cells[1].text=current+'\n1b. Cấp lại QR: người dùng gửi POST /user/qr/reset; UserService sinh qrToken duy nhất mới, lưu thay token cũ và sau commit đóng kết nối SSE của tài khoản. Mã cũ hết hiệu lực; phiên đăng nhập web không bị thu hồi.'

# Clarify protocol for SMTP and use it in the deployment description.
for para in d.paragraphs:
    if para.text.startswith('Lưu trữ dữ liệu & Dịch vụ ngoài:'):
        para.clear(); para.add_run('Lưu trữ dữ liệu & Dịch vụ ngoài: MySQL 8.4 lưu 09 bảng nghiệp vụ. Ứng dụng gọi Google OAuth2/OIDC, Telegram Bot API và Groq Cloud API qua HTTPS; gửi email đặt lại mật khẩu qua SMTP khi cấu hình.')
    elif para.text.startswith('Các dịch vụ đám mây và nhắn tin bên ngoài:'):
        para.clear(); para.add_run('Các dịch vụ ngoài: máy chủ ứng dụng gọi Google OAuth2/OIDC, Telegram Bot API và Groq Cloud API qua HTTPS; gửi liên kết đặt lại mật khẩu qua máy chủ SMTP khi cấu hình.')

d.save(p)
print('saved')
