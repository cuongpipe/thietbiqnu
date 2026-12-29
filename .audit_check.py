from docx import Document
p='Bao_cao_THCN_v12.docx'; d=Document(p)
for i,p in enumerate(d.paragraphs):
 if any(s in p.text for s in ['MySQL 8.0','MySQL Server 8.0','8080','IncidentTicket.Status','Gồm 03 trạng thái','Gồm 05 trạng thái','cổng 80','ThietbiqnuApplicationTests có 21']): print(i,p.text[:650])
for i,t in enumerate(d.tables):
 if t.cell(0,0).text=='STT' and t.cell(0,1).text=='Nhóm công nghệ':
  print('TECH INDEX',i,[(r.cells[0].text,r.cells[1].text) for r in t.rows])
for i,t in enumerate(d.tables):
 if t.cell(0,0).text=='Thuật ngữ':
  for r in t.rows:
   if r.cells[0].text=='Trạng thái phiếu sự cố (IncidentTicket.Status)':print('INC GLOSSARY',r.cells[1].text)
for q in d.paragraphs:
 if q.style.name.startswith('Heading') and q.text: print('HEAD',q.text)
