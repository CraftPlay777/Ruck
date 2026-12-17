package com.craftplay777.ruck;

import java.util.Arrays;
import java.util.Random;

// Rechaña (beta): ciudad por chunks de 100x100 m, generada por código.
//
// Mapa (x de oeste a este, z de norte a sur):
//   columnas 0-5   Centro: edificios de varios pisos con locales
//   columna 6      Avenida doble con cantero central
//   columnas 7-12  Barrio: casas bajas con frente y jardín
// Cada chunk se genera solo cuando el jugador se acerca y se libera al alejarse.
public class CityWorld {
    public static final float ROAD = 8f;
    public static final float BLOCK = 92f;
    public static final float SIDEWALK = 3f;
    public static final float AVE_HALF = 16f;
    public static final float CURB = 0.15f;

    public static final int COLS = 13;
    public static final int ROWS = 9;
    public static final int AVENUE_COL = 6;

    public static final float MIN_X = -616f, MAX_X = 616f;
    public static final float MIN_Z = -400f, MAX_Z = 408f;

    public static final float FOG_START = 60f, FOG_END = 140f;
    public static final float LOAD_R = 200f, UNLOAD_R = 280f;

    private static final int SIDE_S = 0, SIDE_N = 1, SIDE_W = 2, SIDE_E = 3;
    private static final float FLOOR_H = 3.2f, SHOP_H = 4.2f;

    // Paleta
    private static final float[][] FACADE = {
            {0.93f, 0.88f, 0.72f}, {0.86f, 0.64f, 0.54f}, {0.72f, 0.82f, 0.88f},
            {0.90f, 0.78f, 0.55f}, {0.78f, 0.86f, 0.72f}, {0.92f, 0.74f, 0.78f},
            {0.88f, 0.88f, 0.86f}, {0.80f, 0.74f, 0.86f}};
    private static final float[][] SHOP = {
            {0.75f, 0.20f, 0.18f}, {0.20f, 0.40f, 0.65f}, {0.15f, 0.50f, 0.35f},
            {0.85f, 0.65f, 0.15f}, {0.35f, 0.35f, 0.38f}};
    private static final float[][] ROOF = {
            {0.60f, 0.28f, 0.20f}, {0.50f, 0.52f, 0.56f}, {0.42f, 0.30f, 0.25f},
            {0.30f, 0.38f, 0.35f}};
    private static final float[] ASPHALT = {0.22f, 0.22f, 0.24f};
    private static final float[] LINE = {0.92f, 0.92f, 0.85f};
    private static final float[] SIDEWALK_C = {0.64f, 0.63f, 0.60f};
    private static final float[] CURB_C = {0.74f, 0.74f, 0.72f};
    private static final float[] PATIO = {0.50f, 0.50f, 0.48f};
    private static final float[] GRASS = {0.34f, 0.56f, 0.26f};
    private static final float[] GLASS = {0.28f, 0.40f, 0.52f};
    private static final float[] SHOPGLASS = {0.20f, 0.30f, 0.36f};
    private static final float[] WALL = {0.82f, 0.80f, 0.74f};
    private static final float[] TRUNK = {0.35f, 0.24f, 0.15f};
    private static final float[] POLE = {0.25f, 0.26f, 0.28f};
    private static final float[] LAMP = {0.98f, 0.95f, 0.75f};
    private static final float[] FENCE = {0.85f, 0.83f, 0.76f};
    private static final float[] TMP = new float[3];

    public static class Chunk {
        public Mesh mesh;
        public float[] col;          // colisiones: minX, minZ, maxX, maxZ por rectángulo
        public int colCount;
        public float x0, x1, z0, z1;
        public float cx, cy, cz, radius;
    }

    private final Chunk[][] chunks = new Chunk[COLS][ROWS];

    // Estado compartido de la generación (se usa solo desde el hilo de OpenGL)
    private static final MeshBuilder B = new MeshBuilder();
    private static float[] colBuf = new float[2048];
    private static int colN;
    private static float rx0, rx1, rz0, rz1;       // resultado de mapRect
    private static float ix0, ix1, iz0, iz1;       // interior de la manzana
    private static final float[] LW = new float[40];
    private static final int[] FL = new int[40];

