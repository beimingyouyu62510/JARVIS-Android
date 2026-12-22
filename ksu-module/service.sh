#!/system/bin/sh
# V0.1.1: publish a minimal status marker only; no system tuning or policy changes.
JARVIS_DIR=/data/adb/jarvis
mkdir -p "$JARVIS_DIR" || exit 0
chmod 0700 "$JARVIS_DIR"
printf '%s\n' 'JARVIS Android module active (read-only V0.1.1)' > "$JARVIS_DIR/module-status.txt"
chmod 0600 "$JARVIS_DIR/module-status.txt"
