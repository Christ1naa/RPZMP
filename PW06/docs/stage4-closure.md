# Stage 4 technical closure — 2026-12-02

This is a technical evidence record, not the final academic report. Tests and captures were executed2026-12-01; interrupted cleanup and evidence closure completed2026-12-02.

Tested source: `e128692cbdacf1d1b43eef93d287f9682e370295`. Production correction: `fc81a4c66206e8b53df8106ec8160e0bd5f87d17`. Original accepted baseline f545 and Stage3 evidence are preserved. Subsequent closure changes are documentation only.

## Recovery and correction

The actual Galaxy A54 JPEG used EXIF orientation6 and displayed sideways. The fix applies AndroidX EXIF rotation/reflection after downsampling, recycles intermediate bitmaps and preserves original file bytes. All8 orientations/reflections and damaged optional EXIF have meaningful passing Android regressions. Original failure screenshot13 and corrected physical screenshot14 remain preserved.

The gallery test now uses the provider-returned name, waits for asynchronous thumbnail readiness and suspends while awaiting preview completion. A blocking wait inside runBlocking had prevented pending preview coroutine work. The original5-second preview assertion remains; no assertion or application state was weakened. Final focused gallery test passed1/1.

After-Gallery.ps1 passed the gallery gate, built and signature-verified releases, then stopped at a UTF-8 BOM in its external bundle-validation script. BOM correction and separate bundletool-validation-utf8 succeeded; the production bundle was valid. No test/build is left running. Initial failed attempts remain preserved.

## Regression and coverage

| Verification | Passed | Failed final | Skipped final | Scope |
|---|---:|---:|---:|---|
| Standard JVM |54|0|0|Fresh EXIF production snapshot |
| Demo JVM |54|0|0|Fresh EXIF production snapshot |
| API37 normal Android |29|0|0|28 suite passes + final focused gallery; two new EXIF tests |
| Unchanged Stage3 guarded Android |8|0|0|Retained prior passing evidence; not newly executed Stage4 |

The pre-commit JVM/lint run recorded f545 with dirty source. `revision-exif/source-binding.json` verifies all49 production/JVM/config snapshot files byte-match committed e128 production. Later gallery-only test edits do not invalidate those JVM/lint results. Full debug/test variants compiled; no unnecessary test reruns were performed. Historical gallery failures and Stage3 skips remain in raw evidence.

| Current scope | Lines | Branches | Methods | Instructions |
|---|---|---|---|---|
| JVM |371/1822 (20.3622%)|453/1797 (25.2087%)|165/812 (20.3202%)|4695/32578 (14.4116%)|
| Android |1708/1822 (93.7431%)|1150/1797 (63.9955%)|720/812 (88.6700%)|28541/32578 (87.6082%)|
| Combined |1725/1822 (94.6762%)|1284/1797 (71.4524%)|728/812 (89.6552%)|29172/32578 (89.5451%)|

Scope is all original standardDebug production classes, with the existing JaCoCo compiler filters and no added source exclusions. Dependencies and tests are outside production scope. Combined coverage unions execution data, not report percentages. Current normal-suite probes (including the preserved failed gallery attempt) plus passing gallery probes and current JVM data are included. Historical guarded probes are not mixed into current metrics. No invented coverage threshold is used.

Lint per flavor:0 errors,36 reviewed warnings,1 hint. Added ExifInterface dependency produces a UseTomlInstead style warning. All74 individual findings across both flavors have dispositions in `revision-exif/lint-review.json`; existing durable journal commit/application-context decisions remain justified.

## Signed optimized release

JBR25, installed SDK/build-tools36.0.0, Gradle wrapper9.6. Standard/demo APKs and standard AAB built at e128. Both flavors execute R8 minification and resource shrinking/optimization;19 artifact/mapping hashes were rechecked. Installed physical APK is byte-identical to final standard release.

| Artifact | Bytes | SHA-256 |
|---|---:|---|
| standard APK |1394298|30e1ec826316fff9153691cac6cc68636b67f4793290045904ebd247de4efade|
| demo APK |1394302|4c01afddceb3a1921e00aa2f2bfe84748a8ac630c7a85b6cf64d9a21247daeb0|
| standard AAB |3445364|85751b61094d764c02e0f6e6d817833ccdf34bd1783297c3eb1ae110be4c9f96|

IDs: `ua.kpi.energyforecast.pw06` and `.demo`; versionCode1, versionName1.0 /1.0-demo; min26, compile/target37. APK v2 signatures valid, expected certificate SHA-256 `a1f230ef459cc4dcd93c617e991e51e1943bb9ba1a74735d18fe7b19a66311e6`. AAB jarsigner verifies; bundletool validates; independent JarFile reading verifies all95 signed content entries and zero unsigned content entries. Coursework self-signed/no-timestamp warnings and manifest-last stream warning are preserved, not hidden. Signing keys/passwords are not tracked or copied into evidence.

## Physical and compatibility results

