package com.craftplay777.ruck;

import java.util.Arrays;

// Arma mallas en CPU. Formato por vértice: posición(3) + normal(3) + color(3)
// Se puede reutilizar con reset() para no generar basura al cargar chunks
public class MeshBuilder {
    private static final int MAX_VERTS = 65532;   // límite de índices de 16 bits

    public float[] verts = new float[9 * 1024];
    public short[] idx = new short[6 * 512];
    public int vCount = 0;
    public int iCount = 0;

    public void reset() {
        vCount = 0;
        iCount = 0;
    }

    private void vertex(float x, float y, float z, float nx, float ny, float nz,
                        float r, float g, float b) {
        if ((vCount + 1) * 9 > verts.length) {
            verts = Arrays.copyOf(verts, verts.length * 2);
        }
        int o = vCount * 9;
        verts[o] = x;
        verts[o + 1] = y;
        verts[o + 2] = z;
        verts[o + 3] = nx;
        verts[o + 4] = ny;
        verts[o + 5] = nz;
        verts[o + 6] = r;
        verts[o + 7] = g;
        verts[o + 8] = b;
        vCount++;
    }

    // Cuadrilátero con orden antihorario visto desde afuera
    private void quad(float ax, float ay, float az,
                      float bx, float by, float bz,
                      float cx, float cy, float cz,
                      float dx, float dy, float dz,
                      float nx, float ny, float nz,
                      float r, float g, float b) {
        if (vCount + 4 > MAX_VERTS) return;
        if (iCount + 6 > idx.length) {
            idx = Arrays.copyOf(idx, idx.length * 2);
        }
        int base = vCount;
        vertex(ax, ay, az, nx, ny, nz, r, g, b);
        vertex(bx, by, bz, nx, ny, nz, r, g, b);
        vertex(cx, cy, cz, nx, ny, nz, r, g, b);
        vertex(dx, dy, dz, nx, ny, nz, r, g, b);
        idx[iCount++] = (short) base;
        idx[iCount++] = (short) (base + 1);
        idx[iCount++] = (short) (base + 2);
        idx[iCount++] = (short) base;
        idx[iCount++] = (short) (base + 2);
        idx[iCount++] = (short) (base + 3);
    }

    // Cuadrilátero con la normal calculada a partir de los vértices
    private void quadAuto(float ax, float ay, float az,
                          float bx, float by, float bz,
                          float cx, float cy, float cz,
                          float dx, float dy, float dz,
                          float r, float g, float b) {
        float ux = bx - ax, uy = by - ay, uz = bz - az;
        float vx = cx - bx, vy = cy - by, vz = cz - bz;
        float nx = uy * vz - uz * vy;
        float ny = uz * vx - ux * vz;
        float nz = ux * vy - uy * vx;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len > 0f) {
            nx /= len;
            ny /= len;
            nz /= len;
        } else {
            nx = 0f;
            ny = 1f;
            nz = 0f;
        }
        quad(ax, ay, az, bx, by, bz, cx, cy, cz, dx, dy, dz, nx, ny, nz, r, g, b);
    }

    // Piso plano mirando hacia arriba
    public void addTopQuad(float x0, float z0, float x1, float z1, float y,
                           float r, float g, float b) {
        if (x1 - x0 < 0.001f || z1 - z0 < 0.001f) return;
        quad(x0, y, z0, x0, y, z1, x1, y, z1, x1, y, z0, 0, 1, 0, r, g, b);
    }

    // Pared vertical en el plano z=const. u va a lo largo de x. sign: +1 mira a +Z, -1 mira a -Z
    public void addFaceZ(float u0, float u1, float y0, float y1, float z, int sign,
                         float r, float g, float b) {
        if (u1 - u0 < 0.001f || y1 - y0 < 0.001f) return;
        if (sign > 0) {
            quad(u0, y0, z, u1, y0, z, u1, y1, z, u0, y1, z, 0, 0, 1, r, g, b);
        } else {
            quad(u1, y0, z, u0, y0, z, u0, y1, z, u1, y1, z, 0, 0, -1, r, g, b);
        }
    }

    // Pared vertical en el plano x=const. u va a lo largo de z. sign: +1 mira a +X, -1 mira a -X
    public void addFaceX(float u0, float u1, float y0, float y1, float x, int sign,
                         float r, float g, float b) {
        if (u1 - u0 < 0.001f || y1 - y0 < 0.001f) return;
        if (sign > 0) {
            quad(x, y0, u0, x, y1, u0, x, y1, u1, x, y0, u1, 1, 0, 0, r, g, b);
        } else {
            quad(x, y0, u0, x, y0, u1, x, y1, u1, x, y1, u0, -1, 0, 0, r, g, b);
        }
    }

    // Tronco de pirámide centrado en x=0, z=0
    public void addFrustum(float y0, float bhx, float bhz,
                           float y1, float thx, float thz,
                           float r, float g, float b) {
        addFrustumAt(0f, 0f, y0, bhx, bhz, y1, thx, thz, r, g, b);
    }

    // Tronco de pirámide centrado en (cx, cz). Base en y0 (más baja) y tapa en y1
    // bhx/bhz y thx/thz son las mitades del ancho y del fondo (base y tapa)
    public void addFrustumAt(float cx, float cz, float y0, float bhx, float bhz,
                             float y1, float thx, float thz,
                             float r, float g, float b) {
        float bx0 = cx - bhx, bx1 = cx + bhx, bz0 = cz - bhz, bz1 = cz + bhz;
        float tx0 = cx - thx, tx1 = cx + thx, tz0 = cz - thz, tz1 = cz + thz;
        quadAuto(tx0, y1, tz0, tx0, y1, tz1, tx1, y1, tz1, tx1, y1, tz0, r, g, b);   // arriba
        quadAuto(bx0, y0, bz0, bx1, y0, bz0, bx1, y0, bz1, bx0, y0, bz1, r, g, b);   // abajo
        quadAuto(bx1, y0, bz0, tx1, y1, tz0, tx1, y1, tz1, bx1, y0, bz1, r, g, b);   // +X
        quadAuto(bx0, y0, bz0, bx0, y0, bz1, tx0, y1, tz1, tx0, y1, tz0, r, g, b);   // -X
        quadAuto(bx0, y0, bz1, bx1, y0, bz1, tx1, y1, tz1, tx0, y1, tz1, r, g, b);   // +Z
        quadAuto(bx1, y0, bz0, bx0, y0, bz0, tx0, y1, tz0, tx1, y1, tz0, r, g, b);   // -Z
    }

    // Caja entre dos esquinas
    public void addBox(float x0, float y0, float z0, float x1, float y1, float z1,
                       float r, float g, float b) {
        quad(x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, r, g, b);   // arriba
        quad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, r, g, b);  // abajo
        quad(x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, 1, 0, 0, r, g, b);   // +X
        quad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, r, g, b);  // -X
        quad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, r, g, b);   // +Z
        quad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, r, g, b);  // -Z
    }
}
