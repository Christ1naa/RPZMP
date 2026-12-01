# PW06: methodology audit and implementation plan

Audit date: 2026-12-01. Variant 1: «Система прогнозування споживання електроенергії».

## Authoritative source and scope

The requested `PW_06 RPZMP (1).pdf` filename was not found. The local original at
`C:\Users\tinav\Downloads\PW_06 RPZMP.pdf` has 278 pages and all specified lesson
sections at the specified PDF/printed page numbers. SHA-256:
`e5840c053869c1c948a8abc731e3d47245968f0d21b3dbfb4ddd4a11bbf2ba77`.
This document is the methodology source used here; byte identity with a separately
named `(1)` copy is not asserted. All 15 cited pages were extracted and rendered.
Page 278 explicitly lists forecasting as variant 1. The intermediate list on page 27
lists it as 30; that conflicting intermediate numbering is not used.

Source requirements below are paraphrased from the basic, intermediate, advanced,
assessment and individual-homework paragraphs, not inferred from example code.
Control questions are covered by existing `control-questions.md`, not treated as
additional mandatory features. In particular PDF encryption is a control question,
not an advanced implementation requirement. Network/storage resource monitoring
is an optional extension on p.74. No forecasting algorithm is prescribed on pp.27–29.

## Preservation and implementation sequence

1. Before editing, copy the complete recovered repository (including `.git`, documents
   and ignored reports) and `tmp/pw06-release` to a separate local backup. Verify all
   1,547 files by SHA-256, copied HEAD, clean Git status and `git fsck`.
2. Audit the existing PW05-derived components and preserve their behavior.
3. Close functional gaps: shared persisted-data forecasting; explicit internal CSV
   snapshot workflow; continuous chart transitions; generated-report preview;
   stronger attachment isolation; resource graph inspection.
4. Add targeted JVM and Android regressions, compile both editions/build types and
   the instrumentation APK. Separate ordinary tests from optional coverage.
5. Record actual verification; commit locally. Do not push, merge, publish, or replace
   existing historical reports/artifacts. Device execution and release evidence remain
   separate acceptance gates.

## Matrix conventions

Paths below are relative to `app/src/main/java/ua/kpi/energyforecast/pw06/`, unless
prefixed `test:`, `androidTest:`, `docs/`, or given as Gradle files.
Test paths use the same package beneath `app/src/test/java` or `app/src/androidTest/java`.
B = basic, I = intermediate, A = advanced, H = individual homework, C = assessment criterion.
Statuses: **tested** means the named check actually ran (see `verification.md`);
**implemented** means source exists but runtime proof is still needed;
**partial** means a workflow or acceptance evidence is incomplete;
**missing** identifies an absent deliverable; **unverified** means the check has not run.
Compilation does not count as UI/device execution. Historical evidence is explicitly labeled.

## Complete requirements-to-code matrix

