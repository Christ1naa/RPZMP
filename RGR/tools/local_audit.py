"""Read-only validation of deliverables; writes only compact evidence summaries."""
from pathlib import Path
import collections, hashlib, json, re, subprocess, zipfile
import xml.etree.ElementTree as ET
import pymupdf

root = Path(__file__).resolve().parents[1]
out = root / 'docs/evidence/final'
def git(*args):
    return subprocess.check_output(['git', '-c', 'safe.directory=C:/Projects/RPZMP-RGR', '-C', str(root.parent), *args], text=True).splitlines()
def sha(p):
    return hashlib.sha256(p.read_bytes()).hexdigest()
def tests(paths):
    count = collections.Counter()
    for path in paths:
        tree = ET.parse(path)
        for case in tree.iter('testcase'):
            count['tests'] += 1
            for kind in ('failure', 'error', 'skipped'):
                count[kind] += len(case.findall(kind))
    return dict(count)

results = {'date': '2026-12-06', 'jvm': tests(out.glob('jvm/TEST-*.xml')),
           'android': tests(out.glob('android/TEST-*.xml')),
           'server': tests([root/'docs/evidence/server-tests.xml'])}
assert [results[k]['tests'] for k in ('jvm','android','server')] == [26,13,4]
assert all(not results[k].get(x,0) for k in ('jvm','android','server') for x in ('failure','error','skipped'))
issues = ET.parse(out/'lint/lint-results-debug.xml').findall('issue')
results['lint'] = dict(collections.Counter(i.get('severity') for i in issues))
assert results['lint'].get('Error',0) == 0 and results['lint']['Warning'] == 17
changed = set(git('diff','--name-only','ee50f979c0132a8ac4a7521b6c7a34405083f1a1'))
changed.update(git('ls-files','--others','--exclude-standard'))
assert all(p.startswith('RGR/') for p in changed), changed
results['outsideRgrChanges'] = []
assert git('ls-files','--','RGR/gradle/wrapper/gradle-wrapper.jar') == ['RGR/gradle/wrapper/gradle-wrapper.jar']
results['trackedWrapperJar'] = sha(root/'gradle/wrapper/gradle-wrapper.jar')
files = git('ls-files','--cached','--others','--exclude-standard','--','RGR')
for name in files:
    p = root.parent/name
    if not p.is_file(): continue
    assert p.name not in ('local.properties',) and p.suffix.lower() not in ('.jks','.keystore')
    assert '/build/' not in name and '/.gradle/' not in name
    if p.suffix in ('.kt','.py','.kts','.md','.json','.xml','.mjs','.toml','.ps1'):
        value=p.read_text(encoding='utf-8-sig',errors='replace')
        assert not re.search(r'-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----|gh[pousr]_[A-Za-z0-9]{30,}|github_pat_[A-Za-z0-9_]{40,}|AKIA[0-9A-Z]{16}',value), name
results['publicationScan'] = 'No keystore/local.properties/build cache or recognizable private key/GitHub/AWS credential patterns in included text files.'
broken=[]
for p in root.rglob('*.md'):
    if any(x in p.parts for x in ('build','.gradle','.presentation-work')): continue
    for target in re.findall(r'\]\(([^)]+)\)',p.read_text(encoding='utf-8-sig')):
        target=target.strip('<>').split('#')[0]
        if not target or re.match(r'[A-Za-z]+:',target) or target.startswith('/'): continue
        if not (p.parent/target).exists(): broken.append([str(p.relative_to(root)),target])
assert not broken, broken
results['brokenLocalMarkdownLinks']=broken
artifacts={}
for stem, count in [('RGR_Report',80),('RGR_Presentation',14)]:
    p=root/'docs'/f'{stem}.pdf'
    doc=pymupdf.open(p)
    assert len(doc)==count
    artifacts[p.name]={'pages':len(doc),'sha256':sha(p)}
report=pymupdf.open(root/'docs/RGR_Report.pdf')
body='\n'.join(page.get_text() for page in list(report)[3:28])
assert all(f'[{n}]' in body or f'[{n},' in body for n in (2,15,16))
assert 'AnalyticsScreen' in report[20].get_text() and 'Рисунок 3.7' in report[20].get_text()
assert 'DocumentsViewModel' in report[22].get_text() and 'Рисунок 3.9' in report[22].get_text()
assert 'У таблиці 4.1' in re.sub(r'\s+',' ',report[24].get_text())
assert '???' not in body
with zipfile.ZipFile(root/'docs/RGR_Report.docx') as z:
    xml=ET.fromstring(z.read('word/document.xml'))
    ns={'w':'http://schemas.openxmlformats.org/wordprocessingml/2006/main'}
    for para in xml.findall('.//w:body/w:p',ns):
        value=''.join(para.itertext())
        if re.match(r'^\d+\.\d+\s',value) or re.match(r'^\d+\.\d+\.\d+\s',value):
            expected='Heading3' if re.match(r'^\d+\.\d+\.\d+\s',value) else 'Heading2'
            assert para.find('w:pPr/w:pStyle',ns).get('{'+ns['w']+'}val')==expected, value
results['auditRemediationDocumentChecks']='Pass: heading levels, module 4/5 snippets, table reference, bibliography 2/15/16.'
assert 'https://github.com/Christ1naa/RPZMP/tree/feature/rgr/RGR' in report[0].get_text().replace('\n','')
mapping=json.loads((root/'docs/build/page-map.json').read_text(encoding='utf-8'))
assert list(mapping.values()) == [4,6,10,15,25,28,29,31,71,80]
results['reportPageMap']=mapping
results['mainTextPages']=25
for name in ('RGR_Report.docx','RGR_Presentation.pptx'):
    p=root/'docs'/name
    with zipfile.ZipFile(p) as z:
        assert z.testzip() is None
        if name.endswith('.pptx'):
            assert len([n for n in z.namelist() if re.fullmatch(r'ppt/notesSlides/notesSlide\d+\.xml',n)])==14
    artifacts[name]={'sha256':sha(p)}
receipt=max((root/'.presentation-work').glob('*.validation.json'),key=lambda p:p.stat().st_mtime)
validation=json.loads(receipt.read_text(encoding='utf-8'))
assert validation['finalSha256']==artifacts['RGR_Presentation.pptx']['sha256']
assert validation['packageIntegrity']['status']=='pass'
(out/'presentation-validation.json').write_text(json.dumps(validation,ensure_ascii=False,indent=2),encoding='utf-8')
results['artifacts']=artifacts
(out/'local-checks.json').write_text(json.dumps(results,ensure_ascii=False,indent=2),encoding='utf-8')
comparison=json.loads((out/'audit-render-comparison.json').read_text(encoding='utf-8'))
qa={'date':'2026-12-06','method':'All pages were individually visually reviewed before independent audit. After remediation, every changed page was visually reviewed again; all remaining pages were verified pixel-identical to the audited base. LibreOffice export; native Microsoft Office execution was not performed.', 'reportPagesCovered':list(range(1,81)),'slidesCovered':list(range(1,15)),'comparison':comparison,'artifacts':artifacts}
(out/'document-qa.json').write_text(json.dumps(qa,ensure_ascii=False,indent=2),encoding='utf-8')
hashpaths=[p for p in root.rglob('*') if p.is_file() and (p.suffix=='.kt' or p.name in artifacts) and 'build' not in p.parts]
(out/'SHA256SUMS.txt').write_text(''.join(f'{sha(p)}  {p.relative_to(root).as_posix()}\n' for p in sorted(hashpaths)),encoding='utf-8')
print(json.dumps(results,ensure_ascii=False,indent=2))
