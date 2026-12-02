# Stage 4 original physical screenshots

External root: `C:\Projects\PW06-stage4-evidence-20261201`. All PNG captures are original and unedited; exact source and hashes are per row. Screenshot13 records the EXIF defect;14 verifies correction. Screenshots36–37 show an unverified snooze-redelivery observation, not a passing delivery. Screenshot38 verifies terminal cleanup on2026-12-02. Early f545 sensor evidence remains valid: the sensor implementation did not change.

| File | Lesson | Ukrainian caption | Source | SHA-256 |
|---|---|---|---|---|
| 01-live-sensor-vectors.png | 21 | Одночасні живі вектори акселерометра та гіроскопа на Galaxy A54. | f545b1c | 4443723a1ca6f1e01f7866812be8e12afcb524030b429aa575d4ae9aa2d948d0 |
| 02-simultaneous-vector-indicator.png | 21 | Живі компоненти та спільний анімований індикатор двох сенсорів. | f545b1c | ef358d819e5febab3f6669d2eed3504edf25c28e9de98c06331724b5ccfcee3e |
| 03-vectors-during-physical-motion.png | 21 | Вектори реальних датчиків під час нахилу та обертання телефона. | f545b1c | c8f10562235f2828c89d15cd1aa4e3ee5fab6c6287c977409fbbf7fcc77f5b93 |
| 04-manual-reading-persisted.png | 22 | Ручне введення добового споживання та збереження показників. | f545b1c | 08aae249d23f007a69cf147db4ce9d62128bd908c1d78e00a70fe23905af606c |
| 05-csv-import-completed.png | 22 | Імпорт реального CSV через системний вибір документа зі збереженням ручних показників. | f545b1c | 4f4a65b5de2202c33bc3c1cd1eb262e34ab522c555d3014274fde12a5b3afdb5 |
| 06-json-import-completed.png | 22 | Імпорт JSON другого об’єкта через Android DocumentsUI. | f545b1c | 64fc0046aad089b8d5b9f5c95372662e1e4cc4e029ad1ce1b055d774612048ae |
| 07-conflicting-import-rejected.png | 22 | Конфліктний CSV відхилено без заміни збережених показників. | f545b1c | ee6ac9adef0f528ddb54cc243b2685aa55c7bc4a9ac202d759a28a22acab863d |
| 08-object-date-filter.png | 22 | Вибірка Корпусу А за датами: 35 із 38 записів, сортування за споживанням. | f545b1c | bece028705bc153cc4650b04d5b14fc2faec0e11c336e2efbe414d373485e351 |
| 09-loaded-chart-point.png | 21,22 | Інтерактивний графік фактично завантажених і відфільтрованих показників. | f545b1c | 26836462fd2acbfab45a602d7b0c2b799cdade759050b587727ecb02f57ebe04 |
| 10-saved-forecast-168h.png | 22 | Прогноз A54Manual на 168 год: 105 кВт·год за двома збереженими добовими показниками. | f545b1c | c47b5ff833250957530dec681fb9054d57b665b45e13f03e89800c0b7eba6d57 |
| 11-insufficient-history.png | 22 | Явне повідомлення про недостатню кількість добових показників для обраного об’єкта. | f545b1c | e672ccd6f9e02bc81b05a5fbfc3e1931ef16a9b86d309ef9b6af83b88165d55b |
| 12-imported-forecast-168h.png | 22 | Прогноз Корпусу А: 165,50 кВт·год на 168 год за 35 імпортованими записами. | f545b1c | 7a70bec3b0593145cd82de6ad6f07bc16a754a2d5ede10a4aa880771c054d524 |
| 13-original-jpeg-preview-audit.png | 23 | Перевірка орієнтації оригінального JPEG з камери Galaxy A54. | f545b1c | 16fcca71cf42e343e921aa781b43f408e81b51b9ce774bd7572ffbe1900f5d67 |
| 14-corrected-camera-photo.png | 23 | Оригінальне фото чашки з камери Galaxy A54: правильна орієнтація після оновлення підписаного релізу. | e128692 | 60d9021eac3096614705e65de3a0820dbef4c98ad04120f806d1ce62111f0d0c |
| 15-renamed-gallery.png | 23 | Галерея: перейменоване фото Mug-A54 та сортування за типом. | e128692 | 26348033cae2e84ba2ff38a4230b17ab7a8435b4fa9a667abe5feeb9beab6557 |
| 16-docx-preview.png | 23 | Текстовий перегляд DOCX, імпортованого через системний вибір файлу. | e128692 | e755621f65ef428191541c9c57fc6066feb0191f7bc5ab9851ae6abb06a35864 |
| 17-invalid-pdf-rejected.png | 23 | Некоректний файл PDF відхилено; наявний DOCX збережений. | e128692 | 956c30a834f09b3cc652ea601648fb9a4a0217ffdfdc91b036f9ae5dc947bd72 |
| 18-generated-report-ready.png | 24 | Аналітичний PDF Корпусу А: 35 збережених показників, обраний період та три сторінки. | e128692 | 8cdfcc4622064e56e70b14447ee8d61ec16353f4e0e8960eec28794f2ed6b8c9 |
| 19-pdf-summary-preview.png | 24 | Перша сторінка реального PDF: український підсумок, обчислення та графік. | e128692 | 66b02b24cff1f9d4b200be74b95706900cae4b0e9ad7ab47b7fe67e9a4c643c8 |
| 20-pdf-table-page2.png | 24 | Друга сторінка PDF: таблиця добових показників та нумерація. | e128692 | 1f1b63393b0764c8e12a818670199c256b2e20748b1d2783c70c76222b5efedc |
| 21-pdf-table-page3.png | 24 | Третя сторінка PDF: продовження таблиці без втрати записів. | e128692 | 5cea7f990b22572bb4d22f16f6b3d8104edd5373101fb2254413b87e983e4dbe |
| 22-resources-light.png | 26 | Реальні CPU застосунку, пам’ять пристрою та батарея у світлій темі. | e128692 | 4d6935bd188638a73a78e68958ed57d465a6695e9ac4aff4cc72ee5737e04927 |
| 23-resource-history-dark.png | 26 | Темна тема: історичний замір пам’яті та інтерактивний графік. | e128692 | f7cca61d9163012a41453552e7615d9d3c98dbbc94713159282f942de9881a3e |
| 24-imported-pdf-preview.png | 23 | Повторний імпорт і вбудований перегляд реального PDF через системний вибір файлу. | e128692 | 57b38fdfa5cb16f9e4d817df26edf89be053b7be2df0323dc518340fcf5bd491 |
| 25-invalid-date-validation.png | 22 | Некоректна дата відхилена без зміни історії споживання. | e128692 | 0fff6a4f6d9c92b564f5f51c517582041f4c9af3343f66335b80fa56b191e5f8 |
| 26-reactive-saved-forecast.png | 22 | Після третього запису прогноз A54Manual автоматично змінився до 140 кВт·год на 168 год. | e128692 | c163554b498cc1451e43957d17ee5d57f76ab8250ba9b906fd1d31e868dd8fc7 |
| 27-signed-release-restart.png | 25,27 | Підписаний оптимізований реліз після перезапуску: три збережені записи та прогноз 140 кВт·год. | e128692 | 845f18ce96eb2ddd7b997cd8d55895a3128632d6153d2ba24b4b3d71ad7782b2 |
| 28-samsung-scheduled-journal.png | 27 | Samsung: журнал негайного повідомлення та двох незалежних запланованих подій. | e128692 | 7fa961969df612a24b13410f43d7bef01ff2c6f90b931093efb6898740adee0b |
| 29-samsung-snooze-journal.png | 27 | Samsung: реальне повідомлення відкладено на п’ять хвилин через інтерфейс застосунку. | e128692 | d0ebaf31c8f14ee535fb4237644959b47bae4a906deb447232f9f417fdbb73b6 |
| 30-sensor-settings-release.png | 21 | Налаштування сенсорної візуалізації: масштаб, кольори та підсвічування гіроскопа. | e128692 | fc55a26f7e6c6d7090df6d5a6097d59eabdf2359dac8bca4b9124c6c7af01a9f |
| 31-final-release-vectors.png | 21 | Два одночасні реальні вектори у виправленому оптимізованому релізі. | e128692 | 1c8c34d2dd1f14a4df0f7801c3eb0f0c2ae0e3f41bd481f59b1c0bdb618961b8 |
| 32-png-preview.png | 23 | Перегляд імпортованого PNG-зразка; це навчальна ілюстрація, а не фото лічильника. | e128692 | db9d85f657ab23fc33e18c3548e3be6313c567bef961f887835e63923f808a99 |
| 33-persisted-samsung-snooze.png | 25,27 | Після знищення фонового процесу журнал зберіг відкладену подію; незалежне нагадування доставлено. | e128692 | 4349e5380664776bb58c6e1ff3fff3d8e24e8783d01105878e23e2a349656611 |
| 34-report-after-process-restart.png | 24,25 | Згенерований PDF збережений та повторно відкритий після знищення процесу. | e128692 | 48436dbfadccc5c12756b70fe9ab480523ccd8f4813f2ec9b74f0edc7e70c1a1 |
| 35-persistent-dark-theme.png | 26 | Темна тема збереглася після знищення процесу застосунку. | e128692 | 61424d34cbb19de39fe5c61ab420f75bfe3929cde98ebfb18904877ab6f6a784 |
| 36-samsung-final-snooze-observation.png | 27 | Samsung: фактичний стан відкладеної події після завершення п’ятихвилинного інтервалу. | e128692 | ff87a4f3ec3db8504799f30e3c78b814ac2534f7603d39e5d725d3c0640cc8ff |
| 37-samsung-final-observation.png | 27 | Остаточне фактичне спостереження журналу Samsung без примусового спрацювання таймера. | e128692 | 1be755e225d3ba54baea153626905f06deb147f628d3e453dc58523f283518d0 |
| 38-samsung-terminal-journal-cleanup.png | 27 | Підсумковий журнал Samsung: тестові події №1 і №3 скасовані, №2 підтверджена; активних тестових таймерів немає. | e128692 | 89e723afb0f559021a266a206dd38cfdf1b7b37dc9420165c7c5bd4617b40e7f |

Original demonstration: `physical/videos/01-real-sensor-motion.mp4` (25.036s,1080×2340, actual user motion; f545 source). Review-frame PNGs are derived video frames, not additional original captures.
Actual exports: `physical/exports/stage4-readings.csv`, `stage4-readings.json` (38-record snapshot, total871.5kWh before later third manual record), and `stage4-analytical-report.pdf` (35 Корпус А records,3 pages,827.5kWh). Four attachment types JPEG/PNG/PDF/DOCX were imported physically; PNG is explicitly an illustrative fixture.
