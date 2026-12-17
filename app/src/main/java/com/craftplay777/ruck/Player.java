package com.craftplay777.ruck;

// Estado del personaje: posición, rumbo y animación de piernas
public class Player {
    public static final float SPEED = 3.5f;        // metros por segundo
    private static final float WALK_RATE = 9f;     // velocidad del paso
    private static final float LEG_ANGLE = 40f;    // grados máximos de las piernas

    public float x, z;
    public float heading;      // radianes, 0 = mirando hacia -Z
    private float phase;
    private float swing;       // 0 = quieto, 1 = caminando

    // Función 1: mover al jugador según el joystick y la cámara
    public void update(float dt, float mx, float my, float camYaw) {
        float mag = (float) Math.sqrt(mx * mx + my * my);
        if (mag > 1f) {
            mx /= mag;
            my /= mag;
            mag = 1f;
        }

        if (mag > 0.01f) {
            float sy = (float) Math.sin(camYaw);
            float cy = (float) Math.cos(camYaw);
            // adelante = (sin, -cos), derecha = (cos, sin)
            float dx = sy * (-my) + cy * mx;
            float dz = -cy * (-my) + sy * mx;

            x += dx * SPEED * dt;
            z += dz * SPEED * dt;

            float target = (float) Math.atan2(dx, -dz);
            float diff = target - heading;
            while (diff > Math.PI) diff -= 2f * (float) Math.PI;
            while (diff < -Math.PI) diff += 2f * (float) Math.PI;
            heading += diff * Math.min(1f, dt * 14f);

            phase += mag * dt * WALK_RATE;
            if (phase > 2f * (float) Math.PI) phase -= 2f * (float) Math.PI;
        }

        float swingTarget = mag > 0.01f ? 1f : 0f;
        swing += (swingTarget - swing) * Math.min(1f, dt * 10f);

        if (x > World.LIMIT) x = World.LIMIT;
        if (x < -World.LIMIT) x = -World.LIMIT;
        if (z > World.LIMIT) z = World.LIMIT;
        if (z < -World.LIMIT) z = -World.LIMIT;
    }

    public float getLegAngle() {
        return (float) Math.sin(phase) * swing * LEG_ANGLE;
    }

    public float getHeadingDegrees() {
        return (float) Math.toDegrees(heading);
    }
}
