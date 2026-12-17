package com.craftplay777.ruck;

import android.opengl.GLES20;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;

// Malla guardada en la GPU (VBO + IBO). Después de subirla no queda copia en RAM
public class Mesh {
    private static final int STRIDE = 9 * 4;

    // Buffers de subida compartidos: se crean una sola vez y se reutilizan
    private static FloatBuffer upF;
    private static ShortBuffer upS;

    private final int[] ids = new int[2];
    private final int count;

    private static void ensureUploadBuffers() {
        if (upF == null) {
            upF = ByteBuffer.allocateDirect(65536 * 9 * 4)
                    .order(ByteOrder.nativeOrder()).asFloatBuffer();
            upS = ByteBuffer.allocateDirect(98304 * 2)
                    .order(ByteOrder.nativeOrder()).asShortBuffer();
        }
    }

    public Mesh(MeshBuilder b) {
        ensureUploadBuffers();

        upF.clear();
        upF.put(b.verts, 0, b.vCount * 9);
        upF.position(0);

        upS.clear();
        upS.put(b.idx, 0, b.iCount);
        upS.position(0);

        GLES20.glGenBuffers(2, ids, 0);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, ids[0]);
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, b.vCount * 9 * 4, upF, GLES20.GL_STATIC_DRAW);
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ids[1]);
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, b.iCount * 2, upS, GLES20.GL_STATIC_DRAW);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0);
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0);

        count = b.iCount;
    }

    public void draw(int aPos, int aNormal, int aColor) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, ids[0]);
        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, STRIDE, 0);
        GLES20.glEnableVertexAttribArray(aNormal);
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, STRIDE, 12);
        GLES20.glEnableVertexAttribArray(aColor);
        GLES20.glVertexAttribPointer(aColor, 3, GLES20.GL_FLOAT, false, STRIDE, 24);

        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ids[1]);
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, count, GLES20.GL_UNSIGNED_SHORT, 0);
    }

    // Libera la memoria de la GPU (al descargar un chunk)
    public void release() {
        GLES20.glDeleteBuffers(2, ids, 0);
    }
}
