from pathlib import Path
import json
import pymupdf

root=Path(__file__).resolve().parents[1]
docs=root/'docs';out=docs/'build/rendered';out.mkdir(parents=True,exist_ok=True)
summary={}
for stem in ['RGR_Report','RGR_Presentation']:
    pdf=pymupdf.open(docs/(stem+'.pdf'))
    folder=out/stem;folder.mkdir(exist_ok=True)
    pages=[]
    for i,page in enumerate(pdf):
        text=page.get_text()
        page.get_pixmap(matrix=pymupdf.Matrix(1.25,1.25),alpha=False).save(folder/f'page-{i+1:03}.png')
        blocks=page.get_text('blocks')
        pages.append(dict(page=i+1,text=text,chars=len(text),bounds=[list(b[:4]) for b in blocks]))
    summary[stem]=dict(pages=len(pdf),pageData=pages)
(out/'inspection.json').write_text(json.dumps(summary,ensure_ascii=False,indent=2),encoding='utf-8')
report=summary['RGR_Report']['pageData']
mapkeys={'Вступ':'ВСТУП','1 Аналіз предметної галузі':'1 АНАЛІЗ ПРЕДМЕТНОЇ ГАЛУЗІ','2 Проєктування архітектури':'2 ПРОЄКТУВАННЯ АРХІТЕКТУРИ','3 Реалізація п’яти модулів':'3 РЕАЛІЗАЦІЯ ФУНКЦІОНАЛЬНИХ МОДУЛІВ','4 Тестування застосунку':'4 ТЕСТУВАННЯ ЗАСТОСУНКУ','Висновки':'ВИСНОВКИ','Список використаних джерел':'СПИСОК ВИКОРИСТАНИХ ДЖЕРЕЛ','Додаток А. Лістинг основних класів':'ДОДАТОК А','Додаток Б. Скриншоти екранів':'ДОДАТОК Б','Додаток В. Результати перевірок':'ДОДАТОК В'}
mapping={key:next((page['page'] for page in report[3:] if needle in page['text']),None) for key,needle in mapkeys.items()}
(docs/'build/page-map.json').write_text(json.dumps(mapping,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps(dict(pageCounts={k:v['pages'] for k,v in summary.items()},mapping=mapping,shortReportPages=[(p['page'],p['chars'],p['text'][:80]) for p in report if p['chars']<90]),ensure_ascii=False,indent=2))
