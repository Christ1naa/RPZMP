from pathlib import Path
import hashlib, json, zipfile
import pymupdf

out=Path(__file__).parent
downloads=Path('C:/Users/tinav/Downloads')
inventory=[]
for path in downloads.iterdir():
    if path.suffix.lower()=='.pdf' and ('RPZMP' in path.name or 'Посібник_ДР' in path.name):
        doc=pymupdf.open(path)
        text='\n'.join(f'\n=== PAGE {i+1} ===\n'+p.get_text() for i,p in enumerate(doc))
        (out/(path.stem+'.txt')).write_text(text,encoding='utf-8')
        inventory.append(dict(name=path.name,pages=len(doc),sha256=hashlib.sha256(path.read_bytes()).hexdigest()))
    if path.suffix.lower()=='.docx' and ('RPZMP' in path.name or 'мобільних пристроїв' in path.name):
        import xml.etree.ElementTree as ET
        with zipfile.ZipFile(path) as z:
            root=ET.fromstring(z.read('word/document.xml'))
            ns={'w':'http://schemas.openxmlformats.org/wordprocessingml/2006/main'}
            text='\n'.join(''.join(p.itertext()) for p in root.findall('.//w:p',ns))
            (out/(path.stem+'.txt')).write_text(text,encoding='utf-8')
(out/'inventory.json').write_text(json.dumps(inventory,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps(inventory,ensure_ascii=False,indent=2))
