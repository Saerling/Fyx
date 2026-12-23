#!/usr/bin/env bash
# Mide el paquete de Linux dentro de Fedora con pantalla virtual. Uso: linux.sh <etiqueta>
set -u
TAG=$1
aviso() { echo "::notice title=linux $TAG::$*"; }
export HOME="$(mktemp -d)"
tgz=$(ls descarga/*linux*.tar.xz)
bash desktop/linux/instalar.sh "$tgz" >/dev/null
tam=$(du -sLk "$(dirname "$(readlink -f "$HOME/.local/bin/fyx")")" | awk '{printf "%d",$1/1024}')
aviso "paquete $(( $(stat -c%s "$tgz")/1000000 )) MB; instalado ${tam} MB"
# Procesos de Fyx: el lanzador y todo lo que cuelga de él.
arbol() { echo $1; for h in $(ps -o pid= --ppid $1); do arbol $h; done; }
mem() { s=0; n=0; for p in $(arbol $P); do v=$(awk '/^Pss:/{print $2}' /proc/$p/smaps_rollup 2>/dev/null); [ -n "$v" ] && { s=$((s+v)); n=$((n+1)); }; done; echo "$((s/1024)) MB PSS en $n procesos"; }
cpu() { s=0; for p in $(arbol $P); do v=$(awk '{sub(/.*\) /,""); print $12+$13}' /proc/$p/stat 2>/dev/null); s=$((s+${v:-0})); done; echo $s; }
abrir() { "$HOME/.local/bin/fyx" "$@" >>"$HOME/fyx.log" 2>&1 & P=$!; }
cerrar() { for p in $(arbol $P | tac); do kill $p 2>/dev/null; done; sleep 6; }
abrir; sleep 25; cerrar
abrir; sleep 45; aviso "memoria en inicio: $(mem)"; c=$(cpu); sleep 30; aviso "CPU quieto en inicio, 30 s: $(( $(cpu)-c )) centesimas"; cerrar
abrir https://es.wikipedia.org/wiki/Aurora_polar https://example.com https://developer.mozilla.org https://www.wikipedia.org; sleep 70
aviso "memoria con 4 pestanas: $(mem)"; c=$(cpu); sleep 30; aviso "CPU quieto con 4 pestanas, 30 s: $(( $(cpu)-c )) centesimas"
import -window root descarga/$TAG-linux.png || true
cerrar