    // ---------- Geometría de la grilla ----------

    public static float colX0(int c) {
        if (c < AVENUE_COL) return MIN_X + c * 100f;
        if (c == AVENUE_COL) return -AVE_HALF;
        return AVE_HALF + (c - 7) * 100f;
    }

    public static float colX1(int c) {
        return c == AVENUE_COL ? AVE_HALF : colX0(c) + 100f;
    }

    public static float rowZ0(int r) {
        return MIN_Z + r * 100f;
    }

    public static float rowZ1(int r) {
        return r == ROWS - 1 ? MAX_Z : rowZ0(r) + 100f;
    }

    public static int colAt(float x) {
        if (x < -AVE_HALF) {
            int c = (int) ((x - MIN_X) / 100f);
            return c < 0 ? 0 : (c > 5 ? 5 : c);
        }
        if (x <= AVE_HALF) return AVENUE_COL;
        int c = 7 + (int) ((x - AVE_HALF) / 100f);
        return c > COLS - 1 ? COLS - 1 : c;
    }

    public static int rowAt(float z) {
        int r = (int) Math.floor((z - MIN_Z) / 100f);
        return r < 0 ? 0 : (r > ROWS - 1 ? ROWS - 1 : r);
    }

    // Altura del piso: 0 en la calle, CURB sobre vereda, jardines y cantero
    public static float groundY(float x, float z) {
        int c = colAt(x), r = rowAt(z);
        if (r == ROWS - 1) return 0f;
        if (z < rowZ0(r) + ROAD) return 0f;
        if (c == AVENUE_COL) return (x > -4f && x < 4f) ? CURB : 0f;
        float x0 = colX0(c);
        if (c < AVENUE_COL) return x >= x0 + ROAD ? CURB : 0f;
        return x <= x0 + BLOCK ? CURB : 0f;
    }

    // ---------- Carga y descarga ----------

    private static float dist2(int c, int r, float px, float pz) {
        float dx = Math.max(Math.max(colX0(c) - px, 0f), px - colX1(c));
        float dz = Math.max(Math.max(rowZ0(r) - pz, 0f), pz - rowZ1(r));
        return dx * dx + dz * dz;
    }

    // Función 1: descarga los chunks lejanos y genera como máximo uno cercano por cuadro
    public void update(float px, float pz) {
        float best = LOAD_R * LOAD_R;
        int bc = -1, br = -1;
        for (int c = 0; c < COLS; c++) {
            for (int r = 0; r < ROWS; r++) {
                float d2 = dist2(c, r, px, pz);
                Chunk ch = chunks[c][r];
                if (ch != null) {
                    if (d2 > UNLOAD_R * UNLOAD_R) {
                        ch.mesh.release();
                        chunks[c][r] = null;
                    }
                } else if (d2 <= best) {
                    best = d2;
                    bc = c;
                    br = r;
                }
            }
        }
        if (bc >= 0) chunks[bc][br] = generate(bc, br);
    }

    // Carga de golpe todo lo que esté dentro del radio (al iniciar)
    public void preload(float px, float pz, float radius) {
        for (int c = 0; c < COLS; c++) {
            for (int r = 0; r < ROWS; r++) {
                if (chunks[c][r] == null && dist2(c, r, px, pz) <= radius * radius) {
                    chunks[c][r] = generate(c, r);
                }
            }
        }
    }

    public int loadedCount() {
        int n = 0;
        for (int c = 0; c < COLS; c++) {
            for (int r = 0; r < ROWS; r++) {
                if (chunks[c][r] != null) n++;
            }
        }
        return n;
    }

    // Función 2: dibuja solo los chunks cercanos y dentro del campo de visión
    public int draw(ShaderProgram sh, Frustum fr, float camX, float camZ) {
        int drawn = 0;
        float maxD2 = FOG_END * FOG_END;
        for (int c = 0; c < COLS; c++) {
            for (int r = 0; r < ROWS; r++) {
                Chunk ch = chunks[c][r];
                if (ch == null) continue;
                float dx = Math.max(Math.max(ch.x0 - camX, 0f), camX - ch.x1);
                float dz = Math.max(Math.max(ch.z0 - camZ, 0f), camZ - ch.z1);
                if (dx * dx + dz * dz > maxD2) continue;
                if (!fr.sphereVisible(ch.cx, ch.cy, ch.cz, ch.radius)) continue;
                ch.mesh.draw(sh.aPos, sh.aNormal, sh.aColor);
                drawn++;
            }
        }
        return drawn;
    }

