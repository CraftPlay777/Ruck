package com.craftplay777.ruck;

import android.opengl.GLES20;

import java.util.Arrays;
import java.util.Random;

// Rechaña (beta 0.4): ciudad por chunks de 100x100 m, generada por código.
//
// Mapa (x de oeste a este, z de norte a sur):
//   columnas 0-5   Centro: calles de asfalto, edificios con locales, plaza, iglesia y parque
//   columna 6      Avenida doble con cantero central
//   columnas 7-12  Barrio: calles de tierra con cunetas, casas de ladrillo y chapa,
//                  lagunas, plaza, parque, canchas, estadio y kioscos
// Cada chunk se genera solo cuando el jugador se acerca y se libera al alejarse.
public class CityWorld {
    public static final float ROAD = 8f;
    public static final float BLOCK = 92f;
    public static final float SIDEWALK = 3f;      // vereda del centro
    public static final float BAND_B = 4f;        // franja del barrio: cuneta + vereda de tierra
    public static final float TRENCH_W = 1.2f;
    public static final float TRENCH_Y = -0.4f;
    public static final float BARRIO_Y = 0.1f;
    public static final float LAG_Y = -0.25f;
    public static final float AVE_HALF = 16f;
    public static final float CURB = 0.15f;

    public static final int COLS = 13;
    public static final int ROWS = 9;
    public static final int AVENUE_COL = 6;

    public static final float MIN_X = -616f, MAX_X = 616f;
    public static final float MIN_Z = -400f, MAX_Z = 408f;

    public static final float FOG_START = 60f, FOG_END = 140f;
    public static final float LOAD_R = 200f, UNLOAD_R = 280f;

    // Tipos de manzana
    public static final int T_HOUSES = 0, T_PLAZA = 1, T_PARK = 2, T_CANCHA = 3,
            T_STADIUM = 4, T_CHURCH = 5, T_PARKING = 6, T_CONCRETE = 7;

    private static final int SIDE_S = 0, SIDE_N = 1, SIDE_W = 2, SIDE_E = 3;
    private static final int FENCE_WIRE = 0, FENCE_WALL = 1;
    private static final float FLOOR_H = 3.2f, SHOP_H = 4.2f;

    // Materiales: cada uno va en su propia malla dentro del chunk. M_PLAIN usa solo color por vértice
    private static final int M_PLAIN = 0, M_ASFALTO = 1, M_TIERRA = 2, M_CEMENTO = 3, M_LADRILLO = 4,
            M_REVOQUE = 5, M_CHAPA = 6, M_CHAPA_Y = 7, M_PASTO = 8, M_MADERA = 9,
            M_HOJAS_A = 10, M_HOJAS_B = 11, M_TRONCO_A = 12, M_TRONCO_B = 13,
            M_ATLAS = 14, M_ATLAS2 = 15, M_CALLE = 16, M_CALLE_ROTA = 17,
            M_BALDOSA = 18, M_ORNAMENTO = 19, M_ARENA = 20, M_BARRO = 21, M_METAL = 22,
            M_FACHADA_A = 23, M_FACHADA_B = 24, M_FACHADA_C = 25, M_FACHADA_D = 26, M_COUNT = 27;
    // Ventanas, vidrieras, puertas y carteles comparten el atlas A
    private static final int M_VENTANA = 14, M_LOCAL = 14, M_CARTEL = 14;
    private static final float ROAD_TILE = 20f;     // metros de calle que cubre una textura de calle

    // Texturas posibles de cada material (nombres de assets/tex). Si hay varias, cada chunk elige una
    private static final String[][] VAR_NAMES = {
            {""}, {"asfalto"}, {"tierra"}, {"cemento", "cemento2", "cemento3"},
            {"ladrillo", "ladrillo2", "ladrillo3"}, {"revoque"},
            {"chapa", "chapa2", "chapa3", "chapa4", "chapa5", "chapa6"},
            {"chapa", "chapa2", "chapa3", "chapa4", "chapa5", "chapa6"},
            {"pasto", "pasto2", "pasto3"}, {"madera", "madera2", "madera3", "madera4"},
            {"hojas_claras"}, {"hojas_oscuras"}, {"tronco_claro"}, {"tronco_oscuro"},
            {"atlasA"}, {"atlasB"}, {"calle"}, {"calle_rota"},
            {"baldosa1", "baldosa2", "baldosa3", "baldosa4"}, {"ornamento1", "ornamento2", "ornamento3"},
            {"arena1", "arena2", "arena3"}, {"barro1", "barro2"}, {"metal"},
            {"fachada1", "fachada2"}, {"fachada3", "fachada4"}, {"fachada5", "fachada6"}, {"fachada7", "fachada8"}};
    private static final int[][] VAR = buildVar();

    private static int[][] buildVar() {
        int[][] v = new int[VAR_NAMES.length][];
        for (int i = 0; i < VAR_NAMES.length; i++) {
            v[i] = new int[VAR_NAMES[i].length];
            for (int j = 0; j < v[i].length; j++) v[i][j] = Textures.indexOf(VAR_NAMES[i][j]);
        }
        return v;
    }

    // Metros por baldosa (solo 1, 2 o 4 para que las baldosas coincidan entre chunks)
    private static final float[] MAT_SIZE = {1f, 2f, 4f, 4f, 2f, 4f, 2f, 2f, 2f, 2f, 1f, 2f, 2f, 2f, 1f, 1f, 1f, 1f,
            4f, 4f, 4f, 4f, 2f, 1f, 1f, 1f, 1f};
    private static final float[] MAT_SWAP = {0f, 0f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f,
            0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f};
    // 0 = proyección según la cara, 1 = proyección para copas redondas, 2 = coordenadas guardadas en la malla
    private static final float[] MAT_MODE = {0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 1f, 1f, 0f, 0f, 2f, 2f, 2f, 2f,
            0f, 0f, 0f, 0f, 0f, 2f, 2f, 2f, 2f};
    // Cuánto detalle toma de la foto y cuánto su color
    private static final float[] MAT_DETAIL = {0f, 0.85f, 0.80f, 0.80f, 1.0f, 0.90f, 1.0f, 1.0f, 0.90f, 0.90f,
            0.70f, 0.80f, 0.90f, 0.90f, 0f, 0f, 0f, 0f, 0.85f, 0.85f, 0.80f, 0.80f, 0.90f, 0f, 0f, 0f, 0f};
    private static final float[] MAT_REAL = {0f, 0.35f, 0.55f, 0.40f, 0.70f, 0.0f, 0.25f, 0.25f, 0.50f, 0.50f,
            0.65f, 0.60f, 0.85f, 0.85f, 1f, 1f, 1f, 1f, 0.60f, 0.80f, 0.60f, 0.60f, 0.80f, 1f, 1f, 1f, 1f};
    // Color liso de las mallas con UV propias cuando no hay texturas (null = el material usa su color normal)
    private static final float[][] FLAT_C = {
            null, null, null, null, null, null, null, null, null, null, null, null, null, null,
            {0.22f, 0.26f, 0.30f}, {0.45f, 0.40f, 0.35f}, {0.24f, 0.24f, 0.26f}, {0.24f, 0.24f, 0.26f},
            null, null, null, null, null,
            {0.55f, 0.32f, 0.26f}, {0.55f, 0.32f, 0.26f}, {0.55f, 0.32f, 0.26f}, {0.60f, 0.60f, 0.62f}};

    // Paleta
    private static final float[][] FACADE = {
            {0.93f, 0.88f, 0.72f}, {0.86f, 0.64f, 0.54f}, {0.72f, 0.82f, 0.88f},
            {0.90f, 0.78f, 0.55f}, {0.78f, 0.86f, 0.72f}, {0.92f, 0.74f, 0.78f},
            {0.88f, 0.88f, 0.86f}, {0.80f, 0.74f, 0.86f}};
    private static final float[][] SHOP = {
            {0.75f, 0.20f, 0.18f}, {0.20f, 0.40f, 0.65f}, {0.15f, 0.50f, 0.35f},
            {0.85f, 0.65f, 0.15f}, {0.35f, 0.35f, 0.38f}};
    private static final float[][] BRICK = {
            {0.62f, 0.31f, 0.22f}, {0.55f, 0.27f, 0.20f}, {0.68f, 0.36f, 0.26f}};
    private static final float[][] CHAPA = {
            {0.64f, 0.66f, 0.68f}, {0.56f, 0.40f, 0.32f}, {0.46f, 0.51f, 0.56f},
            {0.38f, 0.44f, 0.40f}};
    private static final float[] ASPHALT = {0.22f, 0.22f, 0.24f};
    private static final float[] LINE = {0.92f, 0.92f, 0.85f};
    private static final float[] SIDEWALK_C = {0.64f, 0.63f, 0.60f};
    private static final float[] CURB_C = {0.74f, 0.74f, 0.72f};
    private static final float[] PATIO = {0.50f, 0.50f, 0.48f};
    private static final float[] GRASS = {0.34f, 0.56f, 0.26f};
    private static final float[] GRASS_DRY = {0.47f, 0.52f, 0.28f};
    private static final float[] GLASS = {0.28f, 0.40f, 0.52f};
    private static final float[] SHOPGLASS = {0.20f, 0.30f, 0.36f};
    private static final float[] WALL = {0.82f, 0.80f, 0.74f};
    private static final float[] TRUNK = {0.35f, 0.24f, 0.15f};
    private static final float[] POLE = {0.25f, 0.26f, 0.28f};
    private static final float[] LAMP = {0.98f, 0.95f, 0.75f};
    private static final float[] WIRE = {0.72f, 0.72f, 0.74f};
    private static final float[] DIRT = {0.60f, 0.38f, 0.25f};
    private static final float[] DIRT_DARK = {0.42f, 0.26f, 0.17f};
    private static final float[] TRENCH_BOTTOM = {0.30f, 0.20f, 0.14f};
    private static final float[] VEREDA_T = {0.55f, 0.36f, 0.24f};
    private static final float[] CEMENT = {0.68f, 0.68f, 0.66f};
    private static final float[] WOOD = {0.45f, 0.30f, 0.18f};
    private static final float[] WATER = {0.30f, 0.42f, 0.42f};
    private static final float[] MUD = {0.36f, 0.28f, 0.20f};
    private static final float[] PAVE = {0.70f, 0.68f, 0.64f};
    private static final float[] DIRTPATH = {0.62f, 0.45f, 0.30f};
    private static final float[] FIELD_DIRT = {0.62f, 0.44f, 0.30f};
    private static final float[] FIELD_GRASS = {0.28f, 0.58f, 0.25f};
    private static final float[] LINEW = {0.95f, 0.95f, 0.92f};
    private static final float[] STAND_A = {0.30f, 0.55f, 0.85f};
    private static final float[] STAND_B = {0.92f, 0.92f, 0.94f};
    private static final float[] STONE = {0.62f, 0.62f, 0.64f};
    private static final float[] WATERF = {0.40f, 0.62f, 0.78f};
    private static final float[] CREAM = {0.93f, 0.90f, 0.82f};
    private static final float[] ROOFR = {0.55f, 0.25f, 0.18f};
    private static final float[] DOOR = {0.30f, 0.20f, 0.14f};
    private static final float[] BENCH = {0.45f, 0.30f, 0.18f};
    private static final float[] PARK = {0.30f, 0.30f, 0.32f};
    private static final float[] ORN = {0.78f, 0.74f, 0.68f};
    private static final float[] CONC_A = {0.60f, 0.60f, 0.58f};
    private static final float[] CONC_B = {0.55f, 0.55f, 0.53f};
    private static final float[] BLACKW = {0.04f, 0.04f, 0.05f};
    private static final float[] TMP = new float[3];
    private static final float[] DIRT_V = {-0.03f, 0f, 0.025f, -0.015f};

    public static class Chunk {
        public Mesh[] meshes = new Mesh[M_COUNT];
        public int vseed;            // elige la variante de textura de cada material
        public float[] col;          // colisiones: minX, minZ, maxX, maxZ por rectángulo
        public int colCount;
        public float[] br;           // puentes sobre las cunetas (mismo formato)
        public int brCount;
        public boolean lagOn;        // laguna: centro, mitad del lado y corte de esquinas
        public float lagCx, lagCz, lagH, lagC;
        public float x0, x1, z0, z1;
        public float cx, cy, cz, radius;
    }

    private final Chunk[][] chunks = new Chunk[COLS][ROWS];

    // Estado compartido de la generación (se usa solo desde el hilo de OpenGL)
    private static final MeshBuilder[] MB = new MeshBuilder[M_COUNT];
    private static MeshBuilder B;                 // malla del material actual
    private static int curWall = M_REVOQUE;       // material de las paredes que se están armando
    private static int curSeed;                   // semilla de variantes del chunk que se está armando
    private static int curGarageSlot = -1;        // hueco de la fachada que lleva garaje
    private static int curGarageCell;
    private static boolean curGarage;             // el local actual lleva portón de garaje en lugar de puerta
    private static int curWin;                    // ventana (0-15) del edificio actual
    private static int curDoorSlot = -1;          // hueco de la fachada que lleva puerta (-1 = ninguno)
    private static int curDoorCell;
    private static float curDoorW = 1.1f, curDoorH = 2.1f;
    private static float tu0, tv0, tu1, tv1;      // rectángulo de textura del atlas actual
    private static final int CAR_SEQ = 6;
    static {
        for (int i = 0; i < M_COUNT; i++) MB[i] = new MeshBuilder();
        B = MB[M_PLAIN];
    }

    private static void use(int m) {
        B = MB[m];
    }

