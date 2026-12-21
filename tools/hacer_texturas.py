#!/usr/bin/env python3
# Arma las texturas del juego a partir de tus fotos y escribe AtlasData.java (posiciones dentro de los atlas).
#
# Uso:
#   python3 hacer_texturas.py <texturas> <texturas2> <imagenes3> <salida_assets> <salida_java>
#
#   texturas / texturas2 : las carpetas de los dos primeros zips
#   imagenes3            : carpeta con las 18 imágenes del tercer envío, numeradas 01.jpg ... 18.jpg
#   salida_assets        : app/src/main/assets/tex
#   salida_java          : app/src/main/java/com/craftplay777/ruck
#
# Qué arma:
#   - texturas que se repiten (espejadas 2x2 para que no se vean costuras)
#   - módulos de fachadas (una ventana + un piso), calles y calle rota
#   - atlasA (ventanas, vidrieras, puertas, carteles) y atlasB (locales de foto, garajes, cajones)
import os
import sys
from PIL import Image, ImageDraw, ImageFont, ImageOps

FUENTE = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
LADO = 128
D1 = D2 = D3 = None


def f1(ruta):
    return Image.open(os.path.join(D1, ruta)).convert("RGB")


def f2(ruta):
    return Image.open(os.path.join(D2, ruta)).convert("RGB")


def im3(n, caja=None):
    im = Image.open(os.path.join(D3, "%02d.jpg" % n)).convert("RGB")
    return im.crop(caja) if caja else im


def celda1(r, c):
    # hoja de pisos (imagen 1): 5x5 celdas
    t = 736 / 5.0
    return im3(1, (int(c * t) + 6, int(r * t) + 6, int((c + 1) * t) - 6, int((r + 1) * t) - 6))


def repetible(im):
    w, h = im.size
    s = min(w, h)
    x0, y0 = (w - s) // 2, (h - s) // 2
    im = im.crop((x0, y0, x0 + s, y0 + s)).resize((LADO, LADO), Image.LANCZOS)
    out = Image.new("RGB", (LADO * 2, LADO * 2))
    out.paste(im, (0, 0))
    out.paste(im.transpose(Image.FLIP_LEFT_RIGHT), (LADO, 0))
    out.paste(im.transpose(Image.FLIP_TOP_BOTTOM), (0, LADO))
    out.paste(im.transpose(Image.ROTATE_180), (LADO, LADO))
    return out


# nombre -> función que devuelve la foto (se recorta el centro y se espeja)
def tabla_repetir():
    return {
        "asfalto": lambda: f1("asfalto /asfalto gris 2.jpg"),
        "tierra": lambda: f1("tierra/tierra naranja normal.jpg"),
        "cemento": lambda: f1("cemento/orizontal sin tantas imperfecciones.jpg"),
        "ladrillo": lambda: f1("ladrillo /muchos ladrillos rojos.jpg"),
        "revoque": lambda: f1("revoke/revoque.jpg"),
        "chapa": lambda: f1("chapa/chapa realista.jpg"),
        "pasto": lambda: im3(6),
        "madera": lambda: f1("madera/oscuro/360_F_247511497_vXnnPtASH4egHgndQN96Trjhfs5BHO33.jpg"),
        "hojas_claras": lambda: f2("hojas-de-arbol/hojas claras.jpeg"),
        "hojas_oscuras": lambda: f2("hojas-de-arbol/hojas verde oscuras.jpeg"),
        "tronco_claro": lambda: f2("tronco/tronco claro.jpg"),
        "tronco_oscuro": lambda: f2("tronco/tronco oscuro.jpg"),
        "ladrillo2": lambda: f1("ladrillo /ladrillos perfectos rojos.jpg"),
        "ladrillo3": lambda: f1("ladrillo /ladrillo blanco elegante.jpg"),
        "chapa2": lambda: f1("chapa/chapas baratas.jpg"),
        "chapa3": lambda: f1("chapa/chapa oscura.jpg"),
        "chapa4": lambda: im3(3, (8, 8, 238, 228)),
        "chapa5": lambda: im3(3, (250, 8, 488, 125)),
        "chapa6": lambda: im3(3, (250, 135, 488, 228)),
        "pasto2": lambda: f1("pasto/pasto claro.jpg"),
        "pasto3": lambda: celda1(4, 4),
        "madera2": lambda: f1("madera/textura-de-madera.jpg"),
        "madera3": lambda: celda1(1, 1),
        "madera4": lambda: celda1(1, 2),
        "cemento2": lambda: im3(3, (8, 445, 240, 612)),
        "cemento3": lambda: im3(3, (248, 445, 484, 612)),
        "baldosa1": lambda: celda1(3, 3),
        "baldosa2": lambda: celda1(3, 4),
        "baldosa3": lambda: celda1(3, 1),
        "baldosa4": lambda: celda1(2, 1),
        "ornamento1": lambda: celda1(0, 2),
        "ornamento2": lambda: celda1(0, 1),
        "ornamento3": lambda: celda1(0, 4),
        "arena1": lambda: celda1(2, 3),
        "arena2": lambda: celda1(2, 4),
        "arena3": lambda: celda1(4, 1),
        "barro1": lambda: celda1(4, 2),
        "barro2": lambda: celda1(4, 3),
        "metal": lambda: im3(5, (100, 100, 620, 620)),
    }


