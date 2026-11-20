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

Ці хеші стосуються базової версії `d89e875bc14a645a29e35ec5fee4b43fe334a234`. Після правок з відновлення історії та вкладень потрібна нова збірка з окремим протоколом.

Стан доказів Android: ADB не запустив локальний сервер. Встановлення на пристрій, прогін Android-тестів, перевірка релізу та скриншоти залишаються відкритими.
