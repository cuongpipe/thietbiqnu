from docx import Document
p='Bao_cao_THCN_v12.docx'; d=Document(p)
for i in range(136,217):
 x=d.paragraphs[i]
 if x.text.strip(): print(f'P{i} [{x.style.name}] {x.text}')
print('\nTABLES')
for i,t in enumerate(d.tables[:8]):
 print('\nTABLE',i)
 for r in t.rows: print(' | '.join(c.text.replace('\n',' / ') for c in r.cells))