# módulos de fachada (una ventana y un piso) recortados de las fotos de edificios: (foto, caja)
MODULOS = [
    (11, (0, 0, 256, 256)), (16, (66, 150, 130, 261)),
    (12, (22, 196, 269, 373)), (10, (18, 205, 157, 392)),
    (13, (162, 195, 340, 375)), (8, (102, 128, 185, 246)),
    (17, (2, 50, 66, 114)), (7, (0, 115, 114, 240)),
]

# ---------------------------------------------------------------- dibujo (ventanas, vidrieras, puertas, carteles)
def degradado(d, caja, c1, c2, vertical=True):
    x0, y0, x1, y1 = caja
    n = (y1 - y0) if vertical else (x1 - x0)
    for i in range(max(n, 1)):
        t = i / max(n - 1, 1)
        c = tuple(int(c1[k] + (c2[k] - c1[k]) * t) for k in range(3))
        if vertical:
            d.line([(x0, y0 + i), (x1, y0 + i)], fill=c)
        else:
            d.line([(x0 + i, y0), (x0 + i, y1)], fill=c)


def reflejos(d, caja, color=(255, 255, 255)):
    x0, y0, x1, y1 = caja
    w = x1 - x0
    for a, b in ((0.15, 0.30), (0.40, 0.48)):
        pts = [(x0 + w * a, y1), (x0 + w * b, y1), (x0 + w * (b + 0.35), y0), (x0 + w * (a + 0.35), y0)]
        d.polygon(pts, fill=(color[0], color[1], color[2], 48))


def lienzo(w, h, fondo):
    im = Image.new("RGB", (w * 2, h * 2), fondo)
    return im, ImageDraw.Draw(im, "RGBA")


def listo(im, w, h):
    return im.resize((w, h), Image.LANCZOS)


def tinte(im, negro, medio, blanco):
    return ImageOps.colorize(ImageOps.grayscale(im), black=negro, white=blanco, mid=medio)


def ventana_aluminio():
    im, d = lienzo(112, 112, (200, 198, 190))
    d.rectangle([24, 34, 200, 190], fill=(58, 60, 64))
    for x0, x1 in ((32, 108), (116, 192)):
        degradado(d, (x0, 42, x1, 182), (150, 188, 208), (55, 90, 118))
        reflejos(d, (x0, 42, x1, 182), (170, 205, 225))
    d.rectangle([108, 34, 116, 190], fill=(58, 60, 64))
    d.rectangle([20, 188, 204, 200], fill=(150, 148, 142))
    return listo(im, 112, 112)


def ventana_blanca():
    im, d = lienzo(112, 112, (225, 220, 205))
    d.rectangle([20, 24, 204, 196], fill=(240, 240, 236))
    for i in range(3):
        for j in range(2):
            x0, y0 = 30 + i * 58, 34 + j * 78
            degradado(d, (x0, y0, x0 + 50, y0 + 70), (140, 170, 190), (70, 100, 125))
    d.rectangle([14, 194, 210, 206], fill=(170, 165, 155))
    return listo(im, 112, 112)


