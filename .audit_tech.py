from docx import Document
p='Bao_cao_THCN_v12.docx'; d=Document(p)
for i in range(197,216):
 q=d.paragraphs[i]
 if q.text.strip(): print(f'P{i} [{q.style.name}] {q.text}')
print('\nREQUIREMENTS:')
for i in range(24,27):
 t=d.tables[i]
 print('\nTABLE',i)
 for r in t.rows: print(' | '.join(c.text.replace('\n',' / ') for c in r.cells))
