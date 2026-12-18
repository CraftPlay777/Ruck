package com.craftplay777.ruck;

// Estado compartido entre el hilo de la interfaz (touch) y el hilo de OpenGL
public class InputState {
    private final Object lock = new Object();
    private float moveX, moveY;
    private float lookDX, lookDY;

    // Datos solo para dibujar el joystick, el minimapa y los FPS
    public volatile boolean joyActive;
    public volatile float joyCx, joyCy, joyKx, joyKy;
    public volatile float joyRadius = 120f;
    public volatile int fps;
    public volatile boolean texOn = true;
    public volatile float px, pz, ph;

    public void setMove(float x, float y) {
        synchronized (lock) {
            moveX = x;
            moveY = y;
        }
    }

    public void addLook(float dx, float dy) {
        synchronized (lock) {
            lookDX += dx;
            lookDY += dy;
        }
    }

    public void readMove(float[] out) {
        synchronized (lock) {
            out[0] = moveX;
            out[1] = moveY;
        }
    }

    // Devuelve lo acumulado y lo deja en cero
    public void consumeLook(float[] out) {
        synchronized (lock) {
            out[0] = lookDX;
            out[1] = lookDY;
            lookDX = 0f;
            lookDY = 0f;
        }
    }
}
