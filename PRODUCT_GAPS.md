## Latest verified checkpoint — 2026-12-25

- Code SHA `a337bb2bf62fbfbbcda362e48b58dd7e38f7d10e` passed exact-SHA fast CI run `51633143468`: shell validation, KernelSU ZIP validation, Android Lint, JVM tests, instrumentation-source compilation, Debug APK build and APK/module artifact uploads all succeeded.
- Recovery-review cross-store retention is fixed in this SHA: persisted review references protect terminal task snapshots; unavailable review storage fails closed for terminal-snapshot eviction; startup validates references against all retained snapshots.
- API 35 full instrumentation for this SHA and OnePlus 9 Pro / crDroid Android 17 / KernelSU Next physical-device validation remain pending.
- Current next implementation batch: give `system.logcat.capture` a capability-specific bounded output budget that can retain its requested 500 lines while staying below the local snapshot cap. Then update this checkpoint with exact-SHA evidence.
- Other open items: missing LICENSE (user decision required), CI action deprecation warnings, MainActivity size/maintainability.
