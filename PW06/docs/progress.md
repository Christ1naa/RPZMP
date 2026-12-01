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
