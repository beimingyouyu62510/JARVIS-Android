# JARVIS Android

A personal Android assistant foundation with KernelSU / KernelSU Next integration.

## V0.1 scope

- Native Android dashboard (Kotlin).
- Root availability check through `su`.
- Read-only device, kernel, battery, memory and storage diagnostics.
- KernelSU module status listing.
- Minimal KernelSU module with no boot-time tuning or system changes.
- AI, voice wake-word and autonomous task interfaces are deferred.

## Safety

V0.1 is diagnostic-only. The app runs fixed, locally authored read-only commands; it does not expose an arbitrary shell UI. The module does not change CPU/GPU settings, SELinux, boot properties, partitions, user data or installed modules.

Grant Root to the JARVIS app only after reviewing the source and trusting the build. Do not grant Root to an unverified APK.

## Build the Android app

Requirements:
- JDK 17
- Android SDK platform 35
- Android Gradle Plugin 8.7.3 (downloaded by Gradle)

From the repository root:

```bash
gradle assembleDebug
```

APK output:

```
app/build/outputs/apk/debug/app-debug.apk
```

Install with ADB:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The app invokes `su -c` only after a user taps a diagnostic button. Approve the request in KernelSU Next.

## Build the KernelSU module ZIP

From the repository root:

```bash
cd ksu-module
zip -r ../JARVIS-KSU-v0.1.0.zip module.prop service.sh action.sh uninstall.sh
```

Install the ZIP through KernelSU Next > Modules > Install from storage. Reboot if requested. The module has no boot-time tuning behavior.

## Compatibility

Initial target: ARM64 Android devices with KernelSU-compatible `su`. This project has not yet been tested on every ROM or Android 17 build. The initial app uses compileSdk 35; newer platform-specific features will be added after device validation.

## Roadmap

- V0.2: structured diagnostics, report export, command allowlist.
- V0.3: voice interaction and custom wake-word engine.
- V0.4: task planner and permission broker.
- V1.0: hybrid AI integration and verified autonomous workflows.
