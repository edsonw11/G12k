package com.g12k.papai;

/**
 * The scenery that goes with a famous place (see Landmarks): when the Statue of Liberty passes, the background turns into
 * New York (towers, harbor water, yellow taxis); near the pyramids it is a desert with palms, and so on. Pure data plus the
 * fade rule, no Android classes. The drawing is in PlaceArt.
 */
final class PlaceTheme {
    /** Far layer kinds (the skyline behind the landmark). */
    static final int FAR_NONE = 0, FAR_TOWERS = 1, FAR_ROOFS = 2, FAR_LONDON = 3, FAR_DUNES = 4, FAR_MOUNTAINS = 5,
            FAR_HILLS = 6, FAR_PAGODAS = 7, FAR_DOMES = 8, FAR_HARBOR = 9, FAR_WARM = 10, FAR_FLAT = 11;
    /** Mid layer kinds (small props on the strip in front of the bushes, behind the sidewalk). */
    static final int MID_NONE = 0, MID_TAXIS = 1, MID_PALMS = 2, MID_CYPRESS = 3, MID_CHERRY = 4, MID_BUS = 5, MID_CAFE = 6,
            MID_TULIPS = 7, MID_BOATS = 8, MID_PINES = 9, MID_GARDEN = 10, MID_AVENUE = 11;

    /** Distance in virtual pixels over which the place fades in before the landmark shows and out after it left. */
    static final float FADE = 240f;

    final int far, mid;
    /** Far layer colors: main and accent. */
    final int farMain, farAccent;
    /** Sky tint color and strength 0..1 at full effect. */
    final int sky;
    final float skyAlpha;
    /** Ground tint color and strength 0..1 at full effect. */
    final int ground;
    final float groundAlpha;
    /** Water: the ground tint is a sea or river with small waves. */
    final boolean water;
    /** Fog bands in front of the far layer (San Francisco). */
    final boolean fog;

    private PlaceTheme(int far, int farMain, int farAccent, int mid, int sky, float skyAlpha, int ground, float groundAlpha,
                       boolean water, boolean fog) {
        this.far = far;
        this.farMain = farMain;
        this.farAccent = farAccent;
        this.mid = mid;
        this.sky = sky;
        this.skyAlpha = skyAlpha;
        this.ground = ground;
        this.groundAlpha = groundAlpha;
        this.water = water;
        this.fog = fog;
    }

    private static final PlaceTheme[] THEMES = new PlaceTheme[Landmarks.COUNT];

