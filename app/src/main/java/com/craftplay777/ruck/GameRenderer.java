package com.craftplay777.ruck;

import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class GameRenderer implements GLSurfaceView.Renderer {
    private final InputState input;
    private final Player player = new Player();
    private final ThirdPersonCamera camera = new ThirdPersonCamera();

    private ShaderProgram shader;
    private Mesh ground, walls, head, torso, arm, leg;

    private final float[] proj = new float[16];
    private final float[] view = new float[16];
    private final float[] vp = new float[16];
    private final float[] mvp = new float[16];
    private final float[] identity = new float[16];
    private final float[] body = new float[16];
    private final float[] part = new float[16];
    private final float[] move = new float[2];
    private final float[] look = new float[2];

    private long lastNanos;
    private long fpsStart;
    private int frames;

    public GameRenderer(InputState input) {
        this.input = input;
        Matrix.setIdentityM(identity, 0);
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES20.glClearColor(0.53f, 0.81f, 0.92f, 1f);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glEnable(GLES20.GL_CULL_FACE);
        GLES20.glCullFace(GLES20.GL_BACK);

        shader = new ShaderProgram();
        GLES20.glUseProgram(shader.program);
        GLES20.glUniform3f(shader.uLight, 0.37f, 0.84f, 0.28f);

        ground = new Mesh(World.buildGround());
        walls = new Mesh(World.buildWalls());
        buildCharacter();

        lastNanos = System.nanoTime();
        fpsStart = lastNanos;
        frames = 0;
    }

    // Función 3: el personaje se arma con cajas simples (pocos polígonos)
    private void buildCharacter() {
        MeshBuilder b;

        b = new MeshBuilder();
        b.addBox(-0.28f, 0f, -0.14f, 0.28f, 0.65f, 0.14f, 0.85f, 0.30f, 0.15f);
        torso = new Mesh(b);

        b = new MeshBuilder();
        b.addBox(-0.15f, 0f, -0.15f, 0.15f, 0.30f, 0.15f, 0.93f, 0.76f, 0.62f);
        b.addBox(-0.09f, 0.16f, -0.16f, -0.04f, 0.21f, -0.15f, 0.08f, 0.08f, 0.08f);
        b.addBox(0.04f, 0.16f, -0.16f, 0.09f, 0.21f, -0.15f, 0.08f, 0.08f, 0.08f);
        b.addBox(-0.16f, 0.27f, -0.16f, 0.16f, 0.34f, 0.16f, 0.25f, 0.15f, 0.08f);
        head = new Mesh(b);

        b = new MeshBuilder();
        b.addBox(-0.07f, -0.45f, -0.08f, 0.07f, 0f, 0.08f, 0.85f, 0.30f, 0.15f);
        b.addBox(-0.07f, -0.62f, -0.08f, 0.07f, -0.45f, 0.08f, 0.93f, 0.76f, 0.62f);
        arm = new Mesh(b);

        b = new MeshBuilder();
        b.addBox(-0.11f, -0.72f, -0.12f, 0.11f, 0f, 0.12f, 0.15f, 0.20f, 0.45f);
        b.addBox(-0.12f, -0.80f, -0.20f, 0.12f, -0.72f, 0.12f, 0.10f, 0.10f, 0.10f);
        leg = new Mesh(b);
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        if (height == 0) height = 1;
        GLES20.glViewport(0, 0, width, height);
        Matrix.perspectiveM(proj, 0, 60f, (float) width / height, 0.1f, 100f);
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        long now = System.nanoTime();
        float dt = (now - lastNanos) / 1e9f;
        lastNanos = now;
        if (dt > 0.05f) dt = 0.05f;

        // Entrada
        input.consumeLook(look);
        camera.rotate(look[0], look[1]);
        input.readMove(move);
        player.update(dt, move[0], move[1], camera.yaw);

        // Cámara
        camera.getView(view, player.x, player.z);
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0);

        // Dibujo
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        GLES20.glUseProgram(shader.program);

        drawMesh(ground, identity);
        drawMesh(walls, identity);
        drawCharacter();

        // FPS
        frames++;
        long elapsed = now - fpsStart;
        if (elapsed >= 500000000L) {
            input.fps = (int) (frames * 1e9f / elapsed + 0.5f);
            frames = 0;
            fpsStart = now;
        }
    }

    private void drawCharacter() {
        Matrix.setIdentityM(body, 0);
        Matrix.translateM(body, 0, player.x, 0f, player.z);
        Matrix.rotateM(body, 0, -player.getHeadingDegrees(), 0f, 1f, 0f);

        float a = player.getLegAngle();
        drawPart(leg, -0.12f, 0.80f, 0f, a);
        drawPart(leg, 0.12f, 0.80f, 0f, -a);
        drawPart(torso, 0f, 0.80f, 0f, 0f);
        drawPart(arm, -0.35f, 1.43f, 0f, 0f);
        drawPart(arm, 0.35f, 1.43f, 0f, 0f);
        drawPart(head, 0f, 1.45f, 0f, 0f);
    }

    private void drawPart(Mesh m, float ox, float oy, float oz, float rotX) {
        System.arraycopy(body, 0, part, 0, 16);
        Matrix.translateM(part, 0, ox, oy, oz);
        if (rotX != 0f) Matrix.rotateM(part, 0, rotX, 1f, 0f, 0f);
        drawMesh(m, part);
    }

    private void drawMesh(Mesh m, float[] model) {
        Matrix.multiplyMM(mvp, 0, vp, 0, model, 0);
        GLES20.glUniformMatrix4fv(shader.uMvp, 1, false, mvp, 0);
        GLES20.glUniformMatrix4fv(shader.uModel, 1, false, model, 0);
        m.draw(shader.aPos, shader.aNormal, shader.aColor);
    }
}
