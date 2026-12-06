"""Build the native DOCX from verified RGR content, actual sources and actual screenshots."""
from pathlib import Path
import json, textwrap, re
import math
from docx import Document
from docx.shared import Mm, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK
from docx.enum.section import WD_SECTION_START
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from PIL import Image, ImageDraw, ImageFont

root=Path(__file__).resolve().parents[1]
docs=root/'docs'; build=docs/'build';build.mkdir(exist_ok=True)
pages=json.loads((docs/'report-content.json').read_text(encoding='utf-8'))
for page in pages:
    if page['title']=='3.3 Модуль прогнозування':
        page['paragraphs'][0]='Прогноз використовує історію одного об’єкта без повторних дат. Горизонт перевіряється в межах 1–8760 годин. За менш ніж двох записів функція повертає відсутність результату, а UI пояснює недостатність історії. Порядок спостережень не впливає на середнє.'
        page['code']['start']=14
sources=[
"1. КПІ ім. Ігоря Сікорського. Розробка програмного забезпечення мобільних пристроїв. Розрахунково-графічна робота. Київ, 2026. 22 с. URL: https://drive.google.com/file/d/1QD4Yp5GoTLmhBshZd-7yHb6GQpX4CSr4/view (дата звернення: 05.12.2026).",
"2. Коваль О. В., Недашківський О. Л. та ін. Бакалаврська кваліфікаційна робота. Організація виконання і захисту, вимоги до структури, змісту та оформлення. Київ : КПІ ім. Ігоря Сікорського, 2023. 39 с. URL: https://ela.kpi.ua/handle/123456789/57422 (дата звернення: 05.12.2026).",
"3. Android Developers. Guide to app architecture. URL: https://developer.android.com/topic/architecture (дата звернення: 05.12.2026).",
"4. Android Developers. Save data in a local database using Room. URL: https://developer.android.com/training/data-storage/room (дата звернення: 05.12.2026).",
"5. Android Developers. Navigation. URL: https://developer.android.com/guide/navigation (дата звернення: 05.12.2026).",
"6. JetBrains. Flows. Kotlin Documentation. URL: https://kotlinlang.org/docs/coroutines-flow.html (дата звернення: 05.12.2026).",
"7. Square. Retrofit: A type-safe HTTP client for Android and the JVM. URL: https://github.com/square/retrofit (дата звернення: 05.12.2026).",
"8. Android Developers. Test your Compose layout. URL: https://developer.android.com/develop/ui/compose/testing (дата звернення: 05.12.2026).",
"9. Android Developers. Use Java 8 language features and APIs. URL: https://developer.android.com/studio/write/java8-support (дата звернення: 05.12.2026).",
"10. Android Developers. Access documents and other files from shared storage. URL: https://developer.android.com/training/data-storage/shared/documents-files (дата звернення: 05.12.2026).",
"11. Hyndman R. J., Athanasopoulos G. Forecasting: Principles and Practice. 3rd ed. OTexts, 2021. Розділ 5. URL: https://otexts.com/fpp3/toolbox.html (дата звернення: 05.12.2026).",
"12. Home Assistant. Home energy management. URL: https://www.home-assistant.io/docs/energy (дата звернення: 05.12.2026).",
"13. Sense. Devices: How Sense Detects Devices In Your Home. URL: https://help.sense.com/hc/en-us/articles/115009732808-Devices-How-Sense-Detects-Devices-In-Your-Home (дата звернення: 05.12.2026).",
"14. Editor abcdef. Electricity meter.JPG. Wikimedia Commons, 22.05.2015. CC0 1.0. URL: https://commons.wikimedia.org/wiki/File:Electricity_meter.JPG (дата звернення: 05.12.2026).",
"15. JetBrains. Kotlin documentation. URL: https://kotlinlang.org/docs/home.html (дата звернення: 05.12.2026).",
"16. FastAPI. First Steps. URL: https://fastapi.tiangolo.com/tutorial/first-steps/ (дата звернення: 05.12.2026)."
]
doc=Document();section=doc.sections[0]
section.page_width=Mm(210);section.page_height=Mm(297)
section.top_margin=section.bottom_margin=section.left_margin=Mm(25);section.right_margin=Mm(10)
section.footer_distance=Mm(12)
for name in ['Normal','Title','Heading 1','Heading 2','Heading 3','Caption']:
    style=doc.styles[name];style.font.name='Times New Roman';style.font.size=Pt(14);style.font.color.rgb=RGBColor(0,0,0)
    style.paragraph_format.space_before=Pt(0);style.paragraph_format.space_after=Pt(0)
    style.paragraph_format.line_spacing=1.5
    style.element.get_or_add_rPr().append(OxmlElement('w:lang'))
    style.element.rPr[-1].set(qn('w:val'),'uk-UA')
    fonts=style.element.get_or_add_rPr().get_or_add_rFonts()
    for key in list(fonts.attrib):
        if key.endswith('Theme'):del fonts.attrib[key]
    for key in ['ascii','hAnsi','eastAsia','cs']:fonts.set(qn('w:'+key),'Times New Roman')
