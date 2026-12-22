# Device profile

## Primary development target

| Item | Reported value |
|---|---|
| Device | OnePlus 9 Pro |
| Device codename | lemonadep |
| ROM | crDroid 13 |
| Android | 17 |
| Kernel | 5.4.302-qgki-g20ad04a66594 |
| Kernel build | #1 Tue Dec 22 11:15:11 EET 2026 |
| Root manager | KernelSU Next |
| KernelSU Next | v3.4.2-legacy (33355-5) |
| Manager app | v3.4.2 (33355-5) |
| Installation | BUILT-IN (GKI1) |
| Hook mode | Kprobes |
| SUSFS | Supported, v2.3.0 (GKI) |
| Zygisk | Enabled through Zygisk Next 1.5.3 (880-22a1bf5-release) |
| LSPosed | v2.2.3 (7982) |
| HMA-OSS Zygisk | oss-179 |
| Box for APatch | 1.2.9 (3b9fa58), Mihomo TUN, redir-host DNS, IPv6 enabled |

The four listed modules were shown enabled in the user's KernelSU module screenshot. Zygisk Next reported successful zygote and zygote_secondary injection and KernelSU Root.

## Compatibility boundaries

- KernelSU integration must use the standard `su` interface first; do not assume a specific kernel patch ABI.
- The app must remain useful without Zygisk, LSPosed, HMA-OSS, SUSFS or Box.
- Network-dependent AI features must tolerate VPN/TUN routing, DNS changes, proxy transitions and offline operation.
- Android 17 background execution and microphone restrictions must be handled through supported Android APIs; Root is not a substitute for foreground-service permissions.
- Battery supply nodes vary by kernel/device. Diagnostics discover battery-type power supplies rather than assuming a fixed `battery` directory.

## Not yet verified

The profile is based on user-provided settings and screenshots. The following still need on-device verification:
- Exact KernelSU command behavior and authorization UX from the built APK.
- Whether `ksud -V` is available in PATH.
- KernelSU module install, boot service and uninstall lifecycle.
- Battery node availability and units.
- Runtime behavior under screen-off, Doze, reboot and network transitions.