    private static boolean isBrick(float[] c) {
        for (int i = 0; i < BRICK.length; i++) {
            if (BRICK[i] == c) return true;
        }
        return false;
    }
    private static float[] colBuf = new float[4096];
    private static int colN;
    private static float[] brBuf = new float[256];
    private static int brN;
    private static boolean lagOn;
    private static float lagCx, lagCz, lagH, lagC;
    private static float rx0, rx1, rz0, rz1;       // resultado de mapRect
    private static float ix0, ix1, iz0, iz1;       // interior de la manzana
    private static float blkX0, blkX1, blkZ0, blkZ1;
    private static int fenceType;
    private static boolean fenceBrick;
    private static final float[] LW = new float[40];
    private static final int[] FL = new int[40];
    private static float[] ovl = new float[7 * 64];
    private static int ovlN;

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

    private static int hash(int c, int r) {
        return ((c * 73856093) ^ (r * 19349663)) & 0x7fffffff;
    }

    // Qué hay en cada manzana (fijo, siempre igual)
    public static int blockType(int c, int r) {
        if (c == AVENUE_COL || r >= ROWS - 1) return T_HOUSES;
        if (c == 4 && r == 3) return T_PLAZA;
        if (c == 4 && r == 4) return T_CHURCH;
        if (c == 1 && r == 5) return T_PARK;
        if (c == 9 && r == 3) return T_PLAZA;
        if (c == 11 && r == 2) return T_STADIUM;
        if (c == 8 && r == 4) return T_PARK;
        if ((c == 8 && r == 1) || (c == 9 && r == 6) || (c == 12 && r == 5)) return T_CANCHA;
        if (c < AVENUE_COL) {
            // en el centro no todas las manzanas tienen edificios
            int q = hash(c + 11, r + 3) % 100;
            if (q < 20) return T_PARKING;
            if (q < 35) return T_CONCRETE;
        }
        return T_HOUSES;
    }

    private static boolean hasLagoon(int c, int r) {
        return c >= 8 && blockType(c, r) == T_HOUSES && hash(c, r) % 100 < 22;
    }

    // Altura base del piso (sin puentes ni lagunas)
    private static float baseGround(float x, float z, int c, int r) {
        if (r == ROWS - 1) return 0f;
        float z0 = rowZ0(r);
        if (z < z0 + ROAD) return 0f;
        if (c == AVENUE_COL) return (x > -4f && x < 4f) ? CURB : 0f;
        float x0 = colX0(c);
        if (c < AVENUE_COL) return x >= x0 + ROAD ? CURB : 0f;
        float bx0 = x0, bx1 = x0 + BLOCK;
        if (x > bx1) return 0f;
        float bz0 = z0 + ROAD, bz1 = rowZ1(r);
        float dz = Math.min(z - bz0, bz1 - z);
        if (dz < BAND_B) return dz < TRENCH_W ? TRENCH_Y : BARRIO_Y;
        float dx = Math.min(x - bx0, bx1 - x);
        if (dx < BAND_B) return dx < TRENCH_W ? TRENCH_Y : BARRIO_Y;
        return BARRIO_Y;
    }

    // Función 1: altura del piso en un punto (calle, vereda, cuneta, puente, laguna)
    public float groundAt(float x, float z) {
        int c = colAt(x), r = rowAt(z);
        float g = baseGround(x, z, c, r);
        Chunk ch = chunks[c][r];
        if (ch == null) return g;
        if (g < TRENCH_Y + 0.05f) {
            float[] a = ch.br;
            for (int i = 0; i < ch.brCount; i++) {
                if (x >= a[i * 4] && x <= a[i * 4 + 2] && z >= a[i * 4 + 1] && z <= a[i * 4 + 3]) {
                    return BARRIO_Y;
                }
            }
        }
        if (ch.lagOn) {
            float dx = Math.abs(x - ch.lagCx), dz = Math.abs(z - ch.lagCz);
            if (dx < ch.lagH - 0.3f && dz < ch.lagH - 0.3f && dx + dz < 2f * ch.lagH - ch.lagC - 0.4f) {
                return LAG_Y;
            }
        }
        return g;
    }

    // ---------- Carga y descarga ----------

    private static float dist2(int c, int r, float px, float pz) {
        float dx = Math.max(Math.max(colX0(c) - px, 0f), px - colX1(c));
        float dz = Math.max(Math.max(rowZ0(r) - pz, 0f), pz - rowZ1(r));
        return dx * dx + dz * dz;
    }

