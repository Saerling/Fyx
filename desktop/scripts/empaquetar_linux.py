#!/usr/bin/env python3
# This Source Code Form is subject to the terms of the Mozilla Public
# License, v. 2.0. If a copy of the MPL was not distributed with this
# file, You can obtain one at http://mozilla.org/MPL/2.0/.
"""
Arma Fyx para Linux sobre Zen Browser, igual que la versión de Windows (sin compilar nada).

    python desktop/scripts/empaquetar_linux.py --zen zen.linux-x86_64.tar.xz --build 12

Deja la carpeta en desktop/dist/linux/Fyx y el paquete desktop/dist/Fyx-<versión>-linux-x86_64.tar.xz.
Se instala con desktop/linux/instalar.sh.
"""
import argparse
import datetime
import re
import shutil
import sys
import tarfile
import tempfile
from pathlib import Path

AQUI = Path(__file__).resolve().parent
sys.path.insert(0, str(AQUI))
from empaquetar_windows import MARCA, copiar_kaze, identidad, remarcar_omni  # noqa: E402
from kaze_comun import DESKTOP  # noqa: E402

LINUX = DESKTOP / "linux"

# Actualizador de Mozilla y telemetría: Fyx no los usa.
QUITAR = ["updater", "updater.ini", "update-settings.ini", "pingsender", "precomplete", "removed-files"]


def main() -> None:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--zen", required=True, type=Path, help="zen.linux-x86_64.tar.xz")
    ap.add_argument("--build", required=True, type=int, help="número de esta versión (sube con cada una)")
    ap.add_argument("--salida", type=Path, default=DESKTOP / "dist")
    a = ap.parse_args()
    salida = a.salida.resolve()
    version = f"0.4.{a.build}"
    build_id = datetime.datetime.now(datetime.timezone.utc).strftime("%Y%m%d%H%M%S")

    app = salida / "linux" / "Fyx"
    if app.exists():
        shutil.rmtree(app)
    app.parent.mkdir(parents=True, exist_ok=True)
    print(f"Extrayendo {a.zen.name}…")
    with tempfile.TemporaryDirectory() as tmp:
        with tarfile.open(a.zen.resolve()) as t:
            t.extractall(tmp, filter="tar")
        origen = Path(tmp) / "zen"
        if not (origen / "zen").exists():
            sys.exit("El paquete no tiene zen/zen: ¿es zen.linux-x86_64.tar.xz?")
        shutil.move(str(origen), app)

    for nombre in QUITAR:
        (app / nombre).unlink(missing_ok=True)
    identidad(app, build_id)
    remarcar_omni(app / "browser" / "omni.ja")
    copiar_kaze(app, a.build, version, windows=False)

    # Iconos de la ventana (GNOME usa además los que instala instalar.sh).
    for icono in (app / "browser" / "chrome" / "icons" / "default").glob("default*.png"):
        propio = MARCA / f"logo{icono.stem.removeprefix('default')}.png"
        if propio.exists():
            shutil.copy2(propio, icono)
    (app / "iconos").mkdir(exist_ok=True)
    for tam in (16, 32, 48, 64, 128, 256, 512):
        shutil.copy2(MARCA / f"logo{tam}.png", app / "iconos" / f"fyx-{tam}.png")
    for nombre in ("fyx", "instalar.sh"):
        shutil.copy2(LINUX / nombre, app / nombre)
        (app / nombre).chmod(0o755)

    zen = re.search(r"^Version=(.*)$", (app / "application.ini").read_text(encoding="utf-8"), re.M)
    (app / "kaze-version.txt").write_text(
        f"Fyx {version} (Zen {zen.group(1) if zen else '?'}, build {build_id})\n", encoding="utf-8")

    paquete = salida / f"Fyx-{version}-linux-x86_64.tar.xz"
    print("Comprimiendo…")
    with tarfile.open(paquete, "w:xz") as t:
        t.add(app, arcname="Fyx")
    print(f"Paquete: {paquete} ({paquete.stat().st_size / 1048576:.0f} MB)")


if __name__ == "__main__":
    main()
