from docx import Document
p='Bao_cao_THCN_v12.docx'; d=Document(p)
for i in (13,16,21):
 t=d.tables[i]
 print('\nTABLE',i,t.cell(1,1).text)
 for r in t.rows: print(r.cells[0].text+': '+r.cells[1].text)
print('\nGLOSSARY incident')
t=d.tables[4]
for r in t.rows:
 if 'IncidentTicket' in r.cells[0].text: print(r.cells[1].text)
