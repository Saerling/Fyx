#!/usr/bin/env python3
# Recorrido de la interfaz en el emulador (lo usa .github/workflows/revisar.yml, después de emulador.sh).
# Toca lo principal como lo haría una persona, por su nombre accesible, y en cada paso escribe en el
# registro qué quedó en pantalla. Así se ve si un botón no abre nada o abre otra cosa.
# En las ramas claude/** también escribe las capturas en base64 (sin descargar artefactos).
import base64
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

PKG = "app.kaze.browser.debug"
OUT = "emulador/recorrido"
os.makedirs(OUT, exist_ok=True)
CAPTURAS = os.environ.get("GITHUB_REF", "").startswith("refs/heads/claude/")
fallos = []


def adb(*args, timeout=30):
    try:
        return subprocess.run(["adb", *args], capture_output=True, timeout=timeout).stdout
    except subprocess.TimeoutExpired:
        return b""


ultimo_error = ""


def nodos():
    """Los nodos visibles: (texto, descripción, centro, clicable)."""
    global ultimo_error
    for _ in range(3):
        adb("shell", "rm", "-f", "/sdcard/ui.xml")
        ultimo_error = adb("shell", "uiautomator", "dump", "/sdcard/ui.xml", timeout=40).decode(errors="replace").strip()
        raw = adb("shell", "cat", "/sdcard/ui.xml")
        if raw.strip().startswith(b"<?xml"):
            break
        time.sleep(1.5)
    else:
        return []
    try:
        root = ET.fromstring(raw)
    except ET.ParseError:
        return []
    out = []
    for n in root.iter("node"):
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", n.get("bounds", ""))
        if not m:
            continue
        x1, y1, x2, y2 = map(int, m.groups())
        if x2 <= x1 or y2 <= y1:
            continue
        out.append((n.get("text", ""), n.get("content-desc", ""), ((x1 + x2) // 2, (y1 + y2) // 2), n.get("clickable") == "true"))
    return out


def etiquetas(ns):
    vistos = []
    for t, d, _, _ in ns:
        for s in (t, d):
            s = s.strip().replace("\n", " ")
            if s and s not in vistos:
                vistos.append(s[:60])
    return vistos


def buscar(etiqueta, ns=None, exacta=False):
    ns = ns if ns is not None else nodos()
    e = etiqueta.lower()
    for t, d, c, _ in ns:
        for s in (d, t):
            s = s.lower()
            if (s == e) if exacta else (e in s):
                return c
    return None


def paso(nombre, espera=1.6):
    time.sleep(espera)
    ns = nodos()
    ruta = f"{OUT}/{nombre}.png"
    with open(ruta, "wb") as f:
        f.write(adb("exec-out", "screencap", "-p"))
    print(f"\n### {nombre}")
    print("  en pantalla: " + " | ".join(etiquetas(ns)[:45]))
    if not ns:
        print("  (uiautomator: " + ultimo_error[-200:] + ")")
        foco = adb("shell", "dumpsys", "window", "displays").decode(errors="replace")
        for l in foco.splitlines():
            if "mCurrentFocus" in l or "mFocusedApp" in l:
                print("  " + l.strip()[:200])
        ventanas = adb("shell", "dumpsys", "window", "windows").decode(errors="replace")
        for l in ventanas.splitlines():
            if l.strip().startswith("Window #") and PKG in l:
                print("  " + l.strip()[:200])
        pid = adb("shell", "pidof", PKG).decode().strip()
        if pid:
            log = adb("shell", "logcat", "-d", "-t", "400", "--pid", pid).decode(errors="replace").splitlines()
            raras = [l for l in log if re.search(r" [EW] |Exception|Compose|Dialog", l)]
            for l in raras[-25:]:
                print("  log: " + l[:220])
    if CAPTURAS and os.path.getsize(ruta) > 0:
        print(f"==CAPTURA {nombre}.png")
        b = base64.b64encode(open(ruta, "rb").read()).decode()
        for i in range(0, len(b), 4000):
            print(b[i:i + 4000])
        print("==FIN")
    sys.stdout.flush()
    return ns


def tocar(etiqueta, largo=False, exacta=False, ns=None):
    c = buscar(etiqueta, ns, exacta)
    if c is None:
        print(f"  !! no encontré «{etiqueta}»")
        fallos.append(f"no se encontró «{etiqueta}»")
        return False
    x, y = c
    if largo:
        adb("shell", "input", "swipe", str(x), str(y), str(x), str(y), "900")
    else:
        adb("shell", "input", "tap", str(x), str(y))
    print(f"  → {'mantener' if largo else 'tocar'} «{etiqueta}» en {x},{y}")
    return True


def atras():
    adb("shell", "input", "keyevent", "KEYCODE_BACK")


def abrir_barra():
    """Si la barra está minimizada (píldora), tocarla para abrirla."""
    ns = nodos()
    if buscar("Mostrar la barra", ns) is not None:
        tocar("Mostrar la barra", ns=ns)
        time.sleep(1.2)


def espera_que(etiqueta, que_aparezca=True, segundos=6):
    fin = time.time() + segundos
    while time.time() < fin:
        presente = buscar(etiqueta) is not None
        if presente == que_aparezca:
            return True
        time.sleep(0.8)
    fallos.append(f"«{etiqueta}» {'no apareció' if que_aparezca else 'no se fue'}")
    print(f"  !! «{etiqueta}» {'no apareció' if que_aparezca else 'no se fue'}")
    return False


# ── Recorrido ─────────────────────────────────────────────────────────
adb("shell", "pm", "clear", PKG)
adb("shell", "am", "start", "-W", "-n", f"{PKG}/app.kaze.browser.MainActivity")
time.sleep(10)
paso("01-inicio")
# Los tres puntos en la página de inicio (sin página web detrás), para comparar.
if tocar("Más opciones"):
    paso("01b-menu-en-inicio", espera=2.0)
    atras(); time.sleep(1.5)

adb("shell", "am", "start", "-W", "-a", "android.intent.action.VIEW", "-d", "https://example.com", PKG)
time.sleep(10)
ns = paso("02-pagina")

# Los tres puntos: el menú principal.
abrir_barra()
paso("02b-barra-abierta", espera=0.5)
tocar("Más opciones")
espera_que("Ajustes")
paso("03-menu-tres-puntos")
atras(); time.sleep(1.5)

# Mantener los tres puntos: el menú corto.
abrir_barra()
tocar("Más opciones", largo=True)
paso("04-menu-corto")
atras(); time.sleep(1.5)

# aA: opciones de la página.
abrir_barra()
if tocar("Opciones de la página"):
    paso("05-aa")
    atras(); time.sleep(1.5)

# El cubo: el dock.
abrir_barra()
tocar("Espacios y pestañas")
espera_que("Ver todas")
ns = paso("06-dock")
# Cambiar de espacio desde el dock: el que no está elegido.
otros = [d for t, d, c, k in ns if ", " in d and "pestaña" in d and not d.startswith("Grupo")]
print("  espacios en el dock: " + " | ".join(otros))
if len(otros) > 1:
    tocar(otros[1].split(",")[0], exacta=False)
    paso("07-otro-espacio")
    # Volver al primero desde el dock.
    abrir_barra()
    tocar("Espacios y pestañas"); time.sleep(1.2)
    tocar(otros[0].split(",")[0])
    paso("07b-de-vuelta")
else:
    atras(); time.sleep(1)

# Nuevo espacio desde el dock.
abrir_barra()
tocar("Espacios y pestañas")
time.sleep(1.2)
if tocar("Nuevo espacio"):
    paso("08-nuevo-espacio")
    atras(); time.sleep(1.5)

# Mantener un espacio en el dock: editarlo.
abrir_barra()
tocar("Espacios y pestañas")
time.sleep(1.2)
ns = nodos()
esp = [d for t, d, c, k in ns if ", " in d and "pestaña" in d]
if esp:
    tocar(esp[0].split(",")[0], largo=True, ns=ns)
    paso("09-editar-espacio")
    atras(); time.sleep(1.5)

# Pestañas y grupos (perfiles): el contador de la barra se llama «N pestañas».
abrir_barra()
ns = nodos()
cont = next((d for t, d, c, k in ns if re.fullmatch(r"\d+ pestañas?", d.strip())), None)
if cont:
    tocar(cont, exacta=True, ns=ns)
else:
    print("  !! no encontré el contador de pestañas"); fallos.append("sin contador de pestañas")
time.sleep(1.5)
paso("10-pestanas")
if tocar("Grupos de pestañas"):
    paso("11-grupos-y-perfiles")
    if tocar("Nuevo perfil"):
        paso("12-nuevo-perfil")
        adb("shell", "input", "text", "Prueba")
        time.sleep(0.8)
        if tocar("Guardar", exacta=True):
            paso("12b-perfil-creado", espera=2.5)
        else:
            atras(); time.sleep(1.2)
    # Volver al perfil principal desde Grupos.
    if buscar("Grupos de pestañas") is not None and buscar("Principal") is None:
        tocar("Grupos de pestañas"); time.sleep(1.5)
    if tocar("Principal"):
        paso("12c-perfil-principal", espera=2.5)
    atras(); time.sleep(1.2)
atras(); time.sleep(1.5)

# Ajustes y Personalización.
adb("shell", "am", "start", "-W", "-a", "android.intent.action.VIEW", "-d", "https://example.org", PKG)
time.sleep(8)
abrir_barra()
tocar("Más opciones")
time.sleep(1.5)
if tocar("Ajustes", exacta=True):
    paso("13-ajustes")
    if tocar("Personalización"):
        paso("14-personalizacion")

crash = adb("shell", "logcat", "-d", "-b", "crash").decode(errors="replace")
print("\n### Registro de las hojas (FyxHoja)")
for l in adb("shell", "logcat", "-d", "-s", "FyxHoja:I").decode(errors="replace").splitlines()[-60:]:
    print("  hoja: " + l[:220])
print("\n### Resumen")
if "FATAL EXCEPTION" in crash:
    print("  !! la app se cerró durante el recorrido:")
    print("\n".join(crash.splitlines()[:40]))
    fallos.append("cierre de la app")
print("  fallos: " + ("ninguno" if not fallos else "; ".join(fallos)))
