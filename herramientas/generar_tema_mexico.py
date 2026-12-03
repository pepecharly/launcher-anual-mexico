"""Genera el paquete de tema "México" (temas/mexico) y el paquete de práctica (temas/practica).

Todo se dibuja con código: no hay fotos ni personajes con derechos de autor (© 2026 pepecharly, PolyForm Noncommercial 1.0.0).
  - fondos/MM-dia.jpg, MM-tarde.jpg, MM-noche.jpg   1920×1080 por mes. Sin sol, luna ni nubes:
    esos los dibuja la app encima, según la hora y el clima real.
  - deco/MM-N.png    adorno de cada app (esfera, regalo, corazón…) con una "ventana" donde va el ícono.
  - paquete.json     la ficha del tema que leen la app y el monitor.

Uso:  python herramientas/generar_tema_mexico.py      (requiere Pillow)
"""

from __future__ import annotations

import json
import math
import random
import shutil
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter

RAIZ = Path(__file__).resolve().parent.parent
DESTINO = RAIZ / "temas" / "mexico"
W, H = 1920, 1080
S = 2  # se dibuja al doble y se reduce: bordes suaves

MOMENTOS = ("dia", "tarde", "noche")
CIELOS = {
    "dia": [(52, 120, 205), (120, 180, 235), (196, 226, 248)],
    "tarde": [(40, 36, 96), (128, 66, 120), (236, 128, 84), (255, 204, 128)],
    "noche": [(4, 8, 26), (12, 26, 62), (30, 54, 100)],
}
# Cómo se tiñe el paisaje (rojo, verde, azul) en cada momento.
TINTE = {"dia": (1.0, 1.0, 1.0), "tarde": (0.92, 0.70, 0.62), "noche": (0.28, 0.33, 0.52)}
LUZ = {"dia": 0.35, "tarde": 0.8, "noche": 1.0}  # qué tanto se notan ventanas y velas


# ------------------------------------------------------------------ utilidades de dibujo

class Lienzo:
    """Capa transparente que se dibuja en coordenadas de 1920×1080 (internamente al doble)."""

    def __init__(self, w: int = W, h: int = H):
        self.w, self.h = w, h
        self.img = Image.new("RGBA", (w * S, h * S), (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.img)

    def _p(self, pts):
        return [(x * S, y * S) for x, y in pts]

    def poly(self, pts, fill, outline=None, width=1):
        self.d.polygon(self._p(pts), fill=fill, outline=outline, width=width * S)

    def rect(self, x0, y0, x1, y1, fill, radio=0, outline=None, width=1):
        self.d.rounded_rectangle([x0 * S, y0 * S, x1 * S, y1 * S], radius=radio * S, fill=fill, outline=outline, width=width * S)

    def elipse(self, x0, y0, x1, y1, fill=None, outline=None, width=1):
        self.d.ellipse([x0 * S, y0 * S, x1 * S, y1 * S], fill=fill, outline=outline, width=width * S)

    def circulo(self, cx, cy, r, fill=None, outline=None, width=1):
        self.elipse(cx - r, cy - r, cx + r, cy + r, fill, outline, width)

    def linea(self, pts, fill, width=2):
        self.d.line(self._p(pts), fill=fill, width=int(width * S), joint="curve")

    def arco(self, x0, y0, x1, y1, a0, a1, fill, width=2):
        self.d.arc([x0 * S, y0 * S, x1 * S, y1 * S], a0, a1, fill=fill, width=int(width * S))

    def final(self) -> Image.Image:
        return self.img.resize((self.w, self.h), Image.LANCZOS)


def degradado(colores, w=W, h=H) -> Image.Image:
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


def cerros(l: Lienzo, base, alto, color, fase=0.0, ondas=5.2):
    pts = [(0, H)]
    for x in range(0, W + 20, 16):
        y = base * H - alto * H * (0.5 + 0.5 * math.sin(x / W * ondas + fase)) * (0.6 + 0.4 * math.sin(x / W * 2.1 + fase * 2))
        pts.append((x, y))
    pts.append((W, H))
    l.poly(pts, color)


def corazon_pts(cx, cy, tam, n=60):
    pts = []
    for i in range(n):
        t = i / n * 2 * math.pi
        x = 16 * math.sin(t) ** 3
        y = 13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t)
        pts.append((cx + x * tam / 32, cy - y * tam / 32))
    return pts


def estrella_pts(cx, cy, r1, r2, puntas=5, giro=-90):
    pts = []
    for i in range(puntas * 2):
        r = r1 if i % 2 == 0 else r2
        a = math.radians(giro + i * 180 / puntas)
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return pts


