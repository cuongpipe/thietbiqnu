from docx import Document
p='Bao_cao_THCN_v12.docx'; d=Document(p)
for r in [(484,555),(575,627),(627,738)]:
 print('\n=== RANGE',r,'===')
 for i in range(*r):
  q=d.paragraphs[i]
  if q.text.strip(): print(f'P{i} [{q.style.name}] {q.text}')
