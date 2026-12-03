"""Dibuja imágenes de ejemplo para el paquete público temas/ejemplos.

Son dibujos hechos con código (sin fotos ni personajes con derechos de autor),
así que se pueden subir a GitHub. Requiere Pillow:  python generar_ejemplos.py
"""

from __future__ import annotations

import json
import math
import random
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter

RAIZ = Path(__file__).resolve().parent.parent.parent
DESTINO = RAIZ / "temas" / "ejemplos"
W, H = 1920, 1080


def degradado(colores: list[tuple[int, int, int]], w: int = W, h: int = H) -> Image.Image:
    """Degradado vertical entre varios colores."""
    img = Image.new("RGB", (w, h))
    d = ImageDraw.Draw(img)
    tramos = len(colores) - 1
    for y in range(h):
        t = y / (h - 1) * tramos
        i = min(int(t), tramos - 1)
        f = t - i
        a, b = colores[i], colores[i + 1]
        d.line([(0, y), (w, y)], fill=tuple(int(a[k] + (b[k] - a[k]) * f) for k in range(3)))
    return img


def cerros(d: ImageDraw.ImageDraw, base: float, alto: float, color, fase: float = 0.0, w: int = W, h: int = H):
    puntos = [(0, h)]
    for x in range(0, w + 20, 20):
        y = base * h - alto * h * (0.5 + 0.5 * math.sin(x / w * 5.2 + fase)) * (0.6 + 0.4 * math.sin(x / w * 2.1 + fase * 2))
        puntos.append((x, y))
    puntos.append((w, h))
    d.polygon(puntos, fill=color)


def resplandor(img: Image.Image, centro, radio, color, fuerza: int = 3) -> Image.Image:
    capa = Image.new("RGB", img.size, (0, 0, 0))
    ImageDraw.Draw(capa).ellipse([centro[0] - radio * fuerza, centro[1] - radio * fuerza,
                                  centro[0] + radio * fuerza, centro[1] + radio * fuerza], fill=color)
    capa = capa.filter(ImageFilter.GaussianBlur(radio * 1.5))
    return ImageChops.add(img, capa)


def estrellas(d, n, alto_max, rnd):
    for _ in range(n):
        x, y, r = rnd.randrange(W), rnd.randrange(int(H * alto_max)), rnd.choice([1, 1, 2, 2, 3])
        d.ellipse([x - r, y - r, x + r, y + r], fill=(255, 255, 240))


def papel_picado(d, y, colores, ancho=150, alto=120):
    d.line([(0, y), (W, y + 10)], fill=(240, 240, 240), width=3)
    x = 20
    i = 0
    while x < W:
        c = colores[i % len(colores)]
        dientes = [(x, y + alto)]
        for k in range(6):
            dientes += [(x + ancho * (k + 0.5) / 6, y + alto - 14), (x + ancho * (k + 1) / 6, y + alto)]
        d.polygon([(x, y), (x + ancho, y)] + list(reversed(dientes)), fill=c)
        # calado: rombo y círculos
        cx, cy = x + ancho / 2, y + alto / 2
        d.polygon([(cx, cy - 22), (cx + 18, cy), (cx, cy + 22), (cx - 18, cy)], fill=_oscurecer(c, 0.45))
        for dx in (-45, 45):
            d.ellipse([cx + dx - 9, cy - 9, cx + dx + 9, cy + 9], fill=_oscurecer(c, 0.45))
        x += ancho + 30
        i += 1


def _oscurecer(c, f):
    return tuple(int(v * f) for v in c)


def pino(d, x, base, alto, color, nieve=False):
    for k in range(3):
        y0 = base - alto * (k * 0.28)
        ancho = alto * (0.42 - k * 0.1)
        d.polygon([(x - ancho, y0), (x + ancho, y0), (x, y0 - alto * 0.45)], fill=color)
        if nieve:
            d.polygon([(x - ancho * 0.35, y0 - alto * 0.3), (x + ancho * 0.35, y0 - alto * 0.3), (x, y0 - alto * 0.45)], fill=(235, 242, 255))
    d.rectangle([x - alto * 0.04, base, x + alto * 0.04, base + alto * 0.08], fill=(70, 45, 30))


# ------------------------------------------------------------------ escenas