    // ---------- Colisiones ----------

    // Función 3: saca al jugador (círculo) de los edificios, cercos y árboles
    public void collide(Player p, float radius) {
        int c0 = colAt(p.x), r0 = rowAt(p.z);
        for (int pass = 0; pass < 2; pass++) {
            for (int c = Math.max(0, c0 - 1); c <= Math.min(COLS - 1, c0 + 1); c++) {
                for (int r = Math.max(0, r0 - 1); r <= Math.min(ROWS - 1, r0 + 1); r++) {
                    Chunk ch = chunks[c][r];
                    if (ch == null) continue;
                    float[] a = ch.col;
                    for (int i = 0; i < ch.colCount; i++) {
                        resolve(p, a[i * 4], a[i * 4 + 1], a[i * 4 + 2], a[i * 4 + 3], radius);
                    }
                }
            }
        }
    }

    private static void resolve(Player p, float minx, float minz, float maxx, float maxz, float radius) {
        float cx = p.x < minx ? minx : (p.x > maxx ? maxx : p.x);
        float cz = p.z < minz ? minz : (p.z > maxz ? maxz : p.z);
        float dx = p.x - cx, dz = p.z - cz;
        float d2 = dx * dx + dz * dz;
        if (d2 >= radius * radius) return;
        if (d2 > 1e-8f) {
            float d = (float) Math.sqrt(d2);
            float k = (radius - d) / d;
            p.x += dx * k;
            p.z += dz * k;
        } else {
            // el centro quedó dentro del rectángulo: salir por el lado más cercano
            float l = p.x - minx, rr = maxx - p.x, t = p.z - minz, b = maxz - p.z;
            float m = Math.min(Math.min(l, rr), Math.min(t, b));
            if (m == l) p.x = minx - radius;
            else if (m == rr) p.x = maxx + radius;
            else if (m == t) p.z = minz - radius;
            else p.z = maxz + radius;
        }
    }

