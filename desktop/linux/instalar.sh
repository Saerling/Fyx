#!/usr/bin/env bash
# Instala, actualiza o quita Fyx en Linux, solo para tu usuario (sin sudo).
#
#   curl -fsSL https://raw.githubusercontent.com/Saerling/Fyx/main/desktop/linux/instalar.sh | bash
#
#   ~/.local/share/fyx-app/instalar.sh --desinstalar    quitar (tus datos se quedan)
#
# Fyx usa "--actualizar <paquete> <pid>" cuando se actualiza solo.
set -euo pipefail

REPO="Saerling/Fyx"
DATOS="${XDG_DATA_HOME:-$HOME/.local/share}"
APP="$DATOS/fyx-app"
# Al actualizar o quitar desde la copia instalada, se usa la carpeta donde está, aunque
# esta sesión tenga otro XDG_DATA_HOME.
AQUI="$(dirname "$(readlink -f "${BASH_SOURCE[0]:-/dev/null}")")"
if [ -f "$AQUI/kaze/kaze.manifest" ] && [ "${AQUI##*/}" = "fyx-app" ]; then
  APP="$AQUI"
  DATOS="${AQUI%/*}"
fi
BIN="$HOME/.local/bin"
ACCESO="$DATOS/applications/fyx.desktop"
TMP=""

morir() { echo "Fyx: $*" >&2; exit 1; }

# Pase lo que pase (error, Ctrl+C, apagado), la versión anterior vuelve a su sitio.
limpiar() {
  [ -n "$TMP" ] || return 0
  if [ -d "$TMP/anterior" ] && [ ! -e "$APP" ]; then mv "$TMP/anterior" "$APP" || return 0; fi
  rm -rf "$TMP"
}

# ¿El comando "fyx" de ~/.local/bin es el nuestro (o no hay ninguno)?
enlace_libre() {
  if [ -L "$BIN/fyx" ]; then [ "$(readlink "$BIN/fyx")" = "$APP/fyx" ]; else [ ! -e "$BIN/fyx" ]; fi
}

refrescar() {
  update-desktop-database "$DATOS/applications" >/dev/null 2>&1 || true
  gtk-update-icon-cache -q -t "$DATOS/icons/hicolor" >/dev/null 2>&1 || true
}

desinstalar() {
  [ -f "$APP/kaze/kaze.manifest" ] || morir "no encontré Fyx en $APP; no quité nada."
  if [ -L "$BIN/fyx" ] && enlace_libre; then rm -f "$BIN/fyx"; fi
  rm -f "$ACCESO" "$DATOS"/icons/hicolor/*/apps/fyx.png
  # El acceso que crea el propio Fyx al ponerlo como navegador predeterminado.
  local propio
  for propio in "$DATOS"/applications/userapp-Fyx-*.desktop; do
    if [ -f "$propio" ] && grep -qF "$APP/" "$propio"; then rm -f "$propio"; fi
  done
  rm -rf "$APP"
  refrescar
  echo "Fyx se desinstaló. Tus pestañas, favoritos y contraseñas siguen guardados por si vuelves."
}

descargar() {
  [ "$(uname -m)" = "x86_64" ] || morir "solo hay versión para computadores de 64 bits (x86_64)."
  command -v curl >/dev/null || morir "falta curl (sudo dnf install curl)."
  local lista url="" pagina
  # Las versiones se comparten con Android: la de escritorio puede no estar entre las 100 primeras.
  for pagina in 1 2 3 4 5 6 7 8 9 10; do
    lista="$(curl -fsSL --retry 3 "https://api.github.com/repos/$REPO/releases?per_page=100&page=$pagina")" \
      || morir "no pude consultar las versiones en GitHub. Inténtalo en un rato."
    url="$(grep -o "https://github.com/$REPO/releases/download/windows-[0-9]*/[^\"]*-linux-x86_64\.tar\.xz" <<<"$lista" | head -n 1 || true)"
    [ -z "$url" ] || break
    grep -q '"tag_name"' <<<"$lista" || break
  done
  [ -n "$url" ] || morir "todavía no hay una versión de Linux publicada."
  echo "Descargando ${url##*/}…"
  curl -fL --retry 3 --progress-bar -o "$1" "$url" || morir "falló la descarga."
}

