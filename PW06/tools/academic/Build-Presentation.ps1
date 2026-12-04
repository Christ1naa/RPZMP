param([string]$Root='C:\Projects\RPZMP\tmp\pw06-isolated\PW06')
$ErrorActionPreference='Stop';$out=Join-Path $Root 'docs';$qa='C:\Projects\PW06-stage5-evidence-20261202\qa';$m=Get-Content 'C:\Projects\PW06-stage5-evidence-20261202\build\report-model.json' -Raw -Encoding UTF8|ConvertFrom-Json
$ppt=New-Object -ComObject PowerPoint.Application;$deck=$ppt.Presentations.Add(0);$deck.PageSetup.SlideWidth=960;$deck.PageSetup.SlideHeight=540
$blue=11360545;$ink=3822116;$gray=6579300;$slideNotes=@();$shapeAudit=@()
function Txt($s,[string]$text,[double]$x,[double]$y,[double]$w,[double]$h,[double]$size=21,[bool]$bold=$false,[int]$color=3822116){$a=$s.Shapes.AddTextbox(1,$x,$y,$w,$h);$a.TextFrame.MarginLeft=0;$a.TextFrame.MarginRight=0;$a.TextFrame.MarginTop=0;$a.TextFrame.MarginBottom=0;$a.TextFrame.WordWrap=-1;$a.TextFrame.TextRange.Text=$text;$a.TextFrame.TextRange.Font.Name='Arial';$a.TextFrame.TextRange.Font.Size=$size;$a.TextFrame.TextRange.Font.Bold=if($bold){-1}else{0};$a.TextFrame.TextRange.Font.Color.RGB=$color;$a.TextFrame.TextRange.ParagraphFormat.SpaceAfter=9;return $a}
function New-Slide([string]$title,[string]$notes){$s=$deck.Slides.Add($deck.Slides.Count+1,12);$s.FollowMasterBackground=0;$s.Background.Fill.ForeColor.RGB=16777215;[void](Txt $s $title 45 26 875 65 32 $true $blue);[void](Txt $s ([string]$s.SlideIndex) 900 509 35 20 12 $false $gray);$s.NotesPage.Shapes.Placeholders.Item(2).TextFrame.TextRange.Text=$notes;return $s}
function Photo($s,[int]$n,[double]$x,[double]$y=110,[double]$height=365){$row=$m.images|Where-Object { [IO.Path]::GetFileName($_.file).StartsWith(('{0:00}-' -f $n))}|Select-Object -First 1;if(!$row){$orig=Get-ChildItem 'C:\Projects\PW06-stage4-evidence-20261201\physical\screenshots' -Filter ('{0:00}-*.png' -f $n)|Select-Object -First 1;$file=$orig.FullName}else{$file=$row.path};$file=([string]$file).Replace('/','\');if(!(Test-Path -LiteralPath $file)){throw "Missing image $file"};Write-Host "Image $n $file";$shape=$s.Shapes.AddPicture($file,0,-1,$x,$y,-1,-1);$shape.LockAspectRatio=-1;$shape.Height=$height;$shape.AlternativeText='Оригінальний скриншот Galaxy A54 '+[IO.Path]::GetFileName($file);return $shape}
function Pic($s,[string]$file,[double]$x,[double]$y,[double]$w,[double]$h){$file=$file.Replace('/','\');$a=$s.Shapes.AddPicture($file,0,-1,$x,$y,-1,-1);$a.LockAspectRatio=-1;if($w -gt 0){$a.Width=$w}else{$a.Height=$h};return $a}
function Rows($s,$headers,$data,[double]$x,[double]$y,[double]$w,[double]$rowHeight=45,[double]$font=19){$sh=$s.Shapes.AddTable($data.Count+1,$headers.Count,$x,$y,$w,$rowHeight*($data.Count+1));$t=$sh.Table;for($r=1;$r -le $data.Count+1;$r++){for($c=1;$c -le $headers.Count;$c++){$cell=$t.Cell($r,$c);$cell.Shape.TextFrame.MarginLeft=8;$cell.Shape.TextFrame.MarginRight=6;$cell.Shape.TextFrame.MarginTop=5;$cell.Shape.TextFrame.MarginBottom=4;$tr=$cell.Shape.TextFrame.TextRange;$tr.Text=if($r -eq 1){[string]$headers[$c-1]}else{[string]$data[$r-2][$c-1]};$tr.Font.Name='Arial';$tr.Font.Size=$font;$tr.Font.Color.RGB=$ink;$tr.Font.Bold=if($r -eq 1){-1}else{0};$cell.Shape.Fill.ForeColor.RGB=if($r -eq 1){15132390}else{16777215};foreach($border in 1,2,3,4){$cell.Borders.Item($border).ForeColor.RGB=14277081;$cell.Borders.Item($border).Weight=0.5}}};return $sh}
try{
$s=New-Slide 'EnergyForecast' 'Практична робота №6, заняття21–27, варіант1. Представити задачу обліку та навчального прогнозу. Авторка: Вахрушева Христина Костянтинівна, ТВ-з31. Джерело e128; остаточне приймання не проголошується.'
[void](Txt $s 'Система прогнозування споживання електроенергії' 48 118 850 100 29 $true)
[void](Txt $s "Практична робота №6 · Заняття 21–27 · Варіант №1`rКПІ ім. Ігоря Сікорського" 48 245 850 70 21)
[void](Txt $s "Вахрушева Христина Костянтинівна · ТВ-з31`rВикладач: Недашківський Олексій Леонідович" 48 360 850 70 20)
[void](Txt $s 'Грудень 2026' 48 465 850 30 18 $false $gray)
$s=New-Slide 'Архітектура та технології' 'Один Activity-scoped ReadingsViewModel є джерелом історії для прогнозу, вкладень і PDF. Domain перевіряє моделі й формули, data працює з Android API. Сенсори телефона не є показниками електроенергії. Джерела: MainActivity.kt, ReadingsViewModel.kt, ForecastViewModel.kt.'
[void](Txt $s 'Kotlin · Compose · ViewModel · StateFlow · Coroutines' 48 104 860 42 23)
$labels=@("Compose UI`rВведення, графіки, документи", "ViewModel / StateFlow`rЗнімок стану та фонові дії", "Data / Android API`rJSON, CSV, SAF, PDF")
for($i=0;$i -lt 3;$i++){$a=$s.Shapes.AddShape(1,48+$i*305,192,258,130);$a.Fill.ForeColor.RGB=16777215;$a.Line.ForeColor.RGB=14277081;$a.TextFrame.TextRange.Text=$labels[$i];$a.TextFrame.TextRange.Font.Name='Arial';$a.TextFrame.TextRange.Font.Size=21;$a.TextFrame.TextRange.Font.Color.RGB=$ink;$a.TextFrame.MarginLeft=12;$a.TextFrame.MarginTop=15;if($i -lt 2){$line=$s.Shapes.AddConnector(1,309+$i*305,257,347+$i*305,257);$line.Line.BeginArrowheadStyle=3;$line.Line.EndArrowheadStyle=3;$line.Line.ForeColor.RGB=$blue}}
[void](Txt $s 'Domain: EnergyReading → ReadingFilter → DailyEnergyForecast / EnergyReport' 48 365 860 80 22)
[void](Txt $s 'Сенсорні виміри та добові кВт·год — окремі потоки' 48 465 860 35 20 $true)
$s=New-Slide 'Прогноз за збереженими показниками' 'Середнє за спостережуваними днями одного обʼєкта масштабується на години/24. Потрібні≥2 різні дати. Пропуски не нулі, початок горизонту після останньої дати. Для35 записів КорпусуА827.5/35×7=165.5. Для A54Manual після30кВт·год: (12.5+17.5+30)/3×7=140. Source DailyEnergyForecast.kt; screenshot26 e128 physical.'
[void](Txt $s 'F(H) = (Σ Eᵢ / n) × H / 24' 48 120 600 60 29 $true)
[void](Txt $s "Один обʼєкт · щонайменше дві дати`rДобове середнє у кВт·год/добу`rГоризонт у годинах після останнього запису`rПропущені дні не прирівнюються до нуля" 48 210 590 180 22)
[void](Txt $s '12,5 + 17,5 + 30 → 140 кВт·год / 168 год' 48 421 600 55 23 $true)
[void](Photo $s 26 700 102 392)
$s=New-Slide '21 Анімовані сенсорні компоненти' 'Фізичні акселерометр/гіроскоп. Спільний updateTransition координат і кольорів; tween150мс. Нормування9.81м/с² і2рад/с, масштаб0.5–2. Z текстом; це не калібрований кут і не облік електроенергії. Джерела SensorVisuals.kt; оригінальний25сек запис physical/videos/01-real-sensor-motion.mp4, f545 sensor code unchanged; screenshots02 f545,30 e128.'
[void](Txt $s "Два вектори одночасно`rСпільна анімація координат і кольорів`rМасштаб та підсвічування`rРеальний рух — в оригінальному відео" 48 130 430 280 23)
[void](Photo $s 2 520);[void](Photo $s 30 730)
[void](Txt $s 'Акселерометр: м/с² · Гіроскоп: рад/с' 48 454 430 45 19)
$s=New-Slide '22 Локальні дані та інтерактивна аналітика' 'JSON авторитетний, CSV окремий явний внутрішній знімок; SAF експорт поточної вибірки. Валідація атомарна: конфлікт відхиляє весь імпорт.38records exported871.5kWh before later39record state.35КорпусАrecords827.5. Loaded chart first30of35 dates; hint25.60. Source ReadingFiles.kt/ReadingsViewModel.kt; screenshots05/09 f545, unchanged data code.'
[void](Txt $s "Ручне введення та постійний JSON`rВнутрішня CSV-копія й SAF-обмін`rПеревірка дат, чисел і конфліктів`rФільтр обʼєкта/періоду та точка графіка" 48 128 435 280 22)
[void](Txt $s 'Експорт: 38 записів, CSV ≡ JSON' 48 452 450 38 21 $true)
[void](Photo $s 5 520);[void](Photo $s 9 730)
$s=New-Slide '23 Галерея та виправлення EXIF' 'Реальна неперсональна камера-фотографія чашки. Початковий JPEG4080×3060orientation6. Downsample then AndroidX ExifInterface Matrix flip+rotation; all8orientations and corruptoptionalExif regressions. Original bytes unchanged. The photo is not an electricity meter. Screens13f545 failed,14e128 corrected, shown without digital reconstruction.'
[void](Txt $s "Приватна копія обʼєкта через SAF`rПерейменування, типи, сортування`rEXIF застосовується після зменшення`rОригінал фото не переписується" 48 128 435 280 22)
[void](Photo $s 13 520);[void](Photo $s 14 730)
[void](Txt $s 'До виправлення' 520 485 180 28 17 $true);[void](Txt $s 'Після виправлення' 730 485 200 28 17 $true)
$s=New-Slide '23 Перегляд документів' 'PDF поодинці через PdfRenderer з обмеженим Bitmap; DOCX – текстовий перегляд, не Word layout engine. Validate content and sizes≤20MiB; isolate damaged metadata and preserve healthy files. Photos JPEG/PNG, PDF/DOCX imported physically; WebP not repeated physically. Screens16/24 e128.'
[void](Txt $s "PDF — рендер однієї сторінки`rDOCX — перевірений текст із ZIP/XML`rЛокальна копія переживає процес`rНекоректний вміст відхиляється" 48 130 430 280 23)
[void](Photo $s 16 520);[void](Photo $s 24 730)
$s=New-Slide '24 Аналітичний PDF' 'Actual PDF on A54 standardRelease e128. КорпусА35rows827.5 mean23.643 peak27.2Nov3.3pages=summary+ceil35/30. Chart bars means grouped daily records; not sums per group. Async IO PdfDocument, temp then atomicmove. All3pages visually reviewed; export and reopen after process death. Image actualPDF page1 render, not reconstructed phone capture.'
[void](Txt $s "35 добових записів Корпусу А`rРазом: 827,5 кВт·год`rСереднє: 23,643 кВт·год/добу`rПік: 27,2 кВт·год за 03.11.2026" 48 125 510 190 24)
[void](Txt $s "3 сторінки: підсумок + таблиця`rПараметри від користувача`rАсинхронне збереження та перегляд" 48 345 510 120 22)
[void](Pic $s (Join-Path $out 'evidence\academic\analytical-pdf-page-1.png') 620 106 0 390)
$s=New-Slide '25 Тести та поточне покриття' 'JVM54unique executed per flavor108executions. Android29normal distinct:28pass full+1gallerytarget; twoEXIFnew.8retainedguarded Stage3 unchanged notification/sensor logic; not one uninterrupted37test pass. Current combined standardDebug allproductionclasses unionprobes, not sumXML. No new exclusions; historical guarded probes not mixed. Lines1725/1822 branches1284/1797 methods728/812 instructions29172/32578. Full rawsourcebinding49 files. Lint0error36warnings1hint perflavor.'
[void](Rows $s @('Набір','Результат') @(@('JVM standard','54 / 54'),@('JVM demo','54 / 54'),@('Android normal','29 різних'),@('Збережені special','8 різних')) 48 118 420 47 20)
[void](Rows $s @('Combined','Покриття') @(@('Рядки','94,68%'),@('Гілки','71,45%'),@('Методи','89,66%'),@('Інструкції','89,55%')) 500 118 410 47 20)
[void](Txt $s '29 normal = 28 проходжень + окрема регресія галереї' 48 380 860 45 21 $true)
[void](Txt $s "Не один безперервний набір · Обʼєднання probes без подвійного рахунку`rLint на flavor: 0 помилок · 36 розглянутих попереджень · 1 підказка" 48 438 860 65 18)
$s=New-Slide '26 Ресурси та теми' 'Process CPU = deltaProcessTime/(deltaUptime×cores)×100. Device RAM and battery APIs. IO every2s,60samplebound, WhileSubscribed0/0 cancels and clears sessionhistory; theme SharedPreferencesSYSTEMLIGHTDARK. Physical selected historicalmemorysample and actualtheme. Screens22/23 e128. Snapshot47,093KiBPSS and22/501janky notbenchmark.'
[void](Txt $s "CPU власного процесу`rПамʼять пристрою та батарея`rЗамір приблизно кожні 2 с`rІсторія до 60 точок`rСвітла / темна / системна тема" 48 130 430 300 23)
[void](Photo $s 22 520);[void](Photo $s 23 730)
$s=New-Slide '27 Підписаний оптимізований реліз' 'Sourcee128; signedstandardAPK1,394,298sha30e1ec826316fff9153691cac6cc68636b67f4793290045904ebd247de4efade;demo1,394,302sha4c01afddceb3a1921e00aa2f2bfe84748a8ac630c7a85b6cf64d9a21247daeb0;AAB3,445,364sha85751b61094d764c02e0f6e6d817833ccdf34bd1783297c3eb1ae110be4c9f96. APK v2 exact expected certificate; AAB jarsigner+bundletool+95signed0unsigned. R8/shrinking/mappings kept. Installed physical APK exacthashmatch. No signing secrets shown. Publicationnotperformed.'
[void](Rows $s @('Артефакт','Розмір','SHA-256 початок') @(@('standard APK','1 394 298 байтів','30e1ec826316'),@('demo APK','1 394 302 байти','4c01afddceb3'),@('standard AAB','3 445 364 байти','85751b61094d')) 48 120 860 52 21)
[void](Txt $s "R8 + resource shrinking · mapping збережено`rAPK v2 і AAB signatures перевірено · bundletool validate успішно`rminSdk 26 · target/compileSdk 37 · versionCode 1" 48 355 860 130 23)
$s=New-Slide 'Фізична перевірка та демонстрація' 'SamsungSM-A546B GalaxyA54Android16API36patch2026-10-05 physical optimizedstandard. AdditionalAPI36/37 emulator Stage3 debug/instrumentation, finaldemoAPI37launch.38originalphonecapturesavailable; selectedreport24. Original25.036s physicalsensorvideo f545unchangedsensormodule. Screens27forecastpersistence/35theme e128 notnewphysicaltest. Resources PSS47,093KiB jank22/501snapshot4.39% limited.'
[void](Txt $s "Galaxy A54 SM-A546B`rAndroid 16 / API 36`rПерезапуск: записи, прогноз, PDF, тема`rЕмулятори: API 36 та API 37" 48 122 440 250 24)
[void](Txt $s 'Оригінальне відео: фізичний рух, 25 с' 48 426 440 60 21 $true)
[void](Photo $s 27 520);[void](Photo $s 35 730)
$s=New-Slide 'Межі висновків' 'Do not upgradeSamsungphysical snoozeredelivery. Screenshot37showsSHOWN but recordedmachineobservationunverified; correlationrequiresStage6 independentaudit. ExtendedOEMidle/rebootnotcertified. API26–35broadcompatnotestablished, soundDNDpreserved. Forecastbaseline noMLnoaccuracy. Playownerfields and branchpublicURLpending. No advancedacceptance proclaimed.'
[void](Txt $s "Прогноз — навчальне середнє, без зовнішньої оцінки точності`rФізична Samsung snooze redelivery — непідтверджена`rТривала OEM idle/reboot-надійність не встановлена вичерпно`rСумісність обмежена перевіреними середовищами`rGoogle Play не опубліковано; GitHub URL ще перевіряється" 48 125 865 330 23)
$s=New-Slide 'Висновок і порядок показу' 'Conclude actual integrationlessons21–27. Show savedconsumptionfilterforecast thenattachmentsPDF thenrealsensorsresources; useauthenticvideo. Explain testscope/releasehash. ReadyindependentauditStage6; notsubmissionnotmaxgradeguarantee. PlannedGitURLnotyetpublished. Courseauthorstudent data fromuser.'
[void](Txt $s "Спільна історія поєднує CSV/JSON, графіки, прогноз і PDF`rФізична перевірка виявила та допомогла виправити EXIF-дефект`rДокази привʼязані до конкретного джерела" 48 125 865 170 24)
[void](Txt $s 'Показ: історія → прогноз → вкладення/PDF → сенсори й ресурси' 48 340 865 70 23 $true)
[void](Txt $s 'Наступний крок — незалежний фінальний аудит' 48 435 865 45 23)
[void](Txt $s $m.meta.repository 48 488 830 30 14 $false $gray)

 foreach($s in $deck.Slides){foreach($a in $s.Shapes){if($a.HasTextFrame -eq -1 -and $a.TextFrame.HasText -eq -1){$shapeAudit+=@{slide=$s.SlideIndex;text=$a.TextFrame.TextRange.Text;boxHeight=$a.Height;boundHeight=$a.TextFrame2.TextRange.BoundHeight;width=$a.Width;left=$a.Left;top=$a.Top}}}}
 $deck.SaveAs((Join-Path $out 'PW06_Presentation.pptx'),24)
 $deck.SaveAs((Join-Path $out 'PW06_Presentation.pdf'),32)
 New-Item -ItemType Directory "$qa\slides" -Force|Out-Null
 foreach($s in $deck.Slides){$s.Export(("$qa\slides\slide-{0:00}.png" -f $s.SlideIndex),'PNG',1600,900)}
 $shapeAudit|ConvertTo-Json -Depth 6|Set-Content "$qa\presentation-text-bounds.json" -Encoding utf8
 @{slides=$deck.Slides.Count;renderer='PowerPoint16 native PDF and PNG';pptx=Join-Path $out 'PW06_Presentation.pptx';pdf=Join-Path $out 'PW06_Presentation.pdf'}|ConvertTo-Json|Set-Content 'C:\Projects\PW06-stage5-evidence-20261202\build\presentation-export.json' -Encoding utf8
 Write-Output "PRESENTATION_EXPORTED slides=$($deck.Slides.Count)"
} finally{$deck.Close();$ppt.Quit();[void][Runtime.InteropServices.Marshal]::FinalReleaseComObject($deck);[void][Runtime.InteropServices.Marshal]::FinalReleaseComObject($ppt)}
