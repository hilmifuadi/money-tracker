#!/bin/bash
# Dipanggil dari periksa.yml saat emulator sudah menyala.
cd "$(dirname "$0")/.." || exit 1
adb shell settings put global window_animation_scale 0; adb shell settings put global transition_animation_scale 0
sleep 60 # layanan Google masih sibuk tepat setelah menyala
(cd android && KUNCI_FILE=/tmp/uji.jks KUNCI_SANDI=sekalipakai timeout 900 gradle :app:connectedDebugAndroidTest --console=plain); R=$?
timeout 60 adb pull /data/local/tmp/uji gambar || true
timeout 60 adb logcat -d > logcat.txt
if [ $R -ne 0 ]; then
  echo "=== TES GAGAL"; grep -hA18 "<failure" -r android/app/build/outputs/androidTest-results --include=*.xml | cut -c1-300
  grep -E "TestRunner: (started|finished|failed)|FATAL EXCEPTION|AndroidRuntime" logcat.txt | cut -c1-250 | tail -60
fi
[ $R -ne 0 ] && exit $R
timeout 400 bash .github/cek-rilis.sh android/app/build/outputs/apk/release/app-release.apk