def oscurecer(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (tuple(c[3:]) if len(c) > 3 else ())


def pino(l: Lienzo, x, base, alto, color, nieve=False):
    l.rect(x - alto * 0.04, base - alto * 0.02, x + alto * 0.04, base + alto * 0.08, (80, 52, 32))
    for k in range(3):
        y0 = base - alto * (k * 0.27)
        ancho = alto * (0.40 - k * 0.09)
        l.poly([(x - ancho, y0), (x + ancho, y0), (x, y0 - alto * 0.46)], color)
        if nieve:
            l.poly([(x - ancho * 0.32, y0 - alto * 0.32), (x + ancho * 0.32, y0 - alto * 0.32), (x, y0 - alto * 0.46)], (236, 242, 255))


def arbol_redondo(l: Lienzo, x, base, alto, color, rnd, tronco=(96, 64, 40)):
    l.rect(x - alto * 0.05, base - alto * 0.45, x + alto * 0.05, base, tronco)
    for _ in range(14):
        r = alto * rnd.uniform(0.16, 0.26)
        cx, cy = x + rnd.uniform(-0.28, 0.28) * alto, base - alto * rnd.uniform(0.55, 0.85)
        l.circulo(cx, cy, r, color if rnd.random() > 0.3 else oscurecer(color, 0.85))


def palmera(l: Lienzo, x, base, alto, lado=1):
    tope = (x + alto * 0.18 * lado, base - alto)
    for k in range(12):
        t0, t1 = k / 12, (k + 1) / 12
        p0 = (x + (tope[0] - x) * t0 ** 1.5, base - alto * t0)
        p1 = (x + (tope[0] - x) * t1 ** 1.5, base - alto * t1)
        l.linea([p0, p1], (120, 82, 46), alto * 0.045 * (1 - t0 * 0.4))
    for a in (-160, -125, -90, -55, -20, 15, 200):
        r = math.radians(a)
        fin = (tope[0] + alto * 0.42 * math.cos(r), tope[1] + alto * 0.42 * math.sin(r) + alto * 0.18)
        medio = ((tope[0] + fin[0]) / 2, min(tope[1], fin[1]) - alto * 0.06)
        l.linea([tope, medio, fin], (46, 124, 58), alto * 0.05)


def ventanas(lz: Lienzo, x0, y0, filas, cols, w, h, sep, color=(255, 206, 110)):
    for f in range(filas):
        for c in range(cols):
            x, y = x0 + c * (w + sep), y0 + f * (h + sep)
            lz.rect(x, y, x + w, y + h, color + (255,))


def casita(fg: Lienzo, lz: Lienzo, x, base, w, h, pared, techo, nieve=False):
    fg.rect(x, base - h, x + w, base, pared)
    fg.poly([(x - 14, base - h), (x + w + 14, base - h), (x + w / 2, base - h - h * 0.55)], techo)
    if nieve:
        fg.poly([(x - 14, base - h), (x + w + 14, base - h), (x + w / 2, base - h - h * 0.55)], (240, 245, 255))
        fg.poly([(x - 6, base - h + 8), (x + w + 6, base - h + 8), (x + w + 14, base - h), (x - 14, base - h)], (220, 228, 245))
    fg.rect(x + w * 0.4, base - h * 0.5, x + w * 0.6, base, oscurecer(pared, 0.55))
    ventanas(lz, x + w * 0.12, base - h * 0.78, 1, 2, w * 0.2, h * 0.24, w * 0.36)


# ------------------------------------------------------------------ escenas (de día; se tiñen después)

def esc_reyes(fg, lz, rnd):
    cerros(fg, 0.74, 0.08, (226, 186, 124), 0.4, 3.5)
    cerros(fg, 0.84, 0.07, (212, 166, 102), 1.6, 4.0)
    cerros(fg, 0.94, 0.05, (196, 150, 88), 2.8, 4.5)
    palmera(fg, 150, 930, 330, 1)
    palmera(fg, 1790, 900, 300, -1)
    for i, (x, color) in enumerate([(760, (180, 30, 50)), (980, (40, 80, 170)), (1200, (40, 130, 70))]):
        y = 790 - i * 6
        fg.elipse(x - 90, y - 50, x + 90, y + 30, (156, 108, 62))  # cuerpo
        fg.elipse(x - 40, y - 95, x + 30, y - 20, (156, 108, 62))  # joroba
        fg.linea([(x - 80, y - 10), (x - 130, y - 90), (x - 145, y - 120)], (156, 108, 62), 26)  # cuello
        fg.elipse(x - 178, y - 138, x - 128, y - 108, (156, 108, 62))
        for dx in (-65, -35, 35, 65):
            fg.linea([(x + dx, y + 10), (x + dx + 6, y + 105)], (140, 96, 54), 14)
        fg.poly([(x - 30, y - 80), (x + 26, y - 80), (x - 2, y - 190)], color)  # rey
        fg.circulo(x - 2, y - 200, 20, (222, 178, 134))
        fg.poly(estrella_pts(x - 2, y - 226, 18, 9, 3, -90), (245, 196, 40))  # corona
    lz.poly(estrella_pts(1330, 170, 26, 8, 4, -90), (255, 244, 200, 255))  # la estrella que siguen


def esc_amor(fg, lz, rnd):
    cerros(fg, 0.76, 0.08, (126, 196, 116), 0.8)
    cerros(fg, 0.90, 0.06, (96, 176, 96), 2.3)
    for x, tam in ((1500, 330), (330, 230)):
        base = 880
        fg.rect(x - 16, base - tam * 0.7, x + 16, base, (110, 70, 46))
        fg.poly(corazon_pts(x, base - tam * 0.95, tam), (236, 110, 156))
        fg.poly(corazon_pts(x + tam * 0.08, base - tam * 1.0, tam * 0.55), (246, 150, 186))
    fg.rect(860, 868, 1100, 884, (120, 76, 50))  # banca
    fg.rect(860, 830, 1100, 846, (120, 76, 50))
    for dx in (880, 1080):
        fg.rect(dx - 6, 846, dx + 6, 920, (70, 50, 40))
    for x in (640, 1260):  # faroles
        fg.rect(x - 5, 700, x + 5, 920, (50, 50, 60))
        fg.rect(x - 18, 670, x + 18, 704, (60, 60, 70))
        lz.rect(x - 12, 676, x + 12, 700, (255, 214, 140, 255))
    for _ in range(70):
        x, y = rnd.randrange(W), rnd.randrange(900, H)
        fg.poly(corazon_pts(x, y, rnd.randint(14, 26)), rnd.choice([(230, 40, 80), (250, 120, 160), (255, 255, 255)]))


def esc_primavera(fg, lz, rnd):
    cerros(fg, 0.78, 0.10, (96, 166, 86), 0.3)
    cerros(fg, 0.92, 0.07, (66, 146, 66), 1.9)
    for x in (180, 640, 1300, 1750):  # jacarandas
        fg.rect(x - 10, 760, x + 10, 930, (96, 64, 44))
        for _ in range(28):
            r = rnd.randint(28, 52)
            px, py = x + rnd.randint(-120, 120), 730 + rnd.randint(-90, 40)
            fg.circulo(px, py, r, (rnd.randint(140, 172), rnd.randint(92, 124), 214))
    for _ in range(220):
        x, y, r = rnd.randrange(W), rnd.randrange(950, H), 6
        fg.circulo(x, y, r, rnd.choice([(255, 235, 80), (255, 120, 160), (255, 255, 255)]))
    for _ in range(6):  # mariposas
        x, y = rnd.randrange(300, 1700), rnd.randrange(640, 860)
        c = rnd.choice([(255, 160, 40), (250, 230, 80), (120, 180, 255)])
        fg.elipse(x - 18, y - 12, x, y + 8, c)
        fg.elipse(x, y - 12, x + 18, y + 8, c)


def esc_nino(fg, lz, rnd):
    cerros(fg, 0.78, 0.07, (120, 196, 100), 1.1)
    cerros(fg, 0.92, 0.05, (96, 180, 86), 2.6)
    # resbaladilla
    fg.linea([(260, 940), (300, 720)], (230, 60, 60), 10)
    fg.linea([(330, 940), (370, 720)], (230, 60, 60), 10)
    for y in range(760, 940, 36):
        fg.linea([(262 + (940 - y) * 0.18, y), (332 + (940 - y) * 0.18, y)], (230, 60, 60), 6)
    fg.poly([(300, 720), (370, 720), (560, 930), (520, 945)], (255, 196, 40))
    # columpios
    fg.linea([(1380, 950), (1450, 700), (1520, 950)], (60, 110, 200), 12)
    fg.linea([(1680, 950), (1750, 700), (1820, 950)], (60, 110, 200), 12)
    fg.linea([(1450, 700), (1750, 700)], (60, 110, 200), 12)
    for x in (1530, 1660):
        fg.linea([(x - 25, 700), (x - 25, 860)], (90, 90, 90), 3)
        fg.linea([(x + 25, 700), (x + 25, 860)], (90, 90, 90), 3)
        fg.rect(x - 34, 858, x + 34, 870, (230, 120, 40))
    # papalotes (pequeños, abajo del área del reloj)
    for x, y, c in ((1050, 330, (255, 80, 80)), (1250, 260, (80, 160, 255))):
        fg.poly([(x, y - 50), (x + 34, y), (x, y + 60), (x - 34, y)], c)
        fg.linea([(x, y + 60), (x - 40, y + 140), (x + 10, y + 220), (x - 60, y + 420)], (250, 250, 250), 2)
    for _ in range(9):  # globos en un puesto
        x, y = 900 + rnd.randint(-70, 70), 690 + rnd.randint(-50, 40)
        fg.linea([(x, y + 30), (900, 880)], (250, 250, 250), 2)
        fg.elipse(x - 26, y - 34, x + 26, y + 30, rnd.choice([(240, 60, 70), (60, 140, 240), (250, 200, 40), (120, 200, 80)]))
    fg.rect(860, 870, 940, 930, (170, 110, 70))


def esc_madres(fg, lz, rnd):
    cerros(fg, 0.78, 0.07, (110, 180, 100), 0.5)
    casita(fg, lz, 1380, 900, 300, 190, (250, 236, 214), (196, 76, 70))
    for x in range(1380, 1690, 60):
        fg.circulo(x + 20, 732, 12, rnd.choice([(230, 40, 90), (250, 140, 180)]))
    for x in range(0, W, 26):  # cerca
        fg.rect(x, 880, x + 14, 960, (250, 250, 250))
    fg.rect(0, 900, W, 910, (250, 250, 250))
    cerros(fg, 0.95, 0.04, (70, 150, 70), 2.0)
    for _ in range(26):  # rosales
        x, y = rnd.randrange(W), rnd.randrange(950, 1060)
        fg.circulo(x, y, rnd.randint(30, 48), (54, 120, 60))
        for _ in range(5):
            fg.circulo(x + rnd.randint(-28, 28), y + rnd.randint(-28, 20), 10, rnd.choice([(220, 30, 70), (250, 130, 170), (255, 250, 250)]))


def esc_padre(fg, lz, rnd):
    cerros(fg, 0.66, 0.16, (110, 130, 170), 0.2, 6.5)  # montañas
    cerros(fg, 0.70, 0.08, (80, 120, 110), 1.4, 7.5)
    fg.rect(0, 740, W, 900, (60, 130, 190))  # lago
    for _ in range(80):
        x, y = rnd.randrange(W), rnd.randrange(750, 890)
        fg.linea([(x, y), (x + rnd.randint(30, 80), y)], (150, 200, 235), 2)
    cerros(fg, 0.97, 0.06, (80, 150, 70), 0.9)
    fg.poly([(1050, 905), (1600, 820), (1610, 838), (1060, 930)], (150, 110, 70))  # muelle
    for x in range(1100, 1600, 90):
        fg.linea([(x, 900 - (x - 1050) * 0.155), (x, 960 - (x - 1050) * 0.155)], (110, 80, 50), 8)
    casita(fg, lz, 240, 960, 240, 170, (140, 96, 60), (90, 60, 40))
    fg.rect(420, 700, 450, 800, (100, 90, 90))  # chimenea
    for x in (60, 560, 1800, 1880):
        pino(fg, x, 980, 230, (30, 90, 60))


def esc_verano(fg, lz, rnd):
    fg.rect(0, 690, W, 900, (30, 130, 180))
    for y in range(704, 900, 26):
        for x in range(rnd.randint(0, 80), W, 160):
            fg.linea([(x, y), (x + 60, y)], (170, 225, 245), 3)
    fg.poly([(0, 880), (W, 840), (W, H), (0, H)], (240, 215, 160))
    palmera(fg, 240, H, 440, 1)
    palmera(fg, 1700, H, 400, -1)
    # sombrilla y toalla
    fg.linea([(1100, 1040), (1100, 830)], (240, 240, 240), 8)
    for i, c in enumerate([(240, 60, 60), (255, 255, 255), (240, 60, 60), (255, 255, 255)]):
        a0, a1 = 180 + i * 45, 180 + (i + 1) * 45
        fg.d.pieslice([(1100 - 170) * S, (830 - 90) * S, (1100 + 170) * S, (830 + 90) * S], a0, a1, fill=c)
    fg.poly([(1180, 1000), (1400, 980), (1420, 1040), (1200, 1060)], (60, 160, 230))
    fg.circulo(860, 990, 36, (255, 220, 60))  # pelota
    fg.d.pieslice([(860 - 36) * S, (990 - 36) * S, (860 + 36) * S, (990 + 36) * S], 0, 120, fill=(230, 60, 60))


def esc_clases(fg, lz, rnd):
    cerros(fg, 0.76, 0.06, (110, 180, 100), 0.6)
    fg.rect(560, 640, 1500, 930, (236, 214, 170))  # escuela
    fg.rect(540, 620, 1520, 660, (176, 60, 50))
    fg.rect(930, 560, 1130, 930, (226, 200, 150))
    fg.poly([(910, 560), (1150, 560), (1030, 480)], (176, 60, 50))
    fg.circulo(1030, 610, 34, (255, 255, 255), (60, 60, 60), 4)
    fg.linea([(1030, 610), (1030, 588)], (40, 40, 40), 4)
    fg.linea([(1030, 610), (1046, 616)], (40, 40, 40), 4)
    fg.rect(990, 820, 1070, 930, (120, 80, 50))
    ventanas(lz, 600, 700, 2, 4, 60, 50, 22, (255, 226, 150))
    ventanas(lz, 1170, 700, 2, 4, 60, 50, 22, (255, 226, 150))
    fg.linea([(380, 940), (380, 560)], (200, 200, 205), 8)  # asta y bandera
    fg.rect(384, 566, 444, 640, (0, 120, 70))
    fg.rect(444, 566, 504, 640, (250, 250, 250))
    fg.rect(504, 566, 564, 640, (200, 30, 45))
    fg.circulo(474, 603, 10, (150, 110, 60))
    fg.poly([(960, H), (1100, H), (1070, 930), (990, 930)], (200, 190, 170))
    cerros(fg, 0.99, 0.03, (90, 166, 80), 2.0)
    for x in (140, 300, 1640, 1820):
        arbol_redondo(fg, x, 960, 300, (70, 150, 70), rnd)


def esc_patrias(fg, lz, rnd):
    cerros(fg, 0.80, 0.05, (110, 150, 110), 0.5)
    # catedral
    fg.rect(1050, 620, 1650, 930, (210, 190, 160))
    for tx in (1050, 1530):
        fg.rect(tx, 470, tx + 120, 930, (200, 178, 148))
        fg.d.pieslice([tx * S, 420 * S, (tx + 120) * S, 520 * S], 180, 360, fill=(200, 178, 148))
        fg.linea([(tx + 60, 420), (tx + 60, 380)], (90, 80, 70), 6)
    fg.d.pieslice([1270 * S, 540 * S, 1430 * S, 700 * S], 180, 360, fill=(190, 166, 136))
    fg.rect(1300, 800, 1400, 930, (110, 80, 60))
    ventanas(lz, 1080, 540, 2, 2, 22, 44, 34, (255, 210, 120))
    ventanas(lz, 1560, 540, 2, 2, 22, 44, 34, (255, 210, 120))
    # asta y bandera grande
    fg.linea([(420, 960), (420, 330)], (210, 210, 215), 12)
    ola = lambda x0, x1, c: fg.poly([(x0, 340 + 10 * math.sin(x0 / 40)), (x1, 340 + 10 * math.sin(x1 / 40)),
                                     (x1, 520 + 10 * math.sin(x1 / 40)), (x0, 520 + 10 * math.sin(x0 / 40))], c)
    ola(426, 556, (0, 120, 70))
    ola(556, 686, (250, 250, 250))
    ola(686, 816, (200, 30, 45))
    fg.circulo(621, 430, 30, (150, 110, 60))
    fg.rect(0, 930, W, H, (190, 170, 150))  # plaza
    for x in range(0, W, 120):
        fg.linea([(x, 930), (x - 60, H)], (170, 150, 130), 3)
    for x in range(40, W, 300):  # faroles
        fg.rect(x - 4, 820, x + 4, 940, (40, 40, 50))
        lz.circulo(x, 812, 14, (255, 220, 150, 255))


def esc_halloween(fg, lz, rnd):
    cerros(fg, 0.80, 0.10, (96, 90, 110), 2.2)
    # casa embrujada
    fg.poly([(1360, 720), (1660, 720), (1680, 560), (1510, 440), (1340, 560)], (70, 60, 80))
    fg.rect(1540, 470, 1580, 560, (70, 60, 80))
    ventanas(lz, 1400, 590, 2, 3, 46, 46, 30, (255, 170, 60))
    # árbol seco
    fg.linea([(300, 960), (320, 700), (280, 560)], (60, 50, 50), 30)
    for a, l in ((-140, 150), (-60, 180), (-100, 120), (-30, 120)):
        r = math.radians(a)
        fg.linea([(300, 660), (300 + l * math.cos(r), 660 + l * math.sin(r))], (60, 50, 50), 12)
    cerros(fg, 0.95, 0.05, (70, 66, 84), 1.0)
    for x in range(600, 1300, 140):  # lápidas
        fg.rect(x, 880, x + 70, 980, (150, 150, 160), radio=30)
    for x in range(120, 1850, 230):  # calabazas
        y, r = 1010, rnd.randint(42, 56)
        fg.elipse(x - r * 1.2, y - r, x + r * 1.2, y + r, (240, 120, 20))
        fg.rect(x - 6, y - r - 18, x + 6, y - r + 4, (60, 110, 40))
        lz.poly([(x - 30, y - 8), (x - 14, y - 28), (x + 2, y - 8)], (255, 220, 90, 255))
        lz.poly([(x + 30, y - 8), (x + 14, y - 28), (x - 2, y - 8)], (255, 220, 90, 255))
        lz.poly([(x - 30, y + 12), (x + 30, y + 12), (x, y + 30)], (255, 220, 90, 255))


def esc_muertos(fg, lz, rnd):
    cerros(fg, 0.80, 0.07, (120, 90, 120), 0.5)
    for x in range(200, 1800, 220):  # tumbas
        fg.rect(x, 830, x + 90, 960, (170, 165, 175), radio=40)
        fg.linea([(x + 45, 790), (x + 45, 840)], (150, 145, 155), 10)
        fg.linea([(x + 25, 808), (x + 65, 808)], (150, 145, 155), 10)
    # arco de cempasúchil
    for k in range(60):
        a = math.pi * k / 59
        x, y = 960 - 260 * math.cos(a), 960 - 300 * math.sin(a)
        fg.circulo(x, y, 26, (255, rnd.randint(130, 170), 0))
    fg.rect(0, 960, W, H, (110, 70, 80))
    for _ in range(140):  # camino de pétalos
        x, y = rnd.randrange(W), rnd.randrange(970, H)
        fg.circulo(x, y, rnd.randint(10, 20), (255, rnd.randint(120, 170), 0))
    for x in range(120, 1850, 120):  # velas
        fg.rect(x, 900, x + 22, 960, (245, 240, 225))
        lz.elipse(x + 4, 872, x + 18, 900, (255, 200, 70, 255))
    # papel picado bajo, entre dos postes
    fg.linea([(100, 600), (100, 960)], (90, 60, 50), 8)
    fg.linea([(1820, 600), (1820, 960)], (90, 60, 50), 8)
    fg.linea([(100, 610), (1820, 610)], (240, 240, 240), 3)
    x, cols, i = 130, [(233, 30, 99), (255, 152, 0), (156, 39, 176), (0, 188, 212), (139, 195, 74)], 0
    while x < 1780:
        c = cols[i % len(cols)]
        fg.poly([(x, 610), (x + 110, 610), (x + 110, 700)] + [(x + 110 - 110 * (k + 1) / 12, 700 - 10 * (k % 2)) for k in range(12)], c)
        fg.poly([(x + 55, 630), (x + 70, 652), (x + 55, 674), (x + 40, 652)], oscurecer(c, 0.5))
        x += 135
        i += 1


def esc_navidad(fg, lz, rnd):
    cerros(fg, 0.80, 0.09, (180, 196, 226), 1.0)
    cerros(fg, 0.90, 0.07, (232, 238, 252), 2.4)
    for i, x in enumerate(range(140, 1800, 230)):
        if 760 < x < 1180:
            continue
        casita(fg, lz, x, 970 - (i % 2) * 16, rnd.randint(120, 150), rnd.randint(90, 120), (110, 80, 110), (150, 60, 60), nieve=True)
    # árbol de Navidad
    pino(fg, 960, 990, 420, (24, 110, 60), nieve=False)
    for _ in range(46):
        t = rnd.random()
        y = 990 - 420 * 0.72 * t - 20
        ancho = 420 * 0.38 * (1 - t) + 20
        lz.circulo(960 + rnd.uniform(-ancho, ancho) * 0.8, y, 8, rnd.choice([(255, 60, 60), (255, 220, 60), (80, 180, 255), (255, 255, 255)]) + (255,))
    lz.poly(estrella_pts(960, 798, 34, 14), (255, 220, 80, 255))
    for x in (80, 520, 1400, 1860):
        pino(fg, x, 1050, 200, (20, 80, 56), nieve=True)
    fg.rect(0, 1040, W, H, (236, 242, 252))


ESCENAS = [esc_reyes, esc_amor, esc_primavera, esc_nino, esc_madres, esc_padre,
           esc_verano, esc_clases, esc_patrias, esc_halloween, esc_muertos, esc_navidad]


def teñir(img: Image.Image, f) -> Image.Image:
    r, g, b, a = img.split()
    return Image.merge("RGBA", (r.point(lambda v: int(v * f[0])), g.point(lambda v: int(v * f[1])),
                                b.point(lambda v: int(v * f[2])), a))


def fondo(mes: int, momento: str, capas) -> Image.Image:
    fg, lz = capas
    img = degradado(CIELOS[momento]).convert("RGBA")
    img.alpha_composite(teñir(fg, TINTE[momento]))
    luces = lz.copy()
    alfa = luces.split()[3].point(lambda v: int(v * LUZ[momento]))
    luces.putalpha(alfa)
    if momento != "dia":  # halo de las luces
        halo = luces.filter(ImageFilter.GaussianBlur(14))
        img = Image.alpha_composite(img, halo)
        img = Image.alpha_composite(img, halo)
    img.alpha_composite(luces)
    return img.convert("RGB")


# ------------------------------------------------------------------ adornos de las apps (360×420)

DW, DH = 360, 420


def aclarar(c, f=0.5):
    """Mezcla el color con blanco (sin transparencia: en RGBA la transparencia haría un hoyo)."""
    return tuple(int(v + (255 - v) * f) for v in c[:3])


def brillo_esfera(l: Lienzo, cx, cy, r, c):
    l.elipse(cx - r * 0.62, cy - r * 0.78, cx - r * 0.05, cy - r * 0.38, aclarar(c, 0.45))


def ventana_circulo(l: Lienzo, cx, cy, r, borde=(255, 255, 255)):
    l.circulo(cx, cy, r + 8, borde)
    l.circulo(cx, cy, r, (250, 250, 250))


def ventana_rect(l: Lienzo, x, y, w, h, borde=(255, 255, 255)):
    l.rect(x - 7, y - 7, x + w + 7, y + h + 7, borde, radio=14)
    l.rect(x, y, x + w, y + h, (250, 250, 250), radio=10)


def deco_esfera(c):
    l = Lienzo(DW, DH)
    l.arco(160, 0, 200, 40, 180, 360, (200, 200, 210), 5)  # gancho
    l.rect(150, 22, 210, 62, (214, 176, 60), radio=6)  # tapa dorada
    for x in range(156, 206, 10):
        l.linea([(x, 26), (x, 58)], (170, 130, 40), 2)
    l.circulo(180, 220, 160, oscurecer(c, 0.75))
    l.circulo(172, 210, 150, c)
    brillo_esfera(l, 180, 220, 160, c)
    ventana_circulo(l, 180, 230, 92, (230, 200, 90))
    return l.final(), {"forma": "circulo", "x": 180 / DW, "y": 230 / DH, "r": 92 / DW}


def deco_regalo(c):
    l = Lienzo(DW, DH)
    cinta = (246, 200, 60)
    l.rect(30, 150, 330, 400, c, radio=10)
    l.rect(16, 104, 344, 160, oscurecer(c, 0.85), radio=10)
    l.rect(164, 104, 196, 160, cinta)
    for lado in (-1, 1):  # moño
        l.poly([(180, 104), (180 + lado * 110, 30), (180 + lado * 120, 100)], cinta)
        l.poly([(180, 104), (180 + lado * 70, 52), (180 + lado * 90, 92)], oscurecer(cinta, 0.8))
    l.circulo(180, 100, 20, oscurecer(cinta, 0.9))
    ventana_rect(l, 60, 196, 240, 135, cinta)
    l.rect(164, 340, 196, 400, cinta)
    return l.final(), {"forma": "rect", "x": 60 / DW, "y": 196 / DH, "w": 240 / DW, "h": 135 / DH}


def deco_corazon(c):
    l = Lienzo(DW, DH)
    l.linea([(180, 0), (180, 60)], (200, 60, 90), 4)
    l.poly(corazon_pts(180, 230, 350), oscurecer(c, 0.78))
    l.poly(corazon_pts(176, 222, 336), c)
    l.elipse(70, 110, 140, 170, aclarar(c, 0.45))
    ventana_circulo(l, 180, 210, 88, (255, 230, 240))
    return l.final(), {"forma": "circulo", "x": 180 / DW, "y": 210 / DH, "r": 88 / DW}


def deco_flor(c, petalos=12, centro=(250, 200, 40), capas=1):
    l = Lienzo(DW, DH)
    l.linea([(180, 300), (176, 420)], (60, 140, 60), 14)
    l.elipse(186, 340, 270, 380, (70, 160, 70))
    for capa in range(capas):
        r = 160 - capa * 22
        for i in range(petalos):
            a = math.radians(i * 360 / petalos + capa * 15)
            px, py = 180 + r * 0.62 * math.cos(a), 190 + r * 0.62 * math.sin(a)
            l.circulo(px, py, r * 0.36, oscurecer(c, 1.0 - capa * 0.1))
    ventana_circulo(l, 180, 190, 86, centro)
    return l.final(), {"forma": "circulo", "x": 180 / DW, "y": 190 / DH, "r": 86 / DW}


def deco_globo(c):
    l = Lienzo(DW, DH)
    l.linea([(180, 330), (170, 370), (190, 400), (178, 420)], (240, 240, 240), 3)
    l.poly([(166, 340), (194, 340), (180, 318)], oscurecer(c, 0.8))
    l.elipse(30, 10, 330, 330, oscurecer(c, 0.8))
    l.elipse(36, 10, 320, 320, c)
    l.elipse(80, 40, 150, 120, aclarar(c, 0.45))
    ventana_circulo(l, 180, 170, 90)
    return l.final(), {"forma": "circulo", "x": 180 / DW, "y": 170 / DH, "r": 90 / DW}


def deco_medalla(c):
    l = Lienzo(DW, DH)
    l.poly([(120, 0), (170, 0), (200, 170), (150, 170)], (40, 90, 180))
    l.poly([(240, 0), (190, 0), (160, 170), (210, 170)], (200, 40, 50))
    l.circulo(180, 270, 140, oscurecer(c, 0.7))
    l.circulo(180, 270, 128, c)
    for i in range(24):
        a = math.radians(i * 15)
        l.circulo(180 + 134 * math.cos(a), 270 + 134 * math.sin(a), 7, oscurecer(c, 0.85))
    ventana_circulo(l, 180, 270, 88, oscurecer(c, 1.15))
    return l.final(), {"forma": "circulo", "x": 180 / DW, "y": 270 / DH, "r": 88 / DW}


def deco_salvavidas(c):
    l = Lienzo(DW, DH)
    l.circulo(180, 210, 168, c)
    for i in range(4):
        l.d.pieslice([(180 - 168) * S, (210 - 168) * S, (180 + 168) * S, (210 + 168) * S], i * 90 + 20, i * 90 + 60, fill=(255, 255, 255))
    l.circulo(180, 210, 168, None, oscurecer(c, 0.7), 4)
    for a in (45, 135, 225, 315):  # cuerda
        r = math.radians(a)
        l.arco(180 + 150 * math.cos(r) - 30, 210 + 150 * math.sin(r) - 30, 180 + 150 * math.cos(r) + 30, 210 + 150 * math.sin(r) + 30, 0, 360, (240, 230, 200), 4)
    ventana_circulo(l, 180, 210, 92, (40, 120, 200))
    return l.final(), {"forma": "circulo", "x": 180 / DW, "y": 210 / DH, "r": 92 / DW}


def deco_pizarron(c):
    l = Lienzo(DW, DH)
    l.linea([(70, 330), (30, 420)], oscurecer(c, 0.8), 14)
    l.linea([(290, 330), (330, 420)], oscurecer(c, 0.8), 14)
    l.rect(20, 60, 340, 340, c, radio=12)
    l.rect(40, 80, 320, 320, (40, 90, 60), radio=6)
    l.linea([(60, 296), (300, 296)], (230, 230, 220), 3)
    for x, t in ((70, "A"), (110, "B"), (150, "C")):
        l.linea([(x, 115), (x + 12, 90), (x + 24, 115)], (240, 240, 230), 3)
    l.rect(30, 330, 330, 346, oscurecer(c, 0.85), radio=4)
    l.rect(230, 320, 270, 332, (250, 250, 240), radio=3)  # gis
    ventana_rect(l, 60, 136, 240, 135, (230, 230, 220))
    return l.final(), {"forma": "rect", "x": 60 / DW, "y": 136 / DH, "w": 240 / DW, "h": 135 / DH}


def deco_papel_picado(c):
    l = Lienzo(DW, DH)
    pts = [(10, 20), (350, 20), (350, 380)]
    for k in range(12):
        x = 350 - 340 * (k + 1) / 12
        pts.append((x, 380 if k % 2 else 404))
    l.poly(pts, c)
    l.linea([(0, 20), (360, 20)], (240, 240, 240), 5)
    oscuro = oscurecer(c, 0.55) if sum(c) < 700 else (190, 190, 190)
    for x in range(40, 340, 46):  # calado
        l.poly([(x, 40), (x + 12, 54), (x, 68), (x - 12, 54)], oscuro)
        l.poly([(x, 334), (x + 12, 348), (x, 362), (x - 12, 348)], oscuro)
    ventana_rect(l, 60, 128, 240, 135, (255, 255, 255) if sum(c) < 700 else (0, 120, 70))
    return l.final(), {"forma": "rect", "x": 60 / DW, "y": 128 / DH, "w": 240 / DW, "h": 135 / DH}


def deco_calabaza(c):
    l = Lienzo(DW, DH)
    l.rect(166, 20, 194, 90, (70, 110, 40), radio=8)
    l.elipse(194, 30, 270, 70, (80, 150, 50))
    for dx, f in ((-90, 0.8), (90, 0.8), (-45, 0.9), (45, 0.9), (0, 1.0)):
        l.elipse(180 + dx - 110, 70, 180 + dx + 110, 400, oscurecer(c, f))
    l.poly([(110, 120), (140, 92), (160, 124)], (40, 20, 10))  # ojos
    l.poly([(250, 120), (220, 92), (200, 124)], (40, 20, 10))
    ventana_circulo(l, 180, 250, 92, (255, 214, 90))
    return l.final(), {"forma": "circulo", "x": 180 / DW, "y": 250 / DH, "r": 92 / DW}


def deco_cempasuchil(c):
    return deco_flor(c, petalos=16, centro=(200, 90, 0), capas=3)


def deco_corona_rosas(c):
    l = Lienzo(DW, DH)
    rnd = random.Random(5)
    for i in range(22):
        a = math.radians(i * 360 / 22)
        x, y = 180 + 128 * math.cos(a), 200 + 128 * math.sin(a)
        l.elipse(x - 34, y - 14, x + 34, y + 14, (60, 130, 60))
    for i in range(14):
        a = math.radians(i * 360 / 14 + 10)
        x, y = 180 + 128 * math.cos(a), 200 + 128 * math.sin(a)
        l.circulo(x, y, 30, oscurecer(c, 0.8))
        l.circulo(x - 3, y - 3, 22, c)
        l.arco(x - 12, y - 12, x + 10, y + 10, 0, 270, oscurecer(c, 0.65), 3)
    l.poly([(150, 330), (210, 330), (240, 410), (180, 370), (120, 410)], (250, 220, 230))
    ventana_circulo(l, 180, 200, 90, (255, 230, 236))
    return l.final(), {"forma": "circulo", "x": 180 / DW, "y": 200 / DH, "r": 90 / DW}


# Datos de cada mes: título, saludo, fuente, adornos, movimiento, partículas y animación al abrir.
MESES = [
    dict(titulo="Día de Reyes", saludo="¡Feliz Día de Reyes!", fuente="navidena", deco=deco_regalo,
         colores=[(200, 30, 50), (30, 90, 180), (40, 140, 70)], mov="flotar", cuerda=None,
         particulas=("destellos", "#FFE082"), abrir="rebote", acento="#F6C445"),
    dict(titulo="Amor y amistad", saludo="¡Feliz día del amor y la amistad!", fuente="pacifico", deco=deco_corazon,
         colores=[(220, 30, 70), (240, 100, 150), (190, 40, 120)], mov="colgar", cuerda="cordel",
         particulas=("corazones", "#F48FB1"), abrir="latido", acento="#FF8FB1"),
    dict(titulo="Primavera", saludo="¡Llegó la primavera!", fuente="lobster", deco=deco_flor,
         colores=[(255, 255, 255), (255, 220, 90), (250, 170, 200)], mov="flotar", cuerda=None,
         particulas=("petalos", "#CE93D8"), abrir="girar", acento="#B39DDB"),
    dict(titulo="Día del Niño", saludo="¡Feliz Día del Niño!", fuente="sniglet", deco=deco_globo,
         colores=[(230, 50, 60), (50, 120, 230), (250, 190, 30)], mov="flotar", cuerda=None,
         particulas=("burbujas", "#B3E5FC"), abrir="subir", acento="#FFD54F"),
    dict(titulo="Día de las Madres", saludo="¡Feliz Día de las Madres!", fuente="pacifico", deco=deco_corona_rosas,
         colores=[(220, 40, 90), (240, 130, 170), (200, 30, 40)], mov="flotar", cuerda=None,
         particulas=("petalos", "#F8BBD0"), abrir="latido", acento="#F48FB1"),
    dict(titulo="Día del Padre", saludo="¡Feliz Día del Padre!", fuente="lobster", deco=deco_medalla,
         colores=[(230, 180, 40), (190, 195, 205), (200, 120, 60)], mov="colgar", cuerda="cordel",
         particulas=None, abrir="girar", acento="#90CAF9"),
    dict(titulo="Verano", saludo="¡A disfrutar el verano!", fuente="sniglet", deco=deco_salvavidas,
         colores=[(230, 40, 40), (255, 120, 0), (30, 140, 220)], mov="flotar", cuerda=None,
         particulas=("burbujas", "#E1F5FE"), abrir="rebote", acento="#4FC3F7"),
    dict(titulo="Regreso a clases", saludo="¡Feliz regreso a clases!", fuente="sniglet", deco=deco_pizarron,
         colores=[(150, 100, 60), (120, 80, 50), (170, 120, 70)], mov="flotar", cuerda=None,
         particulas=None, abrir="zoom", acento="#AED581"),
    dict(titulo="Fiestas patrias", saludo="¡Viva México!", fuente="lobster", deco=deco_papel_picado,
         colores=[(0, 135, 70), (245, 245, 245), (205, 30, 45)], mov="colgar", cuerda="cordel",
         particulas=("fuegos", "#FFFFFF"), abrir="rebote", acento="#66BB6A"),
    dict(titulo="Halloween", saludo="¡Feliz Halloween!", fuente="creepster", deco=deco_calabaza,
         colores=[(240, 120, 20), (230, 140, 30), (220, 100, 15)], mov="flotar", cuerda=None,
         particulas=("hojas", "#FF9800"), abrir="temblar", acento="#FF9800"),
    dict(titulo="Día de Muertos", saludo="¡Feliz Día de Muertos!", fuente="lobster", deco=deco_cempasuchil,
         colores=[(255, 150, 0), (255, 180, 20), (240, 110, 0)], mov="flotar", cuerda=None,
         particulas=("petalos", "#FFA726"), abrir="girar", acento="#FFA726"),
    dict(titulo="Navidad", saludo="¡Feliz Navidad!", fuente="navidena", deco=deco_esfera,
         colores=[(200, 20, 40), (30, 120, 60), (30, 80, 200), (214, 170, 50)], mov="colgar", cuerda="escarcha",
         particulas=("nieve", "#FFFFFF"), abrir="girar", acento="#E53935"),
]


def main():
    if DESTINO.exists():
        shutil.rmtree(DESTINO)
    (DESTINO / "fondos").mkdir(parents=True)
    (DESTINO / "deco").mkdir()
    ficha = {
        "nombre": "México",
        "descripcion": "Tema por omisión: 12 temas mexicanos dibujados con código. © 2026 pepecharly, uso sin fines comerciales.",
        "privado": False,
        "version": 1,
        "meses": {},
    }
    for n, datos in enumerate(MESES, start=1):
        rnd = random.Random(n * 1000)
        fg, lz = Lienzo(), Lienzo()
        ESCENAS[n - 1](fg, lz, rnd)
        capas = (fg.final(), lz.final())
        fondos = {}
        for m in MOMENTOS:
            ruta = f"fondos/{n:02d}-{m}.jpg"
            fondo(n, m, capas).save(DESTINO / ruta, "JPEG", quality=84, optimize=True, progressive=True)
            fondos[m] = ruta
        imagenes, ventana = [], None
        for k, c in enumerate(datos["colores"]):
            img, ventana = datos["deco"](c)
            ruta = f"deco/{n:02d}-{k + 1}.png"
            img.save(DESTINO / ruta, "PNG", optimize=True)
            imagenes.append(ruta)
        mes = {
            "titulo": datos["titulo"],
            "saludo": datos["saludo"],
            "fuente": datos["fuente"],
            "acento": datos["acento"],
            "fondos": fondos,
            "sol": {"x": 0.60, "y": 0.17},
            "decoracion": {"imagenes": imagenes, "ventana": ventana, "movimiento": datos["mov"], "cuerda": datos["cuerda"]},
            "abrir": datos["abrir"],
        }
        if datos["particulas"]:
            mes["particulas"] = {"tipo": datos["particulas"][0], "color": datos["particulas"][1]}
        ficha["meses"][str(n)] = mes
        print(f"Mes {n:2d} · {datos['titulo']}: 3 fondos, {len(imagenes)} adornos")
    (DESTINO / "paquete.json").write_text(json.dumps(ficha, indent=2, ensure_ascii=False), encoding="utf-8")

    # Paquete de práctica para el Editor (medida incorrecta a propósito). No va dentro de la app.
    practica = RAIZ / "temas" / "practica"
    (practica / "imagenes").mkdir(parents=True, exist_ok=True)
    (practica / "paquete.json").write_text(json.dumps(
        {"nombre": "practica", "privado": False, "descripcion": "Imagen de 2400×1800 para practicar con el Editor."},
        indent=2, ensure_ascii=False), encoding="utf-8")
    img = degradado([(30, 60, 110), (240, 170, 110), (250, 220, 170)], 2400, 1800)
    d = ImageDraw.Draw(img)
    d.ellipse([1080, 760, 1320, 1000], fill=(255, 220, 140))
    d.polygon([(0, 1800), (0, 1300), (600, 1150), (1300, 1350), (2000, 1180), (2400, 1300), (2400, 1800)], fill=(60, 40, 80))
    img.save(practica / "imagenes" / "para-ajustar-4x3-grande.jpg", "JPEG", quality=92)
    print("Listo.")


if __name__ == "__main__":
    main()
