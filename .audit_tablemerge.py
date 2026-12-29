from docx import Document
from docx.oxml.ns import qn
p='Bao_cao_THCN_v12.docx';d=Document(p);t=d.tables[3]
for i,row in enumerate(t.rows):
 c=row._tr.tc_lst[0]
 merges=[(x.tag.rsplit('}',1)[-1],x.get(qn('w:val'))) for x in c.tcPr if x.tag==qn('w:vMerge')]
 print(i,repr(row.cells[0].text),repr(row.cells[1].text),merges)
