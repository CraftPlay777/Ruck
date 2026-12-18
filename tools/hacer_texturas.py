#!/usr/bin/env python3
# Arma las texturas del juego a partir de las fotos de la carpeta "texturas".
# Uso: python3 hacer_texturas.py <carpeta_texturas> <carpeta_salida>
# Ejemplo: python3 hacer_texturas.py ~/texturas app/src/main/assets/tex
import os
import sys
from PIL import Image

# Nombre en el juego -> foto elegida (ruta dentro de la carpeta de texturas)
ELEGIDAS = {
    "asfalto": "asfalto /asfalto gris 2.jpg",
    "tierra": "tierra/tierra naranja normal.jpg",
    "cemento": "cemento/orizontal sin tantas imperfecciones.jpg",
    "ladrillo": "ladrillo /muchos ladrillos rojos.jpg",
    "revoque": "revoke/revoque.jpg",
    "chapa": "chapa/chapa realista.jpg",
    "pasto": "pasto/pasto oscuro.jpg",
    "madera": "madera/oscuro/360_F_247511497_vXnnPtASH4egHgndQN96Trjhfs5BHO33.jpg",
}

LADO = 128   # lado de la foto recortada; la textura final es el doble (espejada)


def hacer(origen, destino):
    im = Image.open(origen).convert("RGB")
    w, h = im.size
    s = min(w, h)
    x0, y0 = (w - s) // 2, (h - s) // 2
    im = im.crop((x0, y0, x0 + s, y0 + s)).resize((LADO, LADO), Image.LANCZOS)
    # espejada 2x2: los bordes coinciden y se puede repetir sin costuras
    out = Image.new("RGB", (LADO * 2, LADO * 2))
    out.paste(im, (0, 0))
    out.paste(im.transpose(Image.FLIP_LEFT_RIGHT), (LADO, 0))
    out.paste(im.transpose(Image.FLIP_TOP_BOTTOM), (0, LADO))
    out.paste(im.transpose(Image.ROTATE_180), (LADO, LADO))
    out.save(destino, "JPEG", quality=88)


def main():
    if len(sys.argv) != 3:
        print(__doc__)
        sys.exit(1)
    carpeta, salida = sys.argv[1], sys.argv[2]
    os.makedirs(salida, exist_ok=True)
    for nombre, ruta in ELEGIDAS.items():
        origen = os.path.join(carpeta, ruta)
        if not os.path.exists(origen):
            print("FALTA:", origen)
            sys.exit(1)
        hacer(origen, os.path.join(salida, nombre + ".jpg"))
        print("ok", nombre)


if __name__ == "__main__":
    main()