normal=doc.styles['Normal'];normal.paragraph_format.first_line_indent=Mm(12.5)
normal.paragraph_format.alignment=WD_ALIGN_PARAGRAPH.JUSTIFY
doc.styles['Heading 1'].paragraph_format.first_line_indent=Mm(0)
doc.styles['Heading 1'].paragraph_format.alignment=WD_ALIGN_PARAGRAPH.CENTER
doc.styles['Heading 1'].font.bold=True
for name in ['Heading 2','Heading 3']:
    doc.styles[name].paragraph_format.first_line_indent=Mm(12.5)
    doc.styles[name].paragraph_format.alignment=WD_ALIGN_PARAGRAPH.LEFT
    doc.styles[name].font.bold=True
for name in ['Heading 1','Heading 2','Heading 3']:
    doc.styles[name].paragraph_format.keep_with_next=True
    doc.styles[name].paragraph_format.space_after=Pt(14)

pending_break=False
def apply_break(value):
    global pending_break
    if pending_break:value.paragraph_format.page_break_before=True;pending_break=False
def p(text='',align=None,size=None,bold=False):
    value=doc.add_paragraph(text)
    apply_break(value)
    if align is not None:value.alignment=align;value.paragraph_format.first_line_indent=Mm(0)
    for r in value.runs:
        if size:r.font.size=Pt(size)
        r.bold=bold
    return value
def title(text):
    level = 3 if re.match(r'^\d+\.\d+\.\d+\s',text) else 2 if re.match(r'^\d+\.\d+\s',text) or text=='Завдання та межі розробки' else 1
    apply_break(doc.add_paragraph(text,f'Heading {level}'))
def br():
    global pending_break
    pending_break=True
def picture(path,height,caption):
    item=doc.add_paragraph();item.alignment=WD_ALIGN_PARAGRAPH.CENTER;item.paragraph_format.first_line_indent=Mm(0);item.paragraph_format.line_spacing=1
    image=Image.open(path);width=height*image.width/image.height
    if width>173:height=173*image.height/image.width
    item.add_run().add_picture(str(path),height=Mm(height))
    item.paragraph_format.keep_with_next=True
    cap=p(caption,WD_ALIGN_PARAGRAPH.CENTER,12);cap.paragraph_format.line_spacing=1.1;cap.paragraph_format.space_after=Pt(10)
def code_image(spec,index):
    lines=(root/spec['file']).read_text(encoding='utf-8-sig').splitlines()[spec['start']-1:spec['end']]
    font=ImageFont.truetype('C:/Windows/Fonts/consola.ttf',22)
    wrapped=[]
    for n,line in enumerate(lines,spec['start']):
        parts=textwrap.wrap(line,width=95,replace_whitespace=False,drop_whitespace=False) or ['']
        wrapped.append(f'{n:>3}  '+parts[0]);wrapped.extend('     '+part for part in parts[1:])
    img=Image.new('RGB',(1400,36+len(wrapped)*29),'white');draw=ImageDraw.Draw(img)
    for i,line in enumerate(wrapped):draw.text((18,18+i*29),line,font=font,fill='#142830')
    target=build/f'code-{index}.png';img.save(target);return target

