#!/usr/bin/env python3
"""La luz de Fyx (rojo con grano) y su signo: dos piezas iguales en espejo que forman un zorro.

Genera las imágenes de fondo del ícono y de la portada: python branding/luz.py (pide numpy y pillow).
"""
from pathlib import Path

import numpy as np
from PIL import Image

RAIZ = Path(__file__).resolve().parent.parent
A, B, C = (np.array([int(h[i:i + 2], 16) / 255 for i in (1, 3, 5)]) for h in ("#16060f", "#b3203f", "#ffb9a0"))


def _h(x, y):
    px, py = np.mod(x * 123.34, 1), np.mod(y * 456.21, 1)
    d = px * (px + 45.32) + py * (py + 45.32)
    return np.mod((px + d) * (py + d), 1)


def _n(x, y):
    ix, iy = np.floor(x), np.floor(y)
    fx, fy = x - ix, y - iy
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    a = _h(ix, iy) * (1 - fx) + _h(ix + 1, iy) * fx
    b = _h(ix, iy + 1) * (1 - fx) + _h(ix + 1, iy + 1) * fx
    return a * (1 - fy) + b * fy


def luz(w, h, q=4.4, grano=0.09, semilla=7):
    """El mismo 'haz' de las páginas de diseño, con el origen abajo a la izquierda como en la tarjeta."""
    fx, fy = np.meshgrid(np.arange(w) + 0.5, h - np.arange(h) - 0.5)
    x, y = (fx - 0.5 * w) / h, (fy - 0.5 * h) / h
    c = np.broadcast_to(A, (h, w, 3)).copy()
    for k in range(3):
        ox, oy = 1.15 - 0.75 * k, -0.25 + 0.62 * k + 0.3 * np.sin(q + k)
        e = np.hypot(x - ox, y - oy) - (0.95 + 0.16 * k)
        g = np.where(e < 0, np.exp(np.minimum(e, 0) * 34), np.exp(-np.maximum(e, 0) * (4.6 + 2 * k)))
        g *= 0.62 + 0.38 * _n(x * 2 + k * 4 + q, y * 2 + k * 4 + q)
        c += (B - c) * (g * (0.92 - 0.22 * k))[..., None]
        c += (C - c) * (g ** 5 * (0.95 - 0.25 * k))[..., None]
    ruido = np.random.default_rng(semilla).random((h, w)) - 0.5
    c = np.clip(c + (ruido * grano)[..., None], 0, 1)
    return Image.fromarray((c * 255).astype(np.uint8), "RGB")


def pieza(lado, e=0.085):
    """Puntos de una pieza del zorro en unidades del signo (-1..1). lado: 1 derecha, -1 izquierda."""
    return [(x * lado, y) for x, y in ((e, -0.2), (0.34, -0.36), (0.9, -0.96), (0.9, 0.14), (e, 0.98))]


if __name__ == "__main__":
    res = RAIZ / "android" / "app" / "src" / "main" / "res" / "drawable-nodpi"
    res.mkdir(parents=True, exist_ok=True)
    luz(432, 432).save(res / "luz_icono.webp", quality=82, method=6)
    luz(720, 1560).save(res / "luz_portada.webp", quality=72, method=6)
    luz(1600, 1000).save(RAIZ / "desktop" / "src" / "browser" / "kaze" / "content" / "luz.webp", quality=72, method=6)
