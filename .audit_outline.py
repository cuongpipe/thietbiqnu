from docx import Document
p='Bao_cao_THCN_v12.docx'; d=Document(p)
for i,p in enumerate(d.paragraphs):
 if p.style.name.startswith('Heading'):
  print(f'{i:03d} [{p.style.name}] {p.text}')