def ventana_reja():
    im, d = lienzo(112, 112, (205, 200, 190))
    d.rectangle([20, 24, 204, 196], fill=(235, 235, 232))
    degradado(d, (30, 34, 194, 186), (60, 78, 90), (28, 38, 46))
    for x in range(40, 194, 24):
        d.rectangle([x, 30, x + 5, 190], fill=(15, 15, 15))
    for y in (62, 110, 158):
        d.rectangle([30, y, 194, y + 5], fill=(15, 15, 15))
    return listo(im, 112, 112)


def ventana_cortina():
    im, d = lienzo(112, 112, (210, 200, 185))
    d.rectangle([22, 26, 202, 198], fill=(110, 78, 50))
    degradado(d, (32, 36, 192, 188), (230, 210, 170), (200, 170, 120))
    for x in range(40, 190, 16):
        d.line([(x, 36), (x - 4, 188)], fill=(190, 160, 110), width=3)
    d.rectangle([108, 36, 116, 188], fill=(110, 78, 50))
    return listo(im, 112, 112)


def marco(d, color=(48, 48, 52)):
    d.rectangle([0, 0, 223, 223], outline=color, width=14)
    d.rectangle([108, 0, 116, 223], fill=color)


def vid_panaderia():
    im, d = lienzo(112, 112, (240, 190, 100))
    degradado(d, (0, 0, 223, 223), (250, 215, 140), (225, 150, 70))
    for y in (70, 130, 190):
        d.rectangle([10, y, 214, y + 6], fill=(120, 80, 45))
    for y in (60, 120, 180):
        for x in range(24, 200, 36):
            d.ellipse([x, y - 14, x + 28, y + 2], fill=(190, 120, 55))
    marco(d)
    reflejos(d, (14, 14, 210, 210), (255, 245, 225))
    return listo(im, 112, 112)


def vid_ropa():
    im, d = lienzo(112, 112, (225, 225, 230))
    degradado(d, (0, 0, 223, 223), (245, 245, 248), (205, 205, 215))
    for k, x in enumerate((50, 112, 174)):
        c = [(200, 50, 60), (50, 90, 170), (230, 190, 60)][k]
        d.ellipse([x - 9, 42, x + 9, 60], fill=(220, 190, 165))
        d.rectangle([x - 14, 62, x + 14, 140], fill=c)
        d.rectangle([x - 12, 140, x + 12, 196], fill=(60, 60, 75))
    marco(d)
    reflejos(d, (14, 14, 210, 210), (255, 255, 255))
    return listo(im, 112, 112)


def vid_almacen():
    im, d = lienzo(112, 112, (200, 180, 150))
    degradado(d, (0, 0, 223, 223), (225, 205, 170), (170, 140, 105))
    cols = [(200, 50, 50), (60, 120, 190), (240, 200, 60), (70, 160, 90), (230, 120, 40), (150, 80, 160)]
    for fila, y in enumerate((30, 90, 150)):
        d.rectangle([10, y + 40, 214, y + 46], fill=(100, 70, 40))
        for k, x in enumerate(range(18, 200, 24)):
            d.rectangle([x, y + 4, x + 18, y + 40], fill=cols[(k + fila * 2) % len(cols)])
    marco(d)
    reflejos(d, (14, 14, 210, 210), (255, 250, 240))
    return listo(im, 112, 112)


def vid_persiana():
    im, d = lienzo(112, 112, (150, 152, 156))
    for y in range(0, 224, 10):
        d.rectangle([0, y, 223, y + 7], fill=(165, 167, 171))
        d.rectangle([0, y + 7, 223, y + 9], fill=(95, 97, 101))
    for x, y in ((40, 60), (150, 150), (90, 190)):
        d.ellipse([x, y, x + 18, y + 10], fill=(140, 100, 80))
    d.rectangle([0, 0, 223, 223], outline=(60, 60, 64), width=10)
    return listo(im, 112, 112)


def vid_oscuro():
    im, d = lienzo(112, 112, (30, 38, 44))
    degradado(d, (0, 0, 223, 223), (70, 88, 100), (20, 26, 32))
    reflejos(d, (14, 14, 210, 210), (110, 130, 145))
    marco(d, (40, 40, 44))
    return listo(im, 112, 112)