| ID / level | Exact source page | Acceptance criterion | Source files and functions | Baseline finding | Current status | Verification evidence | Missing evidence / corrective action |
|---|---|---|---|---|---|---|---|
| 21-B | 15 | Accelerometer displaces an on-screen tilt element reactively | `ui/SensorVisuals.kt:SensorVisuals`, `data/AndroidSensorBackend.kt:register` | Implemented | Implemented; device unverified | `androidTest:AndroidSensorBackendTest`, `AdvancedDeviceTest` source; JVM sensor pipeline tests | Execute on sensor-capable hardware; capture movement |
| 21-I | 15 | Live scale/circular indicator changes smoothly with acceleration | `ui/SensorVisuals.kt:SensorVisuals`, shared `updateTransition` | Implemented | Implemented; device unverified | Vector normalization JVM tests; Compose test source | Observe real-time motion, limits and unavailable-sensor states |
| 21-A | 15 | Simultaneous accelerometer/gyroscope vectors; configurable color/scale | `ui/SensorVisuals.kt:SensorVisuals`, `ui/SensorViewModel.kt:state`, `SensorSettings` | Implemented | Implemented; device unverified | `test:SensorPipelineTest`; `androidTest:AdvancedDeviceTest` | Exercise both vectors, focus, palette and scaling |
| 21-C | 15 | StateFlow, multiple animation APIs, synchronized components, efficient code | `ui/SensorVisuals.kt` shared transition; `ui/ChartPanel.kt:EnergyChart`; `ui/ResourcesPanel.kt:ResourceCard` | Charts restarted at zero on every update | Implemented; compilation verified in verification record | Shared transition now retained across chart updates; sensor lifecycle JVM tests | Device animation/frame behavior and accessibility review |
| 21-H | 16 | Variant-specific animated energy scale/chart reacts to ViewModel changes; tap gives detail; documented animation logic | `ui/ReadingsViewModel.kt:state/project`; `ui/ReadingsPanel.kt:ReadingsPanel`; `ui/ChartPanel.kt:EnergyChart` | Loaded-record chart existed, transition discontinuity | Implemented; device unverified | Chart/filter JVM tests; source comments explain shared transition/hit testing | Capture loaded-data change and point interaction; verify interrupted transitions |
| 22-B | 27 | Form data can be written to and read from an internal CSV and displayed | `ui/ReadingsViewModel.kt:add/saveInternalCsv/loadInternalCsv`; `data/ReadingFiles.kt:saveCsvSnapshot/loadCsvSnapshot` | Internal storage only JSON; CSV only external export | Tested storage; UI implemented | `test:ReadingFilesTest` internal snapshot round trip/missing/corrupt cases | Run form → save internal CSV → read CSV → list workflow on Android |
| 22-I | 27–28 | Structured JSON serialization/deserialization with multiple model fields and asynchronous file IO | `data/ReadingFiles.kt:encode/decodeJson`; `EnergyReadingStore.load/save`; `ui/ReadingsViewModel.kt:perform` | Implemented | JVM tested; Android IO unverified | `test:ReadingFilesTest`; model fields building/date/kWh in versioned readings array | Execute ContentResolver import/export and restart |
| 22-A | 28 | User-selected period filters data loaded from CSV/JSON into interactive charts | `domain/EnergyReading.kt:ReadingFilter.select/dailyChart`; `ui/ReadingsPanel.kt:ReadingFilters/ReadingsPanel` | Implemented | Domain tested; UI unverified | `test:ReadingFilterTest`; `androidTest:ReadingsWorkflowDeviceTest` | Check inclusive period, object, empty selection, graph tooltip |
| 22-C | 28 | Sort/filter by object/date/value, StateFlow updates, malformed/inaccessible-file handling | `ReadingFiles.read/merge`, `ReadingsViewModel.perform/filter/importFile` | Implemented | JVM tested; provider errors unverified | Encoding/date/duplicate/conflict tests, asynchronous device test source | SAF cancellation/denial/unavailable provider; list ordering on Android |
| 22-H | 28–29 | Manual entry, internal persistence, reloading, list/table sorting, validated reactive UI | `ReadingsViewModel.add/reload/project`, `ReadingsPanel`, `EnergyReadingStore` | Implemented apart from literal internal CSV exercise | Implemented; storage JVM tested | Internal JSON persistence and CSV snapshot regressions | Execute complete user journey and Activity/process recreation |
| 22-resilience | 28–29 error-handling criteria | Bad imports preserve prior data; damaged history can be explicitly recovered without discarding original bytes | `ReadingFiles.merge`, `EnergyReadingStore.recover`, `ReadingsViewModel.importFile` | Recovery fixed in baseline audit | JVM tested; Android recovery unverified | `test:ReadingFilesTest.recoveryPreservesCorruptBytesAndRejectsAnInvalidReplacement`; device conflict regression | Exercise damaged local file, rejected recovery, successful recovery and retained backup |
| 23-B | 39 | Import/store/show energy-object photos; downsample images | `data/AttachmentStore.kt:import/identify/decodePhoto`; `ui/AttachmentsPanel.kt:AttachmentCard` | Implemented | Implemented; device unverified | `androidTest:DocumentsDeviceTest.photosAreSampledAndWordTextSurvivesZipImport` | Execute JPEG/PNG/WebP imports, thumbnails and full preview |
| 23-I | 39 | In-app PDF and DOCX opening/preview; media sort/filter by type or date | `AttachmentStore.preview/renderPdfPage/readDocx`; `AttachmentsPanel` visible ordering/filter | Implemented | Implemented; device unverified | `androidTest:DocumentsDeviceTest` source | PDF all pages and DOCX Unicode text; type filter/date sort. DOCX preview intentionally text-only |
| 23-A | 39 | Object-specific interactive gallery/list, rename, sort by type or date added | `AttachmentsPanel`, `AttachmentCard`, `AttachmentStore.rename` | Implemented | Implemented; device unverified | Rename/reopen device regression source | Execute selection, rename, filters, ordering and preview across restart |
| 23-C | 39 | Efficient caching, bounded memory, robust formats and user experience | `AttachmentStore.photos/photo/decodePhoto/readDocx`, `scan`; `AttachmentsViewModel.thumbnail` | Metadata scan accepted missing content and invalid values | Hardened; compiled; device unverified | 12 MiB bitmap LRU, 20 MiB import, 4 MiB DOCX XML, bounded page images; new device regression | Run malformed metadata/content, oversized image/document, inaccessible file and repeated preview checks |
| 23-H | 39 | Import from device, retain local copies, display and validate types; document storage access | `AttachmentStore.import/identify`, SAF `OpenDocument` in `AttachmentsPanel` | Implemented | Implemented; device unverified | Signature/decoder checks; source comments and README | Verify copied attachment works after original URI is unavailable; no broad storage permission needed |
| 24-B | 51 | Text and tables in readable formatted PDF stored internally | `data/EnergyPdf.kt:write/summary/table/footer`; `ui/EnergyReportPanel.kt:generate` | Implemented | Domain tested; Android renderer unverified | `test:EnergyReportTest`; `androidTest:DocumentsDeviceTest` | Generate and inspect real Android PDF pages |
| 24-I | 51 | Dynamic table and chart with consistent document styling | `domain/EnergyReport.kt:rows/chartBars`; `EnergyPdf.plot/table` | Implemented | Data tested; rendering unverified | Filtering, totals, chart grouping and table pagination JVM tests | Visual QA long names, comments, zero values and larger datasets |
| 24-A | 51 | Multi-section multipage PDF accepts user object/period/author/comment | `EnergyReportPanel`, `EnergyReport`, `EnergyPdf.write` | Implemented | Domain tested; device unverified | `EnergyReportTest`, 31-row/three-page device scenario | Execute parameter changes, missing-data rejection, first/last page preview |
| 24-C | 51 | Asynchronous efficient generation and safe replacement | `EnergyReportViewModel.execute`, `EnergyPdf.write/drawPage` | Implemented | Implemented; runtime unverified | IO dispatcher, bounded table/chart data, closed PDF resources, atomic replacement | Stress large report, verify no UI block and preservation after failure |
| 24-H | 51–52 | Object report includes explanations, numerical table, basic chart; persistent readable output; documented structure | `EnergyPdf.summary/plot/table`; `EnergyReportViewModel.preview/export`; `FilePreviewDialog` | Generated report had export but no direct in-app opening | Direct paginated preview added; compiled | New direct-render assertions in `DocumentsDeviceTest`; code comments | Run in-app opening and export; assess page layout and PDF persistence after restart |
| 25-B | 63 | Additional helper/business tests cover main branches and ordinary scenarios | `test:AdvancedFeaturesTest`, `DeviceResourcesTest`, `EnergySeriesTest`, `DailyEnergyForecastTest` | 45 tests historically documented | Tested; see fresh counts in verification record | Fresh Gradle XML/HTML, not historical JUnit claims | Broader coverage audit in Stage 3 |
| 25-I | 63 | UI tests on multiple screens exercise buttons/text/navigation with isolated test data | `androidTest:AdvancedDeviceTest`, `ReadingsWorkflowDeviceTest`, `ResourcesUiDeviceTest`, `ReportWorkflowDeviceTest` | Tests present, not executed | Implemented; execution unverified | Compose test sources and compiled instrumentation APK | Run all UI classes, record skips and isolation behavior |
| 25-A | 63 | Unit + integration + UI tests; asynchronous/boundary/error cases; automated runs, result reports and coverage | `verify.ps1`; JVM store/sensor/resource tests; Android provider/PDF tests | Coverage depended on missing offline agent; no device run | Partial acceptance | Fresh Gradle unit reports; coverage execution recorded separately in `verification.md` | Stage 3: current full coverage, Android execution, async/error UI workflows |
| 25-H | 63–64 | Business-logic tests including edge cases and at least one key-screen UI test; explain fixtures/assertions | JVM tests, `ReadingsWorkflowDeviceTest.composeAddsReadingAndShowsItInTheResultList`; `ReportWorkflowDeviceTest` | Implemented test source | JVM tested; UI execution unverified | Fixed-date fixtures, fake sensor backend, isolated temporary files | Execute UI tests and record observed interaction results |
| 25-reliability | 63 assessment criteria | Reliable tests detect regressions and report actual results, not just compile | `verify.ps1`, `docs/verification.md`, Gradle XML/HTML | Historical claims easily confused with fresh execution | Implemented automation; device unverified | Coverage is opt-in; script propagates exit status; special arguments documented | Validate device timing/permission/reboot tests; never treat skips as passes |
| 26-B | 74 | CPU/RAM/battery indicators update without blocking UI | `data/AndroidResources.kt:samples/ram/battery`; `ui/ResourcesPanel.kt` | Implemented | Calculations tested; hardware unverified | `test:DeviceResourcesTest`; IO flow with two-second sampling | Compare readings with device state; CPU is process share, not total device utilization |
| 26-I | 74 | Custom resource graph/scale, interactive state-dependent indicators, adaptive light/dark theme | `ResourcesPanel.ResourceCard/ResourceHistory`, `ui/EnergyTheme.kt` | Metric selection and animated cards existed | Point inspection added; device unverified | Source/compilation; `ResourcesUiDeviceTest` | Test graph taps, missing samples, themes and landscape/large font |
| 26-A | 74 | Async collection, animated changes, theme preference retained, bounded resource usage | `AndroidResources.samples`; `ResourceHistory.shareResourceHistory`; `ResourceViewModel.chooseTheme` | Implemented | Lifecycle logic JVM tested; Android unverified | `test:ResourceHistoryTest`; 60-sample bound, WhileSubscribed(0,0), SharedPreferences theme | Foreground/background/navigation/process-restart checks and performance evidence |
| 26-C | 74 | Stable responsive adaptive UI with documented efficient monitoring | `ResourcesPanel` width adaptation; `AndroidResources` comments; `domain/DeviceResources.kt` | Implemented | Implemented; runtime unverified | Defensive unavailable values and counter reset tests | Device stability/frame/resource observation, no-crash claim pending |
| 26-H | 75 | Variant app shows CPU/RAM/battery, at least one custom dynamic visual and light/dark support, documented logic | `ResourcesPanel`, `EnergyTheme`, `ResourceViewModel`, `AndroidResources` | Implemented | Implemented; device unverified | Source, unit tests and device-test source | Record running custom graph and persistent theme |
| 26-optional | 74 | Optional network/storage enrichment | None required | Not implemented | Optional, not a blocker | Methodology says additional indicators are possible | No corrective action required |
| 27-B | 85 | APK/AAB built and signed with keystore, installed on test device; documented build/signing | `app/build.gradle.kts:signingConfigs`; `docs/release.md` | Historical signed artifacts; installation unverified | Partial acceptance | Historical artifacts independently signature-verified in Stage 1; current compilation in verification record | Build/sign final source and install in release verification stage |
| 27-I | 85 | R8/ProGuard optimization and size reduction; build flavors; correct optimized behavior | `app/build.gradle.kts:productFlavors/buildTypes` | Standard/demo, R8 and shrinking present | Configuration and compile tested; behavior unverified | Standard/demo builds, mapping output; Stage 1 signatures | Exercise optimized APK functionality on Android; no claim that R8 prevents all reverse engineering |
| 27-A | 85 | Stable signed release; key functions on one or two devices; screenshot/video demonstration | `docs/evidence/capture-plan.md`, `docs/release.md` | Device/release evidence missing | Missing current runtime evidence | Capture fixtures and procedure exist | Final signed build, one/two-device release checks and actual screenshots/video |
| 27-H | 85–86 | Prepare package, signature, Play metadata, compatibility across Android/devices, architecture/technology/test presentation, documented release steps | `docs/play-listing.md`, `docs/PW06_Defense.html`, `docs/release.md`, `docs/evidence/capture-plan.md` | Drafts and assets exist; contact/privacy/screenshots incomplete | Partial documentation/readiness | Existing icon/feature graphic and historical PDFs; updated behavior notes | Owner contact/privacy information; refresh academic report/presentation after testing; cross-version checks. Do not publish |
| Variant identity | 278 | Keep variant 1 forecasting system despite p.27 numbering | MainActivity heading, README, forecast/domain code | Correct established identity | Implemented | Page 278 visually inspected | Keep identity in final report and screenshots |
| Project improvement (not prescribed algorithm) | 278 identity; recommendation in Stage 2 request | Selected-object deterministic forecast uses persisted daily records; explicit insufficient/missing-data state; correct units/horizon; reactive updates and labeled demo | `MainActivity` shared `ReadingsViewModel`; `ForecastViewModel.updateReadings/selectBuilding`; `DailyEnergyForecast.calculate` | Demo-only disconnected forecast | JVM tested; Activity integration device unverified | New forecast domain/ViewModel regressions | Execute real manual/import → forecast updates and object selection; no accuracy claim |