def navidad_noche(rnd):
    img = degradado([(4, 10, 32), (12, 30, 70), (40, 70, 120)])
    img = resplandor(img, (1580, 230), 60, (60, 60, 50))
    d = ImageDraw.Draw(img)
    estrellas(d, 260, 0.6, rnd)
    d.ellipse([1520, 170, 1640, 290], fill=(246, 243, 222))
    cerros(d, 0.80, 0.10, (150, 170, 205), 1.0)
    cerros(d, 0.90, 0.08, (225, 234, 250), 2.4)
    # pueblito con ventanas encendidas
    for i, x in enumerate(range(140, 1800, 210)):
        bw, bh = rnd.randint(110, 150), rnd.randint(80, 120)
        base = H * 0.905 - (i % 2) * 18
        d.rectangle([x, base - bh, x + bw, base], fill=(60, 50, 80))
        d.polygon([(x - 14, base - bh), (x + bw + 14, base - bh), (x + bw / 2, base - bh - 60)], fill=(240, 246, 255))
        for vx in (x + 20, x + bw - 45):
            d.rectangle([vx, base - bh + 25, vx + 25, base - bh + 50], fill=(255, 205, 110))
    for x in (80, 470, 1060, 1450, 1860):
        pino(d, x, H * 0.97, 170, (20, 70, 50), nieve=True)
    for _ in range(220):  # copos
        x, y, r = rnd.randrange(W), rnd.randrange(H), rnd.choice([2, 3, 4])
        d.ellipse([x - r, y - r, x + r, y + r], fill=(255, 255, 255))
    return img


def dia_de_muertos(rnd):
    img = degradado([(40, 14, 60), (120, 40, 90), (240, 120, 60)])
    d = ImageDraw.Draw(img)
    estrellas(d, 80, 0.35, rnd)
    cerros(d, 0.86, 0.10, (60, 20, 60), 0.5)
    papel_picado(d, 40, [(233, 30, 99), (255, 152, 0), (156, 39, 176), (0, 188, 212), (139, 195, 74)])
    # cempasúchil y veladoras
    for _ in range(90):
        x, y = rnd.randrange(W), rnd.randrange(int(H * 0.88), H)
        r = rnd.randint(14, 26)
        d.ellipse([x - r, y - r, x + r, y + r], fill=(255, rnd.randint(120, 170), 0))
        d.ellipse([x - r / 3, y - r / 3, x + r / 3, y + r / 3], fill=(200, 80, 0))
    for x in range(160, 1800, 240):
        d.rectangle([x, H * 0.84, x + 30, H * 0.9], fill=(245, 240, 225))
        d.ellipse([x + 9, H * 0.84 - 26, x + 21, H * 0.84 - 4], fill=(255, 200, 60))
    return img.filter(ImageFilter.SMOOTH)


def fiestas_patrias(rnd):
    img = degradado([(6, 10, 35), (20, 30, 70), (45, 40, 80)])
    d = ImageDraw.Draw(img)
    estrellas(d, 120, 0.5, rnd)
    for cx, cy, col in [(450, 330, (0, 200, 90)), (1000, 240, (255, 255, 255)), (1500, 360, (230, 30, 50)), (1250, 520, (0, 200, 90))]:
        for k in range(36):  # fuegos artificiales
            a = k / 36 * 2 * math.pi
            r1, r2 = 30, rnd.randint(120, 170)
            d.line([(cx + r1 * math.cos(a), cy + r1 * math.sin(a)), (cx + r2 * math.cos(a), cy + r2 * math.sin(a))], fill=col, width=3)
            d.ellipse([cx + r2 * math.cos(a) - 4, cy + r2 * math.sin(a) - 4, cx + r2 * math.cos(a) + 4, cy + r2 * math.sin(a) + 4], fill=col)
    cerros(d, 0.88, 0.07, (20, 25, 45), 1.7)
    papel_picado(d, 40, [(0, 135, 70), (245, 245, 245), (205, 30, 45)])
    return img


def primavera_dia(rnd):
    img = degradado([(40, 120, 200), (130, 200, 240), (200, 235, 250)])
    img = resplandor(img, (300, 200), 70, (90, 80, 20))
    d = ImageDraw.Draw(img)
    d.ellipse([230, 130, 370, 270], fill=(255, 225, 90))
    for cx, cy in [(800, 200), (1350, 150), (1650, 320)]:  # nubes
        for dx, dy, r in [(0, 0, 60), (60, 10, 50), (-60, 12, 48), (110, 25, 36), (-110, 25, 34)]:
            d.ellipse([cx + dx - r, cy + dy - r, cx + dx + r, cy + dy + r], fill=(255, 255, 255))
    cerros(d, 0.80, 0.12, (90, 160, 80), 0.3)
    cerros(d, 0.92, 0.08, (60, 140, 60), 1.9)
    for x in (180, 640, 1300, 1750):  # jacarandas
        d.rectangle([x - 10, H * 0.78, x + 10, H * 0.9], fill=(90, 60, 40))
        for _ in range(26):
            r = rnd.randint(28, 50)
            px, py = x + rnd.randint(-110, 110), H * 0.72 + rnd.randint(-80, 40)
            d.ellipse([px - r, py - r, px + r, py + r], fill=(rnd.randint(140, 170), rnd.randint(90, 120), 210))
    for _ in range(160):  # flores
        x, y, r = rnd.randrange(W), rnd.randrange(int(H * 0.9), H), 6
        d.ellipse([x - r, y - r, x + r, y + r], fill=rnd.choice([(255, 235, 80), (255, 120, 160), (255, 255, 255)]))
    return img


