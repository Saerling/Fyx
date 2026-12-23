#!/usr/bin/env bash
# Mide una versión publicada en el emulador. Uso: android.sh <etiqueta>
set -u
TAG=$1; PKG=app.kaze.browser; A=$PKG/app.kaze.browser.MainActivity
aviso() { echo "::notice title=android $TAG::$*"; }
apk=$(ls descarga/*x86_64.apk); arm=$(gh release view "$TAG" --json assets --jq '.assets[]|select(.name|test("arm64")).size')
adb install -r "$apk" >/dev/null || { aviso "no instaló"; exit 0; }
base=$(adb shell pm path $PKG | head -1 | sed 's/package://;s,/base.apk.*,,' | tr -d '\r')
aviso "APK arm64 $((arm/1000000)) MB; instalado en emulador $(adb shell du -sk "$base" | awk '{printf "%d", $1/1024}') MB"
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS >/dev/null 2>&1
adb shell am start -W -n $A >/dev/null; sleep 20; adb shell am force-stop $PKG
t=()
for i in 1 2 3 4 5 6 7; do
  adb shell am force-stop $PKG; sleep 4
  t+=("$(adb shell am start -W -n $A | awk '/TotalTime/{print $2}' | tr -d '\r')"); sleep 6
done
aviso "arranque en frio (ms): mediana $(printf '%s\n' "${t[@]}" | sort -n | sed -n 4p); todas ${t[*]}"
pids() { adb shell ps -A -o PID,NAME | awk -v p=$PKG 'index($2,p)==1{print $1}' | tr -d '\r'; }
pss() { s=0; for p in $(pids); do v=$(adb shell dumpsys meminfo $p | awk '/TOTAL PSS:/{print $3; exit} /^ *TOTAL /{print $2; exit}'); s=$((s+${v:-0})); done; echo $((s/1024)); }
cpu() { s=0; for p in $(pids); do v=$(adb shell cat /proc/$p/stat 2>/dev/null | awk '{sub(/.*\) /,""); print $12+$13}'); s=$((s+${v:-0})); done; echo $s; }
ver() { echo "$(pss) MB PSS en $(pids | wc -l) procesos"; }
adb shell am force-stop $PKG; adb shell am start -W -n $A >/dev/null; sleep 30
aviso "memoria en inicio: $(ver)"
c0=$(cpu); sleep 30; c1=$(cpu); aviso "CPU quieto en inicio, 30 s: $((c1-c0)) centesimas de segundo"
for u in es.wikipedia.org/wiki/Aurora_polar example.com es.wikipedia.org/wiki/Termodinámica developer.mozilla.org es.wikipedia.org/wiki/Bogotá www.wikipedia.org; do
  adb shell am start -a android.intent.action.VIEW -d "https://$u" $PKG >/dev/null; sleep 9
done
sleep 30; aviso "memoria con 6 paginas: $(ver)"
c0=$(cpu); sleep 30; c1=$(cpu); aviso "CPU con pagina a la vista, 30 s: $((c1-c0)) centesimas"
adb shell input keyevent KEYCODE_HOME; sleep 60
aviso "memoria en segundo plano (1 min): $(ver)"
c0=$(cpu); sleep 30; c1=$(cpu); aviso "CPU en segundo plano, 30 s: $((c1-c0)) centesimas"
adb exec-out screencap -p > descarga/$TAG-fin.png || true