## Architecture and data policy

- Preserve existing Compose/ViewModel/StateFlow/coroutine architecture and PW05 sensors,
  notifications and demonstration charts. One Activity-scoped `ReadingsViewModel` owns
  persistent records for readings, attachments, reports and forecasting snapshots.
- JSON remains the authoritative atomically replaced history. Internal CSV is an explicit
  interchange snapshot, saved/read through visible buttons. Reading it validates and merges;
  it never silently overwrites authoritative JSON. This avoids pretending two files can be
  committed atomically. External CSV/JSON export still uses the selected filtered records.
- Forecast uses all observed daily records for exactly one selected object, at least two
  distinct days. Mean daily kWh × horizon hours / 24; gaps are unknown, not zero. The
  horizon follows the last recorded date. No trend, weather or accuracy claim is made.
  An unavailable/corrupt history cannot silently switch to demo. Explicit demo selection
  is labeled and remains available when history is readable. Replaced history cannot
  silently switch the user's selected object to a different object.
- Attachment corruption is isolated per UUID folder without deleting damaged files.
  Validate bounded metadata, real content length, names, timestamps and kind. Preserve
  downsampling, bounded LRU caching and single-page PDF rendering; DOCX is text-only.
- Generated reports reuse the bounded page renderer and preview dialog; no broad storage
  permissions or external PDF viewer are required. Generation remains asynchronous/atomic.
- Resource CPU is the app process's CPU time divided by wall time and available logical
  processors. RAM is device memory. Neither is mislabeled as device-wide CPU.

## Acceptance boundary

Source completeness and successful JVM/compilation checks do not certify 81–100%.
Android execution, current coverage, optimized signed-release verification, real evidence,
updated academic documentation and an independent final audit remain required.
