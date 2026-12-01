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
