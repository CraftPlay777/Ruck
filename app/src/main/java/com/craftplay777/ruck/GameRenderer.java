package com.craftplay777.ruck;

import android.content.res.AssetManager;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class GameRenderer implements GLSurfaceView.Renderer {
    private static final float HIP = 0.90f;        // altura de la cadera
    private static final float HIP_X = 0.115f;
    private static final float SHOULDER_X = 0.30f;
    private static final float SHOULDER_Y = 0.57f; // relativa a la cadera

    private final InputState input;
    private final AssetManager assets;
    private final Player player = new Player();
    private final ThirdPersonCamera camera = new ThirdPersonCamera();

    private ShaderProgram shader;
    private ShaderProgram texShader;   // null si el equipo no pudo con las texturas
    private Textures textures;
    private boolean texOn = true;
    private int lowFps;
    private long startNanos;
    private final CityWorld world = new CityWorld();
    private final Frustum frustum = new Frustum();
    private Mesh upper, arm, forearm, leg, shin;

    private final float[] proj = new float[16];
    private final float[] view = new float[16];
    private final float[] vp = new float[16];
    private final float[] mvp = new float[16];
    private final float[] identity = new float[16];
    private final float[] body = new float[16];
    private final float[] upperM = new float[16];
    private final float[] part = new float[16];
    private final float[] move = new float[2];
    private final float[] look = new float[2];

    private long lastNanos;
    private long fpsStart;
    private int frames;

    public GameRenderer(InputState input, AssetManager assets) {
        this.input = input;
        this.assets = assets;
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
        GLES20.glUniform3f(shader.uFogColor, 0.53f, 0.81f, 0.92f);
        GLES20.glUniform2f(shader.uFog, CityWorld.FOG_START, CityWorld.FOG_END);

        // Texturas: si algo falla (shader o archivos) el juego sigue con colores lisos
        texShader = null;
        textures = null;
        try {
            ShaderProgram ts = new ShaderProgram(true);
            Textures tx = new Textures(assets);
            GLES20.glUseProgram(ts.program);
            GLES20.glUniform3f(ts.uLight, 0.37f, 0.84f, 0.28f);
            GLES20.glUniform3f(ts.uFogColor, 0.53f, 0.81f, 0.92f);
            GLES20.glUniform2f(ts.uFog, CityWorld.FOG_START, CityWorld.FOG_END);
            GLES20.glUniform1i(ts.uTex, 0);
            texShader = ts;
            textures = tx;
        } catch (Throwable t) {
            texShader = null;
            textures = null;
        }
        input.texOn = texOn && texShader != null;
        GLES20.glUseProgram(shader.program);

        buildCharacter();
        world.preload(player.x, player.z, 120f);

        lastNanos = System.nanoTime();
        fpsStart = lastNanos;
        startNanos = lastNanos;
        frames = 0;
        lowFps = 0;
    }

    // Función 3: personaje low poly de 3 mallas (cuerpo, brazo y pierna).
    // Brazo y pierna se reutilizan para los dos lados
    private void buildCharacter() {
        float jr = 0.75f, jg = 0.22f, jb = 0.15f;      // campera
        float sr = 0.88f, sg = 0.68f, sb = 0.55f;      // piel
        float hr = 0.20f, hg = 0.12f, hb = 0.07f;      // pelo
        float vr = 0.18f, vg = 0.24f, vb = 0.42f;      // jean
        MeshBuilder b;

        // Cuerpo: cinturón, torso, hombros, cuello, cabeza
        b = new MeshBuilder();
        b.addBox(-0.185f, 0f, -0.12f, 0.185f, 0.07f, 0.12f, 0.10f, 0.10f, 0.12f);
        b.addFrustum(0.07f, 0.18f, 0.115f, 0.55f, 0.25f, 0.14f, jr, jg, jb);
        b.addFrustum(0.55f, 0.25f, 0.14f, 0.63f, 0.12f, 0.09f, jr, jg, jb);
        b.addFrustum(0.63f, 0.05f, 0.05f, 0.69f, 0.045f, 0.045f, sr, sg, sb);
        b.addFrustum(0.67f, 0.075f, 0.085f, 0.85f, 0.10f, 0.11f, sr, sg, sb);
        b.addFrustum(0.82f, 0.105f, 0.115f, 0.89f, 0.095f, 0.105f, hr, hg, hb);
        b.addBox(-0.095f, 0.70f, 0.08f, 0.095f, 0.86f, 0.115f, hr, hg, hb);
        b.addBox(-0.060f, 0.77f, -0.106f, -0.025f, 0.80f, -0.098f, 0.06f, 0.06f, 0.06f);
        b.addBox(0.025f, 0.77f, -0.106f, 0.060f, 0.80f, -0.098f, 0.06f, 0.06f, 0.06f);
        b.addBox(-0.012f, 0.72f, -0.115f, 0.012f, 0.77f, -0.098f, 0.80f, 0.60f, 0.48f);
        upper = new Mesh(b);

        // Brazo: hombro, brazo, antebrazo y mano (pivote en el hombro)
        b = new MeshBuilder();
        b.addBox(-0.065f, -0.02f, -0.065f, 0.065f, 0.05f, 0.065f, jr, jg, jb);
        b.addFrustum(-0.28f, 0.05f, 0.05f, 0f, 0.06f, 0.06f, jr, jg, jb);
        arm = new Mesh(b);

        // Antebrazo y mano (pivote en el codo)
        b = new MeshBuilder();
        b.addFrustum(-0.18f, 0.04f, 0.04f, 0.01f, 0.05f, 0.05f, jr, jg, jb);
        b.addFrustum(-0.30f, 0.035f, 0.04f, -0.18f, 0.04f, 0.045f, sr, sg, sb);
        forearm = new Mesh(b);

        // Pierna: muslo, pantorrilla y zapatilla (pivote en la cadera)
        b = new MeshBuilder();
        b.addFrustum(-0.46f, 0.085f, 0.095f, 0f, 0.115f, 0.12f, vr, vg, vb);
        leg = new Mesh(b);

        // Pantorrilla y zapatilla (pivote en la rodilla)
        b = new MeshBuilder();
        b.addFrustum(-0.38f, 0.07f, 0.08f, 0.01f, 0.085f, 0.095f, vr, vg, vb);
        b.addBox(-0.08f, -0.43f, -0.20f, 0.08f, -0.38f, 0.09f, 0.15f, 0.15f, 0.17f);
        b.addBox(-0.085f, -0.44f, -0.205f, 0.085f, -0.43f, 0.095f, 0.92f, 0.92f, 0.92f);
        shin = new Mesh(b);
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        if (height == 0) height = 1;
        GLES20.glViewport(0, 0, width, height);
        Matrix.perspectiveM(proj, 0, 60f, (float) width / height, 0.3f, 220f);
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        long now = System.nanoTime();
        float dt = (now - lastNanos) / 1e9f;
        lastNanos = now;
        if (dt > 0.05f) dt = 0.05f;

        // Entrada y movimiento
        input.consumeLook(look);
        camera.rotate(look[0], look[1]);
        input.readMove(move);
        player.update(dt, move[0], move[1], camera.yaw);
        world.collide(player, 0.35f);
        float gy = world.groundAt(player.x, player.z);
        player.y += (gy - player.y) * Math.min(1f, dt * 25f);

        // Ciudad: cargar y descargar chunks
        world.update(player.x, player.z);

        // Cámara
        camera.getView(view, player.x, player.y, player.z, dt, world);
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0);
        frustum.set(vp);

        input.px = player.x;
        input.pz = player.z;
        input.ph = player.heading;

        // Dibujo
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        GLES20.glUseProgram(shader.program);
        GLES20.glUniform3f(shader.uCam, camera.ex, camera.ey, camera.ez);

        GLES20.glUniformMatrix4fv(shader.uMvp, 1, false, vp, 0);
        GLES20.glUniformMatrix4fv(shader.uModel, 1, false, identity, 0);
        boolean useTex = texOn && texShader != null;
        world.drawPlain(shader, frustum, camera.ex, camera.ez, !useTex);
        drawCharacter();
        if (useTex) {
            GLES20.glUseProgram(texShader.program);
            GLES20.glUniform3f(texShader.uCam, camera.ex, camera.ey, camera.ez);
            GLES20.glUniformMatrix4fv(texShader.uMvp, 1, false, vp, 0);
            world.drawTextured(texShader, textures);
        }

        // FPS
        frames++;
        long elapsed = now - fpsStart;
        if (elapsed >= 500000000L) {
            input.fps = (int) (frames * 1e9f / elapsed + 0.5f);
            frames = 0;
            fpsStart = now;

            // Si pasados unos segundos los FPS se mantienen bajos, se apagan las texturas
            if (now - startNanos > 8000000000L && texOn && texShader != null) {
                lowFps = input.fps < 40 ? lowFps + 1 : 0;
                if (lowFps >= 6) {
                    texOn = false;
                    input.texOn = false;
                }
            }
        }
    }

    // Función 4: arma el personaje con sus 4 articulaciones (2 caderas y 2 hombros)
    private void drawCharacter() {
        Matrix.setIdentityM(body, 0);
        Matrix.translateM(body, 0, player.x, player.y, player.z);
        Matrix.rotateM(body, 0, -player.getHeadingDegrees(), 0f, 1f, 0f);

        // El torso se inclina hacia adelante al correr
        System.arraycopy(body, 0, upperM, 0, 16);
        Matrix.translateM(upperM, 0, 0f, HIP, 0f);
        Matrix.rotateM(upperM, 0, -player.lean, 1f, 0f, 0f);

        float la = player.legAngle;
        float aa = player.armAngle;

        // Piernas y brazos van en oposición
        drawLimb(body, leg, shin, -HIP_X, HIP, la, -0.46f, player.kneeL);
        drawLimb(body, leg, shin, HIP_X, HIP, -la, -0.46f, player.kneeR);
        drawPart(upperM, upper, 0f, 0f, 0f, 0f);
        drawLimb(upperM, arm, forearm, -SHOULDER_X, SHOULDER_Y, -aa, -0.28f, player.elbow);
        drawLimb(upperM, arm, forearm, SHOULDER_X, SHOULDER_Y, aa, -0.28f, player.elbow);
    }

    // Hueso padre + hueso hijo: el de abajo hereda el giro del de arriba
    private void drawLimb(float[] base, Mesh top, Mesh low, float ox, float oy,
                          float rot, float joint, float bend) {
        drawPart(base, top, ox, oy, 0f, rot);
        Matrix.translateM(part, 0, 0f, joint, 0f);
        Matrix.rotateM(part, 0, bend, 1f, 0f, 0f);
        drawMesh(low, part);
    }

    private void drawPart(float[] base, Mesh m, float ox, float oy, float oz, float rotX) {
        System.arraycopy(base, 0, part, 0, 16);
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