    // Para la cámara: ¿hay algo sólido en este punto?
    public boolean isBlocked(float x, float z, float margin) {
        int c0 = colAt(x), r0 = rowAt(z);
        for (int c = Math.max(0, c0 - 1); c <= Math.min(COLS - 1, c0 + 1); c++) {
            for (int r = Math.max(0, r0 - 1); r <= Math.min(ROWS - 1, r0 + 1); r++) {
                Chunk ch = chunks[c][r];
                if (ch == null) continue;
                float[] a = ch.col;
                for (int i = 0; i < ch.colCount; i++) {
                    if (x > a[i * 4] - margin && x < a[i * 4 + 2] + margin
                            && z > a[i * 4 + 1] - margin && z < a[i * 4 + 3] + margin) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    // ---------- Generación de un chunk ----------

    private Chunk generate(int c, int r) {
        float x0 = colX0(c), x1 = colX1(c), z0 = rowZ0(r), z1 = rowZ1(r);
        B.reset();
        colN = 0;
        Random rnd = new Random(7000L + c * 131L + r * 977L);

        if (c == AVENUE_COL) buildAvenue(x0, x1, z0, z1, r, rnd);
        else buildCell(c, r, x0, x1, z0, z1, rnd);
        buildBoundary(c, r, x0, x1, z0, z1);

        Chunk ch = new Chunk();
        ch.mesh = new Mesh(B);
        ch.col = Arrays.copyOf(colBuf, colN * 4);
        ch.colCount = colN;
        ch.x0 = x0;
        ch.x1 = x1;
        ch.z0 = z0;
        ch.z1 = z1;
        ch.cx = (x0 + x1) * 0.5f;
        ch.cz = (z0 + z1) * 0.5f;
        ch.cy = 8f;
        float hx = (x1 - x0) * 0.5f, hz = (z1 - z0) * 0.5f;
        ch.radius = (float) Math.sqrt(hx * hx + hz * hz + 20f * 20f) + 4f;
        return ch;
    }

    private static void addCol(float x0, float z0, float x1, float z1) {
        if (colN * 4 + 4 > colBuf.length) colBuf = Arrays.copyOf(colBuf, colBuf.length * 2);
        int o = colN * 4;
        colBuf[o] = x0;
        colBuf[o + 1] = z0;
        colBuf[o + 2] = x1;
        colBuf[o + 3] = z1;
        colN++;
    }

    // Una cuadra con su calle (la calle este-oeste va al sur-bajo de la celda, la norte-sur al costado exterior)
    private void buildCell(int c, int r, float x0, float x1, float z0, float z1, Random rnd) {
        boolean city = c < AVENUE_COL;
        float lineA = city ? x0 + ROAD : x0;
        float lineB = city ? x1 : x1 - ROAD;
        roadAlongX(x0, x1, z0, ROAD, lineA, lineB);
        if (r == ROWS - 1) return;

        float bz0 = z0 + ROAD, bz1 = z1;
        float bx0, bx1, roadX;
        if (city) {
            bx0 = x0 + ROAD;
            bx1 = x1;
            roadX = x0;
        } else {
            bx0 = x0;
            bx1 = x0 + BLOCK;
            roadX = x0 + BLOCK;
        }
        roadAlongZ(roadX, ROAD, bz0, bz1);
        buildBlock(bx0, bx1, bz0, bz1, city, rnd);
    }

    // Calle con eje en X: asfalto y línea central discontinua
    private static void roadAlongX(float xa, float xb, float z0, float w, float lineA, float lineB) {
        float zc = z0 + w * 0.5f, h = 0.08f;
        B.addTopQuad(xa, z0, xb, zc - h, 0f, ASPHALT[0], ASPHALT[1], ASPHALT[2]);
        B.addTopQuad(xa, zc + h, xb, z0 + w, 0f, ASPHALT[0], ASPHALT[1], ASPHALT[2]);
        if (lineA > xa) B.addTopQuad(xa, zc - h, lineA, zc + h, 0f, ASPHALT[0], ASPHALT[1], ASPHALT[2]);
        if (lineB < xb) B.addTopQuad(lineB, zc - h, xb, zc + h, 0f, ASPHALT[0], ASPHALT[1], ASPHALT[2]);
        boolean dash = true;
        for (float x = lineA; x < lineB - 0.01f; x += 3f) {
            float xe = Math.min(x + 3f, lineB);
            float[] col = dash ? LINE : ASPHALT;
            B.addTopQuad(x, zc - h, xe, zc + h, 0f, col[0], col[1], col[2]);
            dash = !dash;
        }
    }

    // Calle con eje en Z
    private static void roadAlongZ(float x0, float w, float za, float zb) {
        float xc = x0 + w * 0.5f, h = 0.08f;
        B.addTopQuad(x0, za, xc - h, zb, 0f, ASPHALT[0], ASPHALT[1], ASPHALT[2]);
        B.addTopQuad(xc + h, za, x0 + w, zb, 0f, ASPHALT[0], ASPHALT[1], ASPHALT[2]);
        boolean dash = true;
        for (float z = za; z < zb - 0.01f; z += 3f) {
            float ze = Math.min(z + 3f, zb);
            float[] col = dash ? LINE : ASPHALT;
            B.addTopQuad(xc - h, z, xc + h, ze, 0f, col[0], col[1], col[2]);
            dash = !dash;
        }
    }

    private void buildAvenue(float x0, float x1, float z0, float z1, int r, Random rnd) {
        // cruce con la calle este-oeste
        B.addTopQuad(x0, z0, x1, z0 + ROAD, 0f, ASPHALT[0], ASPHALT[1], ASPHALT[2]);
        if (r == ROWS - 1) return;

        float za = z0 + ROAD, zb = z1;
        roadAlongZ(-16f, 12f, za, zb);
        roadAlongZ(4f, 12f, za, zb);

        // cantero central
        float y = CURB;
        B.addTopQuad(-4f, za, 4f, zb, y, GRASS[0], GRASS[1], GRASS[2]);
        B.addFaceX(za, zb, 0f, y, -4f, -1, CURB_C[0], CURB_C[1], CURB_C[2]);
        B.addFaceX(za, zb, 0f, y, 4f, 1, CURB_C[0], CURB_C[1], CURB_C[2]);
        B.addFaceZ(-4f, 4f, 0f, y, za, -1, CURB_C[0], CURB_C[1], CURB_C[2]);
        B.addFaceZ(-4f, 4f, 0f, y, zb, 1, CURB_C[0], CURB_C[1], CURB_C[2]);

        for (float z = za + 7f; z < zb - 3f; z += 14f) tree(0f, z, rnd);
        int i = 0;
        for (float z = za + 14f; z < zb - 3f; z += 28f) {
            lamp(i % 2 == 0 ? -2.4f : 2.4f, z);
            i++;
        }
    }

    // Muro perimetral del mapa
    private static void buildBoundary(int c, int r, float x0, float x1, float z0, float z1) {
        float t = 3f, h = 3.5f;
        float ex0 = c == 0 ? x0 - t : x0;
        float ex1 = c == COLS - 1 ? x1 + t : x1;
        if (c == 0) B.addBox(x0 - t, 0f, z0, x0, h, z1, WALL[0], WALL[1], WALL[2]);
        if (c == COLS - 1) B.addBox(x1, 0f, z0, x1 + t, h, z1, WALL[0], WALL[1], WALL[2]);
        if (r == 0) B.addBox(ex0, 0f, z0 - t, ex1, h, z0, WALL[0], WALL[1], WALL[2]);
        if (r == ROWS - 1) B.addBox(ex0, 0f, z1, ex1, h, z1 + t, WALL[0], WALL[1], WALL[2]);
    }

    // ---------- Manzana ----------

    private void buildBlock(float bx0, float bx1, float bz0, float bz1, boolean city, Random rnd) {
        float s = SIDEWALK, y = CURB;
        B.addTopQuad(bx0, bz0, bx1, bz0 + s, y, SIDEWALK_C[0], SIDEWALK_C[1], SIDEWALK_C[2]);
        B.addTopQuad(bx0, bz1 - s, bx1, bz1, y, SIDEWALK_C[0], SIDEWALK_C[1], SIDEWALK_C[2]);
        B.addTopQuad(bx0, bz0 + s, bx0 + s, bz1 - s, y, SIDEWALK_C[0], SIDEWALK_C[1], SIDEWALK_C[2]);
        B.addTopQuad(bx1 - s, bz0 + s, bx1, bz1 - s, y, SIDEWALK_C[0], SIDEWALK_C[1], SIDEWALK_C[2]);
        float[] in = city ? PATIO : GRASS;
        B.addTopQuad(bx0 + s, bz0 + s, bx1 - s, bz1 - s, y, in[0], in[1], in[2]);

        // cordones
        B.addFaceZ(bx0, bx1, 0f, y, bz0, -1, CURB_C[0], CURB_C[1], CURB_C[2]);
        B.addFaceZ(bx0, bx1, 0f, y, bz1, 1, CURB_C[0], CURB_C[1], CURB_C[2]);
        B.addFaceX(bz0, bz1, 0f, y, bx0, -1, CURB_C[0], CURB_C[1], CURB_C[2]);
        B.addFaceX(bz0, bz1, 0f, y, bx1, 1, CURB_C[0], CURB_C[1], CURB_C[2]);

        ix0 = bx0 + s;
        ix1 = bx1 - s;
        iz0 = bz0 + s;
        iz1 = bz1 - s;
        float d = city ? 22f : 26f;
        stripLots(SIDE_S, ix0, ix1, d, city, rnd);
        stripLots(SIDE_N, ix0, ix1, d, city, rnd);
        stripLots(SIDE_W, iz0 + d, iz1 - d, d, city, rnd);
        stripLots(SIDE_E, iz0 + d, iz1 - d, d, city, rnd);

        sidewalkTrees(bx0, bx1, bz0, bz1, city ? 14f : 17f, rnd);
    }

    // Convierte coordenadas de lote (u a lo largo de la calle, v hacia adentro) al mundo
    private static void mapRect(int side, float u0, float u1, float v0, float v1) {
        switch (side) {
            case SIDE_S:
                rx0 = u0; rx1 = u1; rz0 = iz0 + v0; rz1 = iz0 + v1;
                break;
            case SIDE_N:
                rx0 = u0; rx1 = u1; rz0 = iz1 - v1; rz1 = iz1 - v0;
                break;
            case SIDE_W:
                rz0 = u0; rz1 = u1; rx0 = ix0 + v0; rx1 = ix0 + v1;
                break;
            default:
                rz0 = u0; rz1 = u1; rx0 = ix1 - v1; rx1 = ix1 - v0;
                break;
        }
    }

    private static int splitLots(float len, float target, Random rnd) {
        int n = Math.max(1, Math.round(len / target));
        if (n > 32) n = 32;
        float sum = 0f;
        for (int i = 0; i < n; i++) {
            LW[i] = 0.75f + rnd.nextFloat() * 0.5f;
            sum += LW[i];
        }
        for (int i = 0; i < n; i++) LW[i] = LW[i] / sum * len;
        return n;
    }

    private static float topOf(int floors) {
        return CURB + SHOP_H + (floors - 1) * FLOOR_H;
    }

    // Función 4: llena un lado de la manzana con edificios (centro) o casas (barrio)
    private void stripLots(int side, float uA, float uB, float d, boolean city, Random rnd) {
        int n = splitLots(uB - uA, city ? 12f : 13f, rnd);
        for (int i = 0; i < n; i++) FL[i] = 2 + rnd.nextInt(7);
        float u = uA;
        for (int i = 0; i < n; i++) {
            float u0 = u, u1 = u + LW[i];
            u = u1;
            if (city) {
                mapRect(side, u0, u1, 0f, d);
                float hLow = i > 0 ? topOf(FL[i - 1]) : 0f;
                float hHigh = i < n - 1 ? topOf(FL[i + 1]) : 0f;
                float x0 = rx0, x1 = rx1, z0 = rz0, z1 = rz1;
                cityBuilding(side, x0, x1, z0, z1, FL[i], hLow, hHigh, rnd);
                addCol(x0, z0, x1, z1);
            } else {
                barrioHouse(side, u0, u1, rnd);
            }
        }
    }

    // ---------- Fachadas ----------

    private static float[] dark(float[] c, float f) {
        TMP[0] = c[0] * f;
        TMP[1] = c[1] * f;
        TMP[2] = c[2] * f;
        return TMP;
    }

    private static void wallRect(boolean faceZ, float k, int sign, float u0, float u1,
                                 float y0, float y1, float[] c) {
        if (faceZ) B.addFaceZ(u0, u1, y0, y1, k, sign, c[0], c[1], c[2]);
        else B.addFaceX(u0, u1, y0, y1, k, sign, c[0], c[1], c[2]);
    }

    // Un piso de fachada armado con rectángulos que no se superponen (sin ventanas "pegadas")
    private static void facadeFloor(boolean faceZ, float k, int sign, float u0, float u1,
                                    float yb, float fh, float sill, float wh, int n, float wwMax,
                                    float[] wall, float[] glass) {
        float ys = yb + sill, ye = ys + wh, yt = yb + fh;
        wallRect(faceZ, k, sign, u0, u1, yb, ys, wall);
        wallRect(faceZ, k, sign, u0, u1, ye, yt, wall);
        float p = (u1 - u0) / n;
        float ww = Math.min(wwMax, p * 0.7f);
        float prev = u0;
        for (int i = 0; i < n; i++) {
            float ws = u0 + i * p + (p - ww) * 0.5f;
            float we = ws + ww;
            wallRect(faceZ, k, sign, prev, ws, ys, ye, wall);
            wallRect(faceZ, k, sign, ws, we, ys, ye, glass);
            prev = we;
        }
        wallRect(faceZ, k, sign, prev, u1, ys, ye, wall);
    }

    // Fachada del lado "side" de una caja (S mira a -Z, N a +Z, W a -X, E a +X)
    private static void facadeBand(int side, float x0, float x1, float z0, float z1,
                                   float yb, float fh, float sill, float wh, int n, float wwMax,
                                   float[] wall, float[] glass) {
        boolean faceZ = side < 2;
        float k = side == SIDE_S ? z0 : (side == SIDE_N ? z1 : (side == SIDE_W ? x0 : x1));
        int sign = (side & 1) == 0 ? -1 : 1;
        facadeFloor(faceZ, k, sign, faceZ ? x0 : z0, faceZ ? x1 : z1,
                yb, fh, sill, wh, n, wwMax, wall, glass);
    }

    // Cara lisa: 0 = -Z, 1 = +Z, 2 = -X, 3 = +X
    private static void plainFace(int face, float x0, float x1, float z0, float z1,
                                  float y0, float y1, float[] c) {
        if (y1 - y0 < 0.001f) return;
        switch (face) {
            case 0: B.addFaceZ(x0, x1, y0, y1, z0, -1, c[0], c[1], c[2]); break;
            case 1: B.addFaceZ(x0, x1, y0, y1, z1, 1, c[0], c[1], c[2]); break;
            case 2: B.addFaceX(z0, z1, y0, y1, x0, -1, c[0], c[1], c[2]); break;
            default: B.addFaceX(z0, z1, y0, y1, x1, 1, c[0], c[1], c[2]); break;
        }
    }

    // Edificio del centro: local con toldo en planta baja y pisos con ventanas
    private void cityBuilding(int side, float x0, float x1, float z0, float z1, int floors,
                              float hLow, float hHigh, Random rnd) {
        float y0 = CURB;
        float top = topOf(floors);
        float[] wall = FACADE[rnd.nextInt(FACADE.length)];
        float[] shop = SHOP[rnd.nextInt(SHOP.length)];
        boolean faceZ = side < 2;
        float u0 = faceZ ? x0 : z0, u1 = faceZ ? x1 : z1;
        float len = u1 - u0;

        facadeBand(side, x0, x1, z0, z1, y0, SHOP_H, 0.5f, 2.8f, Math.max(1, (int) (len / 5f)),
                3.8f, shop, SHOPGLASS);
        int n = Math.max(2, (int) (len / 3.2f));
        for (int f = 1; f < floors; f++) {
            facadeBand(side, x0, x1, z0, z1, y0 + SHOP_H + (f - 1) * FLOOR_H, FLOOR_H, 0.9f, 1.5f,
                    n, 1.4f, wall, GLASS);
        }

        // toldo sobre la vereda
        float k = side == SIDE_S ? z0 : (side == SIDE_N ? z1 : (side == SIDE_W ? x0 : x1));
        int sign = (side & 1) == 0 ? -1 : 1;
        float o0 = sign < 0 ? k - 1.3f : k, o1 = sign < 0 ? k : k + 1.3f;
        float ay0 = y0 + 3.3f, ay1 = ay0 + 0.25f;
        if (faceZ) B.addBox(u0, ay0, o0, u1, ay1, o1, shop[0], shop[1], shop[2]);
        else B.addBox(o0, ay0, u0, o1, ay1, u1, shop[0], shop[1], shop[2]);

        // fondo, medianeras y techo
        plainFace(side ^ 1, x0, x1, z0, z1, y0, top, dark(wall, 0.88f));
        int lowFace = side < 2 ? 2 : 0, highFace = side < 2 ? 3 : 1;
        if (top > hLow) plainFace(lowFace, x0, x1, z0, z1, Math.max(y0, hLow), top, dark(wall, 0.80f));
        if (top > hHigh) plainFace(highFace, x0, x1, z0, z1, Math.max(y0, hHigh), top, dark(wall, 0.80f));
        B.addTopQuad(x0, z0, x1, z1, top, 0.40f, 0.40f, 0.42f);
    }

    // Casa de barrio: frente con cerco y portón, techo a cuatro aguas, jardín
    private void barrioHouse(int side, float u0, float u1, Random rnd) {
        float[] wall = FACADE[rnd.nextInt(FACADE.length)];
        float[] roof = ROOF[rnd.nextInt(ROOF.length)];
        float m = 1.6f, sb = 3.5f, hd = 11f, hh = 3.0f;
        float y0 = CURB, yt = CURB + hh;

        mapRect(side, u0 + m, u1 - m, sb, sb + hd);
        float x0 = rx0, x1 = rx1, z0 = rz0, z1 = rz1;
        boolean faceZ = side < 2;
        float len = faceZ ? x1 - x0 : z1 - z0;
        facadeBand(side, x0, x1, z0, z1, y0, hh, 0.9f, 1.3f, Math.max(2, (int) (len / 3.2f)),
                1.3f, wall, GLASS);
        plainFace(side ^ 1, x0, x1, z0, z1, y0, yt, dark(wall, 0.88f));
        int lowFace = side < 2 ? 2 : 0, highFace = side < 2 ? 3 : 1;
        plainFace(lowFace, x0, x1, z0, z1, y0, yt, dark(wall, 0.80f));
        plainFace(highFace, x0, x1, z0, z1, y0, yt, dark(wall, 0.80f));

        float bhx = (x1 - x0) * 0.5f + 0.4f, bhz = (z1 - z0) * 0.5f + 0.4f;
        float thx = Math.max(0.3f, bhx - 3.0f), thz = Math.max(0.3f, bhz - 3.0f);
        B.addFrustumAt((x0 + x1) * 0.5f, (z0 + z1) * 0.5f, yt, bhx, bhz, yt + 1.6f, thx, thz,
                roof[0], roof[1], roof[2]);
        addCol(x0, z0, x1, z1);

        // cerco bajo con portón en el medio
        float mid = (u0 + u1) * 0.5f;
        mapRect(side, u0 + 0.1f, mid - 1.2f, 0.1f, 0.3f);
        B.addBox(rx0, y0, rz0, rx1, y0 + 1.1f, rz1, FENCE[0], FENCE[1], FENCE[2]);
        addCol(rx0, rz0, rx1, rz1);
        mapRect(side, mid + 1.2f, u1 - 0.1f, 0.1f, 0.3f);
        B.addBox(rx0, y0, rz0, rx1, y0 + 1.1f, rz1, FENCE[0], FENCE[1], FENCE[2]);
        addCol(rx0, rz0, rx1, rz1);

        // un árbol en el jardín de algunas casas
        if (rnd.nextInt(3) == 0) {
            float uu = u0 + (u1 - u0) * 0.2f;
            mapRect(side, uu, uu, 2.0f, 2.0f);
            tree(rx0, rz0, rnd);
        }
    }

    // ---------- Vegetación y mobiliario ----------

    private void sidewalkTrees(float bx0, float bx1, float bz0, float bz1, float spacing, Random rnd) {
        float t = 1.2f;
        for (float x = bx0 + 9f; x < bx1 - 8f; x += spacing) {
            if (rnd.nextInt(4) != 0) tree(x, bz0 + t, rnd);
            if (rnd.nextInt(4) != 0) tree(x, bz1 - t, rnd);
        }
        for (float z = bz0 + 9f; z < bz1 - 8f; z += spacing) {
            if (rnd.nextInt(4) != 0) tree(bx0 + t, z, rnd);
            if (rnd.nextInt(4) != 0) tree(bx1 - t, z, rnd);
        }
    }

    private static void tree(float x, float z, Random rnd) {
        float s = 0.9f + rnd.nextFloat() * 0.4f;
        float g = rnd.nextFloat() * 0.12f;
        B.addBox(x - 0.18f, CURB, z - 0.18f, x + 0.18f, CURB + 2.3f, z + 0.18f,
                TRUNK[0], TRUNK[1], TRUNK[2]);
        B.addFrustumAt(x, z, CURB + 2.0f, 1.4f * s, 1.4f * s, CURB + 4.2f, 1.0f * s, 1.0f * s,
                0.20f + g, 0.50f + g, 0.20f);
        B.addFrustumAt(x, z, CURB + 4.2f, 1.0f * s, 1.0f * s, CURB + 5.4f, 0.3f * s, 0.3f * s,
                0.22f + g, 0.55f + g, 0.22f);
        addCol(x - 0.25f, z - 0.25f, x + 0.25f, z + 0.25f);
    }

    private static void lamp(float x, float z) {
        B.addBox(x - 0.07f, CURB, z - 0.07f, x + 0.07f, 7.0f, z + 0.07f, POLE[0], POLE[1], POLE[2]);
        B.addBox(x - 0.30f, 6.8f, z - 0.15f, x + 0.30f, 7.05f, z + 0.15f, LAMP[0], LAMP[1], LAMP[2]);
        addCol(x - 0.12f, z - 0.12f, x + 0.12f, z + 0.12f);
    }
}
