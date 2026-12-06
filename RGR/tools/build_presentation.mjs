import fs from 'node:fs/promises';
import path from 'node:path';
import {fileURLToPath,pathToFileURL} from 'node:url';
const runtime='C:/Users/tinav/.cache/codex-runtimes/codex-primary-runtime/dependencies';
const skill='C:/Users/tinav/.codex/plugins/cache/openai-primary-runtime/presentations/26.1201.11735/skills/presentations';
const {Presentation,PresentationFile}=await import(pathToFileURL(runtime+'/node/node_modules/@oai/artifact-tool/dist/artifact_tool.mjs'));
const {defineLayoutSlot,fillLayoutSlot,addSlideNumber}=await import(pathToFileURL(skill+'/container_tools/native_layout_slots.mjs'));
const {makeSpeakerNotesParagraphs,finalizePresentation}=await import(pathToFileURL(skill+'/container_tools/artifact_tool_utils.mjs'));
const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'..');
const build=path.join(root,'.presentation-work');await fs.mkdir(build,{recursive:true});
const p=Presentation.create({slideSize:{width:1280,height:720}});
const ink='#1C283A',teal='#14686E',muted='#526677',pale='#F0F7F7';
const font='Arial';
const master=p.masters.add('EnergyForecast body');
addSlideNumber(master,{position:{left:1190,top:672,width:45,height:25},style:{fontFamily:font,fontSize:'10pt',color:muted}});
const layout=p.layouts.add('EnergyForecast content');layout.setParentLayoutId(master.id);
const slot=defineLayoutSlot(layout,{name:'Title',type:'title',index:0,position:{left:60,top:40,width:1160,height:70},style:{fontFamily:font,fontSize:'32pt',bold:true,color:ink,insets:0}});
function text(s,name,value,x,y,w,h,size=22,color=ink,bold=false){
  const shape=s.shapes.add({name,geometry:'textbox',position:{left:x,top:y,width:w,height:h},fill:'none',line:{style:'solid',fill:'none',width:0}});
  shape.text=value;shape.text.style={fontFamily:font,fontSize:`${size}pt`,color,bold,insets:0,wrap:'word',verticalAlignment:'top'};return shape;
}
function box(s,name,value,x,y,w,h){const shape=s.shapes.add({name,geometry:'rect',position:{left:x,top:y,width:w,height:h},fill:pale,line:{style:'solid',fill:teal,width:1}});shape.text=value;shape.text.style={fontFamily:font,fontSize:'19pt',color:ink,insets:15,verticalAlignment:'middle',alignment:'center'};return shape;}
function connect(s,a,b){s.shapes.connect(a,b,{kind:'straight',fromSide:'right',toSide:'left',line:{style:'solid',fill:teal,width:2},tail:{type:'triangle',width:'med',length:'med'}});}
async function image(s,file,x,y,w,h,fit='contain'){const bytes=await fs.readFile(path.join(root,file));s.images.add({blob:bytes.buffer.slice(bytes.byteOffset,bytes.byteOffset+bytes.byteLength),contentType:file.endsWith('.jpg')?'image/jpeg':'image/png',alt:file,fit,position:{left:x,top:y,width:w,height:h}});}
function notes(s,cues,sources=[]){s.speakerNotes.text=makeSpeakerNotesParagraphs({cues,sources});}
function slide(title,cues,sources=[]){const s=p.slides.add({layoutId:layout.id});s.background.fill='#FFFFFF';fillLayoutSlot(s,slot,title);notes(s,cues,sources);return s;}
function body(s,lines,x=60,y=155,w=1130,size=23,gap=95){lines.forEach((v,i)=>text(s,'Body '+i,v,x,y+i*gap,w,gap-12,size));}
function table(s,values,x,y,w,h,widths){const t=s.tables.add({rows:values.length,columns:values[0].length,left:x,top:y,width:w,height:h,values,columnWidths:widths});for(let r=0;r<values.length;r++)for(let c=0;c<values[0].length;c++){const cell=t.getCell(r,c);cell.fill=r===0?teal:r%2?'#F0F7F7':'#FFFFFF';cell.text.style={fontFamily:font,fontSize:'19pt',color:r===0?'#FFFFFF':ink,bold:r===0,insets:12};}t.borders.assign({style:'solid',fill:'#D6E3E4',width:1});return t;}

let s=p.slides.add();s.background.fill=ink;
await image(s,'demo/electricity-meter-cc0.jpg',680,0,600,720,'cover');
text(s,'Title','EnergyForecast',60,160,590,90,42,'#FFFFFF',true);
text(s,'Subtitle','Система прогнозування\nспоживання електроенергії',60,275,580,130,27,'#FFFFFF');
text(s,'Author','Вахрушева Христина Костянтинівна\nТВ-з31, варіант №1\nКПІ ім. Ігоря Сікорського',60,485,590,120,18,'#FFFFFF');
text(s,'Date','2026',60,645,400,30,16,'#D6E3E4');
notes(s,['Представляю Android-застосунок для добового обліку, прогнозу та звітності. Поясню, як єдина історія Room узгоджує всі сценарії.'],['Фото: Editor abcdef, Electricity meter.JPG, Wikimedia Commons, CC0. https://commons.wikimedia.org/wiki/File:Electricity_meter.JPG']);

