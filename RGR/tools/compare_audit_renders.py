"""Compare current PDF renders with the independently audited base, page by page."""
from pathlib import Path
import hashlib, json, subprocess
import pymupdf

root=Path(__file__).resolve().parents[1]
base='a572479f5837798267925d5295342ef2f42e9422'
result={'baseCommit':base,'renderScale':1.25,'documents':{}}
for stem in ('RGR_Report','RGR_Presentation'):
    raw=subprocess.check_output(['git','-c','safe.directory=C:/Projects/RPZMP-RGR','-C',str(root.parent),
                                 'show',f'{base}:RGR/docs/{stem}.pdf'])
    old=pymupdf.open(stream=raw,filetype='pdf')
    new=pymupdf.open(root/'docs'/f'{stem}.pdf')
    assert len(old)==len(new)
    changed=[]
    for i,(before,after) in enumerate(zip(old,new),1):
        a=before.get_pixmap(matrix=pymupdf.Matrix(1.25,1.25),alpha=False)
        b=after.get_pixmap(matrix=pymupdf.Matrix(1.25,1.25),alpha=False)
        if (a.width,a.height,a.samples)!=(b.width,b.height,b.samples):changed.append(i)
    result['documents'][stem]={'pages':len(new),'changedPages':changed,
        'pixelIdenticalPages':[i for i in range(1,len(new)+1) if i not in changed],
        'sha256':hashlib.sha256((root/'docs'/f'{stem}.pdf').read_bytes()).hexdigest()}
(root/'docs/evidence/final/audit-render-comparison.json').write_text(json.dumps(result,indent=2),encoding='utf-8')
print(json.dumps(result,indent=2))
