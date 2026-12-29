from docx import Document
p='Bao_cao_THCN_v12.docx'; d=Document(p)
for i in [585,588,589,590,591,592,593,594,595,596,597,598,599,614,615,616,617,618,619,620,621,622,623,624,625]:
 if i<len(d.paragraphs): print(i,d.paragraphs[i].text)
for i,t in enumerate(d.tables):
 if t.cell(0,0).text=='STT' and len(t.columns)==4 and len(t.rows)==9:
  print('TECH TABLE',i)
  for row in t.rows: print([c.text for c in row.cells])
