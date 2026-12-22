#!/system/bin/sh
# Read-only manual diagnostic action.
printf '%s\n' 'JARVIS Android V0.1.1 - read-only module check'
printf 'Kernel: '; uname -r
printf 'Android: '; getprop ro.build.version.release
printf 'Model: '; getprop ro.product.model
printf '%s\n' 'Battery supplies:'
found=0
for d in /sys/class/power_supply/*; do
  [ -r "$d/type" ] || continue
  [ "$(cat "$d/type" 2>/dev/null)" = Battery ] || continue
  found=1
  printf '[%s]\n' "$(basename "$d")"
  for f in capacity voltage_now current_now temp charge_counter charge_full charge_full_design cycle_count status health; do
    p="$d/$f"
    [ -r "$p" ] && printf '  %s=%s\n' "$f" "$(cat "$p" 2>/dev/null)"
  done
done
[ "$found" = 1 ] || printf '%s\n' 'No readable battery supply node found'
