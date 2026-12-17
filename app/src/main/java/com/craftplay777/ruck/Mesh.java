package com.craftplay777.ruck;

import android.opengl.GLES20;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;

// Malla guardada en la GPU (VBO + IBO). Después de subirla no queda copia en RAM
public class Mesh {
    private static final int STRIDE = 9 * 4;
    private final int vbo;
    private final int ibo;
    private final int count;

    public Mesh(MeshBuilder b) {
        FloatBuffer fb = ByteBuffer.allocateDirect(b.vCount * 9 * 4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
        fb.put(b.verts, 0, b.vCount * 9);
        fb.position(0);

        ShortBuffer sb = ByteBuffer.allocateDirect(b.iCount * 2)
                .order(ByteOrder.nativeOrder()).asShortBuffer();
        sb.put(b.idx, 0, b.iCount);
        sb.position(0);

        int[] ids = new int[2];
        GLES20.glGenBuffers(2, ids, 0);
        vbo = ids[0];
        ibo = ids[1];

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo);
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, b.vCount * 9 * 4, fb, GLES20.GL_STATIC_DRAW);
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ibo);
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, b.iCount * 2, sb, GLES20.GL_STATIC_DRAW);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0);
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0);

        count = b.iCount;
    }

    public void draw(int aPos, int aNormal, int aColor) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo);
        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, STRIDE, 0);
        GLES20.glEnableVertexAttribArray(aNormal);
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, STRIDE, 12);
        GLES20.glEnableVertexAttribArray(aColor);
        GLES20.glVertexAttribPointer(aColor, 3, GLES20.GL_FLOAT, false, STRIDE, 24);

        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ibo);
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, count, GLES20.GL_UNSIGNED_SHORT, 0);
    }
}