# Title: the requested project URL follows the student's name immediately.
for text in ['МІНІСТЕРСТВО ОСВІТИ І НАУКИ УКРАЇНИ','НАЦІОНАЛЬНИЙ ТЕХНІЧНИЙ УНІВЕРСИТЕТ УКРАЇНИ','«КИЇВСЬКИЙ ПОЛІТЕХНІЧНИЙ ІНСТИТУТ ІМЕНІ ІГОРЯ СІКОРСЬКОГО»']:
    p(text,WD_ALIGN_PARAGRAPH.CENTER,14)
p('Навчально-науковий інститут атомної та теплової енергетики',WD_ALIGN_PARAGRAPH.CENTER,14)
p('Кафедра інженерії програмного забезпечення в енергетиці',WD_ALIGN_PARAGRAPH.CENTER,14)
p();p('РОЗРАХУНКОВО-ГРАФІЧНА РОБОТА',WD_ALIGN_PARAGRAPH.CENTER,16,True)
p('з дисципліни «Розробка програмного забезпечення мобільних пристроїв»',WD_ALIGN_PARAGRAPH.CENTER)
p('Система прогнозування споживання електроенергії',WD_ALIGN_PARAGRAPH.CENTER,16,True)
p('EnergyForecast. Індивідуальний варіант №1',WD_ALIGN_PARAGRAPH.CENTER)
p('Спеціальність 121 «Інженерія програмного забезпечення»',WD_ALIGN_PARAGRAPH.CENTER)
p();p('Виконала студентка 4 курсу заочної форми навчання',WD_ALIGN_PARAGRAPH.RIGHT)
p('групи ТВ-з31',WD_ALIGN_PARAGRAPH.RIGHT)
p('Вахрушева Христина Костянтинівна',WD_ALIGN_PARAGRAPH.RIGHT)
url='https://github.com/Christ1naa/RPZMP/tree/feature/rgr/RGR'
line=p('',WD_ALIGN_PARAGRAPH.RIGHT,10)
link=OxmlElement('w:hyperlink');link.set(qn('r:id'),line.part.relate_to(url,'http://schemas.openxmlformats.org/officeDocument/2006/relationships/hyperlink',is_external=True))
r=OxmlElement('w:r');rp=OxmlElement('w:rPr');sz=OxmlElement('w:sz');sz.set(qn('w:val'),'20');rp.append(sz);r.append(rp);t=OxmlElement('w:t');t.text=url;r.append(t);link.append(r);line._p.append(link)
p('Перевірив: Недашківський Олексій Леонідович',WD_ALIGN_PARAGRAPH.RIGHT)
p();p('Київ - 2026',WD_ALIGN_PARAGRAPH.CENTER)
br();title('ЗАВДАННЯ НА РГР')
p('Проєкт завдання. Потребує погодження викладача.',WD_ALIGN_PARAGRAPH.CENTER,14,True)
for text in ['Студентка: Вахрушева Христина Костянтинівна, група ТВ-з31.','Тема: «Система прогнозування споживання електроенергії». Застосунок EnergyForecast. Варіант №1.','Мета: розробити Android-застосунок з узгодженим обліком об’єктів і добових витрат, прогнозом, аналітикою та звітністю.','Вихідні дані: добове споживання у кВт·год; назви, типи та адреси об’єктів; навчальний REST API; супровідні фото й документи.','Зміст роботи: аналіз предметної галузі; проєктування MVVM та Room; реалізація п’яти проєктних модулів; Compose UI; тестування; пояснювальна записка та презентація.','Технічні вимоги: Kotlin 1.9+, minSdk24, targetSdk34, MVVM, StateFlow, Flow, Room, Retrofit, Navigation Compose, JUnit, Version Catalogs.','Комплект: Android-проєкт, локальний FastAPI, DOCX/PDF записка, PPTX/PDF презентація, діаграми, актуальні результати перевірок.','Термін подання за наданим завданням: 06.12.2026.','Окремого офіційного бланка та затвердженого переліку п’яти завдань у доступних матеріалах не виявлено. Цей аркуш не засвідчує затвердження теми або підписання завдання.']:
    p(text)
