package com.craftplay777.ruck;

// Mundo pequeño y vacío: piso de 40x40 con baldosas y un muro bajo alrededor
public class World {
    public static final int TILES = 30;
    public static final float TILE_SIZE = 2f;
    public static final float HALF = TILES * TILE_SIZE / 2f;   // 20
    public static final float LIMIT = HALF - 0.5f;             // límite de movimiento

    public static MeshBuilder buildGround() {
        MeshBuilder b = new MeshBuilder();
        for (int i = 0; i < TILES; i++) {
            for (int j = 0; j < TILES; j++) {
                float x0 = -HALF + i * TILE_SIZE;
                float z0 = -HALF + j * TILE_SIZE;
                boolean claro = ((i + j) & 1) == 0;
                float c = claro ? 0.56f : 0.48f;
                b.addTopQuad(x0, z0, x0 + TILE_SIZE, z0 + TILE_SIZE, 0f, c, c, c + 0.03f);
            }
        }
        return b;
    }

    public static MeshBuilder buildWalls() {
        MeshBuilder b = new MeshBuilder();
        float o = HALF + 0.5f;
        float h = 0.8f;
        float r = 0.72f, g = 0.30f, bl = 0.24f;
        b.addBox(-o, 0f, -o, o, h, -HALF, r, g, bl);   // norte
        b.addBox(-o, 0f, HALF, o, h, o, r, g, bl);     // sur
        b.addBox(-o, 0f, -HALF, -HALF, h, HALF, r, g, bl); // oeste
        b.addBox(HALF, 0f, -HALF, o, h, HALF, r, g, bl);   // este
        return b;
    }
}
