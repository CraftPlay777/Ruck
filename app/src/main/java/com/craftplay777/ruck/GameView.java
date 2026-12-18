package com.craftplay777.ruck;

import android.content.Context;
import android.opengl.GLSurfaceView;
import android.view.MotionEvent;

import javax.microedition.khronos.egl.EGL10;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.egl.EGLDisplay;

// Vista OpenGL ES 2.0 + controles táctiles
// Mitad izquierda: joystick flotante. Mitad derecha: arrastrar para girar la cámara
public class GameView extends GLSurfaceView {
    private final InputState input;
    private int leftId = -1;
    private int rightId = -1;
    private float lastX, lastY;

    public GameView(Context context, InputState input) {
        super(context);
        this.input = input;
        input.joyRadius = 55f * context.getResources().getDisplayMetrics().density;

        setEGLContextClientVersion(2);
        setEGLConfigChooser(new DepthChooser());   // RGB565 + depth 24 (o 16 si no hay)
        setRenderer(new GameRenderer(input, context.getAssets()));
        setRenderMode(RENDERMODE_CONTINUOUSLY);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        int idx = e.getActionIndex();

        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                int id = e.getPointerId(idx);
                float x = e.getX(idx);
                float y = e.getY(idx);
                if (x < getWidth() * 0.5f) {
                    if (leftId == -1) {
                        leftId = id;
                        input.joyCx = x;
                        input.joyCy = y;
                        updateJoystick(x, y);
                    }
                } else if (rightId == -1) {
                    rightId = id;
                    lastX = x;
                    lastY = y;
                }
                break;
            }
            case MotionEvent.ACTION_MOVE: {
                for (int i = 0; i < e.getPointerCount(); i++) {
                    int id = e.getPointerId(i);
                    float x = e.getX(i);
                    float y = e.getY(i);
                    if (id == leftId) {
                        updateJoystick(x, y);
                    } else if (id == rightId) {
                        input.addLook(x - lastX, y - lastY);
                        lastX = x;
                        lastY = y;
                    }
                }
                break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                release(e.getPointerId(idx));
                break;
            case MotionEvent.ACTION_CANCEL:
                release(leftId);
                release(rightId);
                break;
            default:
                break;
        }
        return true;
    }

    private void updateJoystick(float x, float y) {
        float r = input.joyRadius;
        float dx = x - input.joyCx;
        float dy = y - input.joyCy;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len > r) {
            dx = dx / len * r;
            dy = dy / len * r;
            len = r;
        }
        input.joyKx = input.joyCx + dx;
        input.joyKy = input.joyCy + dy;
        input.joyActive = true;

        if (len / r < 0.10f) {
            input.setMove(0f, 0f);
        } else {
            input.setMove(dx / r, dy / r);
        }
    }

    private void release(int id) {
        if (id == -1) return;
        if (id == leftId) {
            leftId = -1;
            input.joyActive = false;
            input.setMove(0f, 0f);
        } else if (id == rightId) {
            rightId = -1;
        }
    }

    // Elige una config EGL con depth de 24 bits y, si el equipo no la tiene, de 16
    private static class DepthChooser implements GLSurfaceView.EGLConfigChooser {
        @Override
        public EGLConfig chooseConfig(EGL10 egl, EGLDisplay display) {
            EGLConfig c = pick(egl, display, 24);
            if (c == null) c = pick(egl, display, 16);
            if (c == null) throw new IllegalArgumentException("No hay configuración EGL compatible");
            return c;
        }

        private EGLConfig pick(EGL10 egl, EGLDisplay display, int depth) {
            int[] spec = {
                    EGL10.EGL_RED_SIZE, 5,
                    EGL10.EGL_GREEN_SIZE, 6,
                    EGL10.EGL_BLUE_SIZE, 5,
                    EGL10.EGL_DEPTH_SIZE, depth,
                    0x3040, 4,                 // EGL_RENDERABLE_TYPE = OpenGL ES 2
                    EGL10.EGL_NONE};
            EGLConfig[] cfg = new EGLConfig[1];
            int[] n = new int[1];
            egl.eglChooseConfig(display, spec, cfg, 1, n);
            return n[0] > 0 ? cfg[0] : null;
        }
    }
}
