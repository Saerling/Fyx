#!/usr/bin/env bash
# Prueba de humo (la usa GitHub Actions dentro de Fedora): instala el paquete, abre Fyx en una
# pantalla virtual, comprueba que cargó lo propio de Fyx y deja una captura.
#   dbus-run-session -- xvfb-run -a bash desktop/linux/probar.sh paquete.tar.xz captura.png
set -euo pipefail
HOME="$(mktemp -d)"
export HOME
bash "$(dirname "$0")/instalar.sh" "$1"
"$HOME/.local/bin/fyx" >"$HOME/fyx.log" 2>&1 &
pid=$!
sleep 40
import -window root "$2"
kill -0 "$pid" || { cat "$HOME/fyx.log"; echo "Fyx se cerró solo." >&2; exit 1; }
kill "$pid"
wait "$pid" || true
# Este ajuste solo lo escribe el código de Fyx al cargar en la ventana.
grep -rq '"pyx.layout.share", true' "$HOME" --include=prefs.js \
  || { cat "$HOME/fyx.log"; echo "Fyx abrió, pero no cargó su interfaz." >&2; exit 1; }
echo "Fyx abre y carga su interfaz."