def vid_farmacia():
    im, d = lienzo(112, 112, (240, 245, 240))
    degradado(d, (0, 0, 223, 223), (250, 252, 250), (215, 230, 220))
    d.rectangle([84, 40, 140, 52], fill=(30, 150, 80))
    d.rectangle([106, 18, 118, 74], fill=(30, 150, 80))
    for y in (110, 160):
        d.rectangle([14, y + 28, 210, y + 33], fill=(170, 185, 175))
        for x in range(22, 200, 20):
            d.rectangle([x, y, x + 12, y + 28], fill=((60, 140, 200), (240, 240, 240), (60, 170, 110))[(x // 20) % 3])
    marco(d, (40, 90, 60))
    reflejos(d, (14, 14, 210, 210), (255, 255, 255))
    return listo(im, 112, 112)


def vid_ferreteria():
    im, d = lienzo(112, 112, (60, 52, 46))
    degradado(d, (0, 0, 223, 223), (95, 82, 70), (45, 38, 34))
    for k in range(6):
        x = 24 + k * 32
        d.rectangle([x, 30, x + 8, 120], fill=(200, 60, 40))
        d.rectangle([x - 6, 24, x + 14, 40], fill=(180, 180, 185))
    for k in range(5):
        d.ellipse([20 + k * 38, 140, 48 + k * 38, 168], fill=(230, 150, 40))
        d.rectangle([24 + k * 38, 176, 44 + k * 38, 200], fill=(70, 120, 180))
    marco(d)
    reflejos(d, (14, 14, 210, 210), (180, 170, 160))
    return listo(im, 112, 112)


VIDRIERAS = [vid_panaderia, vid_ropa, vid_almacen, vid_persiana, vid_oscuro, vid_farmacia, vid_ferreteria,
             lambda: vid_almacen().transpose(Image.FLIP_LEFT_RIGHT)]


def puerta(base, tipo):
    im, d = lienzo(56, 112, (190, 185, 175))
    d.rectangle([6, 6, 106, 218], fill=tuple(max(c - 40, 0) for c in base))
    d.rectangle([12, 12, 100, 218], fill=base)
    osc = tuple(max(c - 35, 0) for c in base)
    cla = tuple(min(c + 30, 255) for c in base)
    if tipo == "paneles":
        for y0, y1 in ((22, 90), (104, 204)):
            d.rectangle([22, y0, 90, y1], outline=osc, width=4)
            d.rectangle([26, y0 + 4, 86, y1 - 4], fill=cla)
    elif tipo == "vidrio":
        degradado(d, (22, 24, 90, 150), (150, 190, 210), (70, 105, 130))
        reflejos(d, (22, 24, 90, 150), (190, 220, 235))
        d.rectangle([22, 24, 90, 150], outline=(55, 58, 62), width=4)
        d.rectangle([22, 160, 90, 168], fill=(190, 192, 196))
    elif tipo == "chapa":
        for y in range(20, 210, 20):
            d.line([(14, y), (98, y)], fill=osc, width=3)
    elif tipo == "reja":
        degradado(d, (20, 22, 92, 210), (40, 48, 54), (20, 24, 28))
        for x in range(26, 92, 12):
            d.rectangle([x, 22, x + 4, 210], fill=(12, 12, 12))
        for y in (60, 120, 180):
            d.rectangle([20, y, 92, y + 4], fill=(12, 12, 12))
    elif tipo == "ventanita":
        d.rectangle([30, 28, 82, 80], fill=(90, 120, 140), outline=osc, width=4)
        d.rectangle([22, 100, 90, 206], outline=osc, width=4)
    d.ellipse([80, 120, 92, 132], fill=(210, 190, 90))
    return listo(im, 56, 112)


COLORES_PUERTA = [(110, 70, 40), (160, 115, 70), (130, 132, 138), (40, 90, 160), (50, 120, 70),
                  (200, 200, 205), (235, 235, 230), (30, 30, 32), (150, 40, 40)]
TIPOS_PUERTA = ["paneles", "paneles", "chapa", "paneles", "paneles", "vidrio", "ventanita", "reja", "paneles"]

# puertas elegidas de la hoja de puertas (imagen 2): (fila, columna)
PUERTAS_HOJA = [(0, 0), (0, 2), (0, 3), (0, 4), (0, 5), (0, 6), (1, 0), (1, 4), (2, 1), (2, 2), (2, 3), (2, 4),
                (2, 5), (2, 6), (3, 1), (3, 2), (3, 3), (3, 7), (1, 1), (1, 5), (1, 3), (0, 1)]


def puertas():
    lista = []
    cw, ch = 736 / 8.0, 789 / 5.0
    for r, c in PUERTAS_HOJA:
        caja = (int(c * cw) + 4, int(r * ch) + 4, int((c + 1) * cw) - 4, int((r + 1) * ch) - 4)
        lista.append(im3(2, caja).resize((56, 112), Image.LANCZOS))
    lista.append(im3(3, (312, 242, 410, 436)).resize((56, 112), Image.LANCZOS))   # puerta azul
    for i in range(len(COLORES_PUERTA)):
        lista.append(puerta(COLORES_PUERTA[i], TIPOS_PUERTA[i]))
    return lista[:32]


CARTELES = [
    ("KIOSCO", (210, 40, 40), (255, 240, 120)), ("ALMACÉN", (40, 110, 70), (255, 255, 255)),
    ("PANADERÍA", (230, 160, 40), (90, 40, 10)), ("FARMACIA", (255, 255, 255), (20, 140, 70)),
    ("LIBRERÍA", (40, 70, 150), (255, 255, 255)), ("FERRETERÍA", (225, 100, 30), (30, 30, 30)),
    ("CARNICERÍA", (150, 30, 40), (255, 235, 210)), ("VERDULERÍA", (60, 150, 60), (255, 255, 200)),
    ("RESTAURANT", (30, 30, 36), (240, 200, 90)), ("BAR", (110, 40, 120), (255, 255, 255)),
    ("ROPA", (235, 235, 238), (200, 40, 90)), ("MERCERÍA", (200, 90, 140), (255, 255, 255)),
    ("ZAPATERÍA", (90, 60, 40), (250, 230, 190)), ("HELADERÍA", (120, 200, 230), (180, 40, 90)),
    ("PELUQUERÍA", (50, 50, 60), (235, 235, 240)), ("REGALERÍA", (230, 90, 70), (255, 250, 230)),
]


def cartel(texto, fondo, color):
    W, H = 248 * 2, 56 * 2
    im = Image.new("RGB", (W, H), fondo)
    d = ImageDraw.Draw(im)
    d.rectangle([4, 4, W - 5, H - 5], outline=color, width=4)
    tam = 70
    try:
        while True:
            f = ImageFont.truetype(FUENTE, tam)
            tw = d.textlength(texto, font=f)
            if tw <= W - 40 or tam <= 20:
                break
            tam -= 2
    except OSError:
        f = ImageFont.load_default()
        tw = d.textlength(texto, font=f)
    th = f.getbbox(texto)[3] if hasattr(f, "getbbox") else 20
    d.text(((W - tw) / 2, (H - th) / 2 - 6), texto, font=f, fill=color)
    return im.resize((248, 56), Image.LANCZOS)


# ---------------------------------------------------------------- atlas
def poner(atlas, img, x, y, pad=4):
    # pega la imagen y repite sus bordes alrededor, así no se mezcla con lo que tiene al lado
    w, h = img.size
    atlas.paste(img, (x, y))
    atlas.paste(img.crop((0, 0, 1, h)).resize((pad, h)), (x - pad, y))
    atlas.paste(img.crop((w - 1, 0, w, h)).resize((pad, h)), (x + w, y))
    fila = atlas.crop((x - pad, y, x + w + pad, y + 1)).resize((w + 2 * pad, pad))
    atlas.paste(fila, (x - pad, y - pad))
    fila = atlas.crop((x - pad, y + h - 1, x + w + pad, y + h)).resize((w + 2 * pad, pad))
    atlas.paste(fila, (x - pad, y + h))


def rect_norm(x, y, w, h, W, H):
    # rectángulo normalizado, con 1 px de margen hacia adentro
    return [(x + 1) / W, (y + 1) / H, (x + w - 1) / W, (y + h - 1) / H]


def ventanas_foto():
    g = f2("ventana/otra ventana vieja de palos en fila.jpg").crop((40, 75, 465, 645)).resize((112, 112), Image.LANCZOS)
    v = f2("ventana/ventana vieja de palos afilados.jpg").crop((45, 60, 455, 655)).resize((112, 112), Image.LANCZOS)
    cel = [
        g,
        tinte(g, (25, 12, 5), (125, 75, 42), (235, 205, 175)),
        tinte(g, (5, 10, 28), (60, 90, 150), (200, 222, 247)),
        tinte(g, (70, 65, 52), (190, 180, 155), (252, 248, 235)),
        v,
        tinte(v, (5, 12, 28), (70, 105, 160), (205, 225, 248)),
        tinte(v, (30, 10, 5), (160, 85, 60), (240, 205, 185)),
        f2("ventana/ventana de madera afilada con cristales en medio.jpg").crop((30, 185, 475, 630)).resize((112, 112), Image.LANCZOS),
        f2("ventana/ventana de vidrio pequeña.jpg").crop((40, 70, 460, 660)).resize((112, 112), Image.LANCZOS),
        f2("ventana/ventana grande de vidrio (favorita).jpg").crop((0, 0, 335, 280)).resize((112, 112), Image.LANCZOS),
        ventana_aluminio(), ventana_blanca(), ventana_reja(), ventana_cortina(),
        tinte(g, (30, 5, 5), (150, 50, 45), (240, 195, 185)),
        tinte(v, (60, 58, 50), (185, 182, 165), (250, 248, 238)),
    ]
    nuevas = [
        im3(10, (40, 38, 140, 182)), im3(12, (43, 216, 212, 332)), im3(16, (76, 160, 134, 240)),
        im3(13, (205, 200, 298, 335)), im3(8, (115, 152, 182, 222)), im3(3, (425, 238, 590, 345)),
        im3(3, (430, 355, 545, 435)), im3(7, (135, 140, 202, 197)),
    ]
    cel += [n.resize((112, 112), Image.LANCZOS) for n in nuevas]
    return cel


def tienda_fotos():
    # (imagen, caja) de locales completos de la imagen 14
    return [
        im3(14, (262, 610, 541, 797)),     # local amarillo con dos puertas
        im3(14, (141, 145, 387, 310)),     # portón y puerta blanca
        im3(14, (389, 150, 577, 310)),     # ladrillo con puerta verde
        im3(14, (3, 155, 140, 310)),       # frente blanco con rejas
        im3(14, (3, 575, 264, 797)),       # mueblería con cartel
    ]


def garaje_fotos():
    g0 = im3(18, (28, 10, 452, 405))
    g1 = im3(3, (87, 238, 297, 437))
    return [g0, g1, tinte(g0, (5, 12, 28), (70, 105, 160), (205, 225, 248)), im3(14, (148, 205, 272, 300))]


def cajon_fotos():
    cajas = [(8, 622, 122, 732), (130, 622, 243, 732), (251, 622, 365, 732), (372, 622, 484, 732),
             (491, 622, 605, 732), (612, 622, 727, 732), (487, 452, 650, 610), (8, 622, 122, 732)]
    return [im3(3, c) for c in cajas]


def main():
    global D1, D2, D3
    if len(sys.argv) != 6:
        print(__doc__)
        sys.exit(1)
    D1, D2, D3, salida, salida_java = sys.argv[1:6]
    os.makedirs(salida, exist_ok=True)

    for nombre, fn in tabla_repetir().items():
        repetible(fn()).save(os.path.join(salida, nombre + ".jpg"), "JPEG", quality=88)
    print("ok texturas que repiten")

    # calles: la imagen 4 (recta) se gira para que el largo de la calle vaya en horizontal
    calle = im3(4, (28, 52, 498, 52 + 4 * 198)).rotate(90, expand=True).resize((512, 256), Image.LANCZOS)
    calle.save(os.path.join(salida, "calle.jpg"), "JPEG", quality=90)
    im3(9, (0, 62, 512, 452)).resize((512, 256), Image.LANCZOS).save(
        os.path.join(salida, "calle_rota.jpg"), "JPEG", quality=90)

    aspectos = []
    for i, (n, caja) in enumerate(MODULOS):
        m = im3(n, caja)
        aspectos.append(m.size[0] / float(m.size[1]))
        m.resize((128, 128), Image.LANCZOS).save(os.path.join(salida, "fachada%d.jpg" % (i + 1)), "JPEG", quality=90)
    print("ok calles y fachadas")

    # ---------------- atlas A (1024 x 1024)
    A = Image.new("RGB", (1024, 1024), (120, 120, 120))
    WIN, VID, DOOR, SIGN = [], [], [], []
    for i, im in enumerate(ventanas_foto()):
        x, y = (i % 8) * 128 + 8, (i // 8) * 128 + 8
        poner(A, im, x, y, 6)
        WIN += rect_norm(x, y, 112, 112, 1024, 1024)
    for i, f in enumerate(VIDRIERAS):
        x, y = i * 128 + 8, 384 + 8
        poner(A, f(), x, y, 6)
        VID += rect_norm(x, y, 112, 112, 1024, 1024)
    for j, im in enumerate(puertas()):
        x, y = (j % 16) * 64 + 4, 512 + (j // 16) * 128 + 8
        poner(A, im, x, y, 3)
        DOOR += rect_norm(x, y, 56, 112, 1024, 1024)
    for s, (t, fo, co) in enumerate(CARTELES):
        x, y = (s % 4) * 256 + 4, 768 + (s // 4) * 64 + 4
        poner(A, cartel(t, fo, co), x, y, 3)
        SIGN += rect_norm(x, y, 248, 56, 1024, 1024)
    A.save(os.path.join(salida, "atlasA.jpg"), "JPEG", quality=90)

    # ---------------- atlas B (1024 x 512): locales de foto, garajes y cajones
    B = Image.new("RGB", (1024, 512), (120, 120, 120))
    TIENDA, TASP = [], []
    posiciones = [(8, 8, 256), (272, 8, 256), (536, 8, 256), (800, 8, 128), (8, 188, 256)]
    for (x, y, w), foto in zip(posiciones, tienda_fotos()):
        h = int(round(w * foto.size[1] / float(foto.size[0])))
        poner(B, foto.resize((w, h), Image.LANCZOS), x, y, 4)
        TIENDA += rect_norm(x, y, w, h, 1024, 512)
        TASP.append(foto.size[0] / float(foto.size[1]))
    hist = im3(15, (82, 44, 508, 646))
    hw = 200
    hh = int(round(hw * hist.size[1] / float(hist.size[0])))
    poner(B, hist.resize((hw, hh), Image.LANCZOS), 536, 188, 4)
    HIST = rect_norm(536, 188, hw, hh, 1024, 512)
    HASP = hist.size[0] / float(hist.size[1])
    GAR, GASP = [], []
    pos_g = [(272, 188), (408, 188), (272, 340), (408, 340)]
    for (x, y), foto in zip(pos_g, garaje_fotos()):
        w = 128
        h = int(round(w * foto.size[1] / float(foto.size[0])))
        poner(B, foto.resize((w, h), Image.LANCZOS), x, y, 4)
        GAR += rect_norm(x, y, w, h, 1024, 512)
        GASP.append(foto.size[0] / float(foto.size[1]))
    CAJA = []
    for i, foto in enumerate(cajon_fotos()):
        x, y = 760 + (i % 3) * 88, 188 + (i // 3) * 88
        poner(B, foto.resize((80, 80), Image.LANCZOS), x, y, 4)
        CAJA += rect_norm(x, y, 80, 80, 1024, 512)
    B.save(os.path.join(salida, "atlasB.jpg"), "JPEG", quality=90)
    print("ok atlas")

    def arr(nombre, valores):
        return "    public static final float[] %s = {%s};\n" % (nombre, ", ".join("%.5ff" % v for v in valores))

    java = ("package com.craftplay777.ruck;\n\n"
            "// Generado por tools/hacer_texturas.py: posiciones de cada imagen dentro de los atlas.\n"
            "// Cada rectángulo son 4 números: u0, v0, u1, v1 (u0,v0 = arriba a la izquierda)\n"
            "public final class AtlasData {\n    private AtlasData() {\n    }\n\n")
    java += arr("WIN", WIN) + arr("VID", VID) + arr("DOOR", DOOR) + arr("SIGN", SIGN)
    java += arr("TIENDA", TIENDA) + arr("TIENDA_ASPECT", TASP) + arr("HIST", HIST)
    java += "    public static final float HIST_ASPECT = %.5ff;\n" % HASP
    java += arr("GARAGE", GAR) + arr("GARAGE_ASPECT", GASP) + arr("CAJA", CAJA)
    java += arr("FACHADA_ASPECT", aspectos)
    java += "}\n"
    with open(os.path.join(salida_java, "AtlasData.java"), "w") as f:
        f.write(java)
    print("ok AtlasData.java")


if __name__ == "__main__":
    main()
