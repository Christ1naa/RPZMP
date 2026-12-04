# PW06 progress

## Stage 1 — accepted baseline

- Repository: `C:\Projects\RPZMP\tmp\pw06-isolated`, branch `feature/pw06`.
- Starting HEAD: `07c74c5f414954257d46980aacbaec44e2ee3443`, clean working tree.
- PW05 ancestor: `be84330c1289078eda5adb09f0fd15351137bbc4`.
- Dirty parent repository was not used for development.

## Stage 2 — functional audit and achievable implementation, 2026-12-01

Verified implementation commit: `0940e413cfef49d4cb85f30f38fd91732168f5e2`.
The following documentation commit records results without changing tested code.

Completed:

- Full local backup and hash/integrity/recoverability checks before editing; original
  documentation, release artifacts and signing material preserved outside tracked files.
- Original 278-page methodology inspected. The available filename has no `(1)` suffix;
  exact source hash and page mapping are recorded in the complete
  [requirements matrix](implementation-plan.md). Variant 1 confirmed from p.278.
- Existing PW05 sensor, notification, chart and lifecycle functionality retained.
- Forecasting now receives snapshots from the same Activity-scoped readings model as
  history, attachments and PDF. Selected-object observed-day mean; explicit insufficient
  data/unreadable states; deterministic hour conversion; clearly labeled optional demo.
- Explicit internal CSV snapshot save/read added alongside authoritative atomic JSON.
  Read-back validates and merges rather than silently replacing saved history.
- Energy charts retain a synchronized transition across record changes instead of
  restarting all shapes from zero. Animation API and data rules documented in code.
- Generated PDF can be opened and paged inside the app, reusing bounded rendering.
- Attachment scan validates metadata size/values and actual content, isolates inaccessible
  or damaged entries, preserves their files, and handles thumbnail permission failures.
- Resource history supports selecting individual measurements; CPU scope remains accurate.
- Verification script separates ordinary tests/coverage and supports explicit JBR/SDK/cache,
  both flavor compilations, lint and device execution with correct exit status.
- Nine targeted JVM regressions and two additional Android scenarios added; no replacement app.
- Fresh standard and demo JVM results: 54/54 each, no failures/errors/skips. Debug/test APKs,
  both optimized release APKs and standard AAB compiled. Both lint runs: 0 errors,
  30 warnings, 1 hint. Release artifacts are unsigned at this stage.
- Independent Stage 2 artifacts/reports/logs copied and checked; source/artifact association
  in [stage2-results.json](evidence/stage2-results.json).
- README, testing/release notes, capture plan and Play metadata updated. Icon/feature formats
  and short-description length checked against current official guidance. No publishing.

Remaining, with evidence boundaries:

- Coverage dependencies: offline agent missing; online Java certificate validation fails;
  Windows-root-store retry also failed. Secure trust configuration repair is needed.
- Android tests are compiled, not executed. No device is connected; existing AVDs were
  inventoried but not started. Hardware-dependent and special-argument scenarios remain.
- New release outputs are unsigned. Historical signed binaries are retained separately;
  they do not prove the revised app's optimized runtime behavior.
- Current runtime screenshots/video, compatibility checks, final academic documents and
  independent final audit are pending. Historical rendered report pages are not app evidence.
- Contact/privacy policy and Play App content declarations need the owner's actual values
  if a real publication is ever pursued. No Google Play or GitHub publication was performed.

See [verification.md](verification.md) for commands, raw report locations, hashes, exact
results, failed attempts, lint findings and Stage 3 entry conditions. The full practical
work and the advanced grade are not declared complete.

## Stage 3 — automated technical verification, 2026-12-01

- Tested source `22b87bf15529c8b2b8671fae166ed7fe8ea0877a`; secure local Java trust
  repair resolved JaCoCo0.8.14. Both JVM flavors54/54 passed; both debug/test variants compiled.
- API37 normal27 passed; API36 normal27 passed with8 guarded skips. Separate guarded
  scenarios exercised permissions, actions/snooze, actual emulator reboot, channels and
  virtual sensors. Post-reboot notification verification failed (SCHEDULED rather than SHOWN), and persisted-snooze verification failed (journal entry absent); both remain acceptance blockers. Skips are reported separately; no physical evidence claimed.
- Current JVM/Android/combined full-scope coverage and both lint reports generated.
  Counts/denominators are in verification.md and evidence/stage3-results.json.
- Corrected resource-window selection, sensor context retention, backup exclusions and
  test compatibility/reliability. Added8 meaningful Android regressions, preserved raw
  failed attempts and original evidence. Actual three-page PDF visually checked.
- Evidence: C:\Projects\PW06-stage3-evidence-20261201; hashed machine-readable inventory.
  Existing Stage1 backup and Stage2 evidence remain untouched. Local commits only.
- Stage4 entry is conditional on resolving reboot delivery and persisted-snooze verification; physical and signed optimized-release verification, documentation
  completion and independent audit. No advanced acceptance or final academic report.

## Stage 3 closed — reliability addendum, 2026-12-01

- Both previous failures classified as harness/timing defects; production unchanged.
  Snooze journal entries existed at revision2; exact token/id pairing replaces the
  stale revision1/title lookup. Reboot is observed externally before target verifier.
- API36 andAPI37: reboot prepare/verify and actual snooze/persisted phases all passed:
  8/8 fresh executions; 0 failed/skipped/blocked. All35 distinct Android scenarios have
  passing evidence across retained unchanged tests and refreshed reliability phases.
- JVM54/54 per flavor reused with identical production class files and raw XML hashes.
  Coverage refreshed; lint findings retained/reviewed. Counts/scope in verification.md.
- Exploratory failures and historical16 default guard skips remain preserved.
  Evidence addendum: C:\Projects\PW06-stage3-evidence-20261201\closure-4ef4bfa.
- Stage4 ready for physical and signed optimized-release verification, real evidence,
  final academic documentation and independent audit. Stage4 has not started; the
  complete practical work and advanced acceptance are not declared finished.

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
