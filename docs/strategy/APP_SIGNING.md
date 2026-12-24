# JARVIS APK signing and upgrade continuity

## Policy

- The installed Android identity remains `dev.jarvis.android`. A stable signing certificate is required for Android to accept an in-place update.
- CI Debug APKs use a dedicated, persistent **Debug key**. This key is separate from the future **Release key**.
- Never commit keystores, passwords, private keys, or base64-encoded keystores to Git.
- Never use the Debug key for public Release distribution.
- The Release key must be backed up offline in at least two secure locations. Loss of the Release private key prevents future updates signed with that identity.
- A transition from an APK signed by an unavailable ephemeral key to the new persistent Debug key requires one uninstall/reinstall. Export diagnostic logs first; uninstalling clears app-local data. After the persistent Debug key is in use, later CI Debug builds can update in place.
- Switching between Debug and Release channels also requires uninstall/reinstall because they intentionally use different certificates.

## Create the Debug keystore now (Release key can be deferred)

Use JDK 17's `keytool.exe` in PowerShell. Work in a private directory outside the repository. The commands prompt for passwords; do not put passwords in command history.

```powershell
keytool -genkeypair -v -keystore .\jarvis-debug.jks -storetype JKS -alias jarvis-debug -keyalg RSA -keysize 3072 -validity 10000
keytool -genkeypair -v -keystore .\jarvis-release.jks -storetype JKS -alias jarvis-release -keyalg RSA -keysize 3072 -validity 10000
```

Keep the two keystore files offline and encrypted. Do not upload them as repository files or Actions artifacts.

To copy one keystore's base64 value to the clipboard (repeat for the other file):

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path .\jarvis-debug.jks))) | Set-Clipboard
```

## Add GitHub Actions repository secrets

Open **Repository → Settings → Secrets and variables → Actions → New repository secret**. To enable stable CI Debug updates now, add the four required Debug secrets. The four Release secrets are intentionally deferred until the first formal Release build:

| Secret | Value |
|---|---|
| `JARVIS_DEBUG_KEYSTORE_BASE64` | Base64 of `jarvis-debug.jks` |
| `JARVIS_DEBUG_STORE_PASSWORD` | Debug keystore password |
| `JARVIS_DEBUG_KEY_ALIAS` | `jarvis-debug` |
| `JARVIS_DEBUG_KEY_PASSWORD` | Debug key password |
| `JARVIS_RELEASE_KEYSTORE_BASE64` | Base64 of `jarvis-release.jks` (add before first Release build) |
| `JARVIS_RELEASE_STORE_PASSWORD` | Release keystore password (add before first Release build) |
| `JARVIS_RELEASE_KEY_ALIAS` | `jarvis-release` (add before first Release build) |
| `JARVIS_RELEASE_KEY_PASSWORD` | Release key password (add before first Release build) |

The workflow writes decoded keys only to the temporary runner directory and removes them when the runner is destroyed. Passwords and base64 values are passed through Actions secrets, not source files. If a set is partially configured, CI fails rather than silently using a different signing identity.

## Build behavior

- When all Debug secrets exist, `assembleDebug` signs with the persistent Debug key.
- Before Debug secrets are configured, CI emits a warning and uses the ephemeral runner key. Such APKs are test artifacts only and are not guaranteed to upgrade one another.
- Release signing is wired to the separate Release secrets. `assembleRelease` and `bundleRelease` fail unless the Release key is configured.
- Pull requests from forks do not receive repository secrets; their Debug artifacts are untrusted validation outputs and must not be used as upgrade packages.

## First migration checklist

1. Create both keystores locally and securely back them up.
2. Add all eight repository secrets.
3. Run Android CI and confirm the signing preparation step succeeds.
4. Inspect the resulting APK certificate fingerprint and record it in a private password manager/offline record.
5. Export JARVIS logs/settings you need from the currently installed build.
6. Uninstall the old ephemeral-signed build once, install the persistent-key Debug APK, and verify the app opens and the launcher label is `JARVIS`.
7. Install the next CI Debug APK over it to prove upgrade continuity without uninstalling.

Do not paste passwords or keystore contents into ChatGPT, Issues, commits, or logs.