Samsung Galaxy A54 SM-A546B, Android16/API36, patch2026-10-05,1080×2340, wireless ADB; optimized signed standardRelease. Final signed demo installed/launched on API37 emulator. Earlier API37 signed demo manual-entry/restart/resource workflow evidence remains valid for unchanged code. API36 emulator UI was limited by unrelated launcher ANR; physical API36 results are separate and do not certify every API26–35 device.

| Lesson / pages | Verified physical behavior | Evidence |
|---|---|---|
|21 /15–16|Real accelerometer/gyroscope vectors, motion/animations, scale/color/focus controls, loaded chart interaction|Original sensor video; screenshots02–03,09,30–31 |
|22 /27–29|Manual entry, CSV/JSON SAF import/export and equivalence, internal CSV round-trip, invalid date/conflict rejection, sort/filter, selected-object/insufficient-history/horizon forecast, reactive update105→140kWh and restart persistence|Screenshots04–12,25–27; actual CSV/JSON |
|23 /39|Real camera JPEG EXIF fix; PNG/PDF/DOCX picker imports and previews; gallery rename/sort/filter; invalid file rejection; four attachments retained after actual background process death|Screenshots14–17,24,32; attachment-restart-verification.json |
|24 /51–52|Generate/export actual3-page PDF; every in-app page and every rendered page visually reviewed; Ukrainian text, chart, table35 rows,827.5kWh, mean23.643, peak27.2; reopen after process death|Screenshots18–21,34; actual PDF plus rendered review pages |
|25 /63–64|Critical optimized-release workflows and genuine process-death persistence; EXIF/gallery regressions and coverage preserved|Screenshots27,33–34; current regression/coverage reports |
|26 /74–75|Real process CPU/device RAM/battery; live/history graph and measurement selection; light/dark/system themes; theme survives process death|Screenshots22–23,35; app-scoped performance logs |
|27 /85–86|Signed/R8/shrunk install and launch; standard physical API36 + demo emulator API37; authentic demonstration and release/signature provenance|Release artifacts/logs; screenshots27–38; video |

Notification permission grant, immediate posting with three registered PendingIntent actions, both independent scheduled events, snooze scheduling and journal restoration after actual process death were observed. App-journal actions were executed; physical notification-shade action taps were not claimed. Corrected chronology (documentary correction2026-12-04): around14:54:16 UTC event1 was SCHEDULED; original screenshot37 at14:55:47 UTC shows «№1 · Прогноз · Показано». No separate, properly correlated system NotificationRecord for event1 was established. Physical system snooze **redelivery remains UNVERIFIED**, not PASS; the screenshot's app-journal state is not substituted for system delivery evidence. Neither passing nor a confirmed application defect is inferred. [Android AlarmManager documentation](https://developer.android.com/reference/android/app/AlarmManager#setAndAllowWhileIdle(int,%20long,%20android.app.PendingIntent)) permits inexact batching and rate-limited dispatch, with longer idle delays; that does not establish this device's specific cause. Stage3 emulator reboot/snooze passing evidence remains separate. Original screenshots, journal snapshots and system records are unchanged.

Performance snapshot:47,093KiB PSS,149,908KiB RSS;22/501 janky frames (4.39%); p50=9ms,p90=13ms,p95=18ms,p99=44ms. Mixed automated workflows, not isolated animation/sustained benchmark. CPU is process time normalized over available logical processors; RAM is device-wide. No device-wide CPU, battery calibration or universal smoothness claim.

## Evidence, restoration and limits

External root: `C:\Projects\PW06-stage4-evidence-20261201`. Original screenshots and per-capture Ukrainian captions/source/variant/hash: [screenshot inventory](evidence/stage4-screenshots.md). Original motion video25.036s. Actual CSV/JSON38-record snapshot predates the later third manual reading; it is not mislabeled as the final39-record state. Actual phone-generated PDF SHA-256: `61bd577c499eb1d855f135556960d86355c038a6af1339585ab7a6cfbe3cc77e`. Machine results: [stage4-results.json](evidence/stage4-results.json). External `inventory.json`/`inventory.sha256` seal preserved raw reports, commands, logs, artifacts and originals.

Restoration verified2026-12-02: original screen timeout600000ms; app theme System; app notification permission returned to original denied/POST_NOTIFICATION ignore state. All three test journal entries terminal and zero active own notifications; only historical alarm statistics remain. No unrelated data/app, battery restriction, DND or global theme was changed. Event3 was already CANCELLED upon reconnection; no origin or forced confirmation is asserted.

Remaining limits: physical snooze redelivery; physical reboot and prolonged Samsung Doze/battery restriction behavior; notification sound under unchanged silent/DND settings; WebP and exhaustive provider-revocation/stress combinations not repeated physically; limited device/API matrix and performance observation. Play owner contact/privacy/App Content fields remain before any publication. Technical evidence is ready for Stage5 academic documentation, with these limits carried forward. The final academic documents and independent final acceptance audit have not been generated/performed. No push, merge or publication.