    // Función 2: descarga los chunks lejanos y genera como máximo uno cercano por cuadro
    public void update(float px, float pz) {
        float best = LOAD_R * LOAD_R;
        int bc = -1, br = -1;
        for (int c = 0; c < COLS; c++) {
            for (int r = 0; r < ROWS; r++) {
                float d2 = dist2(c, r, px, pz);
                Chunk ch = chunks[c][r];
                if (ch != null) {
                    if (d2 > UNLOAD_R * UNLOAD_R) {
                        for (int m = 0; m < M_COUNT; m++) {
                            if (ch.meshes[m] != null) ch.meshes[m].release();
                        }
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

    private final Chunk[] vis = new Chunk[COLS * ROWS];
    private int visN;

    // Función 3: elige los chunks visibles (cerca y dentro del campo de visión) y dibuja las partes lisas.
    // Con includeTex dibuja también las partes con textura usando solo su color (sin texturas)
    public int drawPlain(ShaderProgram sh, Frustum fr, float camX, float camZ, boolean includeTex) {
        visN = 0;
        float maxD2 = FOG_END * FOG_END;
        for (int c = 0; c < COLS; c++) {
            for (int r = 0; r < ROWS; r++) {
                Chunk ch = chunks[c][r];
                if (ch == null) continue;
                float dx = Math.max(Math.max(ch.x0 - camX, 0f), camX - ch.x1);
                float dz = Math.max(Math.max(ch.z0 - camZ, 0f), camZ - ch.z1);
                if (dx * dx + dz * dz > maxD2) continue;
                if (!fr.sphereVisible(ch.cx, ch.cy, ch.cz, ch.radius)) continue;
                vis[visN++] = ch;
            }
        }
        for (int i = 0; i < visN; i++) {
            Chunk ch = vis[i];
            for (int m = 0; m < M_COUNT; m++) {
                if (m != M_PLAIN && !includeTex) continue;
                Mesh me = ch.meshes[m];
                if (me == null) continue;
                float[] f = FLAT_C[m];   // las mallas con UV en el color se pintan de un solo color
                boolean flat = f != null;
                if (flat) GLES20.glUniform4f(sh.uFlat, f[0], f[1], f[2], 1f);
                me.draw(sh.aPos, sh.aNormal, sh.aColor);
                if (flat) GLES20.glUniform4f(sh.uFlat, 0f, 0f, 0f, 0f);
            }
        }
        return visN;
    }

    // Función 4: dibuja las partes con textura, un material por vez (así se cambian pocos ajustes)
    public void drawTextured(ShaderProgram sh, Textures tx) {
        for (int m = 1; m < M_COUNT; m++) {
            boolean any = false;
            for (int i = 0; i < visN && !any; i++) {
                if (vis[i].meshes[m] != null) any = true;
            }
            if (!any) continue;
            GLES20.glUniform3f(sh.uUv, 1f / MAT_SIZE[m], MAT_SWAP[m], MAT_MODE[m]);
            GLES20.glUniform2f(sh.uMat, MAT_DETAIL[m], MAT_REAL[m]);
            int[] var = VAR[m];
            int vm = (m == M_CHAPA_Y) ? M_CHAPA : m;
            for (int i = 0; i < visN; i++) {
                Chunk ch = vis[i];
                if (ch.meshes[m] == null) continue;
                int t = var[(ch.vseed + vm * 7) % var.length];
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tx.ids[t]);
                GLES20.glUniform3f(sh.uInvAvg, tx.invAvg[t][0], tx.invAvg[t][1], tx.invAvg[t][2]);
                GLES20.glUniform3f(sh.uOrigin, ch.x0, 0f, ch.z0);
                ch.meshes[m].draw(sh.aPos, sh.aNormal, sh.aColor);
            }
        }
    }

    // ---------- Colisiones ----------

    // Función 4: saca al jugador (círculo) de los edificios, cercos, muros y árboles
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
        for (int m = 0; m < M_COUNT; m++) MB[m].reset();
        B = MB[M_PLAIN];
        curWall = M_REVOQUE;
        curSeed = (c == AVENUE_COL) ? 0 : hash(c, r);
        colN = 0;
        brN = 0;
        lagOn = false;
        Random rnd = new Random(7000L + c * 131L + r * 977L);

        if (c == AVENUE_COL) buildAvenue(x0, x1, z0, z1, r, rnd);
        else buildCell(c, r, x0, x1, z0, z1, rnd);
        buildBoundary(c, r, x0, x1, z0, z1);

        Chunk ch = new Chunk();
        for (int m = 0; m < M_COUNT; m++) {
            if (MB[m].iCount > 0) ch.meshes[m] = new Mesh(MB[m]);
        }
        ch.col = Arrays.copyOf(colBuf, colN * 4);
        ch.colCount = colN;
        ch.br = Arrays.copyOf(brBuf, brN * 4);
        ch.brCount = brN;
        ch.lagOn = lagOn;
        ch.lagCx = lagCx;
        ch.lagCz = lagCz;
        ch.lagH = lagH;
        ch.lagC = lagC;
        ch.vseed = curSeed;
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

    private static void addBr(float x0, float z0, float x1, float z1) {
        if (brN * 4 + 4 > brBuf.length) brBuf = Arrays.copyOf(brBuf, brBuf.length * 2);
        int o = brN * 4;
        brBuf[o] = x0;
        brBuf[o + 1] = z0;
        brBuf[o + 2] = x1;
        brBuf[o + 3] = z1;
        brN++;
    }

    // Una cuadra con su calle (la este-oeste va en el borde sur de la celda, la norte-sur en el costado exterior)
    private void buildCell(int c, int r, float x0, float x1, float z0, float z1, Random rnd) {
        boolean city = c < AVENUE_COL;
        boolean broken = brokenRoad(c, r);
        if (city) {
            roadAlongX(x0, x1, z0, ROAD, x0 + ROAD, x1, broken);
        } else {
            dirtRect(x0, z0, x1, z0 + ROAD);
        }
        if (r == ROWS - 1) return;

        float bz0 = z0 + ROAD, bz1 = z1;
        float bx0, bx1, roadX;
        if (city) {
            bx0 = x0 + ROAD;
            bx1 = x1;
            roadX = x0;
            roadAlongZ(roadX, ROAD, bz0, bz1, z0, broken);
        } else {
            bx0 = x0;
            bx1 = x0 + BLOCK;
            roadX = x0 + BLOCK;
            dirtRect(roadX, bz0, roadX + ROAD, bz1);
        }
        buildBlock(c, r, bx0, bx1, bz0, bz1, city, rnd);
    }

    // Calle de tierra: parches de 8 m con tonos apenas distintos
    private static void dirtRect(float xa, float za, float xb, float zb) {
        use(M_TIERRA);
        for (float x = xa; x < xb - 0.01f; x += 8f) {
            for (float z = za; z < zb - 0.01f; z += 8f) {
                int k = (((int) Math.floor(x / 8f)) * 31 + ((int) Math.floor(z / 8f)) * 17) & 3;
                float v = DIRT_V[k];
                B.addTopQuad(x, z, Math.min(x + 8f, xb), Math.min(z + 8f, zb), 0f,
                        DIRT[0] + v, DIRT[1] + v, DIRT[2] + v);
            }
        }
        use(M_PLAIN);
    }

    // Algunas calles del centro están rotas (textura de calle agrietada)
    private static boolean brokenRoad(int c, int r) {
        return c < AVENUE_COL && r < ROWS - 1 && hash(c + 3, r + 5) % 100 < 12;
    }

    // Calle con eje en X: textura de calle entre lineA y lineB; el cruce queda de asfalto liso
    private static void roadAlongX(float xa, float xb, float z0, float w, float lineA, float lineB, boolean broken) {
        use(M_ASFALTO);
        if (lineA > xa) B.addTopQuad(xa, z0, lineA, z0 + w, 0f, ASPHALT[0], ASPHALT[1], ASPHALT[2]);
        if (lineB < xb) B.addTopQuad(lineB, z0, xb, z0 + w, 0f, ASPHALT[0], ASPHALT[1], ASPHALT[2]);
        use(broken ? M_CALLE_ROTA : M_CALLE);
        B.addTopQuadMap(lineA, z0, lineB, z0 + w, 0f, (lineA - xa) / ROAD_TILE, (lineB - xa) / ROAD_TILE,
                0f, 1f, true);
        use(M_PLAIN);
    }

    // Calle con eje en Z. ref es donde empieza la celda (para que la textura empalme entre chunks)
    private static void roadAlongZ(float x0, float w, float za, float zb, float ref, boolean broken) {
        use(broken ? M_CALLE_ROTA : M_CALLE);
        B.addTopQuadMap(x0, za, x0 + w, zb, 0f, (za - ref) / ROAD_TILE, (zb - ref) / ROAD_TILE, 0f, 1f, false);
        use(M_PLAIN);
    }

    private void buildAvenue(float x0, float x1, float z0, float z1, int r, Random rnd) {
        // cruce con la calle este-oeste
        use(M_ASFALTO);
        B.addTopQuad(x0, z0, x1, z0 + ROAD, 0f, ASPHALT[0], ASPHALT[1], ASPHALT[2]);
        use(M_PLAIN);
        if (r == ROWS - 1) return;

        float za = z0 + ROAD, zb = z1;
        roadAlongZ(-16f, 12f, za, zb, z0, false);
        roadAlongZ(4f, 12f, za, zb, z0, false);

        // cantero central
        float y = CURB;
        use(M_PASTO);
        B.addTopQuad(-4f, za, 4f, zb, y, GRASS[0], GRASS[1], GRASS[2]);
        use(M_CEMENTO);
        B.addFaceX(za, zb, 0f, y, -4f, -1, CURB_C[0], CURB_C[1], CURB_C[2]);
        B.addFaceX(za, zb, 0f, y, 4f, 1, CURB_C[0], CURB_C[1], CURB_C[2]);
        B.addFaceZ(-4f, 4f, 0f, y, za, -1, CURB_C[0], CURB_C[1], CURB_C[2]);
        B.addFaceZ(-4f, 4f, 0f, y, zb, 1, CURB_C[0], CURB_C[1], CURB_C[2]);
        use(M_PLAIN);

        for (float z = za + 7f; z < zb - 3f; z += 14f) tree(0f, z, CURB, rnd);
        int i = 0;
        for (float z = za + 14f; z < zb - 3f; z += 28f) {
            lamp(i % 2 == 0 ? -2.4f : 2.4f, z);
            i++;
        }
    }

    // Muro perimetral del mapa
    private static void buildBoundary(int c, int r, float x0, float x1, float z0, float z1) {
        float t = 3f, h = 12f;
        float ex0 = c == 0 ? x0 - t : x0;
        float ex1 = c == COLS - 1 ? x1 + t : x1;
        if (c == 0) B.addBox(x0 - t, 0f, z0, x0, h, z1, BLACKW[0], BLACKW[1], BLACKW[2]);
        if (c == COLS - 1) B.addBox(x1, 0f, z0, x1 + t, h, z1, BLACKW[0], BLACKW[1], BLACKW[2]);
        if (r == 0) B.addBox(ex0, 0f, z0 - t, ex1, h, z0, BLACKW[0], BLACKW[1], BLACKW[2]);
        if (r == ROWS - 1) B.addBox(ex0, 0f, z1, ex1, h, z1 + t, BLACKW[0], BLACKW[1], BLACKW[2]);
    }

    // ---------- Manzana ----------

    private void buildBlock(int c, int r, float bx0, float bx1, float bz0, float bz1,
                            boolean city, Random rnd) {
        int type = blockType(c, r);
        blkX0 = bx0;
        blkX1 = bx1;
        blkZ0 = bz0;
        blkZ1 = bz1;
        float s = city ? SIDEWALK : BAND_B;
        ix0 = bx0 + s;
        ix1 = bx1 - s;
        iz0 = bz0 + s;
        iz1 = bz1 - s;

        if (city) cityBand(bx0, bx1, bz0, bz1);
        else barrioBand(bx0, bx1, bz0, bz1);

        switch (type) {
            case T_PLAZA: plaza(city, rnd); break;
            case T_PARK: park(city, rnd); break;
            case T_CANCHA: cancha(rnd); break;
            case T_STADIUM: stadium(); break;
            case T_CHURCH: church(); break;
            case T_PARKING: parking(rnd); break;
            case T_CONCRETE: concrete(rnd); break;
            default:
                if (city) {
                    use(M_CEMENTO);
                    B.addTopQuad(ix0, iz0, ix1, iz1, CURB, PATIO[0], PATIO[1], PATIO[2]);
                    use(M_PLAIN);
                    float d = 24f;
                    cityStrip(SIDE_S, ix0, ix1, rnd);
                    cityStrip(SIDE_N, ix0, ix1, rnd);
                    cityStrip(SIDE_W, iz0 + d, iz1 - d, rnd);
                    cityStrip(SIDE_E, iz0 + d, iz1 - d, rnd);
                } else {
                    barrioHouses(c, r, rnd);
                }
                break;
        }
        if (city) sidewalkTrees(bx0, bx1, bz0, bz1, 14f, rnd);
        else postes(bx0, bx1, bz0, bz1);
    }

    // Vereda del centro con cordón
    private void cityBand(float bx0, float bx1, float bz0, float bz1) {
        float s = SIDEWALK, y = CURB;
        use(M_BALDOSA);
        B.addTopQuad(bx0, bz0, bx1, bz0 + s, y, SIDEWALK_C[0], SIDEWALK_C[1], SIDEWALK_C[2]);
        B.addTopQuad(bx0, bz1 - s, bx1, bz1, y, SIDEWALK_C[0], SIDEWALK_C[1], SIDEWALK_C[2]);
        B.addTopQuad(bx0, bz0 + s, bx0 + s, bz1 - s, y, SIDEWALK_C[0], SIDEWALK_C[1], SIDEWALK_C[2]);
        B.addTopQuad(bx1 - s, bz0 + s, bx1, bz1 - s, y, SIDEWALK_C[0], SIDEWALK_C[1], SIDEWALK_C[2]);
        use(M_CEMENTO);
        B.addFaceZ(bx0, bx1, 0f, y, bz0, -1, CURB_C[0], CURB_C[1], CURB_C[2]);
        B.addFaceZ(bx0, bx1, 0f, y, bz1, 1, CURB_C[0], CURB_C[1], CURB_C[2]);
        B.addFaceX(bz0, bz1, 0f, y, bx0, -1, CURB_C[0], CURB_C[1], CURB_C[2]);
        B.addFaceX(bz0, bz1, 0f, y, bx1, 1, CURB_C[0], CURB_C[1], CURB_C[2]);
        use(M_PLAIN);
    }

    // Franja del barrio: cuneta + vereda de tierra con 1 m de cemento al medio
    private void barrioBand(float bx0, float bx1, float bz0, float bz1) {
        bandAlongX(bx0, bx1, bz0, 1);
        bandAlongX(bx0, bx1, bz1, -1);
        bandAlongZ(bz0 + BAND_B, bz1 - BAND_B, bx0, 1);
        bandAlongZ(bz0 + BAND_B, bz1 - BAND_B, bx1, -1);
    }

    private static void topZ(float xa, float xb, float za, float zb, float y, float[] c) {
        B.addTopQuad(xa, Math.min(za, zb), xb, Math.max(za, zb), y, c[0], c[1], c[2]);
    }

    private static void topX(float xa, float xb, float za, float zb, float y, float[] c) {
        B.addTopQuad(Math.min(xa, xb), za, Math.max(xa, xb), zb, y, c[0], c[1], c[2]);
    }

    // Franja a lo largo de X. zEdge es el borde de la manzana; dir = +1 si el interior queda hacia +Z
    private static void bandAlongX(float xa, float xb, float zEdge, int dir) {
        float zt = zEdge + dir * TRENCH_W;
        float zc0 = zt + dir * 0.9f, zc1 = zc0 + dir * 1.0f, zv = zEdge + dir * BAND_B;
        float lo = Math.min(zEdge, zt), hi = Math.max(zEdge, zt);
        use(M_TIERRA);
        topZ(xa, xb, zEdge, zt, TRENCH_Y, TRENCH_BOTTOM);
        B.addFaceZ(xa, xb, TRENCH_Y, 0f, zEdge, dir, DIRT_DARK[0], DIRT_DARK[1], DIRT_DARK[2]);
        B.addFaceZ(xa, xb, TRENCH_Y, BARRIO_Y, zt, -dir, DIRT_DARK[0], DIRT_DARK[1], DIRT_DARK[2]);
        B.addFaceX(lo, hi, TRENCH_Y, 0f, xa, 1, DIRT_DARK[0], DIRT_DARK[1], DIRT_DARK[2]);
        B.addFaceX(lo, hi, TRENCH_Y, 0f, xb, -1, DIRT_DARK[0], DIRT_DARK[1], DIRT_DARK[2]);
        topZ(xa, xb, zt, zc0, BARRIO_Y, VEREDA_T);
        use(M_CEMENTO);
        topZ(xa, xb, zc0, zc1, BARRIO_Y, CEMENT);
        use(M_TIERRA);
        topZ(xa, xb, zc1, zv, BARRIO_Y, VEREDA_T);
        use(M_PLAIN);
    }

    // Franja a lo largo de Z entre za y zb. xEdge es el borde de la manzana
    private static void bandAlongZ(float za, float zb, float xEdge, int dir) {
        float xt = xEdge + dir * TRENCH_W;
        float xc0 = xt + dir * 0.9f, xc1 = xc0 + dir * 1.0f, xv = xEdge + dir * BAND_B;
        float lo = Math.min(xEdge, xt), hi = Math.max(xEdge, xt);
        use(M_TIERRA);
        topX(xEdge, xt, za, zb, TRENCH_Y, TRENCH_BOTTOM);
        B.addFaceX(za, zb, TRENCH_Y, 0f, xEdge, dir, DIRT_DARK[0], DIRT_DARK[1], DIRT_DARK[2]);
        B.addFaceX(za, zb, TRENCH_Y, BARRIO_Y, xt, -dir, DIRT_DARK[0], DIRT_DARK[1], DIRT_DARK[2]);
        B.addFaceZ(lo, hi, TRENCH_Y, BARRIO_Y, za, 1, DIRT_DARK[0], DIRT_DARK[1], DIRT_DARK[2]);
        B.addFaceZ(lo, hi, TRENCH_Y, BARRIO_Y, zb, -1, DIRT_DARK[0], DIRT_DARK[1], DIRT_DARK[2]);
        topX(xt, xc0, za, zb, BARRIO_Y, VEREDA_T);
        use(M_CEMENTO);
        topX(xc0, xc1, za, zb, BARRIO_Y, CEMENT);
        use(M_TIERRA);
        topX(xc1, xv, za, zb, BARRIO_Y, VEREDA_T);
        use(M_PLAIN);
    }

    // Puente sobre la cuneta, frente a un portón. wood: madera o cemento
    private static void bridge(int side, float u0, float u1, boolean wood) {
        float x0, x1, z0, z1;
        switch (side) {
            case SIDE_S:
                x0 = u0; x1 = u1; z0 = blkZ0; z1 = blkZ0 + TRENCH_W;
                break;
            case SIDE_N:
                x0 = u0; x1 = u1; z0 = blkZ1 - TRENCH_W; z1 = blkZ1;
                break;
            case SIDE_W:
                z0 = u0; z1 = u1; x0 = blkX0; x1 = blkX0 + TRENCH_W;
                break;
            default:
                z0 = u0; z1 = u1; x0 = blkX1 - TRENCH_W; x1 = blkX1;
                break;
        }
        float[] col = wood ? WOOD : CEMENT;
        int bt = hash((int) (x0 * 2f) + 21, (int) (z0 * 2f) + 23) % 3;
        use(wood ? (bt == 0 ? M_METAL : M_MADERA) : M_CEMENTO);
        B.addBox(x0, TRENCH_Y + 0.1f, z0, x1, BARRIO_Y, z1, col[0], col[1], col[2]);
        use(M_PLAIN);
        addBr(x0, z0, x1, z1);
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

    // Función 5: llena un lado de la manzana del barrio con casas y cercos
    private void stripLots(int side, float uA, float uB, float d, Random rnd) {
        int n = splitLots(uB - uA, 13f, rnd);
        float u = uA;
        for (int i = 0; i < n; i++) {
            float u0 = u, u1 = u + LW[i];
            u = u1;
            divider(side, u0);
            barrioLot(side, u0, u1, i, n, rnd);
        }
        divider(side, uB);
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

    // Rectángulos de los atlas (los escribe tools/hacer_texturas.py en AtlasData)
    private static void rectFrom(float[] a, int i) {
        tu0 = a[i * 4];
        tv0 = a[i * 4 + 1];
        tu1 = a[i * 4 + 2];
        tv1 = a[i * 4 + 3];
    }

    private static void cell4(int i) {
        rectFrom(AtlasData.WIN, i);
    }

    private static void vidCell(int i) {
        rectFrom(AtlasData.VID, i);
    }

    private static void doorCell(int j) {
        rectFrom(AtlasData.DOOR, j);
    }

    private static void signCell(int s) {
        rectFrom(AtlasData.SIGN, s);
    }

    // Rectángulo de pared con textura del atlas (el rectángulo se elige antes con cell4/doorCell/signCell)
    private static void atlasQuad(int mat, boolean faceZ, float k, int sign, float a, float b, float y0, float y1) {
        use(mat);
        if (faceZ) B.addFaceZUV(a, b, y0, y1, k, sign, tu0, tv0, tu1, tv1);
        else B.addFaceXUV(a, b, y0, y1, k, sign, tu0, tv0, tu1, tv1);
    }

    // Un piso de fachada armado con rectángulos que no se superponen (sin ventanas "pegadas").
    // Si curDoorSlot >= 0, ese hueco lleva una puerta en lugar de ventana
    private static void facadeFloor(boolean faceZ, float k, int sign, float u0, float u1,
                                    float yb, float fh, float sill, float wh, int n, float wwMax,
                                    float[] wall, float[] glass) {
        float ys = yb + sill, ye = ys + wh, yt = yb + fh;
        float p = (u1 - u0) / n;
        float ww = Math.min(wwMax, p * 0.7f);
        if (curDoorSlot < 0) {
            use(curWall);
            wallRect(faceZ, k, sign, u0, u1, yb, ys, wall);
            wallRect(faceZ, k, sign, u0, u1, ye, yt, wall);
            float prev = u0;
            for (int i = 0; i < n; i++) {
                float ws = u0 + i * p + (p - ww) * 0.5f;
                float we = ws + ww;
                wallRect(faceZ, k, sign, prev, ws, ys, ye, wall);
                cell4(curWin);
                atlasQuad(M_VENTANA, faceZ, k, sign, ws, we, ys, ye);
                use(curWall);
                prev = we;
            }
            wallRect(faceZ, k, sign, prev, u1, ys, ye, wall);
            use(M_PLAIN);
            return;
        }
        float yd = yb + curDoorH;
        float prev = u0;
        for (int i = 0; i < n; i++) {
            float c = u0 + (i + 0.5f) * p;
            use(curWall);
            if (i == curGarageSlot) {
                float gw = Math.min(2.8f, p * 0.95f);
                float ga = c - gw * 0.5f, gb = c + gw * 0.5f;
                wallRect(faceZ, k, sign, prev, ga, yb, yt, wall);
                wallRect(faceZ, k, sign, ga, gb, yb + 2.3f, yt, wall);
                rectFrom(AtlasData.GARAGE, curGarageCell);
                atlasQuad(M_ATLAS2, faceZ, k, sign, ga, gb, yb, yb + 2.3f);
                prev = gb;
            } else if (i == curDoorSlot) {
                float dw = Math.min(curDoorW, p * 0.8f);
                float da = c - dw * 0.5f, db = c + dw * 0.5f;
                wallRect(faceZ, k, sign, prev, da, yb, yt, wall);
                wallRect(faceZ, k, sign, da, db, yd, yt, wall);
                doorCell(curDoorCell);
                atlasQuad(M_LOCAL, faceZ, k, sign, da, db, yb, yd);
                prev = db;
            } else {
                float ws = c - ww * 0.5f, we = c + ww * 0.5f;
                wallRect(faceZ, k, sign, prev, ws, yb, yt, wall);
                wallRect(faceZ, k, sign, ws, we, yb, ys, wall);
                wallRect(faceZ, k, sign, ws, we, ye, yt, wall);
                cell4(curWin);
                atlasQuad(M_VENTANA, faceZ, k, sign, ws, we, ys, ye);
                prev = we;
            }
        }
        use(curWall);
        wallRect(faceZ, k, sign, prev, u1, yb, yt, wall);
        use(M_PLAIN);
    }

    // Ventanales de un local entre a y b (con zócalo y pilares). Devuelve hasta dónde llegó
    private static float shopWindows(boolean faceZ, float k, int sign, float cursor, float a, float b,
                                     float yb, float ya, float yw, int vid, float[] shop) {
        use(curWall);
        if (b - a < 1.0f) {
            float end = Math.max(cursor, b);
            wallRect(faceZ, k, sign, cursor, end, yb, yw, shop);
            return end;
        }
        wallRect(faceZ, k, sign, cursor, a, yb, yw, shop);
        int n = Math.max(1, (int) ((b - a) / 3.6f));
        float gap = 0.3f;
        float pw = (b - a - (n - 1) * gap) / n;
        float x = a;
        for (int i = 0; i < n; i++) {
            use(curWall);
            wallRect(faceZ, k, sign, x, x + pw, yb, ya, shop);
            vidCell((vid + i) % 8);
            atlasQuad(M_LOCAL, faceZ, k, sign, x, x + pw, ya, yw);
            x += pw;
            if (i < n - 1) {
                use(curWall);
                wallRect(faceZ, k, sign, x, x + gap, yb, yw, shop);
                x += gap;
            }
        }
        return b;
    }

    // Local armado con una foto completa (atlas B), centrado en el lote y con pared a los lados
    private static void photoShop(int side, float x0, float x1, float z0, float z1, float yb,
                                  float[] shop, int sh) {
        boolean faceZ = side < 2;
        float k = side == SIDE_S ? z0 : (side == SIDE_N ? z1 : (side == SIDE_W ? x0 : x1));
        int sign = (side & 1) == 0 ? -1 : 1;
        float u0 = faceZ ? x0 : z0, u1 = faceZ ? x1 : z1;
        int t = (sh >> 9) % 5;
        float tw = Math.min(SHOP_H * AtlasData.TIENDA_ASPECT[t], (u1 - u0) - 0.8f);
        float mid = (u0 + u1) * 0.5f, sa = mid - tw * 0.5f, sb = mid + tw * 0.5f;
        use(curWall);
        wallRect(faceZ, k, sign, u0, sa, yb, yb + SHOP_H, shop);
        wallRect(faceZ, k, sign, sb, u1, yb, yb + SHOP_H, shop);
        rectFrom(AtlasData.TIENDA, t);
        atlasQuad(M_ATLAS2, faceZ, k, sign, sa, sb, yb, yb + SHOP_H);
        use(M_PLAIN);
    }

    // Cajón de madera o de plástico (texturas del atlas B)
    private static void crate(float x, float z, float y, float s, float h, int cell) {
        rectFrom(AtlasData.CAJA, cell);
        use(M_ATLAS2);
        float hx = s * 0.5f;
        B.addFaceZUV(x - hx, x + hx, y, y + h, z - hx, -1, tu0, tv0, tu1, tv1);
        B.addFaceZUV(x - hx, x + hx, y, y + h, z + hx, 1, tu0, tv0, tu1, tv1);
        B.addFaceXUV(z - hx, z + hx, y, y + h, x - hx, -1, tu0, tv0, tu1, tv1);
        B.addFaceXUV(z - hx, z + hx, y, y + h, x + hx, 1, tu0, tv0, tu1, tv1);
        B.addTopQuadRect(x - hx, z - hx, x + hx, z + hx, y + h, tu0, tv0, tu1, tv1);
        use(M_PLAIN);
        addCol(x - hx, z - hx, x + hx, z + hx);
    }

    // Edificio de ladrillo de 5 pisos con la fachada de foto completa
    private void historic(int side, float u0, float u1, float v0, float v1) {
        float hgt = SHOP_H + 4 * FLOOR_H;
        float wid = Math.min(u1 - u0, AtlasData.HIST_ASPECT * hgt);
        float uc = (u0 + u1) * 0.5f;
        mapRect(side, uc - wid * 0.5f, uc + wid * 0.5f, v0, v1);
        float x0 = rx0, x1 = rx1, z0 = rz0, z1 = rz1;
        boolean faceZ = side < 2;
        float k = side == SIDE_S ? z0 : (side == SIDE_N ? z1 : (side == SIDE_W ? x0 : x1));
        int sign = (side & 1) == 0 ? -1 : 1;
        float y0 = CURB;
        rectFrom(AtlasData.HIST, 0);
        atlasQuad(M_ATLAS2, faceZ, k, sign, faceZ ? x0 : z0, faceZ ? x1 : z1, y0, y0 + hgt);
        use(M_PLAIN);
        curWall = M_LADRILLO;
        sidesOf(side, x0, x1, z0, z1, y0, y0 + hgt, BRICK[0]);
        curWall = M_REVOQUE;
        use(M_CEMENTO);
        B.addTopQuad(x0, z0, x1, z1, y0 + hgt, 0.40f, 0.40f, 0.42f);
        use(M_PLAIN);
        addCol(x0, z0, x1, z1);
    }

    // Frente de un local: vidrieras, puerta (opcional), pilares y cartel arriba. Todo sin superponerse
    private static void shopFront(int side, float x0, float x1, float z0, float z1, float yb, float fh,
                                  boolean door, float[] shop, int signIdx) {
        boolean faceZ = side < 2;
        float k = side == SIDE_S ? z0 : (side == SIDE_N ? z1 : (side == SIDE_W ? x0 : x1));
        int sign = (side & 1) == 0 ? -1 : 1;
        float u0 = faceZ ? x0 : z0, u1 = faceZ ? x1 : z1;
        float len = u1 - u0;
        int h = hash((int) (x0 * 2f) + 3, (int) (z0 * 2f) + 5);
        float ya = yb + 0.5f, yw = yb + fh - 0.9f, yt = yb + fh;
        float m = 0.4f;
        float da = 0f, db = 0f;
        if (door) {
            float dw = curGarage ? 2.8f : 1.2f;
            int pos = (h >> 3) % 3;
            da = pos == 0 ? u0 + m + 0.3f : (pos == 1 ? (u0 + u1) * 0.5f - dw * 0.5f : u1 - m - 0.3f - dw);
            db = da + dw;
        }
        int vid = (h >> 9) % 8;
        float cur = u0;
        cur = shopWindows(faceZ, k, sign, cur, u0 + m, door ? da - 0.3f : u1 - m, yb, ya, yw, vid, shop);
        if (door) {
            use(curWall);
            wallRect(faceZ, k, sign, cur, da, yb, yw, shop);
            if (curGarage) {
                rectFrom(AtlasData.GARAGE, (h >> 5) % 4);
                atlasQuad(M_ATLAS2, faceZ, k, sign, da, db, yb, yb + 2.4f);
            } else {
                doorCell((h >> 5) % 32);
                atlasQuad(M_LOCAL, faceZ, k, sign, da, db, yb, yb + 2.3f);
            }
            use(curWall);
            wallRect(faceZ, k, sign, da, db, yb + (curGarage ? 2.4f : 2.3f), yw, shop);
            cur = shopWindows(faceZ, k, sign, db, db + 0.3f, u1 - m, yb, ya, yw, vid + 3, shop);
        }
        use(curWall);
        wallRect(faceZ, k, sign, cur, u1, yb, yw, shop);

        // cartel
        float sw = Math.min(len - 0.8f, 6f);
        if (sw < 1.5f) {
            wallRect(faceZ, k, sign, u0, u1, yw, yt, shop);
        } else {
            float sa = (u0 + u1) * 0.5f - sw * 0.5f, sb = sa + sw;
            wallRect(faceZ, k, sign, u0, sa, yw, yt, shop);
            wallRect(faceZ, k, sign, sb, u1, yw, yt, shop);
            signCell(signIdx >= 0 ? signIdx : (h >> 13) % 16);
            atlasQuad(M_CARTEL, faceZ, k, sign, sa, sb, yw, yt);
        }
        use(M_PLAIN);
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
        use(curWall);
        switch (face) {
            case 0: B.addFaceZ(x0, x1, y0, y1, z0, -1, c[0], c[1], c[2]); break;
            case 1: B.addFaceZ(x0, x1, y0, y1, z1, 1, c[0], c[1], c[2]); break;
            case 2: B.addFaceX(z0, z1, y0, y1, x0, -1, c[0], c[1], c[2]); break;
            default: B.addFaceX(z0, z1, y0, y1, x1, 1, c[0], c[1], c[2]); break;
        }
        use(M_PLAIN);
    }

    // Caja con cuatro paredes lisas (sin la que mira al frente) y sin techo
    private static void sidesOf(int side, float x0, float x1, float z0, float z1,
                                float y0, float y1, float[] wall) {
        plainFace(side ^ 1, x0, x1, z0, z1, y0, y1, dark(wall, 0.88f));
        int lowFace = side < 2 ? 2 : 0, highFace = side < 2 ? 3 : 1;
        plainFace(lowFace, x0, x1, z0, z1, y0, y1, dark(wall, 0.80f));
        plainFace(highFace, x0, x1, z0, z1, y0, y1, dark(wall, 0.80f));
    }

    // ---------- Centro: edificios variados, lotes baldíos, estacionamientos y playones ----------

    private static int floorsRand(Random rnd) {
        int q = rnd.nextInt(100);
        return q < 25 ? 1 : (q < 55 ? 2 : (q < 80 ? 3 : (q < 93 ? 4 : 5)));
    }

    // Función 6: un lado de la manzana con edificios de distintas formas, separados, con huecos y pasajes
    private void cityStrip(int side, float uA, float uB, Random rnd) {
        float u = uA + rnd.nextFloat() * 3f;
        while (u < uB - 7f) {
            float w = 8f + rnd.nextFloat() * 12f;
            if (u + w > uB) w = uB - u;
            if (w < 7f) break;
            float sb = rnd.nextInt(100) < 30 ? 2f + rnd.nextFloat() * 3f : 0f;
            float dep = Math.min(12f + rnd.nextFloat() * 12f, 24f - sb);
            int kind = rnd.nextInt(100);
            if (kind < 64) {
                cityShape(side, u, u + w, sb, sb + dep, rnd);
            } else if (kind < 80) {
                emptyLot(side, u, u + w, rnd);
            }
            // el resto queda como pasaje abierto
            u += w;
            if (rnd.nextInt(100) < 45) u += 2f + rnd.nextFloat() * 5f;
        }
    }

    // Edificio con una forma al azar: caja, podio con torre, en L o casa-comercio con techo a dos aguas
    private void cityShape(int side, float u0, float u1, float v0, float v1, Random rnd) {
        float[] wall = FACADE[rnd.nextInt(FACADE.length)];
        float[] shop = SHOP[rnd.nextInt(SHOP.length)];
        int floors = floorsRand(rnd);
        int shape = rnd.nextInt(100);
        float len = u1 - u0, dep = v1 - v0;
        mapRect(side, u0, u1, v0, v1);
        float x0 = rx0, x1 = rx1, z0 = rz0, z1 = rz1;

        if (len >= 11.5f && dep >= 14f && ((hash((int) (x0 * 2f) + 41, (int) (z0 * 2f) + 43) >> 6) % 100) < 7) {
            historic(side, u0, u1, v0, v1);
            return;
        }
        if (shape < 45 || len < 11f || dep < 14f) {
            cityBox(side, x0, x1, z0, z1, CURB, floors, true, wall, shop, 0, rnd);
            addCol(x0, z0, x1, z1);
        } else if (shape < 65) {
            float yTop = cityBox(side, x0, x1, z0, z1, CURB, 1, true, wall, shop, 1, rnd);
            float inset = 1.5f + rnd.nextFloat() * 1.5f;
            mapRect(side, u0 + inset, u1 - inset, v0 + inset + 1f, v1 - inset);
            cityBox(side, rx0, rx1, rz0, rz1, yTop, 2 + rnd.nextInt(3), false,
                    FACADE[rnd.nextInt(FACADE.length)], shop, 0, rnd);
            addCol(x0, z0, x1, z1);
        } else if (shape < 82) {
            float f = dep * 0.5f;
            mapRect(side, u0, u1, v0, v0 + f);
            float ax0 = rx0, ax1 = rx1, az0 = rz0, az1 = rz1;
            cityBox(side, ax0, ax1, az0, az1, CURB, floors, true, wall, shop, 0, rnd);
            addCol(ax0, az0, ax1, az1);
            boolean left = rnd.nextBoolean();
            float bu0 = left ? u0 : (u0 + u1) * 0.5f, bu1 = left ? (u0 + u1) * 0.5f : u1;
            mapRect(side, bu0, bu1, v0 + f, v1);
            float bx0 = rx0, bx1 = rx1, bz0 = rz0, bz1 = rz1;
            plainBox(bx0, bx1, bz0, bz1, CURB, topOf(Math.max(1, floors - rnd.nextInt(2))), wall);
            addCol(bx0, bz0, bx1, bz1);
        } else {
            int fl = 1 + rnd.nextInt(2);
            float top = cityBox(side, x0, x1, z0, z1, CURB, fl, true, wall, shop, 2, rnd);
            float[] roof = rnd.nextBoolean() ? ROOFR : CHAPA[rnd.nextInt(CHAPA.length)];
            boolean faceZ = side < 2;
            float bhx = (x1 - x0) * 0.5f + 0.4f, bhz = (z1 - z0) * 0.5f + 0.4f;
            B.addFrustumAt((x0 + x1) * 0.5f, (z0 + z1) * 0.5f, top, bhx, bhz, top + 1.6f,
                    faceZ ? 0.1f : bhx, faceZ ? bhz : 0.1f, roof[0], roof[1], roof[2]);
            addCol(x0, z0, x1, z1);
        }
    }

    // Caja con fachada: planta baja de local (opcional) y pisos con ventanas. Devuelve la altura del techo.
    // roofMode: 0 = techo plano con detalles, 1 = techo plano liso, 2 = sin techo (lo pone quien llama)
    private static float cityBox(int side, float x0, float x1, float z0, float z1, float yb,
                                 int floors, boolean shopGround, float[] wall, float[] shop,
                                 int roofMode, Random rnd) {
        boolean faceZ = side < 2;
        float len = faceZ ? x1 - x0 : z1 - z0;
        float kk = side == SIDE_S ? z0 : (side == SIDE_N ? z1 : (side == SIDE_W ? x0 : x1));
        int sg = (side & 1) == 0 ? -1 : 1;
        float ua = faceZ ? x0 : z0, ub = faceZ ? x1 : z1;
        int n = Math.max(2, (int) (len / 3.2f));
        curWin = (hash((int) (x0 * 2f) + 7, (int) (z0 * 2f) + 9) >> 3) % 24;
        float y = yb;
        int f0 = 0;
        if (shopGround) {
            int sh = hash((int) (x0 * 2f) + 51, (int) (z0 * 2f) + 53);
            if (len >= 7.5f && (sh >> 5) % 100 < 35) {
                photoShop(side, x0, x1, z0, z1, y, shop, sh);
            } else {
                curGarage = (sh >> 21) % 100 < 14 && len >= 7f;
                shopFront(side, x0, x1, z0, z1, y, SHOP_H, true, shop, -1);
                curGarage = false;
                awning(side, x0, x1, z0, z1, y, shop);
            }
            y += SHOP_H;
            f0 = 1;
        }
        boolean balc = floors - f0 >= 2 && rnd.nextInt(100) < 35;
        int mh = hash((int) (x0 * 2f) + 31, (int) (z0 * 2f) + 37);
        int upper = floors - f0;
        if (upper > 0 && (mh >> 4) % 100 < 55) {
            // fachada de foto: un módulo (ventana + piso) que se repite a lo ancho y a lo alto
            int fm = M_FACHADA_A + (mh >> 12) % 4;
            int vi = (curSeed + fm * 7) % 2;
            float asp = AtlasData.FACHADA_ASPECT[(fm - M_FACHADA_A) * 2 + vi];
            int ncol = Math.max(1, Math.round(len / (asp * FLOOR_H)));
            tu0 = 0f;
            tv0 = 0f;
            tu1 = ncol;
            tv1 = upper;
            atlasQuad(fm, faceZ, kk, sg, ua, ub, y, y + upper * FLOOR_H);
            use(M_PLAIN);
            y += upper * FLOOR_H;
        } else {
            for (int f = f0; f < floors; f++) {
                facadeBand(side, x0, x1, z0, z1, y, FLOOR_H, 0.9f, 1.5f, n, 1.4f, wall, GLASS);
                if (balc && f > f0) balcony(side, x0, x1, z0, z1, y);
                y += FLOOR_H;
            }
        }
        sidesOf(side, x0, x1, z0, z1, yb, y, wall);
        if (roofMode < 2) {
            use(M_CEMENTO);
            B.addTopQuad(x0, z0, x1, z1, y, 0.40f, 0.40f, 0.42f);
            use(M_PLAIN);
        }
        if (roofMode == 0) {
            float w = x1 - x0, d = z1 - z0;
            if (w > 7f && d > 7f && rnd.nextInt(100) < 45) {
                float rx = x0 + 1f + rnd.nextFloat() * (w - 5f);
                float rz = z0 + 1f + rnd.nextFloat() * (d - 5f);
                B.addBox(rx, y, rz, rx + 3f, y + 2.6f, rz + 3f, 0.55f, 0.55f, 0.57f);
            }
            if (w > 7f && d > 7f && rnd.nextInt(100) < 30) {
                B.addPrism(x0 + w * 0.7f, z0 + d * 0.7f, y, 0.9f, y + 1.6f, 0.9f, 8, false,
                        0.70f, 0.72f, 0.74f);
            }
        }
        return y;
    }

    private static void awning(int side, float x0, float x1, float z0, float z1, float y0, float[] shop) {
        boolean faceZ = side < 2;
        float k = side == SIDE_S ? z0 : (side == SIDE_N ? z1 : (side == SIDE_W ? x0 : x1));
        int sign = (side & 1) == 0 ? -1 : 1;
        float u0 = faceZ ? x0 : z0, u1 = faceZ ? x1 : z1;
        float o0 = sign < 0 ? k - 1.3f : k, o1 = sign < 0 ? k : k + 1.3f;
        float ay0 = y0 + 2.9f, ay1 = ay0 + 0.25f;
        if (faceZ) B.addBox(u0, ay0, o0, u1, ay1, o1, shop[0], shop[1], shop[2]);
        else B.addBox(o0, ay0, u0, o1, ay1, u1, shop[0], shop[1], shop[2]);
    }

    // Balcón: losa angosta que sale de la fachada
    private static void balcony(int side, float x0, float x1, float z0, float z1, float y) {
        boolean faceZ = side < 2;
        float k = side == SIDE_S ? z0 : (side == SIDE_N ? z1 : (side == SIDE_W ? x0 : x1));
        int sign = (side & 1) == 0 ? -1 : 1;
        float u0 = faceZ ? x0 : z0, u1 = faceZ ? x1 : z1;
        float mid = (u0 + u1) * 0.5f, half = (u1 - u0) * 0.3f;
        float o0 = sign < 0 ? k - 1.1f : k, o1 = sign < 0 ? k : k + 1.1f;
        if (faceZ) B.addBox(mid - half, y, o0, mid + half, y + 0.15f, o1, 0.75f, 0.75f, 0.73f);
        else B.addBox(o0, y, mid - half, o1, y + 0.15f, mid + half, 0.75f, 0.75f, 0.73f);
    }

    // Ala trasera de un edificio: cuatro paredes lisas y techo
    private static void plainBox(float x0, float x1, float z0, float z1, float y0, float y1, float[] wall) {
        plainFace(0, x0, x1, z0, z1, y0, y1, dark(wall, 0.85f));
        plainFace(1, x0, x1, z0, z1, y0, y1, dark(wall, 0.88f));
        plainFace(2, x0, x1, z0, z1, y0, y1, dark(wall, 0.80f));
        plainFace(3, x0, x1, z0, z1, y0, y1, dark(wall, 0.80f));
        use(M_CEMENTO);
        B.addTopQuad(x0, z0, x1, z1, y1, 0.40f, 0.40f, 0.42f);
        use(M_PLAIN);
    }

    private static void lowWall(int side, float ua, float ub, float v, float y, float h, float[] c) {
        if (ub - ua < 0.2f) return;
        mapRect(side, ua, ub, v, v + 0.3f);
        use(M_CEMENTO);
        B.addBox(rx0, y, rz0, rx1, y + h, rz1, c[0], c[1], c[2]);
        use(M_PLAIN);
        addCol(rx0, rz0, rx1, rz1);
    }

    // Lote vacío con un murito al frente, entrada ancha y algunos autos
    private void emptyLot(int side, float u0, float u1, Random rnd) {
        float mid = (u0 + u1) * 0.5f;
        lowWall(side, u0, mid - 2.5f, 0f, CURB, 1.0f, WALL);
        lowWall(side, mid + 2.5f, u1, 0f, CURB, 1.0f, WALL);
        // antes acá se ponían autos; se conserva el azar para que el mapa no cambie
        int n = rnd.nextInt(4);
        for (int k = 0; k < n; k++) {
            rnd.nextFloat();
            rnd.nextFloat();
            rnd.nextInt(CAR_SEQ);
        }
        int hc = hash((int) (u0 * 2f) + 61, (int) (ix0 + iz0) + 67);
        if ((hc >> 4) % 100 < 65) {
            int cnt = 1 + (hc >> 11) % 3;
            for (int k = 0; k < cnt; k++) {
                float uu = u0 + 2f + ((hc >> (13 + k * 4)) & 15) / 16f * (u1 - u0 - 4f);
                float vv = 3f + ((hc >> (17 + k * 3)) & 7) * 1.6f;
                mapRect(side, uu, uu, vv, vv);
                int cell = (hc >> (5 + k * 3)) % 8;
                crate(rx0, rz0, CURB, 1.0f, cell == 6 ? 0.2f : 1.0f, cell);
            }
        }
    }

    // Estacionamiento: filas de cajones con líneas, pasillos y algunos autos
    private void parking(Random rnd) {
        float y = CURB;
        use(M_ASFALTO);
        B.addTopQuad(ix0, iz0, ix1, iz0 + 4f, y, PARK[0], PARK[1], PARK[2]);
        float z = iz0 + 4f;
        while (z + 16f <= iz1 - 1.99f) {
            stallRow(ix0, ix1, z, z + 5f, y, rnd);
            stallRow(ix0, ix1, z + 5f, z + 10f, y, rnd);
            B.addTopQuad(ix0, z + 10f, ix1, z + 16f, y, PARK[0], PARK[1], PARK[2]);
            z += 16f;
        }
        B.addTopQuad(ix0, z, ix1, iz1, y, PARK[0], PARK[1], PARK[2]);
        use(M_PLAIN);
        for (float x = ix0 + 10f; x < ix1 - 4f; x += 26f) {
            lamp(x, iz0 + 2f);
            lamp(x, iz1 - 2f);
        }
    }

    private static void stallRow(float x0, float x1, float za, float zb, float y, Random rnd) {
        float step = 2.7f, lw = 0.12f;
        use(M_ASFALTO);
        B.addTopQuad(x0, za, x0 + 1f, zb, y, PARK[0], PARK[1], PARK[2]);
        float x = x0 + 1f;
        while (x + step < x1 - 1f) {
            use(M_PLAIN);
            B.addTopQuad(x, za, x + lw, zb, y, LINEW[0], LINEW[1], LINEW[2]);
            use(M_ASFALTO);
            B.addTopQuad(x + lw, za, x + step, zb, y, PARK[0], PARK[1], PARK[2]);
            if (rnd.nextInt(100) < 22) rnd.nextInt(CAR_SEQ);   // sin autos, mismo azar
            x += step;
        }
        use(M_PLAIN);
        B.addTopQuad(x, za, x + lw, zb, y, LINEW[0], LINEW[1], LINEW[2]);
        use(M_ASFALTO);
        B.addTopQuad(x + lw, za, x1, zb, y, PARK[0], PARK[1], PARK[2]);
        use(M_PLAIN);
    }

    // Playón de cemento con baldosas grandes, faroles, bancos y árboles en macetones
    private void concrete(Random rnd) {
        float y = CURB;
        use(M_CEMENTO);
        for (float x = ix0; x < ix1 - 0.01f; x += 8f) {
            for (float z = iz0; z < iz1 - 0.01f; z += 8f) {
                boolean a = (((int) ((x - ix0) / 8f)) + ((int) ((z - iz0) / 8f))) % 2 == 0;
                float[] cc = a ? CONC_A : CONC_B;
                B.addTopQuad(x, z, Math.min(x + 8f, ix1), Math.min(z + 8f, iz1), y, cc[0], cc[1], cc[2]);
            }
        }
        use(M_PLAIN);
        lamp(ix0 + 4f, iz0 + 4f);
        lamp(ix1 - 4f, iz0 + 4f);
        lamp(ix0 + 4f, iz1 - 4f);
        lamp(ix1 - 4f, iz1 - 4f);
        float cx = (ix0 + ix1) * 0.5f, cz = (iz0 + iz1) * 0.5f;
        bench(cx - 6f, cz - 10f, y, true);
        bench(cx + 6f, cz - 10f, y, true);
        bench(cx - 6f, cz + 10f, y, true);
        bench(cx + 6f, cz + 10f, y, true);
        for (int k = 0; k < 8; k++) {
            float px = ix0 + 9f + rnd.nextFloat() * (ix1 - ix0 - 18f);
            float pz = iz0 + 9f + rnd.nextFloat() * (iz1 - iz0 - 18f);
            B.addPost(px - 1.1f, y, pz - 1.1f, px + 1.1f, y + 0.45f, pz + 1.1f,
                    STONE[0], STONE[1], STONE[2]);
            tree(px, pz, y + 0.45f, rnd);
            addCol(px - 1.1f, pz - 1.1f, px + 1.1f, pz + 1.1f);
        }
    }

    // ---------- Barrio: casas, cercos y kioscos ----------

    // Función 6: manzana de casas, con laguna en algunas
    private void barrioHouses(int c, int r, Random rnd) {
        int h = hash(c + 5, r + 9);
        fenceType = (h % 100) < 30 ? FENCE_WALL : FENCE_WIRE;
        fenceBrick = ((h / 100) & 1) == 0;
        float d = 26f;
        if (hasLagoon(c, r)) {
            float cx = (ix0 + ix1) * 0.5f, cz = (iz0 + iz1) * 0.5f;
            float hh = 10f + (h % 5);
            float cut = hh * 0.4f;
            float kx0 = cx - hh, kx1 = cx + hh, kz0 = cz - hh, kz1 = cz + hh;
            use(M_PASTO);
            B.addTopQuad(ix0, iz0, kx0, iz1, BARRIO_Y, GRASS_DRY[0], GRASS_DRY[1], GRASS_DRY[2]);
            B.addTopQuad(kx1, iz0, ix1, iz1, BARRIO_Y, GRASS_DRY[0], GRASS_DRY[1], GRASS_DRY[2]);
            B.addTopQuad(kx0, iz0, kx1, kz0, BARRIO_Y, GRASS_DRY[0], GRASS_DRY[1], GRASS_DRY[2]);
            B.addTopQuad(kx0, kz1, kx1, iz1, BARRIO_Y, GRASS_DRY[0], GRASS_DRY[1], GRASS_DRY[2]);
            use(M_PLAIN);
            lagoon(cx, cz, hh, cut, BARRIO_Y);
        } else {
            use(M_PASTO);
            B.addTopQuad(ix0, iz0, ix1, iz1, BARRIO_Y, GRASS_DRY[0], GRASS_DRY[1], GRASS_DRY[2]);
            use(M_PLAIN);
        }
        stripLots(SIDE_S, ix0, ix1, d, rnd);
        stripLots(SIDE_N, ix0, ix1, d, rnd);
        stripLots(SIDE_W, iz0 + d, iz1 - d, d, rnd);
        stripLots(SIDE_E, iz0 + d, iz1 - d, d, rnd);
    }

    // Laguna en forma de octógono dentro del cuadrado [cx-h, cx+h] x [cz-h, cz+h]
    private static void lagoon(float cx, float cz, float h, float cut, float gy) {
        float a = h - cut;
        float[] w = WATER, m = MUD;
        B.addTopQuad(cx - a, cz - h, cx + a, cz + h, LAG_Y, w[0], w[1], w[2]);
        B.addTopQuad(cx - h, cz - a, cx - a, cz + a, LAG_Y, w[0], w[1], w[2]);
        B.addTopQuad(cx + a, cz - a, cx + h, cz + a, LAG_Y, w[0], w[1], w[2]);
        B.addTopTri(cx - a, cz - h, cx - h, cz - a, cx - a, cz - a, LAG_Y, w[0], w[1], w[2]);
        B.addTopTri(cx + a, cz - h, cx + h, cz - a, cx + a, cz - a, LAG_Y, w[0], w[1], w[2]);
        B.addTopTri(cx - a, cz + h, cx - h, cz + a, cx - a, cz + a, LAG_Y, w[0], w[1], w[2]);
        B.addTopTri(cx + a, cz + h, cx + h, cz + a, cx + a, cz + a, LAG_Y, w[0], w[1], w[2]);
        // esquinas del cuadrado a nivel del piso
        use(M_BARRO);
        B.addTopTri(cx - h, cz - h, cx - a, cz - h, cx - h, cz - a, gy, m[0], m[1], m[2]);
        B.addTopTri(cx + h, cz - h, cx + a, cz - h, cx + h, cz - a, gy, m[0], m[1], m[2]);
        B.addTopTri(cx - h, cz + h, cx - a, cz + h, cx - h, cz + a, gy, m[0], m[1], m[2]);
        B.addTopTri(cx + h, cz + h, cx + a, cz + h, cx + h, cz + a, gy, m[0], m[1], m[2]);
        // bordes
        B.addFaceZ(cx - a, cx + a, LAG_Y, gy, cz - h, 1, m[0], m[1], m[2]);
        B.addFaceZ(cx - a, cx + a, LAG_Y, gy, cz + h, -1, m[0], m[1], m[2]);
        B.addFaceX(cz - a, cz + a, LAG_Y, gy, cx - h, 1, m[0], m[1], m[2]);
        B.addFaceX(cz - a, cz + a, LAG_Y, gy, cx + h, -1, m[0], m[1], m[2]);
        float q = 0.70711f;
        B.addWall(cx - a, cz - h, cx - h, cz - a, LAG_Y, gy, q, q, m[0], m[1], m[2]);
        B.addWall(cx + a, cz - h, cx + h, cz - a, LAG_Y, gy, -q, q, m[0], m[1], m[2]);
        B.addWall(cx - a, cz + h, cx - h, cz + a, LAG_Y, gy, q, -q, m[0], m[1], m[2]);
        B.addWall(cx + a, cz + h, cx + h, cz + a, LAG_Y, gy, -q, -q, m[0], m[1], m[2]);
        use(M_PLAIN);
        lagOn = true;
        lagCx = cx;
        lagCz = cz;
        lagH = h;
        lagC = cut;
    }

    private void barrioLot(int side, float u0, float u1, int i, int n, Random rnd) {
        float mid = (u0 + u1) * 0.5f;
        bridge(side, mid - 1.2f, mid + 1.2f, rnd.nextBoolean());
        if (i > 0 && i < n - 1 && rnd.nextInt(9) == 0) {
            kiosk(side, u0, u1, rnd);
            return;
        }
        barrioHouse(side, u0, u1, rnd);
        // frente con portón en el medio
        fenceLine(side, u0 + 0.1f, 0.2f, mid - 1.2f, 0.2f);
        fenceLine(side, mid + 1.2f, 0.2f, u1 - 0.1f, 0.2f);
    }

    // Casa de ladrillo (a la vista) o con revoque, techo de chapa
    private void barrioHouse(int side, float u0, float u1, Random rnd) {
        boolean brick = rnd.nextInt(100) < 65;
        curWall = brick ? M_LADRILLO : M_REVOQUE;
        float[] wall = brick ? BRICK[rnd.nextInt(BRICK.length)] : FACADE[rnd.nextInt(FACADE.length)];
        float[] roof = CHAPA[rnd.nextInt(CHAPA.length)];
        float m = 1.4f + rnd.nextFloat() * 1.0f;
        float sb = 3.0f + rnd.nextFloat() * 1.5f;
        float hd = 8f + rnd.nextFloat() * 4f;
        float hh = 2.7f + rnd.nextFloat() * 0.4f;
        float y0 = BARRIO_Y, yt = BARRIO_Y + hh;

        mapRect(side, u0 + m, u1 - m, sb, sb + hd);
        float x0 = rx0, x1 = rx1, z0 = rz0, z1 = rz1;
        boolean faceZ = side < 2;
        float len = faceZ ? x1 - x0 : z1 - z0;
        int nWin = Math.max(2, (int) (len / 3.2f));
        int hp = hash((int) (x0 * 2f) + 11, (int) (z0 * 2f) + 13);
        curWin = (hp >> 3) % 24;
        curDoorSlot = (hp >> 7) % nWin;
        curDoorCell = (hp >> 11) % 32;
        curGarageSlot = ((hp >> 15) % 100 < 28 && len / nWin >= 3.0f) ? (curDoorSlot + 1) % nWin : -1;
        curGarageCell = (hp >> 19) % 4;
        facadeBand(side, x0, x1, z0, z1, y0, hh, 0.9f, 1.3f, nWin, 1.3f, wall, GLASS);
        curDoorSlot = -1;
        curGarageSlot = -1;
        sidesOf(side, x0, x1, z0, z1, y0, yt, wall);
        curWall = M_REVOQUE;

        // techo de chapa: a dos aguas (la mayoría) o a cuatro aguas
        boolean hip = rnd.nextInt(5) == 0;
        float bhx = (x1 - x0) * 0.5f + 0.4f, bhz = (z1 - z0) * 0.5f + 0.4f;
        float thx, thz, rise;
        if (hip) {
            thx = Math.max(0.3f, bhx - 2.5f);
            thz = Math.max(0.3f, bhz - 2.5f);
            rise = 1.3f;
        } else if (faceZ) {
            thx = 0.1f;
            thz = bhz;
            rise = 1.2f + rnd.nextFloat() * 0.5f;
        } else {
            thx = bhx;
            thz = 0.1f;
            rise = 1.2f + rnd.nextFloat() * 0.5f;
        }
        use(!hip && faceZ ? M_CHAPA_Y : M_CHAPA);
        B.addFrustumAt((x0 + x1) * 0.5f, (z0 + z1) * 0.5f, yt, bhx, bhz, yt + rise, thx, thz,
                roof[0], roof[1], roof[2]);
        use(M_PLAIN);
        addCol(x0, z0, x1, z1);

        // galería con techo de chapa en algunas casas
        if (rnd.nextInt(100) < 30) {
            mapRect(side, u0 + m - 0.2f, u1 - m + 0.2f, sb - 2.4f, sb);
            use(M_CHAPA);
            B.addBox(rx0, y0 + 2.4f, rz0, rx1, y0 + 2.55f, rz1, roof[0], roof[1], roof[2]);
            use(M_MADERA);
            float pu = u0 + m + 0.1f;
            mapRect(side, pu - 0.06f, pu + 0.06f, sb - 2.2f - 0.06f, sb - 2.2f + 0.06f);
            B.addPost(rx0, y0, rz0, rx1, y0 + 2.4f, rz1, WOOD[0], WOOD[1], WOOD[2]);
            pu = u1 - m - 0.1f;
            mapRect(side, pu - 0.06f, pu + 0.06f, sb - 2.2f - 0.06f, sb - 2.2f + 0.06f);
            B.addPost(rx0, y0, rz0, rx1, y0 + 2.4f, rz1, WOOD[0], WOOD[1], WOOD[2]);
            use(M_PLAIN);
        }

        // un árbol en el jardín de algunas casas
        if (rnd.nextInt(3) == 0) {
            float uu = u0 + (u1 - u0) * 0.2f;
            mapRect(side, uu, uu, 1.6f, 1.6f);
            tree(rx0, rz0, BARRIO_Y, rnd);
        }
    }

    // Kiosco: cuerpo chico con ventanón, toldo y cartel
    private void kiosk(int side, float u0, float u1, Random rnd) {
        float[] body = rnd.nextBoolean() ? BRICK[rnd.nextInt(BRICK.length)]
                : FACADE[rnd.nextInt(FACADE.length)];
        float[] shop = SHOP[rnd.nextInt(SHOP.length)];
        float uc = (u0 + u1) * 0.5f, yb = BARRIO_Y, h = 3.2f;
        curWall = isBrick(body) ? M_LADRILLO : M_REVOQUE;

        mapRect(side, uc - 2.5f, uc + 2.5f, 0.9f, 5.4f);
        float x0 = rx0, x1 = rx1, z0 = rz0, z1 = rz1;
        shopFront(side, x0, x1, z0, z1, yb, h, false, body, 0);
        sidesOf(side, x0, x1, z0, z1, yb, yb + h, body);
        curWall = M_REVOQUE;
        float[] roof = CHAPA[rnd.nextInt(CHAPA.length)];
        use(M_CHAPA);
        B.addTopQuad(x0, z0, x1, z1, yb + h, roof[0], roof[1], roof[2]);
        use(M_PLAIN);
        addCol(x0, z0, x1, z1);

        mapRect(side, uc - 2.8f, uc + 2.8f, 0.2f, 0.9f);
        B.addBox(rx0, yb + 1.95f, rz0, rx1, yb + 2.15f, rz1, shop[0], shop[1], shop[2]);
        int hk = hash((int) (uc * 2f) + 71, (int) (ix0 + iz0) + 73);
        if ((hk >> 3) % 100 < 55) {
            mapRect(side, uc + 3.2f, uc + 3.2f, 2.0f, 2.0f);
            crate(rx0, rz0, BARRIO_Y, 0.9f, 0.9f, (hk >> 9) % 6);
        }
    }

    // Línea de cerco entre dos puntos (u, v) del lote: alambrado con postes o muro
    private void fenceLine(int side, float ua, float va, float ub, float vb) {
        float yb = BARRIO_Y;
        if (fenceType == FENCE_WALL) {
            float[] c = fenceBrick ? BRICK[0] : CEMENT;
            float t = 0.12f;
            if (Math.abs(ub - ua) >= Math.abs(vb - va)) mapRect(side, ua, ub, va - t, va + t);
            else mapRect(side, ua - t, ua + t, va, vb);
            use(fenceBrick ? M_LADRILLO : M_CEMENTO);
            B.addBox(rx0, yb, rz0, rx1, yb + 1.9f, rz1, c[0], c[1], c[2]);
            use(M_PLAIN);
            addCol(rx0, rz0, rx1, rz1);
            return;
        }
        float len = (float) Math.sqrt((ub - ua) * (ub - ua) + (vb - va) * (vb - va));
        if (len < 0.3f) return;
        int np = Math.max(2, (int) Math.ceil(len / 4f) + 1);
        use(M_MADERA);
        for (int k = 0; k < np; k++) {
            float f = (float) k / (np - 1);
            float pu = ua + (ub - ua) * f, pv = va + (vb - va) * f;
            mapRect(side, pu - 0.05f, pu + 0.05f, pv - 0.05f, pv + 0.05f);
            B.addPost(rx0, yb, rz0, rx1, yb + 1.3f, rz1, WOOD[0], WOOD[1], WOOD[2]);
        }
        use(M_PLAIN);
        mapRect(side, ua, ua, va, va);
        float ax = rx0, az = rz0;
        mapRect(side, ub, ub, vb, vb);
        B.addRibbon(ax, az, rx0, rz0, yb + 0.5f, yb + 0.6f, WIRE[0], WIRE[1], WIRE[2]);
        B.addRibbon(ax, az, rx0, rz0, yb + 1.0f, yb + 1.1f, WIRE[0], WIRE[1], WIRE[2]);
        float t = 0.1f;
        if (Math.abs(ub - ua) >= Math.abs(vb - va)) mapRect(side, ua, ub, va - t, va + t);
        else mapRect(side, ua - t, ua + t, va, vb);
        addCol(rx0, rz0, rx1, rz1);
    }

    // Cerco que separa lotes vecinos (solo en la parte de las casas, el fondo queda abierto)
    private void divider(int side, float u) {
        fenceLine(side, u, 0.3f, u, 17.5f);
    }

    // Postes de luz de madera sobre la vereda de tierra
    private static void postes(float bx0, float bx1, float bz0, float bz1) {
        for (float x = bx0 + 14f; x < bx1 - 10f; x += 28f) {
            poste(x, bz0 + 1.65f);
            poste(x + 14f, bz1 - 1.65f);
        }
    }

    private static void poste(float x, float z) {
        use(M_MADERA);
        B.addPost(x - 0.1f, BARRIO_Y, z - 0.1f, x + 0.1f, 6.5f, z + 0.1f, WOOD[0], WOOD[1], WOOD[2]);
        B.addBox(x - 0.7f, 6.1f, z - 0.05f, x + 0.7f, 6.25f, z + 0.05f, WOOD[0], WOOD[1], WOOD[2]);
        use(M_PLAIN);
        B.addBox(x - 0.2f, 6.5f, z - 0.2f, x + 0.2f, 6.7f, z + 0.2f, LAMP[0], LAMP[1], LAMP[2]);
        addCol(x - 0.15f, z - 0.15f, x + 0.15f, z + 0.15f);
    }

    // ---------- Manzanas especiales ----------

    private static void ovClear() {
        ovlN = 0;
    }

    // Material según el color de la paleta (así no hay que indicarlo en cada llamada)
    private static int matOf(float[] c) {
        if (c == PAVE || c == CONC_A || c == CONC_B) return M_BALDOSA;
        if (c == CEMENT || c == PATIO) return M_CEMENTO;
        if (c == ORN) return M_ORNAMENTO;
        if (c == DIRTPATH || c == FIELD_DIRT) return M_ARENA;
        if (c == DIRT || c == VEREDA_T) return M_TIERRA;
        if (c == MUD) return M_BARRO;
        if (c == GRASS || c == GRASS_DRY || c == FIELD_GRASS) return M_PASTO;
        if (c == PARK || c == ASPHALT) return M_ASFALTO;
        return M_PLAIN;
    }

    private static void ov(float x0, float z0, float x1, float z1, float[] c) {
        if (ovlN * 8 + 8 > ovl.length) ovl = Arrays.copyOf(ovl, ovl.length * 2);
        int o = ovlN * 8;
        ovl[o] = x0;
        ovl[o + 1] = z0;
        ovl[o + 2] = x1;
        ovl[o + 3] = z1;
        ovl[o + 4] = c[0];
        ovl[o + 5] = c[1];
        ovl[o + 6] = c[2];
        ovl[o + 7] = matOf(c);
        ovlN++;
    }

    // Pinta un rectángulo como grilla: cada celda toma el color (y material) del último rectángulo que la
    // cubre. Así nada se superpone (sin parpadeos). hole = deja un hueco (para una laguna)
    private static void paintGrid(float x0, float z0, float x1, float z1, float y, float[] base,
                                  boolean hole, float hx0, float hz0, float hx1, float hz1) {
        int m = 2 + ovlN * 2 + (hole ? 2 : 0);
        float[] xs = new float[m], zs = new float[m];
        int nx = 0, nz = 0;
        xs[nx++] = x0;
        xs[nx++] = x1;
        zs[nz++] = z0;
        zs[nz++] = z1;
        for (int k = 0; k < ovlN; k++) {
            xs[nx++] = Math.max(x0, Math.min(x1, ovl[k * 8]));
            xs[nx++] = Math.max(x0, Math.min(x1, ovl[k * 8 + 2]));
            zs[nz++] = Math.max(z0, Math.min(z1, ovl[k * 8 + 1]));
            zs[nz++] = Math.max(z0, Math.min(z1, ovl[k * 8 + 3]));
        }
        if (hole) {
            xs[nx++] = Math.max(x0, Math.min(x1, hx0));
            xs[nx++] = Math.max(x0, Math.min(x1, hx1));
            zs[nz++] = Math.max(z0, Math.min(z1, hz0));
            zs[nz++] = Math.max(z0, Math.min(z1, hz1));
        }
        Arrays.sort(xs, 0, nx);
        Arrays.sort(zs, 0, nz);
        int baseMat = matOf(base);
        for (int i = 0; i < nx - 1; i++) {
            if (xs[i + 1] - xs[i] < 0.001f) continue;
            for (int j = 0; j < nz - 1; j++) {
                if (zs[j + 1] - zs[j] < 0.001f) continue;
                float cx = (xs[i] + xs[i + 1]) * 0.5f, cz = (zs[j] + zs[j + 1]) * 0.5f;
                if (hole && cx > hx0 && cx < hx1 && cz > hz0 && cz < hz1) continue;
                float cr = base[0], cg = base[1], cb = base[2];
                int mat = baseMat;
                for (int k = 0; k < ovlN; k++) {
                    int o = k * 8;
                    if (cx > ovl[o] && cx < ovl[o + 2] && cz > ovl[o + 1] && cz < ovl[o + 3]) {
                        cr = ovl[o + 4];
                        cg = ovl[o + 5];
                        cb = ovl[o + 6];
                        mat = (int) ovl[o + 7];
                    }
                }
                use(mat);
                B.addTopQuad(xs[i], zs[j], xs[i + 1], zs[j + 1], y, cr, cg, cb);
            }
        }
        use(M_PLAIN);
    }

    private static void bench(float x, float z, float y, boolean alongX) {
        float hx = alongX ? 0.8f : 0.25f, hz = alongX ? 0.25f : 0.8f;
        use(M_MADERA);
        B.addBox(x - hx, y + 0.4f, z - hz, x + hx, y + 0.5f, z + hz, BENCH[0], BENCH[1], BENCH[2]);
        if (alongX) B.addBox(x - hx, y + 0.5f, z + hz - 0.06f, x + hx, y + 0.95f, z + hz, BENCH[0], BENCH[1], BENCH[2]);
        else B.addBox(x + hx - 0.06f, y + 0.5f, z - hz, x + hx, y + 0.95f, z + hz, BENCH[0], BENCH[1], BENCH[2]);
        use(M_PLAIN);
        B.addPost(x - hx, y, z - hz, x - hx + 0.1f, y + 0.4f, z - hz + 0.1f, POLE[0], POLE[1], POLE[2]);
        B.addPost(x + hx - 0.1f, y, z + hz - 0.1f, x + hx, y + 0.4f, z + hz, POLE[0], POLE[1], POLE[2]);
        addCol(x - hx, z - hz, x + hx, z + hz);
    }

    private static void fountain(float cx, float cz, float y) {
        B.addPrism(cx, cz, y, 4.2f, y + 0.7f, 4.2f, 10, false, STONE[0], STONE[1], STONE[2]);
        B.addPrism(cx, cz, y + 0.5f, 3.7f, y + 0.76f, 3.7f, 10, false, WATERF[0], WATERF[1], WATERF[2]);
        B.addPrism(cx, cz, y + 0.7f, 0.5f, y + 2.4f, 0.5f, 8, false, STONE[0], STONE[1], STONE[2]);
        B.addPrism(cx, cz, y + 2.2f, 0.4f, y + 2.7f, 1.5f, 8, true, STONE[0], STONE[1], STONE[2]);
        B.addPrism(cx, cz, y + 2.6f, 1.3f, y + 2.78f, 1.3f, 8, false, WATERF[0], WATERF[1], WATERF[2]);
        addCol(cx - 4.2f, cz - 4.2f, cx + 4.2f, cz + 4.2f);
    }

    // Árboles repartidos al azar dentro de un rectángulo, esquivando dos franjas (los caminos)
    private static void scatterTrees(float x0, float z0, float x1, float z1, float y, int count,
                                     float cx, float cz, float pathHalf, float clearR, Random rnd) {
        for (int i = 0; i < count; i++) {
            float x = x0 + 3f + rnd.nextFloat() * (x1 - x0 - 6f);
            float z = z0 + 3f + rnd.nextFloat() * (z1 - z0 - 6f);
            if (Math.abs(x - cx) < pathHalf + 1.5f || Math.abs(z - cz) < pathHalf + 1.5f) continue;
            if (Math.abs(x - cx) < clearR && Math.abs(z - cz) < clearR) continue;
            tree(x, z, y, rnd);
        }
    }

    // Función 7: plaza con caminos en cruz, fuente central, bancos, faroles y árboles
    private void plaza(boolean city, Random rnd) {
        float y = city ? CURB : BARRIO_Y;
        float cx = (ix0 + ix1) * 0.5f, cz = (iz0 + iz1) * 0.5f;
        float[] path = city ? PAVE : DIRTPATH;
        ovClear();
        ov(ix0, cz - 3f, ix1, cz + 3f, path);
        ov(cx - 3f, iz0, cx + 3f, iz1, path);
        ov(cx - 8f, cz - 8f, cx + 8f, cz + 8f, ORN);
        paintGrid(ix0, iz0, ix1, iz1, y, city ? GRASS : GRASS_DRY, false, 0, 0, 0, 0);
        fountain(cx, cz, y);
        for (int s = -1; s <= 1; s += 2) {
            bench(cx + 14f * s, cz + 4.2f, y, true);
            bench(cx + 14f * s, cz - 4.2f, y, true);
            bench(cx + 4.2f, cz + 14f * s, y, false);
            bench(cx - 4.2f, cz + 14f * s, y, false);
            lamp(cx + 8.5f * s, cz + 8.5f);
            lamp(cx + 8.5f * s, cz - 8.5f);
        }
        scatterTrees(ix0, iz0, ix1, iz1, y, 40, cx, cz, 3f, 8.5f, rnd);
    }

    // Parque con laguna al medio, caminos en cruz y muchos árboles
    private void park(boolean city, Random rnd) {
        float y = city ? CURB : BARRIO_Y;
        float cx = (ix0 + ix1) * 0.5f, cz = (iz0 + iz1) * 0.5f;
        float h = 11f, cut = 4.4f;
        ovClear();
        ov(ix0, cz - 2f, ix1, cz + 2f, city ? PAVE : DIRTPATH);
        ov(cx - 2f, iz0, cx + 2f, iz1, city ? PAVE : DIRTPATH);
        paintGrid(ix0, iz0, ix1, iz1, y, city ? GRASS : GRASS_DRY, true, cx - h, cz - h, cx + h, cz + h);
        lagoon(cx, cz, h, cut, y);
        for (int s = -1; s <= 1; s += 2) {
            bench(cx + 17f * s, cz + 2.8f, y, true);
            bench(cx + 2.8f, cz + 17f * s, y, false);
            lamp(cx + 17f * s, cz - 3f);
            lamp(cx - 3f, cz + 17f * s);
        }
        scatterTrees(ix0, iz0, ix1, iz1, y, 60, cx, cz, 2f, h + 2f, rnd);
    }

    // Arco de fútbol. dir: hacia dónde mira (+1 mira a +X)
    private static void goal(float x, float z, float y, int dir) {
        float w = 1.8f, hgt = 2.2f, t = 0.06f;
        B.addPost(x - t, y, z - w - t, x + t, y + hgt, z - w + t, LINEW[0], LINEW[1], LINEW[2]);
        B.addPost(x - t, y, z + w - t, x + t, y + hgt, z + w + t, LINEW[0], LINEW[1], LINEW[2]);
        B.addBox(x - t, y + hgt - 0.1f, z - w - t, x + t, y + hgt + 0.05f, z + w + t,
                LINEW[0], LINEW[1], LINEW[2]);
        addCol(x - 0.15f, z - w - 0.15f, x + 0.15f, z - w + 0.15f);
        addCol(x - 0.15f, z + w - 0.15f, x + 0.15f, z + w + 0.15f);
    }

    // Líneas de una cancha centrada en (cx, cz) con mitades hx, hz (ancho de línea 0.3)
    private static void fieldLines(float cx, float cz, float hx, float hz, float pbD, float pbH) {
        float w = 0.3f;
        ov(cx - hx, cz - hz, cx + hx, cz - hz + w, LINEW);
        ov(cx - hx, cz + hz - w, cx + hx, cz + hz, LINEW);
        ov(cx - hx, cz - hz, cx - hx + w, cz + hz, LINEW);
        ov(cx + hx - w, cz - hz, cx + hx, cz + hz, LINEW);
        ov(cx - w * 0.5f, cz - hz, cx + w * 0.5f, cz + hz, LINEW);
        // áreas
        ov(cx - hx, cz - pbH, cx - hx + pbD, cz - pbH + w, LINEW);
        ov(cx - hx, cz + pbH - w, cx - hx + pbD, cz + pbH, LINEW);
        ov(cx - hx + pbD - w, cz - pbH, cx - hx + pbD, cz + pbH, LINEW);
        ov(cx + hx - pbD, cz - pbH, cx + hx, cz - pbH + w, LINEW);
        ov(cx + hx - pbD, cz + pbH - w, cx + hx, cz + pbH, LINEW);
        ov(cx + hx - pbD, cz - pbH, cx + hx - pbD + w, cz + pbH, LINEW);
    }

    // Cancha de barrio: de tierra, con líneas, dos arcos y árboles en las esquinas
    private void cancha(Random rnd) {
        float y = BARRIO_Y;
        float cx = (ix0 + ix1) * 0.5f, cz = (iz0 + iz1) * 0.5f;
        float hx = 26f, hz = 16f;
        ovClear();
        ov(cx - hx, cz - hz, cx + hx, cz + hz, FIELD_DIRT);
        fieldLines(cx, cz, hx, hz, 8f, 8f);
        paintGrid(ix0, iz0, ix1, iz1, y, GRASS_DRY, false, 0, 0, 0, 0);
        goal(cx - hx, cz, y, 1);
        goal(cx + hx, cz, y, -1);
        for (int s = -1; s <= 1; s += 2) {
            tree(ix0 + 6f, cz + 20f * s, y, rnd);
            tree(ix1 - 6f, cz + 20f * s, y, rnd);
            tree(cx + 14f * s, iz0 + 5f, y, rnd);
            tree(cx + 14f * s, iz1 - 5f, y, rnd);
        }
        bench(cx - 8f, cz + hz + 3f, y, true);
        bench(cx + 8f, cz + hz + 3f, y, true);
    }

    // Estadio chico: cancha con líneas, tribunas altas al norte y al sur, muro con portón al sur
    private void stadium() {
        float y = BARRIO_Y;
        float cx = (ix0 + ix1) * 0.5f, cz = (iz0 + iz1) * 0.5f;
        float hx = 32f, hz = 20f;
        ovClear();
        ov(cx - hx, cz - hz, cx + hx, cz + hz, FIELD_GRASS);
        fieldLines(cx, cz, hx, hz, 12f, 12f);
        paintGrid(ix0, iz0, ix1, iz1, y, ORN, false, 0, 0, 0, 0);

        // tribunas: 4 escalones que suben hacia afuera
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 4; i++) {
                float[] col = (i & 1) == 0 ? STAND_A : STAND_B;
                float za = cz + s * (hz + 1f + 2.5f * i), zb = cz + s * (hz + 1f + 2.5f * (i + 1));
                B.addBox(cx - 34f, y, Math.min(za, zb), cx + 34f, y + 0.8f + 0.8f * i, Math.max(za, zb),
                        col[0], col[1], col[2]);
            }
            addCol(cx - 34f, Math.min(cz + s * (hz + 1f), cz + s * (hz + 11f)),
                    cx + 34f, Math.max(cz + s * (hz + 1f), cz + s * (hz + 11f)));
            // grada baja en cada cabecera
            float xa = cx + s * (hx + 1f), xb = cx + s * (hx + 3.5f);
            B.addBox(Math.min(xa, xb), y, cz - hz - 1f, Math.max(xa, xb), y + 1.0f, cz + hz + 1f,
                    STAND_B[0], STAND_B[1], STAND_B[2]);
            addCol(Math.min(xa, xb), cz - hz - 1f, Math.max(xa, xb), cz + hz + 1f);
            goal(cx + s * hx, cz, y, -s);
        }

        // muro perimetral con portón al sur
        float w = 40f, t = 0.5f, hgt = 3.5f;
        use(M_LADRILLO);
        B.addBox(cx - w, y, cz - w - t, cx + w, y + hgt, cz - w, BRICK[0][0], BRICK[0][1], BRICK[0][2]);
        B.addBox(cx - w - t, y, cz - w, cx - w, y + hgt, cz + w, BRICK[0][0], BRICK[0][1], BRICK[0][2]);
        B.addBox(cx + w, y, cz - w, cx + w + t, y + hgt, cz + w, BRICK[0][0], BRICK[0][1], BRICK[0][2]);
        B.addBox(cx - w, y, cz + w, cx - 5f, y + hgt, cz + w + t, BRICK[0][0], BRICK[0][1], BRICK[0][2]);
        B.addBox(cx + 5f, y, cz + w, cx + w, y + hgt, cz + w + t, BRICK[0][0], BRICK[0][1], BRICK[0][2]);
        use(M_PLAIN);
        addCol(cx - w, cz - w - t, cx + w, cz - w);
        addCol(cx - w - t, cz - w, cx - w, cz + w);
        addCol(cx + w, cz - w, cx + w + t, cz + w);
        addCol(cx - w, cz + w, cx - 5f, cz + w + t);
        addCol(cx + 5f, cz + w, cx + w, cz + w + t);

        // torres de iluminación
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                float px = cx + sx * 37f, pz = cz + sz * 37f;
                use(M_METAL);
                B.addPost(px - 0.15f, y, pz - 0.15f, px + 0.15f, y + 16f, pz + 0.15f,
                        POLE[0], POLE[1], POLE[2]);
                use(M_PLAIN);
                B.addBox(px - 1.5f, y + 16f, pz - 0.6f, px + 1.5f, y + 16.5f, pz + 0.6f,
                        LAMP[0], LAMP[1], LAMP[2]);
                addCol(px - 0.2f, pz - 0.2f, px + 0.2f, pz + 0.2f);
            }
        }
    }

    // Iglesia con torre, mirando al norte (hacia la plaza)
    private void church() {
        float y = CURB;
        float cx = (ix0 + ix1) * 0.5f;
        use(M_ORNAMENTO);
        B.addTopQuad(ix0, iz0, ix1, iz1, y, ORN[0], ORN[1], ORN[2]);
        use(M_PLAIN);

        float zf = iz0 + 8f;
        // nave
        float nx0 = cx - 8f, nx1 = cx + 8f, nz0 = zf + 3f, nz1 = zf + 33f, nh = 9f;
        plainFace(0, nx0, nx1, nz0, nz1, y, y + nh, dark(CREAM, 0.95f));
        plainFace(1, nx0, nx1, nz0, nz1, y, y + nh, dark(CREAM, 0.88f));
        curWin = 8;
        facadeBand(SIDE_W, nx0, nx1, nz0, nz1, y, nh, 3f, 3.5f, 5, 1.4f, CREAM, GLASS);
        facadeBand(SIDE_E, nx0, nx1, nz0, nz1, y, nh, 3f, 3.5f, 5, 1.4f, CREAM, GLASS);
        B.addFrustumAt(cx, (nz0 + nz1) * 0.5f, y + nh, 8.4f, 15.4f, y + nh + 4.2f, 0.1f, 15.4f,
                ROOFR[0], ROOFR[1], ROOFR[2]);
        addCol(nx0, nz0, nx1, nz1);

        // torre con la puerta
        float tx0 = cx - 4.5f, tx1 = cx + 4.5f, tz0 = zf, tz1 = zf + 9f, th = 22f;
        curDoorSlot = 0;
        curDoorCell = 1;
        curDoorW = 2.4f;
        curDoorH = 3.6f;
        facadeBand(SIDE_S, tx0, tx1, tz0, tz1, y, 5f, 0f, 3.6f, 1, 2.6f, CREAM, DOOR);
        curDoorSlot = -1;
        curDoorW = 1.1f;
        curDoorH = 2.1f;
        plainFace(0, tx0, tx1, tz0, tz1, y + 5f, y + th, CREAM);
        plainFace(1, tx0, tx1, tz0, tz1, y, y + th, dark(CREAM, 0.88f));
        plainFace(2, tx0, tx1, tz0, tz1, y, y + th, dark(CREAM, 0.80f));
        plainFace(3, tx0, tx1, tz0, tz1, y, y + th, dark(CREAM, 0.80f));
        B.addFrustumAt(cx, (tz0 + tz1) * 0.5f, y + th, 5.2f, 5.2f, y + th + 7f, 0.2f, 0.2f,
                ROOFR[0], ROOFR[1], ROOFR[2]);
        B.addBox(cx - 0.08f, y + th + 7f, (tz0 + tz1) * 0.5f - 0.08f, cx + 0.08f, y + th + 8.8f,
                (tz0 + tz1) * 0.5f + 0.08f, LAMP[0], LAMP[1], LAMP[2]);
        B.addBox(cx - 0.5f, y + th + 8.0f, (tz0 + tz1) * 0.5f - 0.08f, cx + 0.5f, y + th + 8.15f,
                (tz0 + tz1) * 0.5f + 0.08f, LAMP[0], LAMP[1], LAMP[2]);
        addCol(tx0, tz0, tx1, tz1);
    }

    // ---------- Vegetación y mobiliario ----------

    private void sidewalkTrees(float bx0, float bx1, float bz0, float bz1, float spacing, Random rnd) {
        float t = 1.2f;
        for (float x = bx0 + 9f; x < bx1 - 8f; x += spacing) {
            if (rnd.nextInt(4) != 0) tree(x, bz0 + t, CURB, rnd);
            if (rnd.nextInt(4) != 0) tree(x, bz1 - t, CURB, rnd);
        }
        for (float z = bz0 + 9f; z < bz1 - 8f; z += spacing) {
            if (rnd.nextInt(4) != 0) tree(bx0 + t, z, CURB, rnd);
            if (rnd.nextInt(4) != 0) tree(bx1 - t, z, CURB, rnd);
        }
    }

    // Función 7: árbol con tronco de corteza (claro u oscuro) y copa redonda de hojas (clara u oscura).
    // Hay tres formas: redondo, alto y ovalado, bajo y ancho. El azar de la posición se conserva
    private static void tree(float x, float z, float y, Random rnd) {
        float s = 0.9f + rnd.nextFloat() * 0.4f;
        float g = rnd.nextFloat() * 0.12f;
        int h = hash((int) (x * 4f) + 17, (int) (z * 4f) + 29);
        int q = h % 100;
        int kind = q < 55 ? 0 : (q < 80 ? 1 : 2);
        boolean darkLeaf = ((h >> 8) & 1) == 1, darkTrunk = ((h >> 9) & 1) == 1;
        float th, cy, rx, ry;
        if (kind == 0) {
            th = 2.4f; cy = 3.9f; rx = 1.9f; ry = 1.6f;
        } else if (kind == 1) {
            th = 2.2f; cy = 4.5f; rx = 1.2f; ry = 2.5f;
        } else {
            th = 2.0f; cy = 3.3f; rx = 2.5f; ry = 1.4f;
        }
        use(darkTrunk ? M_TRONCO_B : M_TRONCO_A);
        B.addPrism(x, z, y, 0.24f, y + th, 0.17f, 6, false, false, TRUNK[0], TRUNK[1], TRUNK[2]);
        use(darkLeaf ? M_HOJAS_B : M_HOJAS_A);
        float lr = darkLeaf ? 0.10f + g * 0.5f : 0.20f + g;
        float lg = darkLeaf ? 0.32f + g * 0.5f : 0.50f + g;
        float lb = darkLeaf ? 0.10f : 0.20f;
        Random jr = new Random(h);
        B.addBlob(x, y + cy, z, rx * s, ry * s, rx * s, 7, 4, 0.08f, jr, lr, lg, lb);
        if (kind == 0 && ((h >> 10) & 1) == 1) {
            float ox = ((h >> 11) & 1) == 1 ? 1.1f : -1.1f;
            float oz = ((h >> 12) & 1) == 1 ? 0.8f : -0.8f;
            B.addBlob(x + ox * s, y + cy + 0.7f * s, z + oz * s, 1.1f * s, 0.95f * s, 1.1f * s,
                    6, 3, 0.08f, jr, lr, lg, lb);
        }
        use(M_PLAIN);
        addCol(x - 0.25f, z - 0.25f, x + 0.25f, z + 0.25f);
    }

    private static void lamp(float x, float z) {
        use(M_METAL);
        B.addPost(x - 0.07f, CURB, z - 0.07f, x + 0.07f, 7.0f, z + 0.07f, POLE[0], POLE[1], POLE[2]);
        use(M_PLAIN);
        B.addBox(x - 0.30f, 6.8f, z - 0.15f, x + 0.30f, 7.05f, z + 0.15f, LAMP[0], LAMP[1], LAMP[2]);
        addCol(x - 0.12f, z - 0.12f, x + 0.12f, z + 0.12f);
    }
}
