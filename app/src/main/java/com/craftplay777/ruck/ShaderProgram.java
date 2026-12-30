package com.craftplay777.ruck;

import android.opengl.GLES20;

// Dos shaders baratos para GPU viejas:
//  - liso: color por vértice con luz y niebla
//  - con textura: la textura se proyecta sola según la cara (sin coordenadas UV en la malla)
public class ShaderProgram {
    private static final String VERTEX =
            "uniform mat4 uMvp;\n" +
            "uniform mat4 uModel;\n" +
            "uniform vec3 uLight;\n" +
            "uniform vec3 uCam;\n" +
            "uniform vec3 uFogColor;\n" +
            "uniform vec2 uFog;\n" +
            "uniform vec4 uFlat;\n" +
            "attribute vec3 aPos;\n" +
            "attribute vec3 aNormal;\n" +
            "attribute vec3 aColor;\n" +
            "varying vec3 vColor;\n" +
            "void main() {\n" +
            "  vec3 n = normalize((uModel * vec4(aNormal, 0.0)).xyz);\n" +
            "  float d = max(dot(n, uLight), 0.0);\n" +
            "  vec3 base = uFlat.a > 0.5 ? uFlat.rgb : aColor;\n" +
            "  vec3 lit = base * (0.45 + 0.55 * d);\n" +
            "  vec3 wp = (uModel * vec4(aPos, 1.0)).xyz;\n" +
            "  float f = clamp((length(wp - uCam) - uFog.x) / (uFog.y - uFog.x), 0.0, 1.0);\n" +
            "  float hz = 0.35 * clamp(1.0 - wp.y / 12.0, 0.0, 1.0) * clamp(length(wp - uCam) / 70.0, 0.0, 1.0);\n" +
            "  f += (1.0 - f) * hz;\n" +
            "  vColor = mix(lit, uFogColor, f);\n" +
            "  gl_Position = uMvp * vec4(aPos, 1.0);\n" +
            "}\n";

    private static final String FRAGMENT =
            "precision mediump float;\n" +
            "varying vec3 vColor;\n" +
            "void main() {\n" +
            "  gl_FragColor = vec4(vColor, 1.0);\n" +
            "}\n";

    // Para mallas del mundo (sin matriz de modelo). uOrigin es el rincón del chunk: las
    // coordenadas de textura salen relativas a él para que no pierdan precisión lejos del origen
    private static final String VERTEX_TEX =
            "uniform mat4 uMvp;\n" +
            "uniform vec3 uLight;\n" +
            "uniform vec3 uCam;\n" +
            "uniform vec2 uFog;\n" +
            "uniform vec3 uOrigin;\n" +
            "uniform vec3 uUv;\n" +
            "attribute vec3 aPos;\n" +
            "attribute vec3 aNormal;\n" +
            "attribute vec3 aColor;\n" +
            "varying vec3 vAlb;\n" +
            "varying vec2 vUV;\n" +
            "varying vec2 vLF;\n" +
            "void main() {\n" +
            "  float d = max(dot(normalize(aNormal), uLight), 0.0);\n" +
            "  vec3 p = aPos - uOrigin;\n" +
            "  vec3 an = abs(aNormal);\n" +
            "  vec2 uv;\n" +
            "  vAlb = aColor;\n" +
            "  if (uUv.z > 1.5) {\n" +
            "    uv = aColor.xy;\n" +
            "    vAlb = vec3(1.0);\n" +
            "  } else {\n" +
            "    if (uUv.z > 0.5) {\n" +
            "      uv = vec2(p.x - p.z, p.y * 1.2 - 0.5 * (p.x + p.z));\n" +
            "    } else if (an.y >= an.x && an.y >= an.z) {\n" +
            "      uv = p.xz;\n" +
            "    } else if (an.x >= an.z) {\n" +
            "      uv = p.zy;\n" +
            "    } else {\n" +
            "      uv = p.xy;\n" +
            "    }\n" +
            "    if (uUv.y > 0.5) uv = uv.yx;\n" +
            "    uv = uv * uUv.x;\n" +
            "  }\n" +
            "  vUV = uv;\n" +
            "  float f = clamp((length(aPos - uCam) - uFog.x) / (uFog.y - uFog.x), 0.0, 1.0);\n" +
            "  float hz = 0.35 * clamp(1.0 - aPos.y / 12.0, 0.0, 1.0) * clamp(length(aPos - uCam) / 70.0, 0.0, 1.0);\n" +
            "  f += (1.0 - f) * hz;\n" +
            "  vLF = vec2(0.45 + 0.55 * d, f);\n" +
            "  gl_Position = uMvp * vec4(aPos, 1.0);\n" +
            "}\n";

    private static final String FRAGMENT_TEX =
            "#ifdef GL_FRAGMENT_PRECISION_HIGH\n" +
            "precision highp float;\n" +
            "#else\n" +
            "precision mediump float;\n" +
            "#endif\n" +
            "uniform sampler2D uTex;\n" +
            "uniform vec3 uInvAvg;\n" +
            "uniform vec2 uMat;\n" +
            "uniform vec3 uFogColor;\n" +
            "varying vec3 vAlb;\n" +
            "varying vec2 vUV;\n" +
            "varying vec2 vLF;\n" +
            "void main() {\n" +
            "  vec3 t = texture2D(uTex, vUV).rgb;\n" +
            "  vec3 detail = mix(vec3(1.0), t * uInvAvg, uMat.x);\n" +
            "  vec3 col = mix(vAlb * detail, t, uMat.y);\n" +
            "  col = col * vLF.x;\n" +
            "  col = mix(col, uFogColor, vLF.y);\n" +
            "  gl_FragColor = vec4(col, 1.0);\n" +
            "}\n";

    // Para probar los shaders fuera del teléfono
    public static String vertexSource(boolean tex) {
        return tex ? VERTEX_TEX : VERTEX;
    }

    public static String fragmentSource(boolean tex) {
        return tex ? FRAGMENT_TEX : FRAGMENT;
    }

    public final int program;
    public final int aPos, aNormal, aColor;
    public final int uMvp, uModel, uLight, uCam, uFogColor, uFog;
    public final int uOrigin, uUv, uTex, uInvAvg, uMat, uFlat;

    public ShaderProgram() {
        this(false);
    }

    public ShaderProgram(boolean tex) {
        int vs = compile(GLES20.GL_VERTEX_SHADER, vertexSource(tex));
        int fs = compile(GLES20.GL_FRAGMENT_SHADER, fragmentSource(tex));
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
        uCam = GLES20.glGetUniformLocation(program, "uCam");
        uFogColor = GLES20.glGetUniformLocation(program, "uFogColor");
        uFog = GLES20.glGetUniformLocation(program, "uFog");
        uOrigin = GLES20.glGetUniformLocation(program, "uOrigin");
        uUv = GLES20.glGetUniformLocation(program, "uUv");
        uTex = GLES20.glGetUniformLocation(program, "uTex");
        uInvAvg = GLES20.glGetUniformLocation(program, "uInvAvg");
        uMat = GLES20.glGetUniformLocation(program, "uMat");
        uFlat = GLES20.glGetUniformLocation(program, "uFlat");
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
