package com.craftplay777.ruck;

// Estado del personaje: posición, rumbo, velocidad y animación
// El personaje siempre corre: arranca caminando lento y acelera hasta la carrera
public class Player {
    public static final float RUN_SPEED = 10.0f;    // velocidad máxima (m/s), se alcanza a los ~5 s
    private static final float START_SPEED = 6.0f;  // velocidad al arrancar (m/s)
    private static final float ACCEL = 0.8f;       // (10 - 6) / 5 s
    private static final float BRAKE = 18f;

    public float x = -10f, z = 60f;   // arranca sobre la avenida
    public float y;                   // altura del piso (vereda o calle)
    public float heading;       // radianes, 0 = mirando hacia -Z

    // Salida para el dibujo (grados)
    public float legAngle, armAngle, lean;
    public float kneeL, kneeR, elbow;

    private float speed;
    private float phase;
    private float dirX, dirZ = -1f;

    // Función 1: mover al jugador según el joystick y la cámara
    public void update(float dt, float mx, float my, float camYaw) {
        float mag = (float) Math.sqrt(mx * mx + my * my);
        boolean moving = mag > 0.01f;

        if (moving) {
            float sy = (float) Math.sin(camYaw);
            float cy = (float) Math.cos(camYaw);
            // adelante = (sin, -cos), derecha = (cos, sin)
            float dx = sy * (-my) + cy * mx;
            float dz = -cy * (-my) + sy * mx;
            dirX = dx / mag;
            dirZ = dz / mag;

            if (speed < START_SPEED) speed = START_SPEED;
            speed = Math.min(RUN_SPEED, speed + ACCEL * dt);

            turnTowards((float) Math.atan2(dirX, -dirZ), dt * 14f);
        } else {
            speed = Math.max(0f, speed - BRAKE * dt);
            // quieto: el personaje gira hacia donde apunta la cámara
            if (speed < 0.3f) turnTowards(camYaw, dt * 8f);
        }

        x += dirX * speed * dt;
        z += dirZ * speed * dt;

        if (x > CityWorld.MAX_X - 0.5f) x = CityWorld.MAX_X - 0.5f;
        if (x < CityWorld.MIN_X + 0.5f) x = CityWorld.MIN_X + 0.5f;
        if (z > CityWorld.MAX_Z - 0.5f) z = CityWorld.MAX_Z - 0.5f;
        if (z < CityWorld.MIN_Z + 0.5f) z = CityWorld.MIN_Z + 0.5f;

        animate(dt);
    }

    private void turnTowards(float target, float amount) {
        float diff = target - heading;
        while (diff > Math.PI) diff -= 2f * (float) Math.PI;
        while (diff < -Math.PI) diff += 2f * (float) Math.PI;
        heading += diff * Math.min(1f, amount);
    }

    // Función 2: paso de piernas y brazos según la velocidad
    private void animate(float dt) {
        float r = speed / RUN_SPEED;
        float s1 = Math.min(1f, speed);

        if (speed > 0.01f) {
            phase += (3.5f + 0.9f * speed) * dt;
            if (phase > 2f * (float) Math.PI) phase -= 2f * (float) Math.PI;
        }

        float s = (float) Math.sin(phase);
        legAngle = s * s1 * (25f + 30f * r);
        armAngle = s * s1 * (20f + 35f * r);
        lean = r * 14f;

        // La rodilla se dobla cuando la pierna va hacia adelante
        float c = (float) Math.cos(phase);
        kneeL = -(5f + Math.max(0f, c) * (20f + 55f * r)) * s1;
        kneeR = -(5f + Math.max(0f, -c) * (20f + 55f * r)) * s1;
        elbow = 8f + s1 * (10f + 55f * r);
    }

    public float getHeadingDegrees() {
        return (float) Math.toDegrees(heading);
    }
}
