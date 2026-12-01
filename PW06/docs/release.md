# Збірка й перевірка релізу ПР6

Stage 2: поточні результати компіляції та відмінність від історичних підписаних
артефактів наведено у [verification.md](verification.md). Під час функціонального
аудиту ключі не передавалися до збірки: нові release-пакети не є підписаними
фінальними релізами. Підписання й перевірка оптимізованої версії на пристроях
залишаються окремим етапом. Наявний `demoRelease` не вмикає інший набір даних:
обидва flavors мають ті самі функції й окремі ідентифікатори/сховища.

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
