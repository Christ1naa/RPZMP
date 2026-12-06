# EnergyForecast — РГР, варіант №1

Android-застосунок для обліку й прогнозування добового споживання електроенергії.
КПІ ім. Ігоря Сікорського, ТВ-з31, Вахрушева Христина Костянтинівна.

## Можливості

1. Каталог об’єктів: створення/редагування, пошук за назвою чи адресою, тип і сортування.
2. Добові кВт·год: ручне введення, Room-історія, CSV/JSON, реальна REST-синхронізація.
3. Прогноз із збереженої історії: горизонт 1–365 діб, пояснення моделі та достатності даних.
4. Аналітика: період, сума/середнє, графік із підказками, порівняння періодів та об’єктів.
5. Фото/PDF/DOCX: прив’язка до об’єкта, перегляд/перейменування/експорт/видалення,
   аналітичний PDF із графіком, таблицею та підсумками.

П’ять модулів — проєктне рішення, а не відсутній у методичці дослівний перелік завдань.
Добове споживання не є накопичувальним показом лічильника. API повертає симульовані дані.
Пропущені дні невідомі, не нульові. Емпіричну точність прогнозу не встановлено.

## Архітектура

Compose/Navigation → ViewModel/StateFlow → Repository → Room/Retrofit.
Room — основне джерело структурованої історії. CSV/JSON — формати обміну.
Стабільний UUID об’єкта, складений ключ показника objectId+date, FK та унікальна назва.
Пакет імпорту або API атомарний: тотожні повтори ігноруються, конфлікт скасовує пакет.
Файли вкладень зберігаються приватно й пов’язані зі стабільним UUID.

Деталі: [архітектура](docs/architecture.md), [вимоги](docs/requirements.md),
[контракт API](docs/api-contract.md), [походження компонентів](docs/implementation-plan.md).

## Android

Відкрити саме теку `RGR` в Android Studio. Потрібні JDK Android Studio, Android SDK
із платформою compile37 і доступ до Google Maven/Maven Central. `minSdk=24`, `targetSdk=34`.
compileSdk37 не змінює target. Kotlin Compose2.2.10, AGP9.4.1, Gradle9.6.0;
координати залежностей у `gradle/libs.versions.toml`. java.time підтримано через desugaring.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:installDebug
```

Application ID: `ua.kpi.energyforecast.rgr`. Не використовуються ключі PW06 або локальні
конфігурації старих робіт. Release APK/AAB оптимізовано, але вони не підписані для публікації.
Для локальної демонстрації використовуйте debug APK.

## Локальний REST API

У теці `RGR`, у віртуальному Python-середовищі:

```powershell
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r server\requirements-lock.txt
.\.venv\Scripts\python.exe -m uvicorn main:app --app-dir server --host 127.0.0.1 --port 8000
```

Health: `http://127.0.0.1:8000/health`, OpenAPI UI: `http://127.0.0.1:8000/docs`.
Android emulator звертається до `http://10.0.2.2:8000/`. Створіть об’єкт, відкрийте
«Показники» й натисніть «Отримати демодані API». Перший запит додає 14 днів,
повторний додає 0. Конфлікт із ручним записом за ту саму дату скасовує пакет.

Для фізичного телефона можливий `adb reverse tcp:8000 tcp:8000` і зміна baseUrl
на `http://127.0.0.1:8000/` у `data/EnergyApi.kt` з повторною збіркою debug.
У release незахищений HTTP заборонено; реальний віддалений сервер потребує HTTPS.

## Перевірки

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
.\gradlew.bat :app:assembleRelease :app:bundleRelease
.\.venv\Scripts\python.exe -m pytest server -q
# Запустити FastAPI, емулятор і використовувати лише тестові дані RGR.
adb shell pm clear ua.kpi.energyforecast.rgr
.\gradlew.bat :app:connectedDebugAndroidTest
```

`pm clear` вище видаляє лише тестові дані нового RGR; не виконувати для цінної власної історії.
UI-тести створюють об’єкти з фіксованими навчальними назвами й потребують чистої тестової БД.
Тест LiveApiTest вимагає запущений FastAPI. Фікстура фото має відкриту ліцензію,
джерело та SHA-256 у [demo/README.md](demo/README.md).

Фактичні власні результати: 26 JVM, 13 Android на API36, 4 FastAPI — успішно.
Lint: 0 errors, 17 warnings. Debug та оптимізовані release APK/AAB зібрано.
[Журнал перевірок](docs/verification.md), XML/HTML і скриншоти — [docs/evidence](docs/evidence).
Виправлення незалежного аудиту та короткі повторні перевірки 06.12.2026:
[матриця S1, N1–N6](docs/audit-remediation.md). Wrapper JAR входить до Git;
запуск --version перевірено з чистого експорту. Після правки тексту легенди повторено
один AppScenarioTest, debug/AndroidTest/release збірки та Lint.

## Документи та межі

- [Пояснювальна записка PDF](docs/RGR_Report.pdf), [DOCX](docs/RGR_Report.docx).
- [Презентація PDF](docs/RGR_Presentation.pdf), [PPTX](docs/RGR_Presentation.pptx).
- [Підготовка до захисту](docs/defence-guide.md), [продовження роботи](docs/progress.md).

API24/34 не перевірялися окремими емуляторами; фізичний Samsung не підключався.
SAF-діалоги не охоплено наскрізним UI-тестом. DOCX підтримує текстовий перегляд,
а не повне офісне форматування. Прогноз не враховує сезонність чи погоду.
Підпис і погодження завдання потребують викладача. Гілка локальна: push, merge,
Google Play та здача Classroom не виконувалися.

Після дозволеної публікації заплановане посилання:
https://github.com/Christ1naa/RPZMP/tree/feature/rgr/RGR
