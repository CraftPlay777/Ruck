package com.craftplay777.ruck;

import java.util.Arrays;
import java.util.Random;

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

    // Triángulo suelto
    private void tri(float ax, float ay, float az, float bx, float by, float bz,
                     float cx, float cy, float cz, float nx, float ny, float nz,
                     float r, float g, float b) {
        if (vCount + 3 > MAX_VERTS) return;
        if (iCount + 3 > idx.length) {
            idx = Arrays.copyOf(idx, idx.length * 2);
        }
        int base = vCount;
        vertex(ax, ay, az, nx, ny, nz, r, g, b);
        vertex(bx, by, bz, nx, ny, nz, r, g, b);
        vertex(cx, cy, cz, nx, ny, nz, r, g, b);
        idx[iCount++] = (short) base;
        idx[iCount++] = (short) (base + 1);
        idx[iCount++] = (short) (base + 2);
    }

    // Triángulo plano mirando hacia arriba (ordena los vértices solo)
    public void addTopTri(float x0, float z0, float x1, float z1, float x2, float z2, float y,
                          float r, float g, float b) {
        float c = (x1 - x0) * (z2 - z1) - (z1 - z0) * (x2 - x1);
        if (Math.abs(c) < 1e-6f) return;
        if (c < 0f) tri(x0, y, z0, x1, y, z1, x2, y, z2, 0, 1, 0, r, g, b);
        else tri(x0, y, z0, x2, y, z2, x1, y, z1, 0, 1, 0, r, g, b);
    }

    // Triángulo plano mirando hacia abajo
    public void addDownTri(float x0, float z0, float x1, float z1, float x2, float z2, float y,
                           float r, float g, float b) {
        float c = (x1 - x0) * (z2 - z1) - (z1 - z0) * (x2 - x1);
        if (Math.abs(c) < 1e-6f) return;
        if (c < 0f) tri(x0, y, z0, x2, y, z2, x1, y, z1, 0, -1, 0, r, g, b);
        else tri(x0, y, z0, x1, y, z1, x2, y, z2, 0, -1, 0, r, g, b);
    }

    // Pared vertical entre dos puntos del plano XZ. (nx, nz) es hacia dónde mira (debe ser unitario)
    public void addWall(float ax, float az, float bx, float bz, float y0, float y1,
                        float nx, float nz, float r, float g, float b) {
        if (y1 - y0 < 0.001f) return;
        float dx = bx - ax, dz = bz - az;
        if (dx * dx + dz * dz < 1e-6f) return;
        if (-dz * nx + dx * nz > 0f) {
            quad(ax, y0, az, bx, y0, bz, bx, y1, bz, ax, y1, az, nx, 0, nz, r, g, b);
        } else {
            quad(bx, y0, bz, ax, y0, az, ax, y1, az, bx, y1, bz, nx, 0, nz, r, g, b);
        }
    }

    // Cinta vertical visible de los dos lados (para alambres)
    public void addRibbon(float ax, float az, float bx, float bz, float y0, float y1,
                          float r, float g, float b) {
        float dx = bx - ax, dz = bz - az;
        float len = (float) Math.sqrt(dx * dx + dz * dz);
        if (len < 0.001f) return;
        float nx = -dz / len, nz = dx / len;
        addWall(ax, az, bx, bz, y0, y1, nx, nz, r, g, b);
        addWall(ax, az, bx, bz, y0, y1, -nx, -nz, r, g, b);
    }

    // Prisma de n lados (cilindro o cono si rt = 0). Base en y0 y tapa en y1
    public void addPrism(float cx, float cz, float y0, float rb, float y1, float rt, int n,
                         boolean capBottom, float r, float g, float b) {
        addPrism(cx, cz, y0, rb, y1, rt, n, capBottom, true, r, g, b);
    }

    public void addPrism(float cx, float cz, float y0, float rb, float y1, float rt, int n,
                         boolean capBottom, boolean capTop, float r, float g, float b) {
        float dy = y1 - y0;
        if (dy < 0.001f) return;
        float slope = (rb - rt) / dy;
        float nl = (float) Math.sqrt(1f + slope * slope);
        float step = (float) (2.0 * Math.PI / n);
        for (int i = 0; i < n; i++) {
            float a0 = i * step, a1 = (i + 1) * step, am = (a0 + a1) * 0.5f;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float nx = (float) Math.cos(am) / nl, nz = (float) Math.sin(am) / nl, ny = slope / nl;
            float bx0 = cx + rb * c0, bz0 = cz + rb * s0, bx1 = cx + rb * c1, bz1 = cz + rb * s1;
            float tx0 = cx + rt * c0, tz0 = cz + rt * s0, tx1 = cx + rt * c1, tz1 = cz + rt * s1;
            if (rt < 0.001f) {
                tri(bx1, y0, bz1, bx0, y0, bz0, tx0, y1, tz0, nx, ny, nz, r, g, b);
            } else {
                quad(bx1, y0, bz1, bx0, y0, bz0, tx0, y1, tz0, tx1, y1, tz1, nx, ny, nz, r, g, b);
                if (capTop) addTopTri(cx, cz, tx0, tz0, tx1, tz1, y1, r, g, b);
            }
            if (capBottom) addDownTri(cx, cz, bx0, bz0, bx1, bz1, y0, r * 0.7f, g * 0.7f, b * 0.7f);
        }
    }

    // Caja sin la cara de abajo (postes, cercos)
    public void addPost(float x0, float y0, float z0, float x1, float y1, float z1,
                        float r, float g, float b) {
        quad(x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, r, g, b);
        quad(x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, 1, 0, 0, r, g, b);
        quad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, r, g, b);
        quad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, r, g, b);
        quad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, r, g, b);
    }

    // ---- Caras con textura propia (coordenadas UV guardadas en el color: r = u, g = v) ----

    private void quadUV(float ax, float ay, float az, float au, float av,
                        float bx, float by, float bz, float bu, float bv,
                        float cx, float cy, float cz, float cu, float cv,
                        float dx, float dy, float dz, float du, float dv,
                        float nx, float ny, float nz) {
        if (vCount + 4 > MAX_VERTS) return;
        if (iCount + 6 > idx.length) {
            idx = Arrays.copyOf(idx, idx.length * 2);
        }
        int base = vCount;
        vertex(ax, ay, az, nx, ny, nz, au, av, 0f);
        vertex(bx, by, bz, nx, ny, nz, bu, bv, 0f);
        vertex(cx, cy, cz, nx, ny, nz, cu, cv, 0f);
        vertex(dx, dy, dz, nx, ny, nz, du, dv, 0f);
        idx[iCount++] = (short) base;
        idx[iCount++] = (short) (base + 1);
        idx[iCount++] = (short) (base + 2);
        idx[iCount++] = (short) base;
        idx[iCount++] = (short) (base + 2);
        idx[iCount++] = (short) (base + 3);
    }

    // Pared en el plano z=const con un rectángulo de textura (tu0,tv0 = arriba-izquierda, tu1,tv1 = abajo-derecha).
    // Se ve derecha mirándola desde afuera
    public void addFaceZUV(float u0, float u1, float y0, float y1, float z, int sign,
                           float tu0, float tv0, float tu1, float tv1) {
        if (u1 - u0 < 0.001f || y1 - y0 < 0.001f) return;
        if (sign > 0) {
            quadUV(u0, y0, z, tu0, tv1, u1, y0, z, tu1, tv1, u1, y1, z, tu1, tv0, u0, y1, z, tu0, tv0, 0, 0, 1);
        } else {
            quadUV(u1, y0, z, tu0, tv1, u0, y0, z, tu1, tv1, u0, y1, z, tu1, tv0, u1, y1, z, tu0, tv0, 0, 0, -1);
        }
    }

    // Igual, para paredes en el plano x=const
    public void addFaceXUV(float u0, float u1, float y0, float y1, float x, int sign,
                           float tu0, float tv0, float tu1, float tv1) {
        if (u1 - u0 < 0.001f || y1 - y0 < 0.001f) return;
        if (sign > 0) {
            quadUV(x, y0, u0, tu1, tv1, x, y1, u0, tu1, tv0, x, y1, u1, tu0, tv0, x, y0, u1, tu0, tv1, 1, 0, 0);
        } else {
            quadUV(x, y0, u0, tu0, tv1, x, y0, u1, tu1, tv1, x, y1, u1, tu1, tv0, x, y1, u0, tu0, tv0, -1, 0, 0);
        }
    }

    // ---- Copas redondas ----

    private final float[] bp = new float[12];
    private final float[] bn = new float[12];

    // Cara de 3 o 4 puntos con normales suaves de elipsoide; ordena los puntos para que mire hacia afuera
    private void blobFace(int n, float cx, float cy, float cz, float rx, float ry, float rz,
                          float r, float g, float b) {
        float ux = bp[3] - bp[0], uy = bp[4] - bp[1], uz = bp[5] - bp[2];
        float vx = bp[6] - bp[3], vy = bp[7] - bp[4], vz = bp[8] - bp[5];
        float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        float mx = 0f, my = 0f, mz = 0f;
        for (int i = 0; i < n; i++) {
            mx += bp[i * 3];
            my += bp[i * 3 + 1];
            mz += bp[i * 3 + 2];
        }
        boolean flip = nx * (mx / n - cx) + ny * (my / n - cy) + nz * (mz / n - cz) < 0f;
        if (vCount + n > MAX_VERTS) return;
        if (iCount + (n == 4 ? 6 : 3) > idx.length) {
            idx = Arrays.copyOf(idx, idx.length * 2);
        }
        int base = vCount;
        for (int k = 0; k < n; k++) {
            int i = flip ? n - 1 - k : k;
            float px = bp[i * 3], py = bp[i * 3 + 1], pz = bp[i * 3 + 2];
            float qx = (px - cx) / (rx * rx), qy = (py - cy) / (ry * ry), qz = (pz - cz) / (rz * rz);
            float l = (float) Math.sqrt(qx * qx + qy * qy + qz * qz);
            if (l < 1e-6f) l = 1f;
            vertex(px, py, pz, qx / l, qy / l, qz / l, r, g, b);
        }
        idx[iCount++] = (short) base;
        idx[iCount++] = (short) (base + 1);
        idx[iCount++] = (short) (base + 2);
        if (n == 4) {
            idx[iCount++] = (short) base;
            idx[iCount++] = (short) (base + 2);
            idx[iCount++] = (short) (base + 3);
        }
    }

    private void setP(int slot, float x, float y, float z) {
        bp[slot * 3] = x;
        bp[slot * 3 + 1] = y;
        bp[slot * 3 + 2] = z;
    }

    // Elipsoide de pocos lados con sombreado suave (copa de árbol, arbusto). jitter deforma un poco
    public void addBlob(float cx, float cy, float cz, float rx, float ry, float rz,
                        int seg, int rings, float jitter, Random rnd, float r, float g, float b) {
        int nr = rings - 1;
        float[] px = new float[nr * seg], py = new float[nr * seg], pz = new float[nr * seg];
        for (int k = 1; k <= nr; k++) {
            double lat = -Math.PI / 2 + Math.PI * k / rings;
            float cl = (float) Math.cos(lat), sl = (float) Math.sin(lat);
            for (int i = 0; i < seg; i++) {
                double th = 2.0 * Math.PI * i / seg;
                float j = 1f + jitter * (rnd.nextFloat() * 2f - 1f);
                int id = (k - 1) * seg + i;
                px[id] = cx + rx * cl * (float) Math.cos(th) * j;
                py[id] = cy + ry * sl * j;
                pz[id] = cz + rz * cl * (float) Math.sin(th) * j;
            }
        }
        for (int k = 0; k < nr - 1; k++) {
            for (int i = 0; i < seg; i++) {
                int i2 = (i + 1) % seg;
                int a = k * seg + i, bb = k * seg + i2, c = (k + 1) * seg + i2, d = (k + 1) * seg + i;
                setP(0, px[a], py[a], pz[a]);
                setP(1, px[bb], py[bb], pz[bb]);
                setP(2, px[c], py[c], pz[c]);
                setP(3, px[d], py[d], pz[d]);
                blobFace(4, cx, cy, cz, rx, ry, rz, r, g, b);
            }
        }
        for (int i = 0; i < seg; i++) {
            int i2 = (i + 1) % seg;
            setP(0, cx, cy - ry, cz);
            setP(1, px[i], py[i], pz[i]);
            setP(2, px[i2], py[i2], pz[i2]);
            blobFace(3, cx, cy, cz, rx, ry, rz, r, g, b);
            int o = (nr - 1) * seg;
            setP(0, cx, cy + ry, cz);
            setP(1, px[o + i], py[o + i], pz[o + i]);
            setP(2, px[o + i2], py[o + i2], pz[o + i2]);
            blobFace(3, cx, cy, cz, rx, ry, rz, r, g, b);
        }
    }

    // Piso con textura que corre en un solo sentido (calles). Si uAlongX, u crece con x (de uA a uB) y v con z
    // (de vA a vB); si no, u crece con z y v con x
    public void addTopQuadMap(float x0, float z0, float x1, float z1, float y,
                              float uA, float uB, float vA, float vB, boolean uAlongX) {
        if (x1 - x0 < 0.001f || z1 - z0 < 0.001f) return;
        if (uAlongX) {
            quadUV(x0, y, z0, uA, vA, x0, y, z1, uA, vB, x1, y, z1, uB, vB, x1, y, z0, uB, vA, 0, 1, 0);
        } else {
            quadUV(x0, y, z0, uA, vA, x0, y, z1, uB, vA, x1, y, z1, uB, vB, x1, y, z0, uA, vB, 0, 1, 0);
        }
    }

    // Tapa de arriba con un rectángulo de textura (cajones)
    public void addTopQuadRect(float x0, float z0, float x1, float z1, float y,
                               float tu0, float tv0, float tu1, float tv1) {
        if (x1 - x0 < 0.001f || z1 - z0 < 0.001f) return;
        quadUV(x0, y, z0, tu0, tv0, x0, y, z1, tu0, tv1, x1, y, z1, tu1, tv1, x1, y, z0, tu1, tv0, 0, 1, 0);
    }
}
