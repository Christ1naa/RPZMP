# PW06 Stage 2 verification record

Date: 2026-12-01 (Europe/Amsterdam). Repository:
`C:\Projects\RPZMP\tmp\pw06-isolated`; Android project: `PW06`.
Branch: `feature/pw06`. Starting HEAD: `07c74c5f414954257d46980aacbaec44e2ee3443`.
Verified implementation commit: `0940e413cfef49d4cb85f30f38fd91732168f5e2`.
Subsequent documentation commits do not change the tested source.

## Backup verification before editing

Backup: `C:\Projects\PW06-backups\stage2-07c74c5-20261201`.

- `repository/`: complete independent recovered repository, `.git`, documents and ignored reports.
- `release-evidence/`: complete original `tmp/pw06-release`, including both historical artifact
  generations, render QA, mapping files and private signing material outside tracked files.
- All 1,547 original files compared by SHA-256: zero mismatches.
- Copied HEAD is `07c74c5f414954257d46980aacbaec44e2ee3443`; copied working tree clean.
- Copied `git fsck --full --no-reflogs`: exit 0, 61 dangling blobs, no missing/corrupt objects.
- `git count-objects -v` shows no alternate-object-store dependency. The copied repository
  contains its own loose objects and pack, so recovery does not depend on the live repository.
- The 278-page source PDF was additionally copied as `methodology.pdf`; its SHA-256 is
  recorded in `implementation-plan.md`. The exact `(1)` filename was not found.

Signing material/password contents were not printed, placed in tracked files, or used in
new builds. No global Git identity or machine execution-policy configuration was changed.
Local commits use the established baseline author identity through per-command Git settings.

## Environment actually used

| Tool | Verified value |
|---|---|
| Java | Android Studio JBR 25.0.3 |
| Gradle | Installed/cached 9.6.0 distribution |
| AGP / Compose plugin | 9.4.1 / Kotlin 2.2.10 |
| Android SDK | `C:\Users\tinav\AppData\Local\Android\Sdk`, platform 37.0 |
| Gradle dependency cache | `C:\Projects\RPZMP\tmp\pw06-gradle` |
| ADB | 1.0.41, platform-tools 37.0.1-15733141 |
| Attached devices | Empty list on fresh `adb devices -l` |
| Existing AVDs | `Medium_Phone_API_37.0`, `Pixel_6`; neither started in Stage 2 |

The system PATH Java is still 17; do not use it as the project daemon JVM.
Native Gradle/Python/ADB checks required execution outside the sandbox. The existing
PowerShell script policy required `-ExecutionPolicy Bypass` for the child process only.
The wrapper with the custom cache attempted a distribution download and failed TLS
validation. Successful builds used the already installed identical Gradle 9.6.0 distribution.

## Reproducible verification commands

From `PW06`, use the installed JBR, SDK and cache explicitly. Local values can differ:

```powershell
$params = @{
    JavaHome = 'C:\Program Files\Android\Android Studio\jbr'
    AndroidSdk = 'C:\Users\tinav\AppData\Local\Android\Sdk'
    GradleHome = 'C:\Users\tinav\.gradle\wrapper\dists\gradle-9.6.0-bin\42k10rwplmzkhuboz9kdazi7s\gradle-9.6.0'
    GradleUserHome = 'C:\Projects\RPZMP\tmp\pw06-gradle'
}
# In a PowerShell process allowed to execute the script:
.\verify.ps1 @params -Offline -Compile -Lint
.\verify.ps1 @params -Coverage
.\verify.ps1 @params -Coverage -WithDevice
```

For the default Windows policy, invoke a child process as actually done here:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\verify.ps1 -Offline -Compile -Lint `
  -JavaHome 'C:\Program Files\Android\Android Studio\jbr' `
  -AndroidSdk 'C:\Users\tinav\AppData\Local\Android\Sdk' `
  -GradleHome 'C:\Users\tinav\.gradle\wrapper\dists\gradle-9.6.0-bin\42k10rwplmzkhuboz9kdazi7s\gradle-9.6.0' `
  -GradleUserHome 'C:\Projects\RPZMP\tmp\pw06-gradle'
