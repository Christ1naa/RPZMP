# Підтвердження збірки ПР6

Дата збірки — 20.11.2026. Gradle 9.6.0, Android Gradle Plugin 9.4.1, R8 9.4.24. Задачі `assembleStandardRelease`, `bundleStandardRelease` і `assembleDemoRelease` завершилися успішно. Для обох релізних варіантів виконано R8 і скорочення ресурсів. Задачі `assembleStandardDebug`, `assembleStandardDebugAndroidTest` і `lintStandardDebug` також завершилися успішно.

| Файл | Байтів | SHA-256 |
| --- | ---: | --- |
| EnergyForecast-PW06.apk | 1 361 103 | `891e48482a556180e93846446a9080844e851f284ab33e2ff514ef4f3650f911` |
| EnergyForecast-PW06-Demo.apk | 1 361 111 | `79e3b7fa231db548ffe90914021d2a80010920857b74f1f9e1d453066b599796` |
| EnergyForecast-PW06.aab | 3 394 470 | `b6777c0b1b14f262ff3db1af1ad0ad44cfb340d9d41d0d6cf9c900d11ca17442` |
| app-standard-debug.apk | 11 288 368 | `a4512d182d7eabdef003103e6d5261c1fc4f25255aefdc1c0d8253f21f141ab0` |
| app-standard-debug-androidTest.apk | 1 136 137 | `522cc0ec1327fa16b9b1d1bb046026e217c6859b1e66405de31ae80fe44e33d7` |

`apksigner verify` підтвердив v2 і один сертифікат у кожному release APK. SHA-256 сертифіката: `a1f230ef459cc4dcd93c617e991e51e1943bb9ba1a74735d18fe7b19a66311e6`. `aapt dump badging` підтвердив пакети `ua.kpi.energyforecast.pw06` і `ua.kpi.energyforecast.pw06.demo`, min SDK 26 і target SDK 37.

`jarsigner` підтвердив JAR-підпис AAB та повідомив про самопідписаний навчальний сертифікат, відсутню часову позначку й різницю читання записів через JarFile та JarInputStream. Завантаження в Play Console не перевірялося.

Lint: 0 помилок, 30 попереджень і 1 підказка. Наявний сигнал щодо контексту в `AlertCenter` стосується синглтона. Метод створення передає `context.applicationContext`. Докладні результати JUnit і покриття доступні у [звіті тестування](../testing.md).

Ця перша таблиця стосується базової версії `d89e875bc14a645a29e35ec5fee4b43fe334a234`.

## Збірка після виправлень аудиту

Підтверджений коміт вихідного коду: `87531f7a69b015a609b9d574c1f1354a7ecc6f8d`. Зібрано стандартний оптимізований реліз, стандартну debug-збірку та APK інструментальних тестів. Lint завершився з 0 помилок, 30 попередженнями та 1 підказкою. Підпис v2 релізного APK перевірено. AAB пройшов `jarsigner -verify`. Навчальний сертифікат той самий, що й у базовій версії.

| Файл | Байтів | SHA-256 |
| --- | ---: | --- |
| app-standard-release.apk | 1 361 103 | `d794b2fc7e618e8c209d848390e66aba05db4b331019f94f5a8893dab79577cc` |
| app-standard-release.aab | 3 398 409 | `216f43015513a175bb36fef500dce3f9a4e41c93cbd6f9dc07ea5a70c2fc8c09` |
| app-standard-debug.apk | 11 288 368 | `fda73d348503ba6225f3e4d09119412145b0a3a4eeb1a7d31dbf30a63e92875a` |
| app-standard-debug-androidTest.apk | 1 136 609 | `1d597cc686d6bae74d6fe4e6de3d27596aece5e2e16718dff874ad966c144f7b` |

Для подальшої перевірки на пристрої обрано новий `standardRelease`. Підписаний `demoRelease` із початкової таблиці належить базовій версії.

Стан доказів Android: ADB не запустив локальний сервер. Встановлення на пристрій, прогін Android-тестів, перевірка релізу та скриншоти залишаються відкритими.
