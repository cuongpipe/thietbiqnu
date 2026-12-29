from docx import Document
p='Bao_cao_THCN_v12.docx';d=Document(p)
def replace(para,old,new):
 if old in para.text:
  para.clear(); para.add_run(para.text.replace(old,new))
for para in d.paragraphs: replace(para,'A1B2C3D4E5F6','A2B3C4D5E6F7')
for t in d.tables:
 for row in t.rows:
  for c in row.cells:
   for para in c.paragraphs: replace(para,'A1B2C3D4E5F6','A2B3C4D5E6F7')
d.save(p)
