package com.craftplay777.ruck;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.opengl.GLES20;
import android.opengl.GLUtils;

import java.io.IOException;
import java.io.InputStream;

// Texturas del juego (assets/tex/*.jpg). Las que repiten son de 256x256 espejadas; los atlas son de 512x512.
// Se guardan en RGB565 para gastar la mitad de memoria
public class Textures {
    public static final String[] FILES = {
            "asfalto", "tierra", "cemento", "ladrillo", "revoque", "chapa", "pasto", "madera",
            "hojas_claras", "hojas_oscuras", "tronco_claro", "tronco_oscuro",
            "ladrillo2", "ladrillo3", "chapa2", "chapa3", "pasto2", "madera2",
            "ventanas", "locales", "carteles"};
    public static final int ATLAS_FROM = 18;   // desde acá son atlas (ventanas, locales, carteles)
    public static final int COUNT = FILES.length;

    public final int[] ids = new int[COUNT];
    public final float[][] invAvg = new float[COUNT][3];   // 1 / color promedio (para sacar el "detalle")

    // Función 1: carga y sube todas las texturas a la GPU
    public Textures(AssetManager am) throws IOException {
        GLES20.glGenTextures(COUNT, ids, 0);
        BitmapFactory.Options opt = new BitmapFactory.Options();
        opt.inPreferredConfig = Bitmap.Config.RGB_565;
        for (int i = 0; i < COUNT; i++) {
            InputStream in = am.open("tex/" + FILES[i] + ".jpg");
            Bitmap bm;
            try {
                bm = BitmapFactory.decodeStream(in, null, opt);
            } finally {
                in.close();
            }
            if (bm == null) throw new IOException("No se pudo leer " + FILES[i]);

            if (i < ATLAS_FROM) {
                averageInverse(bm, invAvg[i]);
            } else {
                invAvg[i][0] = 1f;
                invAvg[i][1] = 1f;
                invAvg[i][2] = 1f;
            }

            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[i]);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER,
                    GLES20.GL_LINEAR_MIPMAP_NEAREST);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT);
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bm, 0);
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D);
            bm.recycle();
        }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0);
    }

    private static void averageInverse(Bitmap bm, float[] out) {
        int w = bm.getWidth(), h = bm.getHeight();
        int[] px = new int[w * h];
        bm.getPixels(px, 0, w, 0, 0, w, h);
        float r = 0f, g = 0f, b = 0f;
        for (int i = 0; i < px.length; i++) {
            r += (px[i] >> 16) & 255;
            g += (px[i] >> 8) & 255;
            b += px[i] & 255;
        }
        float n = px.length * 255f;
        out[0] = n / Math.max(r, 1f);
        out[1] = n / Math.max(g, 1f);
        out[2] = n / Math.max(b, 1f);
    }

    public void release() {
        GLES20.glDeleteTextures(COUNT, ids, 0);
    }
}
