#!/system/bin/sh
# V0.1 intentionally performs no boot-time changes.
mkdir -p /data/adb/jarvis
chmod 0700 /data/adb/jarvis
echo "JARVIS Android module active (read-only V0.1)" > /data/adb/jarvis/module-status.txt
chmod 0600 /data/adb/jarvis/module-status.txt
