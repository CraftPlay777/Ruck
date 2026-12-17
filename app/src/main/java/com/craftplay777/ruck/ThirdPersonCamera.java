package com.craftplay777.ruck;

import android.opengl.Matrix;

// Cámara en tercera persona que orbita detrás del jugador
public class ThirdPersonCamera {
    private static final float DIST = 5f;
    private static final float TARGET_HEIGHT = 1.4f;
    private static final float SENS_YAW = 0.0045f;    // radianes por píxel
    private static final float SENS_PITCH = 0.0030f;
    private static final float PITCH_MIN = 0.05f;
    private static final float PITCH_MAX = 1.30f;

    public float yaw = 0f;
    public float pitch = 0.35f;

    public void rotate(float dx, float dy) {
        yaw += dx * SENS_YAW;
        pitch += dy * SENS_PITCH;
        if (pitch < PITCH_MIN) pitch = PITCH_MIN;
        if (pitch > PITCH_MAX) pitch = PITCH_MAX;
    }

    // Función 2: calcula la matriz de vista mirando al jugador
    public void getView(float[] view, float px, float pz) {
        float fx = (float) Math.sin(yaw);
        float fz = -(float) Math.cos(yaw);
        float cp = (float) Math.cos(pitch);
        float sp = (float) Math.sin(pitch);

        float tx = px, ty = TARGET_HEIGHT, tz = pz;
        float ex = tx - fx * cp * DIST;
        float ey = ty + sp * DIST;
        float ez = tz - fz * cp * DIST;

        Matrix.setLookAtM(view, 0, ex, ey, ez, tx, ty, tz, 0f, 1f, 0f);
    }
}
