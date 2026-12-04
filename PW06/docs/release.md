# Збірка й перевірка релізу ПР6

## Актуальний фінальний реліз — 04.12.2026

Наявні перевірені **підписані оптимізовані** `standardRelease` і `demoRelease` APK
та `standardRelease` AAB з ревізії `e128692cbdacf1d1b43eef93d287f9682e370295`.
Обидва APK пройшли `apksigner verify` (підпис v2); AAB — `jarsigner` і
`bundletool validate`, перевірено95 підписаних записів вмісту та0 непідписаних.
Увімкнено R8 і resource shrinking; mapping та журнали збережено. Самопідписаний
навчальний сертифікат/відсутність timestamp не приховуються та не є твердженням
про прийняття Google Play.

| Артефакт | Байти | SHA-256 |
|---|---:|---|
| standard APK |1394298|30e1ec826316fff9153691cac6cc68636b67f4793290045904ebd247de4efade|
| demo APK |1394302|4c01afddceb3a1921e00aa2f2bfe84748a8ac630c7a85b6cf64d9a21247daeb0|
| standard AAB |3445364|85751b61094d764c02e0f6e6d817833ccdf34bd1783297c3eb1ae110be4c9f96|

Встановлений на Galaxy A54 SM-A546B (Android16/API36) standard APK побайтово
відповідає перевіреному пакету. Фінальний demo APK встановлено й запущено на
емуляторі API37. Ідентифікатори й версії наведено нижче; обсяг фізичних перевірок
і межі сумісності — у [Stage4 closure](stage4-closure.md).
Артефакти, підписи й mapping: `C:\Projects\PW06-stage4-evidence-20261201\revision-exif`.
Повний локальний навчальний пакет для магазину: [play-listing.md](play-listing.md).
Публікацію й надсилання декларацій до Play Console не виконано.

## Історична довідка Stage 2

Наведений далі абзац описує лише Stage2, до фінального підписаного релізу Stage4;
він не визначає актуальний стан пакетів.

Stage 2: поточні результати компіляції та відмінність від історичних підписаних
артефактів наведено у [verification.md](verification.md). Під час функціонального
аудиту ключі не передавалися до збірки: нові release-пакети не є підписаними
фінальними релізами. Підписання й перевірка оптимізованої версії на пристроях
залишаються окремим етапом. Наявний `demoRelease` не вмикає інший набір даних:
обидва flavors мають ті самі функції й окремі ідентифікатори/сховища.

## Конфігурація варіантів

| Варіант | Пакет | Версія | Призначення |
| --- | --- | --- | --- |
| `standardRelease` | `ua.kpi.energyforecast.pw06` | 1.0 (1) | Підписаний APK для встановлення та AAB для доставки |
| `demoRelease` | `ua.kpi.energyforecast.pw06.demo` | 1.0-demo (1) | Окреме встановлення для демонстрації й тестів |

Обидва варіанти мають однакові функції. Ідентифікатор `.demo` відокремлює його Android-дані й дозволяє встановити демонстраційну збірку поруч зі стандартною. Мінімальна версія Android — API 26, цільова — API 37.

## Підпис і збірка

В Android Studio або PowerShell запустіть із каталогу `PW06` з JDK 25 та Android SDK 37.0.

```powershell
.\gradlew.bat :app:assembleStandardRelease :app:bundleStandardRelease :app:assembleDemoRelease
```

Для підписання передайте захищеним способом `PW06_KEYSTORE`, `PW06_STORE_PASSWORD`, `PW06_KEY_ALIAS` і `PW06_KEY_PASSWORD` як змінні середовища. Якщо всі вони відсутні, Gradle будує непідписані релізні пакети. Не зберігайте ключ або паролі в репозиторії. Ключ поточної збірки створено для цієї практичної роботи. Для реального релізу в Play Console слід окремо налаштувати керування ключами та підписом.

У release активовано R8 і видалення невикористаних ресурсів. Відображення імен належить до конкретної збірки та потрібне для розшифрування трасувань. Наступна перевірка підтверджує підпис і метадані пакета.

```powershell
apksigner verify --verbose --print-certs .\app\build\outputs\apk\standard\release\app-standard-release.apk
jarsigner -verify .\app\build\outputs\bundle\standardRelease\app-standard-release.aab
```

## Перевірка на Android

1. Під’єднайте пристрій або емулятор та переконайтеся, що `adb devices -l` показує стан `device`. Для Wi-Fi використовуйте пару Android Studio або окремий порт сполучення, якщо ПК ще не авторизований.
2. Встановіть підписаний APK. Якщо на телефоні вже є PW06 з іншим підписом, використовуйте окремий `demoRelease`, щоб зберегти наявний застосунок і його дані.
3. Пройдіть [сценарій демонстрації та перелік кадрів](evidence/capture-plan.md).
4. Запустіть `.\verify.ps1 -WithDevice` для інструментальних тестів та звіту Android. Дозвольте Gradle отримати залежності під час першого запуску. Збірка для перевірок JaCoCo використовує `standardDebug`.

Матеріали магазину наведено в [Play listing](play-listing.md). Офіційні довідки [підпис Android](https://developer.android.com/studio/publish/app-signing), [оптимізація R8](https://developer.android.com/topic/performance/app-optimization/enable-app-optimization), [пакети й варіанти](https://developer.android.com/build/build-variants).