    static {
        // Paris: slate roofs with chimneys, cafe tables, rosy sky, grey cobbles
        THEMES[Landmarks.EIFFEL_TOWER] = new PlaceTheme(FAR_ROOFS, 0xFF7C88A8, 0xFFF0DCC0, MID_CAFE, 0xFFFFC9D6, 0.28f, 0xFFB9AFA0, 0.40f, false, false);
        // Rome: terracotta domes, cypress trees, warm sky
        THEMES[Landmarks.COLOSSEUM] = new PlaceTheme(FAR_DOMES, 0xFFD2764C, 0xFFEBC48F, MID_CYPRESS, 0xFFFFD08A, 0.32f, 0xFFC9A36B, 0.45f, false, false);
        // New York harbor: towers, water, taxis on the strip
        THEMES[Landmarks.STATUE_OF_LIBERTY] = new PlaceTheme(FAR_TOWERS, 0xFF6F86A3, 0xFFB7C8DC, MID_TAXIS, 0xFFC4D6E8, 0.32f, 0xFF2F7FC0, 0.62f, true, false);
        // New York city: steel towers, asphalt, taxis
        THEMES[Landmarks.NEW_YORK_SKYLINE] = new PlaceTheme(FAR_TOWERS, 0xFF5E7088, 0xFFFFE680, MID_TAXIS, 0xFFB9CCE0, 0.30f, 0xFF6B7078, 0.50f, false, false);
        // London: brick roofs, red buses, grey sky
        THEMES[Landmarks.BIG_BEN] = new PlaceTheme(FAR_LONDON, 0xFF9C5A4A, 0xFFD8CFC4, MID_BUS, 0xFFB5BCC4, 0.55f, 0xFF7C8A7C, 0.40f, false, false);
        // Egypt: dunes, palms, warm sky, sand
        THEMES[Landmarks.PYRAMIDS] = new PlaceTheme(FAR_DUNES, 0xFFE8B964, 0xFFF4D488, MID_PALMS, 0xFFFFC46B, 0.42f, 0xFFEDC878, 0.78f, false, false);
        // Rio: green sugarloaf mountains, sea, palms
        THEMES[Landmarks.CHRIST_REDEEMER] = new PlaceTheme(FAR_MOUNTAINS, 0xFF2F8F52, 0xFF4DB36A, MID_PALMS, 0xFF8AD8FF, 0.22f, 0xFF2FA6D8, 0.62f, true, false);
        // Tuscany: golden rolling hills, cypress
        THEMES[Landmarks.LEANING_TOWER_PISA] = new PlaceTheme(FAR_HILLS, 0xFF9DBB5A, 0xFFD2C46A, MID_CYPRESS, 0xFFFFE2A0, 0.30f, 0xFF9CC25A, 0.50f, false, false);
        // Sydney: harbor with sails and low houses
        THEMES[Landmarks.SYDNEY_OPERA] = new PlaceTheme(FAR_HARBOR, 0xFF3F8FA8, 0xFFF4EFE4, MID_BOATS, 0xFF9FE0F5, 0.25f, 0xFF2A9AD6, 0.72f, true, false);
        // India: pale domes, gardens
        THEMES[Landmarks.TAJ_MAHAL] = new PlaceTheme(FAR_DOMES, 0xFFEDE0CC, 0xFFD9B79A, MID_GARDEN, 0xFFFFD9B0, 0.35f, 0xFF7DBE6E, 0.45f, false, false);
        // China: green mountains, pines
        THEMES[Landmarks.GREAT_WALL] = new PlaceTheme(FAR_MOUNTAINS, 0xFF4C9A5A, 0xFF6BB86E, MID_PINES, 0xFFCFE8D0, 0.28f, 0xFF5FA85A, 0.38f, false, false);
        // Japan: pagodas, cherry trees, pink sky
        THEMES[Landmarks.MOUNT_FUJI] = new PlaceTheme(FAR_PAGODAS, 0xFFC0504A, 0xFFF3E4C8, MID_CHERRY, 0xFFFFC8DC, 0.32f, 0xFF8CCB7A, 0.35f, false, false);
        // Barcelona: warm low buildings with spires, palms
        THEMES[Landmarks.SAGRADA_FAMILIA] = new PlaceTheme(FAR_WARM, 0xFFE0A064, 0xFFF0C890, MID_PALMS, 0xFFFFD6A0, 0.32f, 0xFFD9A066, 0.42f, false, false);
        // Paris avenue: cream roofs, lamps and trees along the street
        THEMES[Landmarks.ARC_DE_TRIOMPHE] = new PlaceTheme(FAR_ROOFS, 0xFF8892A8, 0xFFF4E6CC, MID_AVENUE, 0xFFE8D8F0, 0.30f, 0xFFA8A8B0, 0.42f, false, false);
        // Holland: flat land, red roofs, tulip fields
        THEMES[Landmarks.WINDMILLS_HOLLAND] = new PlaceTheme(FAR_FLAT, 0xFFD0584A, 0xFFF4EBD8, MID_TULIPS, 0xFFB8E4FF, 0.15f, 0xFF7FD05A, 0.45f, false, false);
        // San Francisco bay: hills, sea, fog
        THEMES[Landmarks.GOLDEN_GATE] = new PlaceTheme(FAR_HARBOR, 0xFF4F7F6A, 0xFFE8E4DC, MID_BOATS, 0xFFE8EEF2, 0.50f, 0xFF2C7BB8, 0.65f, true, true);
    }

    /** The theme of a landmark id (clamped). */
    static PlaceTheme of(int id) {
        return THEMES[Math.max(0, Math.min(Landmarks.COUNT - 1, id))];
    }

    /**
     * How strongly the place shows, 0..1. sx is the left edge of the landmark on the screen, width its width and viewW the
     * screen width. It is 1 while any part of the landmark is on screen, and 0 more than FADE pixels away, smooth between.
     */
    static float weight(float sx, float width, float viewW) {
        float d = 0;
        if (sx > viewW) d = sx - viewW;
        else if (sx + width < 0) d = -(sx + width);
        if (d >= FADE) return 0f;
        float t = 1f - d / FADE;
        return t * t * (3f - 2f * t);
    }
}
