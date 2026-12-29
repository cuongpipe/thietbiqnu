from docx import Document
p='Bao_cao_THCN_v12.docx';d=Document(p)
for idx,para in enumerate(d.paragraphs):
    if idx==641:
        para.add_run('Mã QR định danh cá nhân & Tra cứu thiết bị ẩn danh (UC01): Trang chủ hiển thị QR tài khoản chứa qrToken ngẫu nhiên, duy nhất (token sinh mới dài 12 ký tự), đã lưu trong Users.QrToken (ví dụ minh họa A2B3C4D5E6F7); mã này không chứa UserCode và có thể được cấp lại. Cán bộ kho quét token để tra tài khoản; sau đó hệ thống kiểm tra khóa và phiếu mượn đang mở. Bên dưới là khu vực tra cứu thiết bị bằng QR DeviceId, nhập mã hoặc lọc theo phòng. Kết quả ẩn thông tin người mượn và thiết bị Disposed theo BR-14.')
d.save(p)
print('restored',d.paragraphs[641].text[:100])
