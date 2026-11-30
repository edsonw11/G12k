package com.g12k.papai;

/**
 * What belongs in the backdrop of each stage view, so the scenery agrees with the place and with the obstacles: the
 * helicopter flies over a city, the boat and the dive are the sea, the farm ride is the countryside. Pure data (no Android
 * classes): the views pick scenery kinds from these lists and ScenicArt draws them.
 */
final class SceneTheme {
    static final int HELI = 0, BOAT = 1, DIVE = 2, FARM = 3, CITY = 4;
    static final int LAYER_FAR = 0, LAYER_MID = 1, LAYER_NEAR = 2;

    // city kinds (the only ones that are buildings)
    static final int B_SKYSCRAPER = 1, B_BLOCK = 2, B_TOWER = 3, B_HOUSES = 4, B_SHOPS = 5;
    // sea kinds
    static final int N_PALM_SHORE = 10, N_ISLAND = 11, N_LIGHTHOUSE = 12, N_SAILBOAT = 13, N_ROCKS = 14, N_SANDBAR = 15,
            N_CORAL = 16, N_KELP = 17, N_FISH_SCHOOL = 18, N_BUOY_FAR = 19;
    // farm kinds
    static final int F_BARN = 30, F_SILO = 31, F_WINDMILL = 32, F_FENCE = 33, F_HILL = 34, F_TRACTOR = 35, F_COW_FAR = 36,
            F_TREE = 37, F_HAY = 38, F_FIELD = 39;

    private static final int[][][] LAYERS = new int[5][3][];

    static {
        LAYERS[HELI][LAYER_FAR] = new int[]{B_SKYSCRAPER, B_TOWER, B_SKYSCRAPER};
        LAYERS[HELI][LAYER_MID] = new int[]{B_BLOCK, B_HOUSES, B_TOWER, B_BLOCK};
        LAYERS[HELI][LAYER_NEAR] = new int[]{B_SHOPS, B_HOUSES};
        LAYERS[BOAT][LAYER_FAR] = new int[]{N_ISLAND, N_SAILBOAT, N_LIGHTHOUSE, N_SANDBAR};
        LAYERS[BOAT][LAYER_MID] = new int[]{N_PALM_SHORE, N_SAILBOAT, N_ROCKS, N_ISLAND};
        LAYERS[BOAT][LAYER_NEAR] = new int[]{N_BUOY_FAR, N_ROCKS};
        LAYERS[DIVE][LAYER_FAR] = new int[]{N_ROCKS, N_KELP, N_FISH_SCHOOL, N_CORAL};
        LAYERS[DIVE][LAYER_MID] = new int[]{N_CORAL, N_KELP, N_FISH_SCHOOL};
        LAYERS[DIVE][LAYER_NEAR] = new int[]{N_KELP, N_CORAL};
        LAYERS[FARM][LAYER_FAR] = new int[]{F_HILL, F_WINDMILL, F_SILO, F_COW_FAR, F_BARN};
        LAYERS[FARM][LAYER_MID] = new int[]{F_BARN, F_SILO, F_TRACTOR, F_TREE, F_HAY, F_FIELD, F_COW_FAR};
        LAYERS[FARM][LAYER_NEAR] = new int[]{F_FENCE, F_HAY, F_TREE};
        LAYERS[CITY][LAYER_FAR] = new int[]{B_SKYSCRAPER, B_TOWER};
        LAYERS[CITY][LAYER_MID] = new int[]{B_BLOCK, B_HOUSES, B_TOWER};
        LAYERS[CITY][LAYER_NEAR] = new int[]{B_SHOPS, B_HOUSES};
    }

    private SceneTheme() {
    }

    /** The scenery kinds that may appear in a layer of a stage. */
    static int[] kinds(int stage, int layer) {
        return LAYERS[stage][layer];
    }

    /** One kind of a layer picked by a hash. */
    static int pick(int stage, int layer, int hash) {
        int[] k = LAYERS[stage][layer];
        return k[(hash & 0x7FFFFFFF) % k.length];
    }

    static boolean isBuilding(int kind) {
        return kind >= B_SKYSCRAPER && kind <= B_SHOPS;
    }

    /** True when a stage may show city buildings (the helicopter and the city ride). */
    static boolean allowsBuildings(int stage) {
        return stage == HELI || stage == CITY;
    }

    // ---- the chapters of the helicopter: day, sunset, night ----

    static final int DAY = 0, SUNSET = 1, NIGHT = 2;
    /** Pixels over which one chapter blends into the next. */
    static final float BLEND = 160f;

    /** The chapter of a zone: they follow each other day, sunset, night, day... */
    static int chapterOf(int zoneIndex) {
        return Math.floorMod(zoneIndex, 3);
    }

    /** The chapter at world x as a blend: from and to chapters and how far (0..1) the way to `to` is. Reused, no allocation. */
    static final class Mood {
        int from, to;
        float u;

        void at(float wx, float[] zoneStart) {
            int idx = 0;
            for (int i = 0; i < zoneStart.length; i++) if (wx >= zoneStart[i]) idx = i;
            to = chapterOf(idx);
            from = idx > 0 ? chapterOf(idx - 1) : to;
            float d = wx - zoneStart[idx];
            float k = idx > 0 ? Math.max(0f, Math.min(1f, d / BLEND)) : 1f;
            u = k * k * (3f - 2f * k);
        }

        /** True when the night is the larger part of the blend. */
        boolean night() {
            return u >= 0.5f ? to == NIGHT : from == NIGHT;
        }
    }
}
