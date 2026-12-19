#!/usr/bin/env python3
# Arma las texturas del juego (carpeta app/src/main/assets/tex) a partir de tus fotos.
#
# Uso:
#   python3 hacer_texturas.py <carpeta_texturas> <carpeta_texturas2> <carpeta_salida>
#
# Hace tres cosas:
#   1) Texturas que se repiten (asfalto, ladrillo, hojas, troncos...): recorta el centro de la foto,
#      la achica y la espeja 2x2 para que repita sin costuras. Salen de 256x256.
#   2) Atlas de ventanas (512x512): recorta tus fotos de ventanas y suma ventanas dibujadas.
#   3) Atlas de locales (vidrieras y puertas) y de carteles: dibujados con Pillow.
#      Las puertas se pueden cambiar por fotos tuyas editando PUERTAS_FOTO más abajo.
import os
import sys
from PIL import Image, ImageDraw, ImageFont, ImageOps

# ---------------------------------------------------------------- texturas que repiten
# nombre en el juego -> (carpeta, ruta de la foto)
REPETIR = {
    "asfalto": (1, "asfalto /asfalto gris 2.jpg"),
    "tierra": (1, "tierra/tierra naranja normal.jpg"),
    "cemento": (1, "cemento/orizontal sin tantas imperfecciones.jpg"),
    "ladrillo": (1, "ladrillo /muchos ladrillos rojos.jpg"),
    "revoque": (1, "revoke/revoque.jpg"),
    "chapa": (1, "chapa/chapa realista.jpg"),
    "pasto": (1, "pasto/pasto oscuro.jpg"),
    "madera": (1, "madera/oscuro/360_F_247511497_vXnnPtASH4egHgndQN96Trjhfs5BHO33.jpg"),
    "hojas_claras": (2, "hojas-de-arbol/hojas claras.jpeg"),
    "hojas_oscuras": (2, "hojas-de-arbol/hojas verde oscuras.jpeg"),
    "tronco_claro": (2, "tronco/tronco claro.jpg"),
    "tronco_oscuro": (2, "tronco/tronco oscuro.jpg"),
    "ladrillo2": (1, "ladrillo /ladrillos perfectos rojos.jpg"),
    "ladrillo3": (1, "ladrillo /ladrillo blanco elegante.jpg"),
    "chapa2": (1, "chapa/chapas baratas.jpg"),
    "chapa3": (1, "chapa/chapa oscura.jpg"),
    "pasto2": (1, "pasto/pasto claro.jpg"),
    "madera2": (1, "madera/textura-de-madera.jpg"),
}
LADO = 128

# ---------------------------------------------------------------- ventanas (fotos)
# nombre: (ruta en carpeta 2, recorte en píxeles de la foto: izq, arriba, der, abajo)
VENTANAS_FOTO = {
    "gris": ("ventana/otra ventana vieja de palos en fila.jpg", (40, 75, 465, 645)),
    "verde": ("ventana/ventana vieja de palos afilados.jpg", (45, 60, 455, 655)),
    "marron": ("ventana/ventana de madera afilada con cristales en medio.jpg", (30, 185, 475, 630)),
    "arco": ("ventana/ventana de vidrio pequeña.jpg", (40, 70, 460, 660)),
    "vidrio": ("ventana/ventana grande de vidrio (favorita).jpg", (0, 0, 335, 280)),
}

# Si querés puertas con fotos tuyas: {numero de puerta (0-15): "ruta/foto.jpg"}
PUERTAS_FOTO = {}

FUENTE = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"


def abrir(carpetas, n, ruta):
    return Image.open(os.path.join(carpetas[n], ruta)).convert("RGB")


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


# ---------------------------------------------------------------- utilidades de dibujo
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
    for k, (a, b) in enumerate(((0.15, 0.30), (0.40, 0.48))):
        pts = [(x0 + w * a, y1), (x0 + w * b, y1), (x0 + w * (b + 0.35), y0), (x0 + w * (a + 0.35), y0)]
        d.polygon(pts, fill=(color[0], color[1], color[2], 48))