def halloween(rnd):
    img = degradado([(15, 8, 30), (50, 20, 60), (120, 50, 40)])
    img = resplandor(img, (1450, 330), 120, (110, 60, 10))
    d = ImageDraw.Draw(img)
    d.ellipse([1330, 210, 1570, 450], fill=(255, 170, 60))
    for _ in range(9):  # murciélagos
        x, y, s = rnd.randint(200, 1800), rnd.randint(120, 500), rnd.randint(18, 34)
        d.polygon([(x, y), (x - s * 2, y - s), (x - s * 1.4, y + s * 0.2), (x - s, y - s * 0.3), (x, y + s * 0.5),
                   (x + s, y - s * 0.3), (x + s * 1.4, y + s * 0.2), (x + s * 2, y - s)], fill=(10, 5, 15))
    cerros(d, 0.87, 0.09, (25, 12, 30), 2.2)
    for x in range(150, 1850, 260):  # calabazas
        y, r = H * 0.93, rnd.randint(45, 60)
        d.ellipse([x - r * 1.2, y - r, x + r * 1.2, y + r], fill=(240, 120, 20))
        d.rectangle([x - 6, y - r - 18, x + 6, y - r + 4], fill=(60, 110, 40))
        d.polygon([(x - 30, y - 10), (x - 14, y - 30), (x + 2, y - 10)], fill=(255, 220, 90))
        d.polygon([(x + 30, y - 10), (x + 14, y - 30), (x - 2, y - 10)], fill=(255, 220, 90))
    return img


def verano_playa(rnd):
    img = degradado([(255, 150, 90), (255, 200, 130), (120, 200, 230)])
    img = resplandor(img, (960, 640), 110, (120, 70, 20))
    d = ImageDraw.Draw(img)
    d.ellipse([860, 540, 1060, 740], fill=(255, 230, 120))
    d.rectangle([0, 680, W, 900], fill=(30, 130, 180))
    for y in range(700, 900, 26):
        for x in range(rnd.randint(0, 80), W, 160):
            d.line([(x, y), (x + 60, y)], fill=(170, 225, 245), width=3)
    d.polygon([(0, 880), (W, 840), (W, H), (0, H)], fill=(240, 215, 160))
    for x, lado in ((260, 1), (1680, -1)):  # palmeras
        d.line([(x, H), (x + 60 * lado, 600)], fill=(110, 75, 40), width=24)
        for a in range(0, 360, 45):
            r = math.radians(a)
            d.line([(x + 60 * lado, 600), (x + 60 * lado + 170 * math.cos(r), 600 + 90 * math.sin(r) + 40)], fill=(40, 120, 50), width=18)
    return img


def para_ajustar(rnd):
    """Ejemplo a propósito con medidas incorrectas (4:3, muy grande) para practicar con el editor."""
    w, h = 2400, 1800
    img = degradado([(30, 60, 110), (240, 170, 110), (250, 220, 170)], w, h)
    d = ImageDraw.Draw(img)
    cerros(d, 0.78, 0.14, (70, 50, 90), 0.8, w, h)
    cerros(d, 0.9, 0.1, (40, 30, 60), 2.0, w, h)
    d.ellipse([w * 0.45, h * 0.42, w * 0.55, h * 0.42 + w * 0.1], fill=(255, 220, 140))
    return img


ESCENAS = {
    "navidad-noche": navidad_noche,
    "dia-de-muertos": dia_de_muertos,
    "fiestas-patrias": fiestas_patrias,
    "primavera-dia": primavera_dia,
    "halloween": halloween,
    "verano-playa": verano_playa,
    "para-ajustar-4x3-grande": para_ajustar,
}


def main():
    carpeta = DESTINO / "imagenes"
    carpeta.mkdir(parents=True, exist_ok=True)
    (DESTINO / "paquete.json").write_text(json.dumps(
        {"nombre": "ejemplos", "privado": False,
         "descripcion": "Fondos de ejemplo dibujados con código (generar_ejemplos.py). Libres, licencia MIT."},
        indent=2, ensure_ascii=False), encoding="utf-8")
    for nombre, fn in ESCENAS.items():
        img = fn(random.Random(nombre))
        destino = carpeta / f"{nombre}.jpg"
        calidad = 95 if nombre.startswith("para-ajustar") else 82
        img.save(destino, "JPEG", quality=calidad, optimize=True, progressive=True)
        print(f"{destino.name}: {img.width}x{img.height}, {destino.stat().st_size // 1024} KB")


if __name__ == "__main__":
    main()
