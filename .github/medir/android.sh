#!/usr/bin/env bash
# Mide dos versiones publicadas en el mismo emulador. Uso: android.sh <antes> <despues>
set -u
PKG=app.kaze.browser; A=$PKG/app.kaze.browser.MainActivity
aviso() { echo "::notice title=android $1::${*:2}"; }
poner() { adb uninstall $PKG >/dev/null 2>&1; adb install "descarga/$1"/*x86_64.apk >/dev/null || return 1
  adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS >/dev/null 2>&1; true; }
# Arranque en frio en orden antes, despues, despues, antes: asi el calentamiento no favorece a ninguna.
declare -A T
for TAG in "$1" "$2" "$2" "$1"; do
  poner "$TAG" || { aviso "$TAG" "no instaló"; continue; }
  adb shell am start -W -n $A >/dev/null; sleep 20; adb shell am force-stop $PKG
  for i in 1 2 3 4 5 6; do
    adb shell am force-stop $PKG; sleep 4
    T[$TAG]+="$(adb shell am start -W -n $A | awk '/TotalTime/{print $2}' | tr -d '\r') "; sleep 6
  done
done
for TAG in "$1" "$2"; do
  aviso "$TAG" "arranque en frio (ms): mediana $(printf '%s\n' ${T[$TAG]:-0} | sort -n | awk '{v[NR]=$1} END{print int((v[int((NR+1)/2)]+v[int(NR/2)+1])/2)}'); todas ${T[$TAG]:-}"
done
pids() { adb shell ps -A -o PID,NAME | awk -v p=$PKG 'index($2,p)==1{print $1}' | tr -d '\r'; }
pss() { s=0; for p in $(pids); do v=$(adb shell dumpsys meminfo $p | awk '/TOTAL PSS:/{print $3; exit} /^ *TOTAL /{print $2; exit}'); s=$((s+${v:-0})); done; echo $((s/1024)); }
cpu() { s=0; for p in $(pids); do v=$(adb shell cat /proc/$p/stat 2>/dev/null | awk '{sub(/.*\) /,""); print $12+$13}'); s=$((s+${v:-0})); done; echo $s; }
ver() { if [ -z "$(pids)" ]; then echo "la app no estaba viva"; else echo "$(pss) MB PSS en $(pids | wc -l) procesos"; fi; }
# Primero el inicio de las dos (abrir paginas puede tumbar el emulador y no queremos perder esto).
for TAG in "$2" "$1"; do
  poner "$TAG" || continue
  adb shell am force-stop $PKG
  base=$(adb shell pm path $PKG | head -1 | sed 's/package://;s,/base.apk.*,,' | tr -d '\r')
  arm=$(gh release view "$TAG" --json assets --jq '.assets[]|select(.name|test("arm64")).size')
  aviso "$TAG" "APK arm64 $((arm/1000000)) MB; instalado en emulador $(adb shell du -sk "$base" | awk '{printf "%d", $1/1024}') MB"
  adb shell am start -W -n $A >/dev/null; sleep 30
  aviso "$TAG" "memoria en inicio: $(ver)"
  c0=$(cpu); sleep 30; c1=$(cpu); aviso "$TAG" "CPU quieto en inicio, 30 s: $((c1-c0)) centesimas de segundo"
done
for TAG in "$2" "$1"; do
  poner "$TAG" || continue
  adb shell am start -W -n $A >/dev/null; sleep 20; adb logcat -c
  n=0
  for u in example.com example.org example.net www.iana.org info.cern.ch www.wikipedia.org; do
    adb shell am start -a android.intent.action.VIEW -d "https://$u" $PKG >/dev/null; sleep 12
    adb get-state >/dev/null 2>&1 || { aviso "$TAG" "el emulador se cayó al abrir la página $((n+1))"; exit 0; }
    n=$((n+1))
    [ -z "$(pids)" ] && { aviso "$TAG" "la app se cerró al abrir la página $n: $(adb logcat -d | grep -m3 -E 'FATAL EXCEPTION|AndroidRuntime|lowmemorykiller' | tr '\n' ' ')"; break; }
    if [ $n = 1 ] || [ $n = 3 ] || [ $n = 6 ]; then
      sleep 20; aviso "$TAG" "memoria con $n paginas: $(ver)"
    fi
  done
  [ -z "$(pids)" ] && continue
  c0=$(cpu); sleep 30; c1=$(cpu); aviso "$TAG" "CPU con pagina a la vista, 30 s: $((c1-c0)) centesimas"
  adb shell input keyevent KEYCODE_HOME; sleep 60
  aviso "$TAG" "memoria en segundo plano (1 min): $(ver)"
  c0=$(cpu); sleep 30; c1=$(cpu); aviso "$TAG" "CPU en segundo plano, 30 s: $((c1-c0)) centesimas"
done