def lienzo(w, h, fondo):
    im = Image.new("RGB", (w * 2, h * 2), fondo)
    return im, ImageDraw.Draw(im, "RGBA")


def listo(im, w, h):
    return im.resize((w, h), Image.LANCZOS)


def tinte(im, negro, medio, blanco):
    g = ImageOps.grayscale(im)
    return ImageOps.colorize(g, black=negro, white=blanco, mid=medio)


# ---------------------------------------------------------------- ventanas dibujadas (112x112)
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
            x0 = 30 + i * 58
            y0 = 34 + j * 78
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


# ---------------------------------------------------------------- vidrieras de locales (112x112)
def marco_vidriera(d, color=(48, 48, 52)):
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
    marco_vidriera(d)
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
    marco_vidriera(d)
    reflejos(d, (14, 14, 210, 210), (255, 255, 255))
    return listo(im, 112, 112)


def vid_almacen():
    im, d = lienzo(112, 112, (200, 180, 150))
    degradado(d, (0, 0, 223, 223), (225, 205, 170), (170, 140, 105))
    cols = [(200, 50, 50), (60, 120, 190), (240, 200, 60), (70, 160, 90), (230, 120, 40), (150, 80, 160)]
    for fila, y in enumerate((30, 90, 150)):
        d.rectangle([10, y + 40, 214, y + 46], fill=(100, 70, 40))
        for k, x in enumerate(range(18, 200, 24)):
            c = cols[(k + fila * 2) % len(cols)]
            d.rectangle([x, y + 4, x + 18, y + 40], fill=c)
    marco_vidriera(d)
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
    marco_vidriera(d, (40, 40, 44))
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
    marco_vidriera(d, (40, 90, 60))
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
    marco_vidriera(d)
    reflejos(d, (14, 14, 210, 210), (180, 170, 160))
    return listo(im, 112, 112)


VIDRIERAS = [vid_panaderia, vid_ropa, vid_almacen, vid_persiana, vid_oscuro, vid_farmacia, vid_ferreteria,
             lambda: vid_almacen().transpose(Image.FLIP_LEFT_RIGHT)]


# ---------------------------------------------------------------- puertas (56x112)
def puerta(base, tipo):
    im, d = lienzo(56, 112, (190, 185, 175))
    d.rectangle([6, 6, 106, 218], fill=tuple(max(c - 40, 0) for c in base))     # marco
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
    d.ellipse([80, 120, 92, 132], fill=(210, 190, 90))   # picaporte
    return listo(im, 56, 112)


COLORES_PUERTA = [(110, 70, 40), (160, 115, 70), (130, 132, 138), (40, 90, 160), (50, 120, 70),
                  (200, 200, 205), (235, 235, 230), (30, 30, 32)]


def hacer_puertas(carpetas):
    lista = []
    tipos = ["paneles", "paneles", "chapa", "paneles", "paneles", "vidrio", "ventanita", "reja"]
    for i in range(8):
        lista.append(puerta(COLORES_PUERTA[i], tipos[i]))
    extra = [((150, 40, 40), "paneles"), ((225, 190, 70), "chapa"), ((215, 205, 180), "paneles"),
             ((70, 70, 78), "vidrio"), ((95, 55, 35), "ventanita"), ((60, 140, 140), "chapa"),
             ((120, 120, 125), "chapa"), ((20, 20, 22), "paneles")]
    for c, t in extra:
        lista.append(puerta(c, t))
    for n, ruta in PUERTAS_FOTO.items():
        lista[n] = Image.open(ruta).convert("RGB").resize((56, 112), Image.LANCZOS)
    return lista


