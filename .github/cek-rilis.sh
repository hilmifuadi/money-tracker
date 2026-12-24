#!/bin/bash
# Memasang APK rilis (yang sudah dikecilkan R8) di emulator dan membuat Buku, supaya kode yang hilang ketahuan.
set -e
APK="$1"; PKG=io.github.hilmifuadi.sobatkas
adb uninstall $PKG >/dev/null 2>&1 || true
adb install -g "$APK"
for s in window_animation_scale transition_animation_scale animator_duration_scale; do adb shell settings put global $s 0; done
adb logcat -c
adb shell am start -W -n $PKG/.Utama

ketuk() { # mencari teks atau keterangan di layar, lalu mengetuk tengahnya
  for _ in $(seq 12); do
    adb shell uiautomator dump /data/local/tmp/l.xml >/dev/null 2>&1 || true
    P=$(adb shell cat /data/local/tmp/l.xml 2>/dev/null | python3 -c '
import re,sys
for n in re.findall(r"<node [^>]*>", sys.stdin.read()):
    if any(re.search(a + "=\"" + re.escape(sys.argv[1]), n) for a in ("text", "content-desc")):
        x = list(map(int, re.search(r"bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", n).groups())); print((x[0]+x[2])//2, (x[1]+x[3])//2); break
' "$1")
    if [ -n "$P" ]; then echo "ada: $1"; if [ "$2" != lihat ]; then adb shell input tap $P; sleep 1; fi; return 0; fi
    sleep 2
  done
  echo "TIDAK ADA DI LAYAR: $1"; adb logcat -d | grep -A25 "FATAL EXCEPTION" | head -60; return 1
}
ketuk "Mulai Buku baru"; ketuk "Nama panggilan"; adb shell input text Rani; adb shell input keyevent 111; ketuk "Lanjut"
ketuk "Boleh kirim" lihat; ketuk "Lewati"; ketuk "Boleh lihat" lihat; ketuk "Lewati"; ketuk "Biar aku" lihat; ketuk "Lewati"; ketuk "Uangmu ada" lihat; ketuk "Lanjut"; ketuk "Pasang mataku" lihat; ketuk "Nanti saja"; ketuk "Lewati tur"
ketuk "Bilang ke Soka"; sleep 2; ketuk "Bilang ke Soka"; adb shell input text "kopi%s20%sribu"; ketuk "Kirim"; ketuk "Tercatat Rp20.000" lihat
# Dibuka ulang: database yang terkunci harus bisa dibuka lagi.
adb shell am force-stop $PKG; adb shell am start -W -n $PKG/.Utama; ketuk "Buku Rani" lihat; ketuk "Kopi" lihat
! adb logcat -d | grep -A20 "FATAL EXCEPTION"
echo "APK rilis berjalan."
