package com.craftplay777.ruck;

// Pirámide de visión de la cámara, para no dibujar lo que queda fuera de pantalla
public class Frustum {
    private final float[] p = new float[24];   // 6 planos x (a, b, c, d)

    // Se arma a partir de la matriz proyección * vista (column-major de android.opengl.Matrix)
    public void set(float[] m) {
        plane(0, m[3] + m[0], m[7] + m[4], m[11] + m[8], m[15] + m[12]);   // izquierda
        plane(1, m[3] - m[0], m[7] - m[4], m[11] - m[8], m[15] - m[12]);   // derecha
        plane(2, m[3] + m[1], m[7] + m[5], m[11] + m[9], m[15] + m[13]);   // abajo
        plane(3, m[3] - m[1], m[7] - m[5], m[11] - m[9], m[15] - m[13]);   // arriba
        plane(4, m[3] + m[2], m[7] + m[6], m[11] + m[10], m[15] + m[14]);  // cerca
        plane(5, m[3] - m[2], m[7] - m[6], m[11] - m[10], m[15] - m[14]);  // lejos
    }

    private void plane(int i, float a, float b, float c, float d) {
        float len = (float) Math.sqrt(a * a + b * b + c * c);
        if (len == 0f) len = 1f;
        int o = i * 4;
        p[o] = a / len;
        p[o + 1] = b / len;
        p[o + 2] = c / len;
        p[o + 3] = d / len;
    }

    public boolean sphereVisible(float x, float y, float z, float r) {
        for (int i = 0; i < 6; i++) {
            int o = i * 4;
            if (p[o] * x + p[o + 1] * y + p[o + 2] * z + p[o + 3] < -r) return false;
        }
        return true;
    }
}