# ---------------------------------------------------------------- carteles (248x56)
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
def poner(atlas, img, cx, cy, cw, ch):
    # centra la imagen en la celda y repite sus bordes (así no se mezcla con la celda vecina)
    w, h = img.size
    ox, oy = cx + (cw - w) // 2, cy + (ch - h) // 2
    atlas.paste(img, (ox, oy))
    if ox > cx:
        atlas.paste(img.crop((0, 0, 1, h)).resize((ox - cx, h)), (cx, oy))
        atlas.paste(img.crop((w - 1, 0, w, h)).resize((cx + cw - ox - w, h)), (ox + w, oy))
    if oy > cy:
        fila_sup = atlas.crop((cx, oy, cx + cw, oy + 1)).resize((cw, oy - cy))
        atlas.paste(fila_sup, (cx, cy))
        fila_inf = atlas.crop((cx, oy + h - 1, cx + cw, oy + h)).resize((cw, cy + ch - oy - h))
        atlas.paste(fila_inf, (cx, oy + h))


def recorte(carpetas, nombre):
    ruta, caja = VENTANAS_FOTO[nombre]
    return abrir(carpetas, 2, ruta).crop(caja).resize((112, 112), Image.LANCZOS)


def atlas_ventanas(carpetas):
    a = Image.new("RGB", (512, 512), (120, 120, 120))
    gris, verde = recorte(carpetas, "gris"), recorte(carpetas, "verde")
    cel = [
        gris,
        tinte(gris, (25, 12, 5), (125, 75, 42), (235, 205, 175)),
        tinte(gris, (5, 10, 28), (60, 90, 150), (200, 222, 247)),
        tinte(gris, (70, 65, 52), (190, 180, 155), (252, 248, 235)),
        verde,
        tinte(verde, (5, 12, 28), (70, 105, 160), (205, 225, 248)),
        tinte(verde, (30, 10, 5), (160, 85, 60), (240, 205, 185)),
        recorte(carpetas, "marron"),
        recorte(carpetas, "arco"),
        recorte(carpetas, "vidrio"),
        ventana_aluminio(),
        ventana_blanca(),
        ventana_reja(),
        ventana_cortina(),
        tinte(gris, (30, 5, 5), (150, 50, 45), (240, 195, 185)),
        tinte(verde, (60, 58, 50), (185, 182, 165), (250, 248, 238)),
    ]
    for i, im in enumerate(cel):
        poner(a, im, (i % 4) * 128, (i // 4) * 128, 128, 128)
    return a


def atlas_locales(carpetas):
    a = Image.new("RGB", (512, 512), (120, 120, 120))
    for i, f in enumerate(VIDRIERAS):
        poner(a, f(), (i % 4) * 128, (i // 4) * 128, 128, 128)
    for j, im in enumerate(hacer_puertas(carpetas)):
        poner(a, im, (j % 8) * 64, 256 + (j // 8) * 128, 64, 128)
    return a


def atlas_carteles():
    a = Image.new("RGB", (512, 512), (120, 120, 120))
    for s, (t, f, c) in enumerate(CARTELES):
        poner(a, cartel(t, f, c), (s % 2) * 256, (s // 2) * 64, 256, 64)
    return a


def main():
    if len(sys.argv) != 4:
        print(__doc__)
        sys.exit(1)
    carpetas = {1: sys.argv[1], 2: sys.argv[2]}
    salida = sys.argv[3]
    os.makedirs(salida, exist_ok=True)
    for nombre, (n, ruta) in REPETIR.items():
        origen = os.path.join(carpetas[n], ruta)
        if not os.path.exists(origen):
            print("FALTA:", origen)
            sys.exit(1)
        repetible(Image.open(origen).convert("RGB")).save(os.path.join(salida, nombre + ".jpg"), "JPEG", quality=88)
        print("ok", nombre)
    atlas_ventanas(carpetas).save(os.path.join(salida, "ventanas.jpg"), "JPEG", quality=90)
    atlas_locales(carpetas).save(os.path.join(salida, "locales.jpg"), "JPEG", quality=90)
    atlas_carteles().save(os.path.join(salida, "carteles.jpg"), "JPEG", quality=92)
    print("ok ventanas, locales, carteles")


if __name__ == "__main__":
    main()
