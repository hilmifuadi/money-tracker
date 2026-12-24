#!/bin/bash
# Dipanggil dari periksa.yml saat emulator sudah menyala.
cd "$(dirname "$0")/.." || exit 1
# Peluncur emulator sering macet saat baru menyala. Dialognya menutupi app; app yang macet tetap ditutup Android dan tesnya tetap gagal.
adb shell settings put global hide_error_dialogs 1
adb shell settings put global window_animation_scale 0; adb shell settings put global transition_animation_scale 0
(cd android && KUNCI_FILE=/tmp/uji.jks KUNCI_SANDI=sekalipakai timeout 900 gradle :app:connectedDebugAndroidTest --console=plain); R=$?
timeout 60 adb pull /data/local/tmp/uji gambar || true
timeout 60 adb logcat -d > logcat.txt
if [ $R -ne 0 ]; then
  echo "=== TES GAGAL"; grep -hA18 "<failure" -r android/app/build/outputs/androidTest-results --include=*.xml | cut -c1-300
  grep -E "TestRunner: (started|finished|failed)|FATAL EXCEPTION|AndroidRuntime" logcat.txt | cut -c1-250 | tail -60
  echo "=== APP DAN SISTEM"; grep -E "ANR in|not responding|Displayed io.github|START u0 .*sobatkas|Process .*sobatkas.*(died|has died)|WindowManager: .*(ANR|timed out)" logcat.txt | cut -c1-250 | head -40
fi
grep "UJI" logcat.txt | cut -c1-200
[ $R -ne 0 ] && exit $R
timeout 400 bash .github/cek-rilis.sh android/app/build/outputs/apk/release/app-release.apk
