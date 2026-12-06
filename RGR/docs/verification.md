# Фактичні перевірки EnergyForecast RGR

Оновлено 05.12.2026. Усі результати отримано в новому RGR, application ID
ua.kpi.energyforecast.rgr. Числа та скриншоти PW06 не використовувалися.

| Перевірка | Підтверджений результат | Доказ |
|---|---|---|
| JVM | 26 тестів, 0 failures | evidence/final/jvm, build-20261204-230652 |
| Android | 13 тестів, 0 failures, Pixel_6 API36 | evidence/final/android, connected-console.txt |
| FastAPI | 4 тести, 0 failures | evidence/server-tests.xml |
| Lint, останній код тестів | 0 errors, 17 warnings | evidence/final/lint, audit-fixes-build.txt |
| Debug та androidTest APK | BUILD SUCCESSFUL | build-20261204-230652 та наступні збірки тестів |
| Release APK/AAB, R8 | BUILD SUCCESSFUL, непідписані | release-console.txt, build-20261205-111053 |
| Фактичні SDK APK | min24, target34, compile37 | evidence/apk-sdk.txt |
| Повтор знімання UI | 1 успішний сценарій, не додатковий унікальний тест | screenshot-render-fence.txt |

JVM: EnergyApiTest4, ReadingFilesTest7, DailyEnergyForecastTest4, EnergyReportTest3,
ReadingFilterTest3, EnergyViewModelTest4, ForecastViewModelTest1.
Android: ApiUiTest1, AppScenarioTest1, DocumentsTest3, LiveApiTest1, RepositoryTest7.
Сервер4: health/ознака симуляції, UUID, детермінованість і дати, ідентичність об’єктів.

Room: FK, унікальна назва, атомарність конфліктного імпорту, ідемпотентність, невідомий
об’єкт, перейменування, видалення показника, offline, повторне відкриття файлової БД.
Реальний FastAPI перевірено прямо Retrofit→Room→прогноз і через кнопку API в Compose.
HTTP503/пошкоджені відповіді перевірялися контрольованим MockWebServer.
Файли: тематичне фото, PDF31 рядок/3 сторінки/496 кВт·год, DOCX-текст, неправильний файл,
перейменування, побайтовий експорт, видалення.

Успішний Compose-сценарій: створення об’єкта → 20 і 30 кВт·год → прогноз175 на7 діб →
графік/підказка → фото → PDF. Вісім нових кадрів в evidence/screenshots.
Фактичний PDF із приватного сховища застосунку збережено в evidence/generated.

Виправлено: неповне первинне перенесення ReadingFiles; відсутній desugar cache (офіційна
залежність, TLS не вимикали); API26 java.nio.file замінено на File/AtomicFile;
includeSubdomains=false; суворий numeric JSON token kwh; окремий реактивний ForecastViewModel.
Помилки тестового setup/селекторів виправлено: поле адреси, fallback назви file URI,
кешований Bitmap не знищується клієнтом, очікування async-стану вкладень.
PixelCopy fence синхронізує screenshot після scroll. Окремий ANR System UI емулятора
зафіксовано й усунено; його кадри не використовуються як успішні докази RGR.

Межі: API24/34 не запускалися окремими емуляторами; фізичний Samsung не підключався.
Lint/desugaring не замінюють виконання на мінімальному API. Системні SAF-діалоги не
перевірено наскрізно через UI; основні файлові операції перевірено інтеграційно.
Release APK/AAB не підписані для публікації; локальний HTTP API дозволено лише debug.
DOCX показує текст, не повне офісне оформлення. Незалежної оцінки точності прогнозу немає.
Попередження Lint не приховано baseline/suppress; переважно вони стосуються оновлень
залежностей, target34 за методичкою та рекомендацій Kotlin extensions.

## Перевірка після незалежного аудиту, 06.12.2026

Зауваження й виправлення S1, N1–N6 описано в [audit-remediation.md](audit-remediation.md).
Wrapper включено до Git; запуск --version із чистого git archive успішний
(evidence/audit-wrapper-clean-export.json). Єдина зміна production-коду — текст легенди.
Debug і AndroidTest APK, Lint, оптимізовані release APK/AAB зібрано повторно успішно;
Lint: 0 errors, 17 warnings. Журнали audit-fixes-build.txt та audit-release-build.txt.
AppScenarioTest повторено окремо: OK (1 test), 22,413 с, audit-legend-ui-test.txt.
Новий 05-analytics.png показує виправлену легенду; інші сім первинних кадрів збережено.
Це повтор одного з 13 Android-сценаріїв, а не додатковий унікальний тест.
Повний набір JVM/Android/FastAPI не повторювався після правки тексту.
