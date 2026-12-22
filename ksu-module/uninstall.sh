#!/system/bin/sh
# Remove only this module's status marker; preserve unrelated files.
rm -f /data/adb/jarvis/module-status.txt
rmdir /data/adb/jarvis 2>/dev/null || true
