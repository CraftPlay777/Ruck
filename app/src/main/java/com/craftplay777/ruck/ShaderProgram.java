package com.craftplay777.ruck;

import android.opengl.GLES20;

// Shader simple: iluminación por vértice (barata para GPU viejas)
public class ShaderProgram {
    private static final String VERTEX =
            "uniform mat4 uMvp;\n" +
            "uniform mat4 uModel;\n" +
            "uniform vec3 uLight;\n" +
            "attribute vec3 aPos;\n" +
            "attribute vec3 aNormal;\n" +
            "attribute vec3 aColor;\n" +
            "varying vec3 vColor;\n" +
            "void main() {\n" +
            "  vec3 n = normalize((uModel * vec4(aNormal, 0.0)).xyz);\n" +
            "  float d = max(dot(n, uLight), 0.0);\n" +
            "  vColor = aColor * (0.45 + 0.55 * d);\n" +
            "  gl_Position = uMvp * vec4(aPos, 1.0);\n" +
            "}\n";

    private static final String FRAGMENT =
            "precision mediump float;\n" +
            "varying vec3 vColor;\n" +
            "void main() {\n" +
            "  gl_FragColor = vec4(vColor, 1.0);\n" +
            "}\n";

    public final int program;
    public final int aPos, aNormal, aColor;
    public final int uMvp, uModel, uLight;

    public ShaderProgram() {
        int vs = compile(GLES20.GL_VERTEX_SHADER, VERTEX);
        int fs = compile(GLES20.GL_FRAGMENT_SHADER, FRAGMENT);
        program = GLES20.glCreateProgram();
        GLES20.glAttachShader(program, vs);
        GLES20.glAttachShader(program, fs);
        GLES20.glLinkProgram(program);

        int[] ok = new int[1];
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, ok, 0);
        if (ok[0] == 0) {
            String log = GLES20.glGetProgramInfoLog(program);
            GLES20.glDeleteProgram(program);
            throw new RuntimeException("Error al enlazar shader: " + log);
        }
        GLES20.glDeleteShader(vs);
        GLES20.glDeleteShader(fs);

        aPos = GLES20.glGetAttribLocation(program, "aPos");
        aNormal = GLES20.glGetAttribLocation(program, "aNormal");
        aColor = GLES20.glGetAttribLocation(program, "aColor");
        uMvp = GLES20.glGetUniformLocation(program, "uMvp");
        uModel = GLES20.glGetUniformLocation(program, "uModel");
        uLight = GLES20.glGetUniformLocation(program, "uLight");
    }

    private static int compile(int type, String src) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, src);
        GLES20.glCompileShader(s);
        int[] ok = new int[1];
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) {
            String log = GLES20.glGetShaderInfoLog(s);
            GLES20.glDeleteShader(s);
            throw new RuntimeException("Error al compilar shader: " + log);
        }
        return s;
    }
}
