# Перевірки RGR

Стан проміжний, 04.12.2026. Програмна база: власний application ID ua.kpi.energyforecast.rgr.
APK debug зібрано; minSdk24/targetSdk34/compileSdk37. Version Catalog містить усі прямі залежності.

Перший успішний повний build: assembleDebug, testDebugUnitTest, lintDebug,
assembleDebugAndroidTest — BUILD SUCCESSFUL (1m41s). 26 JVM-тестів, 0 failures;
Lint 0 errors, 24 warnings. Докладні XML/HTML та gradle.txt — у відповідному
docs/evidence/build-*/ (result.json exitCode0). Це власні результати RGR.
4 FastAPI тести успішні; XML — evidence/server-tests.xml.

Перевірки Android ще тривають. API24/34 не тестувалися: доступні образи API36/37;
фізичний Samsung не підключено. Lint не замінює виконання на мінімальному API.

## Виправлені проблеми

1. Початкове перенесення codec через PowerShell Split створило неповний файл.
   Замінено відтворюваною Python-адаптацією; тести CSV/JSON пройшли.
2. Офлайн відсутня desugar_jdk_libs2.1.5. Завантажено офіційну залежність із перевіреним CA,
   без відключення hostname/TLS перевірок. API26 File APIs із PW06 вилучено.
3. Lint NetworkSecurityConfig: явний includeSubdomains=false для трьох loopback/emulator hosts.
4. Додано сувору перевірку числового JSON token в Retrofit Gson-конвертері.
5. Розрахунок прогнозу перенесено в окремий реактивний ForecastViewModel; власний тест
   перевіряє зміну горизонту, історії, недостатність даних і відбір одного об'єкта.

Попередження про доступні оновлення не приховано baseline/suppress; версії залишено
узгодженими з перевіреною базою. OldTargetApi обумовлено прямою вимогою методички.
