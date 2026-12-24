# JARVIS brand and naming standard

- Status: adopted 2026-12-25.
- Canonical product/display name: **JARVIS**.
- Platform descriptor: **for Android** / **面向 Android**. Use this only as a descriptive suffix in documentation and store/release copy, not as part of the installed app name.
- Android launcher label and system App Info label must be exactly `JARVIS`.
- In-app header, welcome copy, notification titles, shortcuts, share subjects and user-facing diagnostics should use `JARVIS`, without appending `Android`.
- Repository name `JARVIS-Android`, Gradle namespace `dev.jarvis.android`, and application ID `dev.jarvis.android` are technical identifiers. Keep them stable; do not rename the application ID as part of a display-name change because that would create a different Android app identity and break in-place upgrades/data continuity.
- APK/artifact filenames may include `android` and version/build metadata for technical clarity; they are not the product's displayed name.
- Keep the existing J monogram launcher icon and Liquid Glass visual direction. Do not create alternate product aliases.
- Acceptance: verify launcher label, Android App Info label, in-app brand header, notification/share text, and bilingual README all consistently identify the product as JARVIS.