p();p();p('Погодження викладача: ______________________________')
p('Дата: ____________________')
br();title('ЗМІСТ')
mapping=json.loads((build/'page-map.json').read_text()) if (build/'page-map.json').exists() else {}
contents=[('Вступ',4),('1 Аналіз предметної галузі',6),('2 Проєктування архітектури',10),('3 Реалізація п’яти модулів',15),('4 Тестування застосунку',25),('Висновки',28),('Список використаних джерел',29),('Додаток А. Лістинг основних класів',31),('Додаток Б. Скриншоти екранів',0),('Додаток В. Результати перевірок',0)]
for name,number in contents:
    p(f'{name}    {mapping.get(name,number) or "див. додатки"}',WD_ALIGN_PARAGRAPH.LEFT)
p('Основну частину присвячено фактичній реалізації RGR. Додатки містять повні лістинги й нові скриншоти та не входять до встановленого обсягу основної частини.')

# A new section makes the preliminary pages unnumbered without restarting counting.
section=doc.add_section(WD_SECTION_START.NEW_PAGE)
section.footer.is_linked_to_previous=False
footer=section.footer.paragraphs[0];footer.alignment=WD_ALIGN_PARAGRAPH.RIGHT
field=OxmlElement('w:fldSimple');field.set(qn('w:instr'),'PAGE');footer._p.append(field)

for index,page in enumerate(pages):
    if index:br()
    title(page['title'])
    for text in page.get('paragraphs',[]):
        if text.startswith('Використано формулу Ê'):
            p('Ê(h) = (ΣEᵢ / n) · h / 24                         (3.1)',WD_ALIGN_PARAGRAPH.CENTER)
            p('де Eᵢ — добове споживання у кВт·год; n — кількість наявних днів; h — горизонт у годинах.')
            p('Для 20 і 30 кВт·год середнє становить 25 кВт·год/добу, а прогноз на сім діб — 175 кВт·год. Це перевірка формули (3.1), а не оцінка похибки для реального об’єкта.')
        elif re.match(r'^\d+\.\d+\s',text):title(text)
        else:p(text)
    if 'code' in page:
        image=code_image(page['code'],index)
        picture(image,Image.open(image).height/Image.open(image).width*170,page['caption'])
        p('Джерело: '+page['code']['file']+f", рядки {page['code']['start']}–{page['code']['end']}.",WD_ALIGN_PARAGRAPH.LEFT,10)
    if 'image' in page:picture(docs/page['image'],page.get('imageHeight',130),page['caption'])
    if 'table' in page:
        spec=page['table'];cap=p(spec['caption'],size=12)
        cap.alignment=WD_ALIGN_PARAGRAPH.LEFT
        cap.paragraph_format.space_before=Pt(21)
        cap.paragraph_format.keep_with_next=True
        table=doc.add_table(rows=1,cols=len(spec['headers']));table.style='Table Grid'
        for cell,text in zip(table.rows[0].cells,spec['headers']):cell.text=text
        for row in spec['rows']:
            for cell,text in zip(table.add_row().cells,row):cell.text=text
        for row in table.rows:
            pr=row._tr.get_or_add_trPr();pr.append(OxmlElement('w:cantSplit'))
            for cell in row.cells:
                for para in cell.paragraphs:
                    para.paragraph_format.first_line_indent=Mm(0);para.paragraph_format.line_spacing=1.05
                    for run in para.runs:run.font.size=Pt(12);run.bold=False
        gap=p('');gap.paragraph_format.line_spacing=1.5;gap.paragraph_format.space_after=Pt(0)
        for run in gap.runs:run.font.size=Pt(21)
    for text in page.get('after',[]):p(text)
