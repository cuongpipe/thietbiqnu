from docx import Document
p='Bao_cao_THCN_v12.docx'; d=Document(p)
print('--- USE CASE SUMMARY / DESIGN TEXT ---')
for i in range(220,381):
 q=d.paragraphs[i]
 if q.text.strip() and q.style.name not in ('table of figures',): print(f'P{i} [{q.style.name}] {q.text}')
print('\n--- UC table inventory ---')
for i,t in enumerate(d.tables):
 if len(t.rows)>1 and t.cell(0,0).text=='Thành phần' and t.cell(1,0).text=='Mã & Tên Use Case':
  print(i,t.cell(1,1).text, 'actor=',t.cell(2,1).text[:140], 'pre=',t.cell(3,1).text[:140])
