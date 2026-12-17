package com.craftplay777.ruck;

import java.util.Arrays;

// Arma mallas en CPU. Formato por vértice: posición(3) + normal(3) + color(3)
public class MeshBuilder {
    public float[] verts = new float[9 * 256];
    public short[] idx = new short[6 * 128];
    public int vCount = 0;
    public int iCount = 0;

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

    // Piso plano mirando hacia arriba
    public void addTopQuad(float x0, float z0, float x1, float z1, float y,
                           float r, float g, float b) {
        quad(x0, y, z0, x0, y, z1, x1, y, z1, x1, y, z0, 0, 1, 0, r, g, b);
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
        }
        quad(ax, ay, az, bx, by, bz, cx, cy, cz, dx, dy, dz, nx, ny, nz, r, g, b);
    }

    // Tronco de pirámide centrado en x=0, z=0. Base en y0 (más baja) y tapa en y1
    // bhx/bhz y thx/thz son las mitades del ancho y del fondo (base y tapa)
    public void addFrustum(float y0, float bhx, float bhz,
                           float y1, float thx, float thz,
                           float r, float g, float b) {
        quadAuto(-thx, y1, -thz, -thx, y1, thz, thx, y1, thz, thx, y1, -thz, r, g, b);   // arriba
        quadAuto(-bhx, y0, -bhz, bhx, y0, -bhz, bhx, y0, bhz, -bhx, y0, bhz, r, g, b);   // abajo
        quadAuto(bhx, y0, -bhz, thx, y1, -thz, thx, y1, thz, bhx, y0, bhz, r, g, b);     // +X
        quadAuto(-bhx, y0, -bhz, -bhx, y0, bhz, -thx, y1, thz, -thx, y1, -thz, r, g, b); // -X
        quadAuto(-bhx, y0, bhz, bhx, y0, bhz, thx, y1, thz, -thx, y1, thz, r, g, b);     // +Z
        quadAuto(bhx, y0, -bhz, -bhx, y0, -bhz, -thx, y1, -thz, thx, y1, -thz, r, g, b); // -Z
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