s=slide('Мета та користувацький сценарій',['Почати з об’єкта й показників. Показати, що прогноз та PDF використовують ті самі збережені записи.']);
body(s,['Облік добового споживання одного або кількох об’єктів','Локальна історія, доступна без мережі','Пояснюваний прогноз і аналітичний PDF','Ручне введення, CSV/JSON та локальний REST API']);

s=slide('П’ять функціональних модулів',['Ці модулі є проєктним рішенням: методичка не містить окремого переліку п’яти завдань варіанта №1.'],['Методичка РГР, с.6–7; docs/requirements.md']);
table(s,[['Модуль','Результат для користувача'],['Об’єкти','Каталог, пошук, редагування'],['Дані','Введення, імпорт, API, історія Room'],['Прогноз','Горизонт і оцінка кВт·год'],['Аналітика','Графік та порівняння періодів'],['Документи','Фото, PDF/DOCX та аналітичний звіт']],60,150,1160,455,[310,850]);

s=slide('MVVM: основні класи та залежності',['UI надсилає подію ViewModel. Repository виконує операцію, Room Flow повертає новий стан. ForecastViewModel перераховує результат після зміни історії.'],['Android Developers, Guide to app architecture. https://developer.android.com/topic/architecture','Фактичні класи: EnergyViewModel, ForecastViewModel, DocumentsViewModel, RoomEnergyRepository']);
const b1=box(s,'Compose','EnergyApp\nCompose, Navigation',60,220,235,150),b2=box(s,'ViewModel','EnergyViewModel\nStateFlow\nsaveObject(), sync()',365,220,235,150),b3=box(s,'Repository','RoomEnergyRepository\nimportReadings()\nRoom transaction',670,220,235,150),b4=box(s,'Room','EnergyDatabase\nEnergyDao\nFlow',975,220,235,150);for(const shape of [b1,b2,b3,b4])shape.text.fontSize=17.5*96/72;b3.text.fontSize=13*96/72;connect(s,b1,b2);connect(s,b2,b3);connect(s,b3,b4);
text(s,'Flow explanation','ForecastViewModel поєднує історію та горизонт\nDocumentsViewModel керує файлами й PDF',60,440,1160,130,24);

s=slide('Модель даних Room',['UUID залишається сталим під час перейменування. Складений ключ забороняє два значення за ту саму дату. Вкладення зберігаються у приватних файлах, а не в окремій таблиці Room.'],['app/schemas/ua.kpi.energyforecast.rgr.data.EnergyDatabase/1.json']);
const o=box(s,'objects','objects\nPK id: UUID\nUK name\ntype, address',60,180,430,270),r=box(s,'readings','readings\nPK, FK objectId\nPK date\nkwh',750,180,430,270);connect(s,o,r);text(s,'Cardinality','1 : N',545,245,130,50,24,teal,true);text(s,'Stable identity','Фото й документи також пов’язані зі стабільним UUID об’єкта',60,520,1160,90,24);

s=slide('Каталог та деталі об’єкта',['Продемонструвати створення об’єкта, фільтр типу й пошук. Перейменування не змінює належності показників.'],['Новий скриншот RGR, AppScenarioTest, API36']);
await image(s,'docs/evidence/screenshots/02-object.png',70,130,350,525);
body(s,['Назва, тип та адреса','Пошук і сортування каталогу','Один UUID для історії й вкладень','Переходи до чотирьох сценаріїв'],490,170,690,23,105);

s=slide('Дані API зберігаються у Room',['ApiUiTest двічі натиснув кнопку синхронізації. Перший запит додав 14 записів, повторний не створив дублікатів. Симуляція явно позначена.'],['ApiUiTest, LiveApiTest; server/main.py; docs/evidence/android-junit']);
const a=box(s,'FastAPI','FastAPI\nsimulated: true',60,190,290,130),v=box(s,'Validation','Retrofit\nперевірка відповіді',490,190,290,130),d=box(s,'Transaction','Room transaction\nзбереження',920,190,290,130);connect(s,a,v);connect(s,v,d);
text(s,'First sync','14 записів',60,400,500,90,38,teal,true);text(s,'Repeat sync','0 дублікатів',670,400,500,90,38,teal,true);
text(s,'Conflict rule','Конфлікт скасовує пакет. Збережена історія залишається доступною',60,540,1140,90,23);

s=slide('Прогноз за фактичною історією',['За 20 і 30 кВт·год середнє дорівнює 25. На 7 діб результат становить 175. Пропущені дні не підміняються нулями. Точність на реальній вибірці не встановлена.'],['DailyEnergyForecastTest, ForecastViewModelTest, AppScenarioTest']);
await image(s,'docs/evidence/screenshots/04-forecast.png',60,130,350,525);
text(s,'Formula','Ê = середнє добове × кількість діб',480,180,720,100,27,teal,true);
body(s,['20 і 30 кВт·год у Room','25 кВт·год/добу в середньому','175 кВт·год на 7 діб','Щонайменше два спостереження'],480,315,720,23,75);

