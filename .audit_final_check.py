from docx import Document
from docx.oxml.ns import qn
from pathlib import Path
import zipfile, re
p=Path('Bao_cao_THCN_v12.docx'); d=Document(p)
alltext='\n'.join(x.text for x in d.paragraphs)+'\n'+'\n'.join(c.text for t in d.tables for r in t.rows for c in r.cells)
print('document_bytes',p.stat().st_size,'paragraphs',len(d.paragraphs),'tables',len(d.tables))
print('UC_specs',sum(1 for t in d.tables if len(t.rows)>1 and t.cell(0,0).text=='Thành phần' and re.match(r'UC\d\d',t.cell(1,1).text)))
for needle in ['MySQL 8.0','MySQL Server 8.0','Tests run: 9','127 phương thức','26 tệp','16 lớp controller','8080, đảm nhiệm','Gồm 03 trạng thái']:
 print('stale',repr(needle),alltext.count(needle))
print('metrics',[(x,alltext.count(x)) for x in ['MySQL 8.4','Tests run: 116','116 phương thức @Test','24 tệp Java','17 lớp controller','21 phương thức']])
for i,t in enumerate(d.tables):
 if i==3: print('technology_stt',[r.cells[0].text for r in t.rows[1:]])
 if len(t.rows)>1 and t.cell(1,1).text.startswith(('UC01','UC07','UC10','UC15')):
  print('UC',t.cell(1,1).text)
  for r in t.rows:
   if r.cells[0].text in ('Tác nhân','Luồng thay thế / lỗi','Luồng sự kiện chính') and t.cell(1,1).text.startswith(('UC01','UC07','UC10','UC15')):
    v=r.cells[1].text
    print(' ',r.cells[0].text,'chars=',len(v),'duplicates=',{s:v.count(s) for s in ['Tác nhân phụ: Dịch vụ xác thực Google','3a.','3b.','3c.','2a.','3a.','FR-06.2'] if s in v})
with zipfile.ZipFile(p) as z: print('zip_integrity',z.testzip())
print('selected')
for i in [204,322,326,541,543,548,595,596,617,619,625,710,712,714,715,716,717,718,719,720,721]:
 if i<len(d.paragraphs): print(i,d.paragraphs[i].text[:400])