poner() {
  local paquete="$1"
  command -v tar >/dev/null && command -v xz >/dev/null || morir "faltan tar o xz."
  mkdir -p "$DATOS" "$BIN" "$DATOS/applications"
  tar -xJf "$paquete" -C "$TMP" || morir "el paquete está dañado."
  local nueva="$TMP/Fyx"
  { [ -x "$nueva/zen" ] && [ -f "$nueva/kaze/kaze.manifest" ]; } || morir "el paquete no es de Fyx."

  # Solo se reemplaza una carpeta que de verdad sea de Fyx.
  if [ -e "$APP" ]; then
    [ -f "$APP/kaze/kaze.manifest" ] || morir "$APP existe y no es de Fyx; muévela y vuelve a intentar."
    mv "$APP" "$TMP/anterior"
  fi
  if ! mv "$nueva" "$APP"; then
    [ ! -d "$TMP/anterior" ] || mv "$TMP/anterior" "$APP"
    morir "no pude poner la versión nueva; queda la de antes."
  fi

  if enlace_libre; then
    ln -sfn "$APP/fyx" "$BIN/fyx"
  else
    echo "Fyx: $BIN/fyx ya existe y es otra cosa; no lo toqué."
  fi
  local tam
  for tam in 16 32 48 64 128 256 512; do
    mkdir -p "$DATOS/icons/hicolor/${tam}x${tam}/apps"
    cp "$APP/iconos/fyx-$tam.png" "$DATOS/icons/hicolor/${tam}x${tam}/apps/fyx.png"
  done
  cat > "$ACCESO" <<DESKTOP
[Desktop Entry]
Type=Application
Name=Fyx
GenericName=Navegador web
Comment=Navegador basado en Zen y Firefox
Exec="$APP/fyx" %u
Icon=fyx
Terminal=false
StartupNotify=true
StartupWMClass=fyx
Categories=Network;WebBrowser;
MimeType=text/html;application/xhtml+xml;x-scheme-handler/http;x-scheme-handler/https;
Actions=ventana;privada;

[Desktop Action ventana]
Name=Ventana nueva
Exec="$APP/fyx" --new-window

[Desktop Action privada]
Name=Ventana privada
Exec="$APP/fyx" --private-window
DESKTOP
  refrescar
}

principal() {
  if [ "${1:-}" = "--desinstalar" ]; then desinstalar; return; fi
  mkdir -p "$DATOS"
  # En la misma partición que el destino, para que el cambio de carpeta sea de un solo paso.
  TMP="$(mktemp -d "$DATOS/.fyx-instalar.XXXXXX")"
  trap limpiar EXIT
  trap 'exit 1' INT TERM HUP

  case "${1:-}" in
    --actualizar)
      local paquete="$2" pid="$3" i
      for i in $(seq 1 120); do
        kill -0 "$pid" 2>/dev/null || break
        sleep 0.5
      done
      kill -0 "$pid" 2>/dev/null && morir "Fyx sigue abierto; no se actualizó."
      # En un subproceso: si algo falla, Fyx se vuelve a abrir igual (con la versión de antes).
      set +e
      (set -e; poner "$paquete")
      local fallo=$?
      set -e
      rm -f "$paquete"
      limpiar
      trap - EXIT
      if [ "$fallo" != 0 ] && command -v notify-send >/dev/null; then
        notify-send "Fyx" "No se pudo actualizar; sigue la versión de antes." || true
      fi
      exec "$APP/fyx"
      ;;
    "")
      descargar "$TMP/fyx.tar.xz"
      poner "$TMP/fyx.tar.xz"
      ;;
    *)
      [ -f "$1" ] || morir "no encuentro el archivo $1"
      poner "$1"
      ;;
  esac
  echo
  echo "Listo: busca «Fyx» en tus aplicaciones (tecla Super y escribe fyx)."
}

# Todo dentro de funciones: el script puede reemplazarse a sí mismo mientras corre.
principal "$@"
exit
