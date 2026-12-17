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
    public float ex, ey, ez;       // posición de la cámara (para niebla y culling)
    private float curDist = DIST;

    public void rotate(float dx, float dy) {
        yaw += dx * SENS_YAW;
        pitch += dy * SENS_PITCH;
        if (pitch < PITCH_MIN) pitch = PITCH_MIN;
        if (pitch > PITCH_MAX) pitch = PITCH_MAX;
    }

    // Función 2: calcula la matriz de vista. Si la cámara queda dentro de un edificio, se acerca
    public void getView(float[] view, float px, float py, float pz, float dt, CityWorld world) {
        float fx = (float) Math.sin(yaw);
        float fz = -(float) Math.cos(yaw);
        float cp = (float) Math.cos(pitch);
        float sp = (float) Math.sin(pitch);

        float want = DIST;
        for (int i = 0; i < 8; i++) {
            float x = px - fx * cp * want;
            float z = pz - fz * cp * want;
            if (!world.isBlocked(x, z, 0.5f)) break;
            want *= 0.75f;
        }
        if (want < curDist) curDist = want;
        else curDist += (want - curDist) * Math.min(1f, dt * 3f);

        float tx = px, ty = py + TARGET_HEIGHT, tz = pz;
        ex = tx - fx * cp * curDist;
        ey = ty + sp * curDist;
        ez = tz - fz * cp * curDist;

        Matrix.setLookAtM(view, 0, ex, ey, ez, tx, ty, tz, 0f, 1f, 0f);
    }
}
