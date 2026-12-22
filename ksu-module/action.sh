#!/system/bin/sh
echo "JARVIS Android V0.1 - read-only module check"
echo "Kernel: $(uname -r)"
echo "Android: $(getprop ro.build.version.release)"
echo "Model: $(getprop ro.product.model)"
echo "Battery:"
for f in capacity voltage_now current_now temp charge_counter charge_full charge_full_design cycle_count status; do
  p="/sys/class/power_supply/battery/$f"
  [ -r "$p" ] && echo "  $f=$(cat "$p")"
done