for offset in (0,8):
    br();title('СПИСОК ВИКОРИСТАНИХ ДЖЕРЕЛ' if offset==0 else 'Список використаних джерел (продовження)')
    for source in sources[offset:offset+8]:
        para=p(source);para.paragraph_format.line_spacing=1.2;para.paragraph_format.space_after=Pt(8)
        for run in para.runs:run.font.size=Pt(12)

br();title('ДОДАТОК А');p('Повний лістинг основних класів',WD_ALIGN_PARAGRAPH.CENTER,14,True)
p('Наведено фактичні Kotlin-файли основного набору app/src/main/java. Перенесення рядків у цьому додатку є лише типографічним. Авторитетні вихідні файли розташовані у проєкті RGR.')
for path in sorted((root/'app/src/main/java').rglob('*.kt')):
    lines=[]
    for line in path.read_text(encoding='utf-8-sig').splitlines():
        lines.extend(textwrap.wrap(line,width=90,replace_whitespace=False,drop_whitespace=False) or [''])
    count=max(1,math.ceil(len(lines)/58));chunk=math.ceil(len(lines)/count)
    for offset in range(0,len(lines),chunk):
        br();p(path.name+(' (продовження)' if offset else ''),WD_ALIGN_PARAGRAPH.LEFT,12,True)
        p(path.relative_to(root).as_posix(),WD_ALIGN_PARAGRAPH.LEFT,9)
        for line in lines[offset:offset+chunk]:
            para=p(line,WD_ALIGN_PARAGRAPH.LEFT,9)
            para.paragraph_format.line_spacing=1;para.paragraph_format.space_after=Pt(0);para.paragraph_format.widow_control=False
            for run in para.runs:run.font.name='Consolas'
br();title('ДОДАТОК Б');p('Скриншоти всіх основних екранів',WD_ALIGN_PARAGRAPH.CENTER,14,True)
p('Фактичні зображення нового EnergyForecast RGR з емулятора Pixel_6 API36. Навчальні записи й відкрите фото позначено в тексті. Скриншоти не є доказом фізичного тестування Samsung.')
labels=['Каталог об’єктів','Деталі об’єкта','Введення показників','Прогноз споживання','Аналітичний графік','Супровідні документи','Перегляд фото лічильника','Перегляд аналітичного PDF']
for index,path in enumerate(sorted((docs/'evidence/screenshots').glob('*.png')),1):
    br();title(f'Екран Б.{index}')
    picture(path,205,f'Рисунок Б.{index} - {labels[index-1]}')
br();title('ДОДАТОК В');p('Фактичні результати перевірок',WD_ALIGN_PARAGRAPH.CENTER,14,True)
for text in ['JVM: 26 тестів, 0 failures. Android: 13 тестів на API36, 0 failures. FastAPI: 4 тести, 0 failures.','Debug APK та androidTest APK зібрано. Lint: 0 errors, 17 warnings. Повні журнали, XML та HTML розташовані в docs/evidence.','Android-сценарії: ApiUiTest (1), AppScenarioTest (1), DocumentsTest (3), LiveApiTest (1), RepositoryTest (7).','Докази прив’язані до RGR, а не до попередніх практичних робіт. Перед відтворенням перевірок слід запустити FastAPI; UI-сценарії створюють навчальні об’єкти та потребують чистої тестової БД.','Межі: API24/34 не запускалися окремо, фізичний пристрій не підключався, системні SAF-діалоги не пройдено наскрізним UI-тестом. Погодження завдання викладачем і остаточне оцінювання не замінюються результатами тестів.']:
    p(text)
doc.save(docs/'RGR_Report.docx')
(build/'sources.json').write_text(json.dumps(sources,ensure_ascii=False,indent=2),encoding='utf-8')
print('Created',docs/'RGR_Report.docx','body model pages',len(pages))
