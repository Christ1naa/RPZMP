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
| 21-B | 15 | Accelerometer displaces an on-screen tilt element reactively | `ui/SensorVisuals.kt:SensorVisuals`, `data/AndroidSensorBackend.kt:register` | Implemented | Emulator tested; hardware unverified |`androidTest:AndroidSensorBackendTest`, `AdvancedDeviceTest` source; JVM sensor pipeline tests; Stage3 normal27 and explicit virtual-sensor3; JVM sensor pipeline | Physical vectors, motion/animation smoothness and frame profiling |
| 21-I | 15 | Live scale/circular indicator changes smoothly with acceleration | `ui/SensorVisuals.kt:SensorVisuals`, shared `updateTransition` | Implemented | Emulator tested; hardware unverified |Vector normalization JVM tests; Compose test source; Stage3 normal27 and explicit virtual-sensor3; JVM sensor pipeline | Physical vectors, motion/animation smoothness and frame profiling |
| 21-A | 15 | Simultaneous accelerometer/gyroscope vectors; configurable color/scale | `ui/SensorVisuals.kt:SensorVisuals`, `ui/SensorViewModel.kt:state`, `SensorSettings` | Implemented | Emulator tested; hardware unverified |`test:SensorPipelineTest`; `androidTest:AdvancedDeviceTest`; Stage3 normal27 and explicit virtual-sensor3; JVM sensor pipeline | Physical vectors, motion/animation smoothness and frame profiling |
| 21-C | 15 | StateFlow, multiple animation APIs, synchronized components, efficient code | `ui/SensorVisuals.kt` shared transition; `ui/ChartPanel.kt:EnergyChart`; `ui/ResourcesPanel.kt:ResourceCard` | Charts restarted at zero on every update | Emulator tested; hardware unverified |Shared transition now retained across chart updates; sensor lifecycle JVM tests; Stage3 normal27 and explicit virtual-sensor3; JVM sensor pipeline | Physical vectors, motion/animation smoothness and frame profiling |
| 21-H | 16 | Variant-specific animated energy scale/chart reacts to ViewModel changes; tap gives detail; documented animation logic | `ui/ReadingsViewModel.kt:state/project`; `ui/ReadingsPanel.kt:ReadingsPanel`; `ui/ChartPanel.kt:EnergyChart` | Loaded-record chart existed, transition discontinuity | Emulator tested; hardware unverified |Chart/filter JVM tests; source comments explain shared transition/hit testing; Stage3 normal27 and explicit virtual-sensor3; JVM sensor pipeline | Physical vectors, motion/animation smoothness and frame profiling |
| 22-B | 27 | Form data can be written to and read from an internal CSV and displayed | `ui/ReadingsViewModel.kt:add/saveInternalCsv/loadInternalCsv`; `data/ReadingFiles.kt:saveCsvSnapshot/loadCsvSnapshot` | Internal storage only JSON; CSV only external export | JVM + emulator tested |`test:ReadingFilesTest` internal snapshot round trip/missing/corrupt cases; Stage3 JVM54/flavor; ReadingsWorkflowDeviceTest and real SAF DocumentPickerDeviceTest | External-provider denial/removal races and physical-provider compatibility |
| 22-I | 27–28 | Structured JSON serialization/deserialization with multiple model fields and asynchronous file IO | `data/ReadingFiles.kt:encode/decodeJson`; `EnergyReadingStore.load/save`; `ui/ReadingsViewModel.kt:perform` | Implemented | JVM + emulator tested |`test:ReadingFilesTest`; model fields building/date/kWh in versioned readings array; Stage3 JVM54/flavor; ReadingsWorkflowDeviceTest and real SAF DocumentPickerDeviceTest | External-provider denial/removal races and physical-provider compatibility |
| 22-A | 28 | User-selected period filters data loaded from CSV/JSON into interactive charts | `domain/EnergyReading.kt:ReadingFilter.select/dailyChart`; `ui/ReadingsPanel.kt:ReadingFilters/ReadingsPanel` | Implemented | JVM + emulator tested |`test:ReadingFilterTest`; `androidTest:ReadingsWorkflowDeviceTest`; Stage3 JVM54/flavor; ReadingsWorkflowDeviceTest and real SAF DocumentPickerDeviceTest | External-provider denial/removal races and physical-provider compatibility |
| 22-C | 28 | Sort/filter by object/date/value, StateFlow updates, malformed/inaccessible-file handling | `ReadingFiles.read/merge`, `ReadingsViewModel.perform/filter/importFile` | Implemented | JVM + emulator tested |Encoding/date/duplicate/conflict tests, asynchronous device test source; Stage3 JVM54/flavor; ReadingsWorkflowDeviceTest and real SAF DocumentPickerDeviceTest | External-provider denial/removal races and physical-provider compatibility |
| 22-H | 28–29 | Manual entry, internal persistence, reloading, list/table sorting, validated reactive UI | `ReadingsViewModel.add/reload/project`, `ReadingsPanel`, `EnergyReadingStore` | Implemented apart from literal internal CSV exercise | JVM + emulator tested |Internal JSON persistence and CSV snapshot regressions; Stage3 JVM54/flavor; ReadingsWorkflowDeviceTest and real SAF DocumentPickerDeviceTest | External-provider denial/removal races and physical-provider compatibility |
| 22-resilience | 28–29 error-handling criteria | Bad imports preserve prior data; damaged history can be explicitly recovered without discarding original bytes | `ReadingFiles.merge`, `EnergyReadingStore.recover`, `ReadingsViewModel.importFile` | Recovery fixed in baseline audit | JVM + emulator tested |`test:ReadingFilesTest.recoveryPreservesCorruptBytesAndRejectsAnInvalidReplacement`; device conflict regression; Stage3 JVM54/flavor; ReadingsWorkflowDeviceTest and real SAF DocumentPickerDeviceTest | External-provider denial/removal races and physical-provider compatibility |
| 23-B | 39 | Import/store/show energy-object photos; downsample images | `data/AttachmentStore.kt:import/identify/decodePhoto`; `ui/AttachmentsPanel.kt:AttachmentCard` | Implemented | Android backend + gallery tested |`androidTest:DocumentsDeviceTest.photosAreSampledAndWordTextSurvivesZipImport`; Stage3 DocumentsDeviceTest5 and GalleryWorkflowDeviceTest; PNG/PDF/DOCX fixtures | Attachment SAF picker/provider races, JPEG/WebP variety and sustained physical memory profiling |
| 23-I | 39 | In-app PDF and DOCX opening/preview; media sort/filter by type or date | `AttachmentStore.preview/renderPdfPage/readDocx`; `AttachmentsPanel` visible ordering/filter | Implemented | Android backend + gallery tested |`androidTest:DocumentsDeviceTest` source; Stage3 DocumentsDeviceTest5 and GalleryWorkflowDeviceTest; PNG/PDF/DOCX fixtures | Attachment SAF picker/provider races, JPEG/WebP variety and sustained physical memory profiling |
| 23-A | 39 | Object-specific interactive gallery/list, rename, sort by type or date added | `AttachmentsPanel`, `AttachmentCard`, `AttachmentStore.rename` | Implemented | Android backend + gallery tested |Rename/reopen device regression source; Stage3 DocumentsDeviceTest5 and GalleryWorkflowDeviceTest; PNG/PDF/DOCX fixtures | Attachment SAF picker/provider races, JPEG/WebP variety and sustained physical memory profiling |
| 23-C | 39 | Efficient caching, bounded memory, robust formats and user experience | `AttachmentStore.photos/photo/decodePhoto/readDocx`, `scan`; `AttachmentsViewModel.thumbnail` | Metadata scan accepted missing content and invalid values | Android backend + gallery tested |12 MiB bitmap LRU, 20 MiB import, 4 MiB DOCX XML, bounded page images; new device regression; Stage3 DocumentsDeviceTest5 and GalleryWorkflowDeviceTest; PNG/PDF/DOCX fixtures | Attachment SAF picker/provider races, JPEG/WebP variety and sustained physical memory profiling |
| 23-H | 39 | Import from device, retain local copies, display and validate types; document storage access | `AttachmentStore.import/identify`, SAF `OpenDocument` in `AttachmentsPanel` | Implemented | Android backend + gallery tested |Signature/decoder checks; source comments and README; Stage3 DocumentsDeviceTest5 and GalleryWorkflowDeviceTest; PNG/PDF/DOCX fixtures | Attachment SAF picker/provider races, JPEG/WebP variety and sustained physical memory profiling |
| 24-B | 51 | Text and tables in readable formatted PDF stored internally | `data/EnergyPdf.kt:write/summary/table/footer`; `ui/EnergyReportPanel.kt:generate` | Implemented | Domain + Android PDF tested |`test:EnergyReportTest`; `androidTest:DocumentsDeviceTest`; Stage3 JVM report tests; actual three-page generation/preview and rendered-page QA | Long-field/large-data stress and optimized physical-release behavior |
| 24-I | 51 | Dynamic table and chart with consistent document styling | `domain/EnergyReport.kt:rows/chartBars`; `EnergyPdf.plot/table` | Implemented | Domain + Android PDF tested |Filtering, totals, chart grouping and table pagination JVM tests; Stage3 JVM report tests; actual three-page generation/preview and rendered-page QA | Long-field/large-data stress and optimized physical-release behavior |
| 24-A | 51 | Multi-section multipage PDF accepts user object/period/author/comment | `EnergyReportPanel`, `EnergyReport`, `EnergyPdf.write` | Implemented | Domain + Android PDF tested |`EnergyReportTest`, 31-row/three-page device scenario; Stage3 JVM report tests; actual three-page generation/preview and rendered-page QA | Long-field/large-data stress and optimized physical-release behavior |
| 24-C | 51 | Asynchronous efficient generation and safe replacement | `EnergyReportViewModel.execute`, `EnergyPdf.write/drawPage` | Implemented | Domain + Android PDF tested |IO dispatcher, bounded table/chart data, closed PDF resources, atomic replacement; Stage3 JVM report tests; actual three-page generation/preview and rendered-page QA | Long-field/large-data stress and optimized physical-release behavior |
| 24-H | 51–52 | Object report includes explanations, numerical table, basic chart; persistent readable output; documented structure | `EnergyPdf.summary/plot/table`; `EnergyReportViewModel.preview/export`; `FilePreviewDialog` | Generated report had export but no direct in-app opening | Domain + Android PDF tested |New direct-render assertions in `DocumentsDeviceTest`; code comments; Stage3 JVM report tests; actual three-page generation/preview and rendered-page QA | Long-field/large-data stress and optimized physical-release behavior |
| 25-B | 63 | Additional helper/business tests cover main branches and ordinary scenarios | `test:AdvancedFeaturesTest`, `DeviceResourcesTest`, `EnergySeriesTest`, `DailyEnergyForecastTest` | 45 tests historically documented | Executed; current coverage recorded |Fresh Gradle XML/HTML, not historical JUnit claims; Stage3 JVM54 each; Android35 unique across API36/37; full-scope JaCoCo and preserved raw logs | Physical/release acceptance is separate; no numerical threshold invented |
| 25-I | 63 | UI tests on multiple screens exercise buttons/text/navigation with isolated test data | `androidTest:AdvancedDeviceTest`, `ReadingsWorkflowDeviceTest`, `ResourcesUiDeviceTest`, `ReportWorkflowDeviceTest` | Tests present, not executed | Executed; current coverage recorded |Compose test sources and compiled instrumentation APK; Stage3 JVM54 each; Android35 unique across API36/37; full-scope JaCoCo and preserved raw logs | Physical/release acceptance is separate; no numerical threshold invented |
| 25-A | 63 | Unit + integration + UI tests; asynchronous/boundary/error cases; automated runs, result reports and coverage | `verify.ps1`; JVM store/sensor/resource tests; Android provider/PDF tests | Coverage depended on missing offline agent; no device run | Executed; current coverage recorded |Fresh Gradle unit reports; coverage execution recorded separately in `verification.md`; Stage3 JVM54 each; Android35 unique across API36/37; full-scope JaCoCo and preserved raw logs | Physical/release acceptance is separate; no numerical threshold invented |
| 25-H | 63–64 | Business-logic tests including edge cases and at least one key-screen UI test; explain fixtures/assertions | JVM tests, `ReadingsWorkflowDeviceTest.composeAddsReadingAndShowsItInTheResultList`; `ReportWorkflowDeviceTest` | Implemented test source | Executed; current coverage recorded |Fixed-date fixtures, fake sensor backend, isolated temporary files; Stage3 JVM54 each; Android35 unique across API36/37; full-scope JaCoCo and preserved raw logs | Physical/release acceptance is separate; no numerical threshold invented |
| 25-reliability | 63 assessment criteria | Reliable tests detect regressions and report actual results, not just compile | `verify.ps1`, `docs/verification.md`, Gradle XML/HTML | Historical claims easily confused with fresh execution | Tested; both reliability gates closed | Stage3 closure API36/API37 real reboot + external notification proof; token/id-paired snooze and fresh-process revision2 verification; 8/8 phases | Physical OEM background/Doze and signed-release verification remain Stage4 |
| 26-B | 74 | CPU/RAM/battery indicators update without blocking UI | `data/AndroidResources.kt:samples/ram/battery`; `ui/ResourcesPanel.kt` | Implemented | JVM + emulator tested |`test:DeviceResourcesTest`; IO flow with two-second sampling; Stage3 resources/window regression, navigation collection shutdown, recreation and real emulator reboot/theme persistence | Physical CPU/battery calibration, sustained resource/frame profiling; CPU remains process-level |
| 26-I | 74 | Custom resource graph/scale, interactive state-dependent indicators, adaptive light/dark theme | `ResourcesPanel.ResourceCard/ResourceHistory`, `ui/EnergyTheme.kt` | Metric selection and animated cards existed | JVM + emulator tested |Source/compilation; `ResourcesUiDeviceTest`; Stage3 resources/window regression, navigation collection shutdown, recreation and real emulator reboot/theme persistence | Physical CPU/battery calibration, sustained resource/frame profiling; CPU remains process-level |
| 26-A | 74 | Async collection, animated changes, theme preference retained, bounded resource usage | `AndroidResources.samples`; `ResourceHistory.shareResourceHistory`; `ResourceViewModel.chooseTheme` | Implemented | JVM + emulator tested |`test:ResourceHistoryTest`; 60-sample bound, WhileSubscribed(0,0), SharedPreferences theme; Stage3 resources/window regression, navigation collection shutdown, recreation and real emulator reboot/theme persistence | Physical CPU/battery calibration, sustained resource/frame profiling; CPU remains process-level |
| 26-C | 74 | Stable responsive adaptive UI with documented efficient monitoring | `ResourcesPanel` width adaptation; `AndroidResources` comments; `domain/DeviceResources.kt` | Implemented | JVM + emulator tested |Defensive unavailable values and counter reset tests; Stage3 resources/window regression, navigation collection shutdown, recreation and real emulator reboot/theme persistence | Physical CPU/battery calibration, sustained resource/frame profiling; CPU remains process-level |
| 26-H | 75 | Variant app shows CPU/RAM/battery, at least one custom dynamic visual and light/dark support, documented logic | `ResourcesPanel`, `EnergyTheme`, `ResourceViewModel`, `AndroidResources` | Implemented | JVM + emulator tested |Source, unit tests and device-test source; Stage3 resources/window regression, navigation collection shutdown, recreation and real emulator reboot/theme persistence | Physical CPU/battery calibration, sustained resource/frame profiling; CPU remains process-level |
| 26-optional | 74 | Optional network/storage enrichment | None required | Not implemented | Optional, not a blocker | Methodology says additional indicators are possible | No corrective action required |
| 27-B | 85 | APK/AAB built and signed with keystore, installed on test device; documented build/signing | `app/build.gradle.kts:signingConfigs`; `docs/release.md` | Historical signed artifacts; installation unverified | Partial; Stage4 release gate |Historical artifacts independently signature-verified in Stage 1; current compilation in verification record; Stage3 both debug/test variants compiled; API36/37 debug workflows; historical release evidence remains separate | Final signed optimized build/install/signature/runtime, physical evidence, academic documentation and independent audit |
| 27-I | 85 | R8/ProGuard optimization and size reduction; build flavors; correct optimized behavior | `app/build.gradle.kts:productFlavors/buildTypes` | Standard/demo, R8 and shrinking present | Partial; Stage4 release gate |Standard/demo builds, mapping output; Stage 1 signatures; Stage3 both debug/test variants compiled; API36/37 debug workflows; historical release evidence remains separate | Final signed optimized build/install/signature/runtime, physical evidence, academic documentation and independent audit |
| 27-A | 85 | Stable signed release; key functions on one or two devices; screenshot/video demonstration | `docs/evidence/capture-plan.md`, `docs/release.md` | Device/release evidence missing | Partial; Stage4 release gate |Capture fixtures and procedure exist; Stage3 both debug/test variants compiled; API36/37 debug workflows; historical release evidence remains separate | Final signed optimized build/install/signature/runtime, physical evidence, academic documentation and independent audit |
| 27-H | 85–86 | Prepare package, signature, Play metadata, compatibility across Android/devices, architecture/technology/test presentation, documented release steps | `docs/play-listing.md`, `docs/PW06_Defense.html`, `docs/release.md`, `docs/evidence/capture-plan.md` | Drafts and assets exist; contact/privacy/screenshots incomplete | Partial; Stage4 release gate |Existing icon/feature graphic and historical PDFs; updated behavior notes; Stage3 both debug/test variants compiled; API36/37 debug workflows; historical release evidence remains separate | Final signed optimized build/install/signature/runtime, physical evidence, academic documentation and independent audit |
| Variant identity | 278 | Keep variant 1 forecasting system despite p.27 numbering | MainActivity heading, README, forecast/domain code | Correct established identity | Implemented | Page 278 visually inspected | Keep identity in final report and screenshots |
| Project improvement (not prescribed algorithm) | 278 identity; recommendation in Stage 2 request | Selected-object deterministic forecast uses persisted daily records; explicit insufficient/missing-data state; correct units/horizon; reactive updates and labeled demo | `MainActivity` shared `ReadingsViewModel`; `ForecastViewModel.updateReadings/selectBuilding`; `DailyEnergyForecast.calculate` | Demo-only disconnected forecast | JVM + emulator tested |New forecast domain/ViewModel regressions; Stage3 ForecastWorkflowDeviceTest; object/horizon/insufficient/history-change/recreation plus JVM forecast regressions | No prediction-accuracy claim; optimized physical release pending |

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

## Stage 3 status update, 2026-12-01

Current matrix execution status is updated above from tested source `22b87bf15529c8b2b8671fae166ed7fe8ea0877a`.
Exact final counts, coverage scope/denominators, lint decisions and evidence boundaries are in
[verification.md](verification.md) and [stage3-results.json](evidence/stage3-results.json).
Stage4 remains required for physical and signed-release acceptance. No optional feature work or final academic report was started.

## Stage 3 reliability closure

The historical two failures above are superseded by the closure in verification.md.
Harness source `e627560c5ff8e824acaad6e9b995d024aa98c635`; production tree/classes unchanged from `22b87bf`.
All35 defined Android scenarios now have passing evidence across retained and refreshed runs; JVM54 per flavor remains verified.
Current full-scope coverage is refreshed and source-associated in evidence/stage3-results.json.
No Stage3 automated blocker remains; all physical, optimized signed-release and final academic/independent-audit gates remain explicit Stage4 work.