```

`-Compile` includes standard and demo JVM suites, standard/demo debug APKs, standard
instrumentation APK, standard/demo optimized release APKs, and standard release AAB.
`-Lint` checks both debug flavors. `-Coverage` explicitly enables AGP coverage; ordinary
tests no longer depend on obtaining the JaCoCo agent. `-WithDevice` runs connected tests;
it must not be interpreted as compiling tests alone. The script propagates Gradle's exit code.

## Actual execution results

| Check | Result | Evidence |
|---|---|---|
| Baseline standard JVM tests before edits | 45 tests passed | Initial Gradle execution; baseline nine test classes |
| Final `testStandardDebugUnitTest` | 54 tests, 0 failures, 0 errors, 0 skipped; 10 suites | `app/build/test-results/testStandardDebugUnitTest/TEST-*.xml` |
| Final `testDemoDebugUnitTest` | 54 tests, 0 failures, 0 errors, 0 skipped; same 10 suites | `app/build/test-results/testDemoDebugUnitTest/TEST-*.xml` |
| `assembleStandardDebug`, `assembleDemoDebug` | Successful | APKs and `final-build.log` |
| `assembleStandardDebugAndroidTest` | Successful, including new report workflow test | Instrumentation APK; execution not performed |
| `assembleStandardRelease`, `assembleDemoRelease` | Successful; R8 and resource shrinking executed | Unsigned optimized APKs and both mapping files |
| `bundleStandardRelease` | Successful, unsigned bundle | AAB; no META-INF RSA/DSA/EC signing entries |
| `lintStandardDebug`, `lintDemoDebug` | Each: 0 errors, 30 warnings, 1 hint | Fresh XML/HTML/SARIF |
| Final combined verification | Exit 0; `BUILD SUCCESSFUL in 2m 27s`; 228 tasks, 54 executed/174 up-to-date | `build/stage2/final-build.log` |
| Whitespace validation | `git diff --check` passed | Local check before commits |
| Android instrumentation execution | Not run | No connected device; AVDs not started |
| Current signed release / physical verification | Not run | New release outputs deliberately unsigned |
| Current coverage | Failed dependency resolution; no new coverage result | Three coverage attempt logs below |

The 54 tests are unique scenarios run in both flavors (108 executions), not 108 different tests.
Nine new JVM scenarios cover internal CSV persistence/errors, deterministic observed-day
forecasting, hourly scaling, gaps, boundaries, object isolation, reactive snapshot updates,
unreadable history, explicit demo and replaced-object behavior.

New Android regressions check missing content/invalid attachment metadata without deletion
and generate/open all three report pages inside Compose with isolated files. There are now
11 Android test files and 27 test annotations. They are compiled, not claimed to pass.

## Evidence preservation and artifact identity

Independent new evidence copy: `C:\Projects\PW06-stage2-evidence-20261201`.
It contains outputs (including mappings), JVM XML/HTML reports, fresh lint reports and logs.
All 61 copied output/test-result files compared by SHA-256: zero mismatches.
The tracked machine-readable inventory is [evidence/stage2-results.json](evidence/stage2-results.json).
Source commit and all six APK/AAB hashes and sizes are recorded there.

| Artifact | SHA-256 |
|---|---|
| Standard debug APK | `efd24b113bcb4add137198466aa85110c52f89f6577b5c75bb5e766857973ca4` |
| Demo debug APK | `be5dd1aa86b9c52d8f843aeb8759de36aa449d31d92ef272122278feef415661` |
| Standard instrumentation APK | `574598f4b6e0f46e6668fa0bfd1802ad606cb448d5d202910c7095a515dcf6eb` |
| Standard unsigned release APK | `8b0360520aeb31c5d4dd95b150dc9761ab541e418c28d3363e336101a7ca1f0a` |
| Demo unsigned release APK | `2ed92a6050d609c5e29ea9c039b581e3c4b8f1248d130b5599c80c3d28c68bc3` |
| Standard unsigned AAB | `82a04e56b2f4f1c28e4b4b1adc026bd77f616e93e66964a8a9a5b7d5f71c8d82` |

Do not install an unsigned release APK or describe it as a new verified signed release.
Historical signed binaries in `tmp/pw06-release` remain unchanged and target older source.

## Coverage blocker: reproduced, not inferred

1. `-Offline -Coverage`: exit 1. `org.jacoco:org.jacoco.agent:0.8.14` is not cached.
   Log: `build/stage2/coverage-offline.log`.
2. `-Coverage` online: exit 1. Java rejects certificate chains with PKIX errors for
   Google Maven and Maven Central. Log: `coverage-online.log`.
3. Process-only Windows trusted-root-store retry: failed with
   `SSLInitializationException: problem accessing trust store`.
   Log: `coverage-windows-trust.log`. No trust-all handler or TLS-validation bypass used.

Stage 3 must resolve the JBR/Gradle repository trust configuration securely, retrieve the
agent/report dependencies, and rerun the documented task. This did not block normal JVM
tests or compilation, which succeeded with the existing cache. The older `jvm-isolated`
coverage report is retained: 316/318 lines, 396/495 branches, 4070/4399 instructions on
the historical selected 44-test JVM subset. It is not coverage of current source or Android.

## Lint and remaining acceptance checks

Fresh lint warnings are UseKtx (12), GradleDependency (8), UseTomlInstead (6),
ApplySharedPref (2), StaticFieldLeak (1), DataExtractionRules (1); hint:
AutoboxingStateCreation (1). These were not suppressed. `AlertCenter.get` uses
`context.applicationContext`; its singleton context warning still needs runtime review.
Dependency-upgrade suggestions were not applied indiscriminately to a working project.

Pending Android work: real sensor vectors/animation, complete CSV/JSON SAF and recovery
flows, forecast updates after saved records, gallery/photo/PDF/DOCX handling, report
layout/preview/export, resource lifecycle and memory behavior, theme persistence,
notification permission/actions/snooze/reboot, rotation/large text and cross-version use.

Special instrumentation arguments must be exercised separately, not silently counted as
passes: `screenshotPrefix` for evidence scenarios, `permissionDenied=true` on API 33+,
`phase=prepare` then reboot and `phase=verify`, and `verifyPersistedResult=true` for the
persisted snooze result. A backend test assumes two available sensors. Record every skip.
Use the existing test source and capture plan for timing/reboot procedures; do not invent
results from a successful instrumentation APK build.

Stage 3 can start from the committed implementation and preserved artifacts. JVM testing
and compilation are ready; coverage has the explicit environment blocker above. Final
81–100% acceptance additionally requires Android execution, final signed/optimized release
verification, real screenshots/video, refreshed academic report/presentation, owner-supplied
Play contact/privacy information and an independent final audit. No push or publication occurred.

## Stage 3 — verified 2026-12-01 (supersedes Stage 2 execution blockers)

Tested source: `22b87bf15529c8b2b8671fae166ed7fe8ea0877a`; correction commits:
`5469b4a8443e2dcecd619892a996be2c85a926bc` and `22b87bf`. Final documentation commit
does not change tested application/test source. Repository remains the isolated PW06 tree.

JBR 25.0.3, SDK 37.0, wrapper 9.6.0 and JaCoCo 0.8.14 ran successfully. The PKIX
failure came from Avast HTTPS inspection trusted by Windows but absent from JBR.
Windows chain validation and trusted-root matching preceded export of the public root.
`tools/New-LocalJavaTrust.ps1` reproducibly clones JBR cacerts and imports that root
into the evidence-local trust store, used only through process Gradle options. No TLS
bypass, insecure repository or system-wide trust change. Root SHA-256:
`85efe373c01f2659333cbe440b2c70dc2efa10e4aadcee73c93465ace66805d2`.

Fresh JVM: **standard 54 passed / 0 failed / 0 errors / 0 skipped; demo 54/0/0/0**.
Both application debug flavors and both instrumentation APKs compiled successfully.
No successful regression suite was repeated after the final source freeze.

Android devices are emulators: Medium_Phone_API_37.0 (Android17/API37, emulator-5556)
and Pixel_6 (Android16/API36, emulator-5558), both sdk_gphone64_x86_64 guests.
Boot completion, stopped boot animation and unlocked user were checked. No unrelated
applications/data were cleared. Gradle removed its own newly installed test target
after the connected run; it was restored for explicit scenarios. Reboot was real,
and the verification phase waited for boot completion/unlock.

| Current run / AVD | Passed | Failed | Skipped |
|---|---:|---:|---:|
| `final-api37-counted` / emulator-5556 | 27 | 0 | 0 |
| `final-api37-guarded-ready` / emulator-5556 | 0 | 0 | 8 |
| `final-api36-source22b` / emulator-5558 | 27 | 0 | 8 |
| `final-api36-permission-denied` / emulator-5558 | 2 | 0 | 0 |
| `final-api36-virtual-sensors` / emulator-5558 | 3 | 0 | 0 |
| `final-api36-reboot-prepare` / emulator-5558 | 1 | 0 | 0 |
| `final-api36-reboot-verify` / emulator-5558 | 0 | 1 | 0 |
| `final-api36-persisted-snooze` / emulator-5558 | 0 | 1 | 0 |
| `final-api36-channel-blocked` / emulator-5558 | 1 | 0 | 0 |
| `final-api37-ui-snooze` / emulator-5556 | 1 | 0 | 0 |

There are 35 unique Android scenarios: 27 normal and 8 guarded. Default skips remain
skips, even when their explicit run later passes. Reboot prepare/verify are two
executions of one logical scenario; the persisted-snooze phase is additional evidence,
not a new unique test. Across the two AVDs all 35 were exercised; screenshot methods
named physical provide emulator surrogates only. Real snooze delivery was awaited,
never forced. Permission denial, delivery/actions, channel blocking, sensors/UI,
SAF CSV/JSON, recovery/persistence, attachments, PDF, resources, themes and forecasting
were exercised. Physical motion/calibration remains unverified. Reboot verification FAILED: expected SHOWN, observed SCHEDULED after the wait. Persisted settings checks succeeded before that assertion. Instrumentation force-stops its target on finish, so harness/boot-receiver interaction must be investigated before a reliability claim. The persisted-snooze phase also FAILED (referenced journal entry absent / NoSuchElementException), despite successful real snooze delivery in the normal suites. Both remain unresolved; neither is dismissed as emulator-only.

Current full production scope (standardDebug original Kotlin class directory, no
manual production exclusions):

| Scope | Lines | Branches | Methods | Instructions |
|---|---|---|---|---|
| Jvm | 371/1812 (20.47%) | 453/1793 (25.26%) | 165/812 (20.32%) | 4695/32527 (14.43%) |
| Android | 1705/1812 (94.09%) | 1208/1793 (67.37%) | 732/812 (90.15%) | 28836/32527 (88.65%) |
| Combined | 1718/1812 (94.81%) | 1316/1793 (73.40%) | 739/812 (91.01%) | 29353/32527 (90.24%) |

Combined coverage unions standard JVM and current Android execution probes against
identical original class IDs. Flavor/device percentages are never added. Test classes
and dependency JARs are outside the analyzed project directory. JaCoCo applies normal
compiler-generated-code filtering; inline Kotlin/Compose helper source entries may
appear alongside 33 handwritten production Kotlin files. Standard/demo official JVM
reports and the official connected Android report are also preserved. Historical
44-test `jvm-isolated` coverage is not current coverage. No invented numerical threshold.

Corrections: API37-incompatible Espresso reflection replaced with stable Espresso3.7/
runner1.7/UiAutomator2.4.1; resource selection follows uptime identity during sliding
windows and has accessible controls; SensorManager uses applicationContext across
rotation; legacy backup disabled and all cloud/transfer domains excluded. Regression
fixtures/scrolling/IME/SAF selectors and snooze-cleanup assertions were made reliable.
Eight meaningful Android scenarios were added; JVM tests remain54. The annotation and
test-count checks reject partial runner success. Raw runner completion and declared
case counts are validated. Exploratory failures, incomplete launcher attempts and the
one-test selector run remain preserved and are superseded by counted final results.

Lint: **each flavor 0 errors, 35 warnings, 1 hint**. UseKtx12, UseTomlInstead8,
GradleDependency7, NewerVersionAvailable4, ApplySharedPref2, StaticFieldLeak1,
AndroidGradlePluginVersion1; AutoboxingStateCreation1 hint. Every instance has severity,
location, relevance, runtime effect and disposition in `quality/lint-dispositions.json`
and CSV outside Git. AlertCenter's private factory uses applicationContext; synchronous
journal commits retain durability before alarms (physical latency remains to measure).
Other findings are style/update notices, not suppressed to obtain a zero-warning score.

Actual Android-generated PDF was exported and all three pages rendered/visually checked:
readable Ukrainian text, chart/table/footer, no clipping in the fixture, total775 kWh,
mean25 kWh/day. Bounded image/PDF work, cancellation propagation, CSV snapshot merge,
forecast units/input selection and resource lifecycle were reviewed. Process CPU is
explicitly distinguished from total device CPU. See external `quality/technical-review.txt`.

Evidence: `C:\Projects\PW06-stage3-evidence-20261201`, with raw Gradle logs,
JUnit XML/HTML, native connected reports, derived direct-run protocol XML, current
JaCoCo HTML/XML, lint, device/runtime logs, APKs and original analyzed classes.
`stage3-inventory.json` lists SHA-256 files; `SHA256SUMS.txt` hashes that inventory.
The tracked compact record is [stage3-results.json](evidence/stage3-results.json).
Exact commands are in each run's command.json and preserved orchestration scripts/logs.
Coverage replay: invoke `tools/Invoke-Stage3Gradle.ps1 -Coverage` with tasks
`:app:stage3JvmCoverageReport,:app:stage3AndroidCoverageReport,:app:stage3CombinedCoverageReport`
and `-ExtraArguments @('-Ppw06AndroidCoverageDir=<current validated .ec pool>')`.
Full Gradle normal-suite replay uses `-ScenarioSelectionFile <scenario-inventory.json>`;
special arguments/prerequisites are captured per run. Trust-store options remain local.

Unresolved Stage3 blocker: diagnose and correct post-reboot delivery/test-harness interaction and missing persisted-snooze journal entry, then rerun the affected scenario. Stage4 essentials: genuine sensor/resource behavior and OEM background restrictions;
signed optimized release installation/signature/runtime checks; physical screenshots/
video; final academic documentation and independent audit. External attachment SAF
provider/permission-removal races, image-format variety, sustained memory/frame profiling
and versions below API36 remain specific verification gaps. No physical or signed-release
verification, advanced acceptance, push/merge/publication or Stage4 execution is claimed.
Optional demo UI smoke was cancelled while queued at the user's prioritization request.

Final Android execution totals: **62 passed / 2 failed / 16 skipped**, including repeated scenarios/phases across the final runs above. Failed reboot/persisted-snooze execution data is preserved; the current Android coverage pool contains completed passing/skipped runs (see external coverage-inputs.json). Active emulator logs are marked volatile in the inventory; frozen snapshots are hashed separately.


## Stage 3 reliability closure — 2026-12-01

This closure supersedes the two unresolved failures in the preceding historical run.
Test changes: `f7c003b73bafb4ca540600d987ba01653796b3d3`; final host harness:
`e627560c5ff8e824acaad6e9b995d024aa98c635`. No production code, dependencies or
Gradle configuration changed. The production tree and all 197 raw production class
files match `22b87bf15529c8b2b8671fae166ed7fe8ea0877a` exactly.

**Persisted snooze root cause:** the old test looked for revision1 after cleanup CANCEL
advanced it to revision2. Saved entries are present in the original journal; there was
no demonstrated journal loss. The new cycle uses a unique UUID and exact id, records
completion only after actual redelivery and cleanup, then immediately verifies the
same id/due/status/revision2 in a fresh process. Missing prerequisites fail explicitly;
no dependency on another suite's title/order or incidental journal history.

**Reboot root cause/classification:** the old verifier restarted target instrumentation
while waiting for boot delivery and imposed a four-minute deadline unsupported by the
inexact-alarm contract. Target instrumentation has force-stop/restart side effects,
so it cannot serve as a neutral observer of that target's pending alarm. Original
logs do not establish one exclusive low-level cause for that historical timeout.
In particular, alarms survived prepare completion in this closure run: the earlier
blanket suggestion that instrumentation finish always cancels alarms is not supported.
This is a test-method/timing defect; no application defect was reproduced.

`tools/Invoke-ReliabilityVerification.ps1` prepares a unique fixture, normally launches
the app before reboot, verifies boot completion/unlock and changed boot identity,
then reads the journal and system NotificationRecord externally. It does not launch
the app after reboot, mutate notification state, send synthetic delivery broadcasts,
force alarms, change the clock or request exact-alarm privileges. Only after natural
SHOWN plus an actual notification does it start instrumentation to check durable state,
sensor selection, theme and reading persistence. The host allows Android's documented
up-to-one-hour unrestricted inexact window. Battery/idle/alarm diagnostics are retained.
See [Android alarm timing](https://developer.android.com/develop/background-work/services/alarms)
and [AOSP instrumentation lifecycle](https://android.googlesource.com/platform/frameworks/base/+/393d109f644c94a73ea853b7121992b7bacce585/services/core/java/com/android/server/am/ActivityManagerService.java).

The persisted-result launches also encountered ART instrumentation DEX-loading startup ANRs before any JUnit testcase, during concurrent build load. Main-thread traces stop in ActivityThread.initInstrumentation/DexFile.openDexFileNative, not application code. Only those unexecuted verifier phases were retried sequentially after build load ended; both passed. Failed startup reports remain environmental attempts, not passed tests. Avoid concurrent heavy builds during cold instrumentation startup.

The first passive observer hit two Windows PowerShell5 parsing issues (XML name
attribute shadowing and JSON-array pipeline enumeration). Those attempts are retained
as host-tool failures, not Android test failures. Observation resumed on the already
rebooted emulators without replaying boot, launching the target or forcing delivery.
Paired marker boot counters and commands prove the real reboot; system notification
records and SHOWN journals prove actual delivery before verifier startup.

| Refreshed reliability executions | API36 | API37 |
|---|---:|---:|
| Reboot prepare | 1 passed | 1 passed |
| Reboot durable-state verification after external delivery proof | 1 passed | 1 passed |
| Real five-minute snooze/redelivery/cleanup | 1 passed | 1 passed |
| Immediate fresh-process persisted-result verification | 1 passed | 1 passed |

Fresh reliability: **8 passed, 0 failed, 0 skipped, 0 blocked**. Combining retained
unchanged cases and these replacements yields **35/35 distinct Android scenarios with
passing evidence**, not a newly repeated full suite. Historical16 default guard skips
remain skips; earlier two failures remain in history and are superseded, not erased.
Emulators remain API36 Pixel_6 and API37 Medium_Phone_API_37.0, not physical phones.

JVM **54/54 standard and54/54 demo**, no failures/errors/skips, remain valid. They
were not rerun: all20 native JUnit XML files match the retained baseline by SHA-256,
and Gradle reports the standard suite UP-TO-DATE during coverage generation. Unaffected
normal Android27/flavor-device results and earlier explicit specials are reused with
their original source commits, not relabeled as fresh execution. Both debug flavors
remain compiled; both changed instrumentation APK flavors were rebuilt successfully.

Refreshed full-scope compatible coverage:

| Scope | Lines | Branches | Methods | Instructions |
|---|---|---|---|---|
| Jvm | 371/1812 (20.47%) | 453/1793 (25.26%) | 165/812 (20.32%) | 4695/32527 (14.43%) |
| Android | 1705/1812 (94.09%) | 1209/1793 (67.43%) | 732/812 (90.15%) | 28836/32527 (88.65%) |
| Combined | 1718/1812 (94.81%) | 1316/1793 (73.40%) | 739/812 (91.01%) | 29353/32527 (90.24%) |

No manual production exclusions; original project class directory, JaCoCo normal
generated-code filtering. JVM/Android probes are unioned against identical bytecode,
never summed from XML. Boot-process delivery is separately proven at runtime; target
instrumentation does not automatically record the pre-instrumentation boot process's
probes. Source/class inventory and input hashes are retained. Historical44-test subset
coverage remains historical. Current reviewed lint is unchanged: each flavor0 errors,
35 warnings and1 hint; no production/configuration change required a redundant lint run.

Evidence addendum: `C:\Projects\PW06-stage3-evidence-20261201\closure-4ef4bfa`.
Raw8 phase reports, commands, JUnit protocol XML, both boot/delivery proofs, before/after
alarms, journals, process markers, runtime logs, refreshed JaCoCo HTML/XML, execution
data and instrumentation APK hashes are retained. `closure-results.json` maps every
current scenario to its exact source commit. `closure-inventory.json` and SHA256SUMS.txt
seal the addendum. The original Stage3 inventory and exploratory failures are unchanged.
Replay: invoke `tools/Invoke-ReliabilityVerification.ps1 -Serial <emulator> -RunPrefix
<new-unique-name> -Mode All -EvidenceRoot <new-evidence-root>` after installing the
coverage-enabled standard target/test APKs. Do not start another target instrumentation
or reinstall/clear the target during the external post-boot observation phase.

**Stage3 automated quality gates are closed; Stage4 is ready to begin separately.**
No unresolved critical application defect was demonstrated. This does not certify
advanced-level acceptance. Remaining tasks are genuine motion/resource calibration,
OEM background/Doze/reboot behavior, signed optimized-release install/signature/runtime,
external URI/provider races and image-format variety, sustained physical memory/frame
profiling, real screenshots/video, academic documentation and independent final audit.
API26–35 compatibility is not established by API36/37 emulator execution. No physical
verification, final academic report, publication or Stage4 execution was performed.

## Stage 4 — physical signed-release verification, 2026-12-01

Tested release source `e128692cbdacf1d1b43eef93d287f9682e370295`; production EXIF correction `fc81a4c66206e8b53df8106ec8160e0bd5f87d17`. Original camera JPEG was sideways; sampled preview/thumbnail now honor all eight EXIF orientations without altering original bytes. Two new Android regressions passed. Gallery failures were harness readiness/provider-name/blocking-wait defects; the original preview assertion now passes with a suspending wait. Historical failed runs remain preserved.

Fresh JVM:54/54 standard and54/54 demo, zero failed/skipped. API37:29 distinct normal scenarios passed (28 suite passes plus corrected gallery), zero final failures/skips. Stage3 eight unaffected guarded scenarios and API36/37 reliability results retained; they are not described as fresh Stage4 runs. Both debug/test flavors compiled. Both final signed optimized release APKs and standard AAB built; signatures, bundletool validation, all95 AAB content signatures and physical installed-APK SHA equality verified. R8/shrinking tasks and mappings preserved.

Current full-production coverage (JaCoCo execution-data union): lines1725/1822 (94.6762%), branches1284/1797 (71.4524%), methods728/812 (89.6552%), instructions29172/32578 (89.5451%). JVM-only and Android-only denominators are in stage4-results.json. Historical Stage3 coverage remains separately identified; current scope does not mix old guarded probes. Fresh lint per flavor:0 errors,36 reviewed warnings,1 hint. Added warning is dependency-catalog style only; no critical production defect remains identified.

Samsung SM-A546B Galaxy A54, Android16/API36, wireless ADB: real sensors/video/settings; actual CSV/JSON import/export, validation/conflicts/filter/chart, persisted forecasts and reactive update; actual camera JPEG, PNG, DOCX and PDF import/preview, rename/sort/filter and process-death persistence; actual three-page analytical PDF (827.5kWh,35 rows), all pages visually inspected; CPU/RAM/battery/history and theme persistence. Signed standard installed and run on A54; final signed demo installed/launched on API37 emulator. Device settings restored; no unrelated application/data was removed.

Evidence: `C:\Projects\PW06-stage4-evidence-20261201`; current artifacts/signatures/coverage/regressions under `revision-exif`; actual exports and originals under `physical`. Machine results and screenshot captions are in [stage4-results.json](evidence/stage4-results.json) and [stage4-screenshots.md](evidence/stage4-screenshots.md). External inventory hashes every preserved evidence file; signing material remains private outside Git/evidence. Initial releases, failures and screenshots remain preserved with their own provenance.

Limits: one physical model/API; no physical reboot or prolonged OEM idle/battery-management reliability claim; sound affected by unchanged Samsung silent/DND settings; WebP/provider-race/stress combinations not repeated physically. Short performance snapshot:47,093KiB PSS;22/501 janky frames (4.39%), p95=18ms, not sustained profiling. Play owner contact/privacy/App Content fields remain owner work before any publication. Academic documentation and independent final audit remain subsequent stages; advanced acceptance is not declared. No Stage5 report generation, push, merge or publication.

## Stage 4 closure addendum — 2026-12-02

See [Stage4 technical closure](stage4-closure.md) for final source binding, artifact hashes, lesson results, current coverage and explicit limits. Physical snooze scheduling/persistence passed, but redelivery before cleanup remains **unverified**, not passed; Stage3 emulator results are separate. Interrupted cleanup is now verified: journal terminal, no own active notification/alarm, timeout600000ms, System app theme and original denied notification permission restored. Source is unchanged e128; closure changes are documentation only. Evidence inventory and all original failures remain preserved. Stage5 academic generation/publication has not started.


## Stage 5 closure — 2026-12-04

Final Ukrainian report DOCX/PDF45 pages and demonstration PPTX/PDF14 slides completed
from existing drafts through Google Docs/Slides; no Office activation or production changes.
84 methodology questions answered,9 source-checked listings,24 selected physical screenshots
(29 report figures). All45 PDF pages and14 slides visually reviewed;48 TOC references correct;
0 blank pages/out-of-page text. Final DOCX independently reimported/rendered:45 pages,
43 title/body pages pixel-identical; two TOC pages have correct entries without dotted leaders.
Raw Stage4 JUnit, JaCoCo and lint XML recounted; verified values preserved, no application tests rerun.
Actual38-record CSV/JSON,3-page PDF and25.036s physical video included byte-identically.
See [Stage5 closure](stage5-closure.md), [results](evidence/stage5-results.json),
[requirements mapping](evidence/stage5-requirements.json) and [evidence index](evidence/README.md).

Physical Samsung snooze redelivery remains unverified. Editorial review found screenshot37
shows SHOWN while the machine closure retained unverified; report§11 records this discrepancy
for Stage6 correlation rather than reclassifying a pass. Extended OEM idle/reboot, broader
compatibility, external forecast accuracy, owner Play fields and public GitHub URL remain
limited/pending. Classroom comment is a draft. Ready for independent final audit; no final
advanced acceptance, push, merge, Google Play publication or Classroom submission.


## Post-audit documentary corrections — 2026-12-04

All three independent-audit remarks closed: complete local Play metadata package (confirmed email, privacy policy, Data Safety/App Content/IARC answers, seven authentic RGB store screenshots); corrected14:54:16 SCHEDULED versus14:55:47 screenshot37 SHOWN chronology with physical system redelivery still UNVERIFIED; current signed e128 standard/demo APK and standard AAB prominently documented in release.md. Report§10.3 and necessary stale status statements synchronized through Google Docs; presentation only slide14 updated. Academic homework27 preparation complete; actual public policy hosting/in-app access, Console/IARC and publication remain future steps. No production modifications, phone connection or repeated technical tests. See [final-corrections.md](final-corrections.md) and [audit-corrections.json](evidence/audit-corrections.json).
