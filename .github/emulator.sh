#!/bin/bash
# Dipanggil dari periksa.yml saat emulator sudah menyala.
cd "$(dirname "$0")/.." || exit 1
adb shell settings put global window_animation_scale 0; adb shell settings put global transition_animation_scale 0
(cd android && gradle :app:connectedDebugAndroidTest --console=plain); R=$?
adb pull /data/local/tmp/uji gambar || true
[ $R -ne 0 ] && adb logcat -d -t 4000 | grep -E "AndroidRuntime|sobatkas|SobatKas" | tail -120
exit $R
