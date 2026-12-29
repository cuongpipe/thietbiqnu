from docx import Document
p='Bao_cao_THCN_v12.docx'; d=Document(p)
for ti in (24,25):
 t=d.tables[ti]
 print('\nTABLE',ti)
 for r in t.rows:
  if any(k in ' '.join(c.text for c in r.cells) for k in ['FR-06','FR-09','FR-14','NFR-','BR-04','BR-15']): print(' | '.join(c.text for c in r.cells))
print('\nUC07 and UC10')
for i in (13,16,21):
 t=d.tables[i]
 if i==13 or i==16:
  for r in t.rows:
   if r.cells[0].text in ('Luồng sự kiện chính','Luồng thay thế / lỗi','Hậu điều kiện'): print(t.cell(1,1).text,r.cells[0].text,r.cells[1].text)
for p in d.paragraphs:
 if any(k in p.text for k in ['MySQL 8.0','8080','08:00','IncidentTicket.Status','Gồm 03 trạng thái','16 lớp controller','17 lớp controller']): print('PARA',p.text[:1100])
