# JARVIS Android

A personal Android assistant foundation with KernelSU / KernelSU Next integration.

## Current release: V0.1.2 logging and UI foundation

V0.1.2 remains a **read-only diagnostic prototype**. It is not yet an AI assistant and does not provide voice wake-word, speech recognition, autonomous actions, or a general-purpose shell.

### App features
- Root availability check through the Android `su` interface.
- Read-only device, build, kernel, battery, memory and storage diagnostics.
- KernelSU module listing with disabled and pending-removal markers.
- A single background diagnostic worker, duplicate-tap protection and a 20-second command timeout.
- No arbitrary shell input exposed in the UI.
- Local JSONL event logs for app lifecycle, diagnostic runs, Root command outcomes and uncaught exceptions.
- User-confirmed Android logcat snapshot collection (latest 500 lines), stored locally and included in manual export.
- INFO / WARN / ERROR filters, log rotation, seven-day pruning, basic secret-pattern redaction, manual sharing and clear controls.

### KernelSU module
The optional module writes a small status marker under `/data/adb/jarvis`. It does not tune CPU/GPU, change SELinux, alter boot properties, replace partitions, or modify user data. The marker is not an app-to-module IPC bridge.

## Target device profile

The first intended device is OnePlus 9 Pro (`lemonadep`) running crDroid 13 / Android 17, kernel `5.4.302-qgki`, and KernelSU Next v3.4.2-legacy in BUILT-IN (GKI1) mode with Kprobes. The reported environment also includes SUSFS v2.3.0, Zygisk Next 1.5.3, LSPosed 2.2.3, HMA-OSS Zygisk oss-179, and Box for APatch 1.2.9.

This profile is a development reference, not proof of runtime compatibility. See [DEVICE_PROFILE.md](DEVICE_PROFILE.md).

## Logging and privacy

Logs are stored in the app-private `filesDir/jarvis-logs` directory. Event logs rotate at 512 KiB per file with one active file and up to three archives; files older than seven days are pruned when the logger initializes. Android logcat collection is opt-in, requires the user to confirm, and reads a bounded snapshot through Root. Export is manual. Logcat may still contain personal information that automated redaction cannot reliably detect; inspect the export before sharing. Clearing logs removes both event history and the saved system snapshot.

## Safety model

- V0.1.2 executes only fixed diagnostic scripts authored in the app.
- No user-supplied command string is passed to `su`.
- Root is requested only after the user taps a diagnostic action.
- Commands have a 20-second timeout.
- The app does not attempt to hide Root, bypass app integrity checks, or depend on Zygisk/LSPosed/SUSFS.
- Review [SECURITY.md](SECURITY.md) before installing or granting Root.

## Build

Requirements: JDK 17, Android SDK platform 35, Android Gradle Plugin 8.7.3 and Gradle 8.9.

```bash
gradle lintDebug testDebugUnitTest assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

Install:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Build the KernelSU module ZIP

```bash
cd ksu-module
zip -r ../JARVIS-KSU-V0.1.1.zip module.prop service.sh action.sh uninstall.sh
```

Install through KernelSU Next > Modules > Install from storage. Actual installation and lifecycle behavior still require device validation.

## Validation status

CI validates compilation, Android Lint, the unit-test task, shell syntax and ZIP layout. **There are currently no meaningful unit-test cases**, so a green test task is not evidence of behavioral coverage. CI success does not establish successful Root authorization, module installation, battery-node compatibility, background microphone behavior, or long-running operation on the target phone. Those require on-device tests.

## Product direction

JARVIS aims to combine the composable automation model of Tasker, the approachable trigger-condition-action model of MacroDroid, the inspectable flow model of Automate, and offline-first voice interaction — with a typed capability broker, explicit Root safety boundaries, verification, recovery and user-controlled memory.

See [PRODUCT_GAPS.md](PRODUCT_GAPS.md) for the competitor lessons, missing capabilities, priorities and release gates.

## Roadmap

- **V0.2:** typed diagnostic results, battery unit normalization, exportable reports and meaningful tests.
- **V0.3:** capability registry, permission broker interfaces, audit schema, dry-run preview, timeout and cancellation tests. Mutations remain disabled.
- **V0.4:** local memory with provenance, expiry, search, edit, delete and export.
- **V0.5:** foreground voice service, push-to-talk, local speech pipeline and custom wake-word evaluation.
- **V0.6:** reusable workflow engine with triggers, conditions, typed skills and run history.
- **V1.0:** hybrid AI orchestration with strict tool permissions, user approval and end-to-end validation.