s=slide('Аналітика та інтерактивний графік',['Показати підказку точного значення. Пояснити різницю між відсутнім днем і нульовим споживанням.'],['ReadingFilterTest, AppScenarioTest; новий скриншот RGR']);
await image(s,'docs/evidence/screenshots/05-analytics.png',60,130,350,525);
body(s,['Вибір календарного періоду','Сума, середнє й кількість днів','Порівняння об’єктів та періодів','Графік із текстовою підказкою'],480,175,720,23,105);

s=slide('Супровідні матеріали та PDF-звіт',['Фото має відкриту ліцензію і використовується як навчальна ілюстрація. PDF формується за збереженими значеннями Room, містить таблицю та підсумки.'],['DocumentsTest, AppScenarioTest; фото Editor abcdef, CC0']);
await image(s,'docs/evidence/screenshots/07-meter-photo.png',55,130,330,500);
await image(s,'docs/evidence/screenshots/08-pdf-preview.png',420,130,330,500);
text(s,'Documents list','Фото, PDF, DOCX\n\nПерегляд, перейменування, експорт і видалення\n\nPDF із таблицею, графіком та підсумками',815,180,390,400,22);

s=slide('Фактичні результати тестування',['Числа стосуються лише нового RGR. У Android-набір входять Room, реальний FastAPI, Compose та файли. API24/34 не запускалися окремими емуляторами.'],['docs/evidence: JVM XML/HTML, Android JUnit XML/HTML, server-tests.xml, lint-results-debug']);
table(s,[['Перевірка','Результат'],['JVM, алгоритми й ViewModel','26 успішних тестів'],['Android, API36','13 успішних сценаріїв'],['FastAPI','4 успішні тести'],['Lint','0 помилок, 24 попередження'],['Debug APK та androidTest APK','Збірка успішна']],60,150,1160,455,[700,460]);

s=slide('Послідовність демонстрації',['Виконати короткий сценарій, пояснюючи джерело кожного значення. Для API заздалегідь запустити FastAPI.']);
body(s,['1. Створити об’єкт і додати два добові значення','2. Відкрити прогноз на сім діб та графік','3. Отримати позначені демодані локального API','4. Переглянути тематичне фото й сформувати PDF'],60,155,1160,24,112);

s=slide('Межі реалізації та перевірки',['Відокремити обмеження моделі від дефектів. Погодження завдання і захист належать викладачу. Не заявляти перевірку на фізичному телефоні.']);
body(s,['Прогноз припускає сталий середній режим','API повертає симульовані дані','API24/34 і фізичний Samsung окремо не перевірено','SAF-діалоги не охоплено наскрізним UI-тестом'],60,155,1160,23,105);

s=slide('Результати та розвиток',['Підсумувати роль Room як спільної основи. Наступний крок для прогнозу — незалежна реальна історія та оцінювання похибки.']);
body(s,['П’ять модулів працюють з узгодженою історією','MVVM, Room, Retrofit, Flow та Navigation інтегровано','Повторно використано релевантне ядро PW06','Розвиток: реальні дані й оцінювання похибки'],60,155,1160,23,105);

const candidate=path.join(build,'candidate.pptx');await (await PresentationFile.exportPptx(p)).save(candidate);
if(!process.argv.includes('--finalize-only')) for(let i=0;i<p.slides.items.length;i++){
  const rendered=await p.export({slide:p.slides.items[i],format:'png',scale:1});
  await fs.writeFile(path.join(build,`slide-${String(i+1).padStart(2,'0')}.png`),new Uint8Array(await rendered.arrayBuffer()));
}
const outputDir=path.join(root,'.presentation-output');await fs.mkdir(outputDir,{recursive:true});
const out=path.join(outputDir,`RGR_Presentation-${Date.now()}.pptx`);
await finalizePresentation({workspaceDir:root,candidatePath:candidate,finalPath:out,
  pythonExecutable:runtime+'/python/python.exe',integrityValidatorPath:skill+'/container_tools/inspect_presentation_package_integrity.py',
  layoutValidatorPath:skill+'/container_tools/inspect_presentation_layout_geometry.py',
  layoutArgs:['--expected-slide-size-emu','12192000,6858000','--validate-bullet-geometry','--require-native-table-slide','3','--require-native-table-slide','11'],
  explicitTotalSlideCount:14,requiredNativeTableOwnerSlides:[3,11],fontPolicy:{basis:'design',families:[font]},
  verifyArtifactToolImport:true,receiptPath:path.join(build,path.basename(out)+'.validation.json')});
await fs.copyFile(out,path.join(root,'docs/RGR_Presentation.pptx'));
console.log('Created',path.join(root,'docs/RGR_Presentation.pptx'));
