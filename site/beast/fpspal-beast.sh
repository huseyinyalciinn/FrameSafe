#!/usr/bin/env bash
# FpsPal PC Companion — Multi-OEM Android Deep Maintenance & Reversible ADB CLI.
# Open-source, zero root, zero game file edits, zero Play Protect weakening.
set -euo pipefail

MODE="inspect"
DRY_RUN=0
SERIAL=""

while [[ $# -gt 0 ]]; do
  case "$1" in
    --mode) MODE="$2"; shift 2 ;;
    --serial) SERIAL="$2"; shift 2 ;;
    --dry-run) DRY_RUN=1; shift ;;
    *) echo "Unknown argument: $1" >&2; exit 1 ;;
  esac
done

command -v adb >/dev/null 2>&1 || { echo "ADB not found in PATH." >&2; exit 1; }
if [[ -z "$SERIAL" ]]; then
  SERIAL="$(adb devices | awk 'NR>1 && $2=="device" {print $1; exit}')"
fi
[[ -n "$SERIAL" ]] || { echo "No authorized ADB device found." >&2; exit 1; }

run_adb() {
  if [[ "$DRY_RUN" -eq 1 ]]; then
    echo "[DRY-RUN] adb -s $SERIAL $*"
  else
    adb -s "$SERIAL" "$@"
  fi
}

MFG="$(adb -s "$SERIAL" shell getprop ro.product.manufacturer | tr -d '\r' | tr '[:upper:]' '[:lower:]')"
MODEL="$(adb -s "$SERIAL" shell getprop ro.product.model | tr -d '\r')"
SDK="$(adb -s "$SERIAL" shell getprop ro.build.version.sdk | tr -d '\r')"
MEM_KB="$(adb -s "$SERIAL" shell awk '/^MemTotal:/ {print $2}' /proc/meminfo | tr -d '\r')"
MEM_MB="$((MEM_KB / 1024))"
SNAP="fpspal-rollback-${MODEL//[^A-Za-z0-9_-]/_}.env"

echo "Device: $MFG $MODEL | Android SDK $SDK | Physical RAM: ${MEM_MB} MB | Mode: $MODE"

case "$MODE" in
  inspect)
    adb -s "$SERIAL" shell grep -E '^(MemTotal|MemAvailable|SwapTotal|SwapFree):' /proc/meminfo
    adb -s "$SERIAL" shell df -h /data
    ;;
  quick)
    run_adb shell pm trim-caches 999G
    run_adb shell sm fstrim
    echo "QuickRefresh complete."
    ;;
  rollback)
    [[ -f "$SNAP" ]] || { echo "Rollback file not found: $SNAP" >&2; exit 1; }
    while IFS='=' read -r k v; do
      [[ -z "$k" ]] && continue
      if [[ -z "$v" || "$v" == "null" ]]; then
        run_adb shell settings delete global "$k"
      else
        run_adb shell settings put global "$k" "$v"
      fi
    done < "$SNAP"
    if [[ "$SDK" -ge 31 ]]; then
      run_adb shell cmd device_config delete activity_manager_native_boot use_freezer
    fi
    echo "Rollback complete."
    ;;
  full)
    if [[ "$DRY_RUN" -eq 0 && ! -f "$SNAP" ]]; then
      : > "$SNAP"
      for k in cached_apps_freezer window_animation_scale transition_animation_scale animator_duration_scale; do
        v="$(adb -s "$SERIAL" shell settings get global "$k" | tr -d '\r')"
        echo "$k=$v" >> "$SNAP"
      done
      if [[ "$MFG" == "samsung" && "$MEM_MB" -ge 5200 ]]; then
        v="$(adb -s "$SERIAL" shell settings get global ram_expand_size | tr -d '\r')"
        echo "ram_expand_size=$v" >> "$SNAP"
      elif [[ "$MFG" =~ oppo|realme|oneplus && "$MEM_MB" -ge 5200 ]]; then
        v="$(adb -s "$SERIAL" shell settings get global oplus_customize_ram_expand_size | tr -d '\r')"
        echo "oplus_customize_ram_expand_size=$v" >> "$SNAP"
      fi
      echo "Saved rollback snapshot: $SNAP"
    fi
    run_adb shell pm trim-caches 999G
    run_adb shell sm fstrim
    if [[ "$SDK" -ge 31 ]]; then
      run_adb shell cmd device_config put activity_manager_native_boot use_freezer true
      run_adb shell settings put global cached_apps_freezer enabled
    fi
    for k in window_animation_scale transition_animation_scale animator_duration_scale; do
      run_adb shell settings put global "$k" 0.5
    done
    if [[ "$MEM_MB" -ge 5200 ]]; then
      if [[ "$MFG" == "samsung" ]]; then
        run_adb shell settings put global ram_expand_size 0
      elif [[ "$MFG" =~ oppo|realme|oneplus ]]; then
        run_adb shell settings put global oplus_customize_ram_expand_size 0
      fi
    fi
    for pkg in com.android.vending com.google.android.packageinstaller com.android.systemui com.android.settings; do
      run_adb shell cmd package compile -m speed -f "$pkg"
    done
    echo "FpsPal PC Companion Full maintenance finished."
    ;;
  *)
    echo "Unsupported mode: $MODE (use inspect|full|quick|rollback)" >&2
    exit 1
    ;;
esac
