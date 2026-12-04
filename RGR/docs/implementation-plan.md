# План та рішення щодо повторного використання

## Джерела

Основний RPZMP: feature/pw04 9a5b709, origin https://github.com/Christ1naa/RPZMP.git,
містить незакомічені PW03 — не змінювати. PW03-final: 4ad3b41, локальна remote-tracking
feature/pw03 1a9e44c. PW05: be84330. Фінальний PW06 — окремий клон
C:/Projects/RPZMP/tmp/pw06-isolated, ee50f979c0132a8ac4a7521b6c7a34405083f1a1, чистий.
RGR — новий worktree цього клону C:/Projects/RPZMP-RGR, feature/rgr від ee50f97.
Усі попередні файли збережені в базі; нові зміни лише RGR/.

## Порівняння основ

| Варіант | Перевага фактичного коду | Інтеграційна вартість |
|---|---|---|
| PW06 + Room/REST/Nav | DailyEnergyForecast, ReadingFiles, EnergyReport, EnergyPdf, AttachmentStore | EnergyReadingStore робить JSON авторитетним; UI й VM пов'язані з файлами; min26/target37 |
| PW03 + PW04–06 | RoomEnergyRepository, EnergyDatabase/DAO, ApiClient/EnergyApi, AppNavHost, ViewModel | Модель електроприладів/сценаріїв замість добових витрат; auth/admin не потрібні; інша схема |
| Чистий проєкт, вибіркові компоненти | Узгоджена Room-модель із першої ітерації, менша кількість залежностей | Потрібно зібрати нові Repository/UI й перевірити інтеграцію |

Обрано третій варіант із функціональним ядром PW06. Не переносимо старі build/, .gradle/,
local.properties, ключі/keystore або звіти тестування. Спільний наявний Gradle dependency cache
можна використовувати для завантажених бібліотек, він не є копією збірки RGR.

## Конкретні компоненти

- PW01 EnergyCalculator, ForecastValidator та тести вивчено: розрахунок за потужністю
  приладів не замінює прогноз історії; до основного сценарію не переносити.
- PW02 RoomEnergyRepository, ForecastHistoryDao та ViewModel history — зразок розмежування
  джерела/стану, але Entity приладів/збережених сценаріїв не підходять для нового ключа objectId+date.
- PW03 RoomEnergyRepository, RoomScenarioRepository, NetworkExecutor, ApiClient, AppNavHost —
  архітектурні зразки. Не переносити логін/admin/токени/MPAndroidChart/DataStore заради наявності.
- PW04 SiteQuery/SiteBrowser/SiteDetails — пошук і каталог як сценарій. Карти/геолокація не потрібні.
- PW05 реактивність графіків — використовуємо через вдосконалений PW06 EnergyChart.
  Датчики, foreground monitoring, delivery/snooze не відповідають меті РГР і не переносимо.
- PW06 EnergyReading, ReadingFilter, DailyEnergyForecast, EnergyReport — адаптувати пакет;
  ReadingFiles — лише codec/merge, без EnergyReadingStore; EnergyPdf — новий підпис RGR;
  AttachmentStore — адаптувати storage API для API24 і прив'язку до стабільного ID.
  EnergyChart — вилучити демонстраційний ChartPanel. Тести алгоритмів переносити з перевіркою
  нових вимог; результати запусків старих тестів не переносити.

## SDK і залежності

min24/target34, compile37 (наявний SDK; compile не підвищує target). AGP9.4.1/Gradle9.6,
Kotlin Compose2.2.10 залишаємо. Room2.8.4, Navigation2.9.8, Retrofit3.0.0 із попереднього
проєкту; усі нові координати винести до Version Catalog. java.time — core library desugaring.
java.nio.file у файлових компонентах PW06 потребує API26: замінити на File/AtomicFile,
а не приховувати Lint. Перевірити AAR minSdk та Lint на новому проєкті. Потрібні API24/34
system images наразі не підтверджені; наявна лише платформа compile37.

## Послідовність

1. Вимоги, джерела, архітектура, початковий коміт.
2. Gradle/Room/Repository/Retrofit/VM/Nav, перша збірка та тести.
3. Каталог/історія/імпорт/прогноз/аналітика/вкладення/PDF, поточні перевірки.
4. Unit/HTTP/Room/UI, емулятор, нові скриншоти й докази, коміт.
5. Записка/презентація/захист; візуально всі сторінки та слайди; коміт.
6. Локальний аудит матриці, Git/секрети/комплектність, continuation notes. Без push/merge/Classroom.
