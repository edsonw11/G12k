package com.g12k.papai;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LightingColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import java.util.HashMap;
import java.util.Map;

/**
 * Draws the vehicle courses: each segment is projected to the screen (classic pseudo 3D), from near to far for the
 * ground and from far to near for the sprites, so hills hide what is behind them. Things in the air (birds, balloons,
 * coins in the sky, clouds) are lifted by their height and are not hidden by hills.
 */
final class DriveRenderer {
    private static final int GRASS_A = 0xFF73BF2E, GRASS_B = 0xFF65B026, ROAD_A = 0xFF6B6F76, ROAD_B = 0xFF63676E;
    private static final int RUMBLE_A = 0xFFE53935, RUMBLE_B = 0xFFFFFFFF, LANE = 0xFFFFFFFF;
    private static final int FIELD_A = 0xFF8CCB3C, FIELD_B = 0xFF5FAE36, RIVER_A = 0xFF3D9BE0, RIVER_B = 0xFF4AA8EA,
            SAND = 0xFFE6D08A, RUNWAY = 0xFF55595F;
    private static final int DIRT_A = 0xFFB07A44, DIRT_B = 0xFFA3703C, DIRT_EDGE = 0xFF7A5230, WOOD_A = 0xFF2F7D36, WOOD_B = 0xFF286F2F; // WOOD: the jungle floor
    private static final int MIST = 0xFFCFE8D6, JUNGLE_HILL = 0xFF2A6B3C, CAVE_ROCK = 0xFF1E1830, RIVER_J = 0xFF3A8FB8, RIVER_JB = 0xFF4AA2C8;
    // a plane's middle sits about this high above its wheels (world units): things in the sky are centered here
    private static final float PLANE_MID = 210f;

    // look of each section (Drive.E_*): tint, how much tint, darkness, sky colors, sun height and strength
    private static final int[] TINT = {0xFFFFD9A0, 0xFFFFFFFF, 0xFFFF7A30, 0xFF101840, 0xFFDDE8F5, 0xFF56606E, 0xFFCFD6DC};
    private static final float[] TINT_AMT = {0.10f, 0f, 0.30f, 0f, 0.12f, 0.28f, 0.30f};
    private static final float[] DARK = {0f, 0f, 0.12f, 0.80f, 0.05f, 0.22f, 0.08f};
    private static final float[] SNOW = {0, 0, 0, 0, 1, 0, 0}, RAIN = {0, 0, 0, 0, 0, 1, 0}, FOG = {0, 0, 0, 0, 0, 0, 1};
    private static final int[] SKY_TOP = {0xFF7FC8F0, 0xFF5EC3F0, 0xFF6A5ACD, 0xFF050920, 0xFFB8C6D6, 0xFF6F7C8C, 0xFFC8D0D8};
    private static final int[] SKY_BOT = {0xFFFFE3C0, 0xFFBDE9FF, 0xFFFF8A3C, 0xFF1C2A5A, 0xFFE8EFF5, 0xFFA3AEBA, 0xFFE2E7EB};
    private static final float[] SUN_Y = {56, 20, 76, 120, 40, 40, 40}, SUN_A = {1, 1, 1, 0, 0, 0, 0};
    private static final int[] BANNER_COL = {0xFFFFD23A, 0xFFFFD23A, 0xFFFF9A3A, 0xFF9FB4FF, 0xFFFFFFFF, 0xFF8FD0FF, 0xFFE0E6EA};
    private static final int NIGHT_C = 0xFF070A1A, FOG_C = 0xFFD3D9DE, TUNNEL_ROCK = 0xFF14161C;
    private static final float TUNNEL_H = 1700f;
    private static final float CONE_BRIGHT = 28f, CONE_DIM = 16f;

    // this frame: the blended look, and what is being drawn now
    private float eDark, eSnow, eRain, eFog, eTintAmt, eSunY, eSunA;
    private int eTint, eSkyTop, eSkyBot;
    private float curK, curFog;
    private final Map<Integer, Paint> filters = new HashMap<>();
    private Paint spr;

    final Bitmap[] cars = new Bitmap[3];
    private final Bitmap[] policeFront = new Bitmap[2];
    private final Bitmap[] policeRear = new Bitmap[2];
    private final Bitmap fuscaRear;
    private final Bitmap truckRear, jeepRear, planeRear, cone, ramp, tree, lamp, lightRed, lightGreen, school, airport,
            mountain, balloon, cloud, rock, ticket, sign, bush;
    private final Bitmap[] houses = new Bitmap[2];
    private final Bitmap[] buildings = new Bitmap[2];
    private final Bitmap[] birds = new Bitmap[2];
    private final Renderer r;
    // the jungle (jeep): scenery, animals and the cave mushrooms, loaded by name (null when a sprite is missing)
    private final Bitmap jTree, jPalm, jFern, jVine, jFall, jJaguar, jGiraffe, jZebra, jCroc;
    private final Bitmap[] jMush = new Bitmap[2], jMonkey = new Bitmap[2], jToucan = new Bitmap[2], jElephant = new Bitmap[2];
    // the city extras (loaded by name, a stand in is used when a sprite is missing)
    private final Bitmap rwBarrier, tractorRear, busRear, busStop;
    private final Bitmap[][] look = new Bitmap[9][3]; // the traffic sprites, by Drive.L_* and color
    private final Bitmap[] jLion = new Bitmap[2];
    private Bitmap jLog, jBanana;
    private final Bitmap[] motoBoy = new Bitmap[2], motoDad = new Bitmap[2]; // the two riders: the boy's own small bike, dad's big one
    private float mateX = Float.NaN, mateSide = 1;      // where dad's bike is on screen, and the side of the boy he rides on
    private final Rect focusRect = new Rect();          // where the animal of the safari is on screen (the card keeps away from it)
    private boolean focusSeen;
    private final Bitmap[] moto = new Bitmap[2], flagman = new Bitmap[2], barrel = new Bitmap[2], boats = new Bitmap[4];
    private boolean flip;
    private final Path path = new Path();
    private final Rect dst = new Rect();
    private final Paint p;
    private final Paint bmp;

    DriveRenderer(Resources res, Renderer r) {
        this.r = r;
        this.p = r.p;
        this.bmp = r.bmp;
        cars[0] = Renderer.load(res, R.drawable.car_0);
        cars[1] = Renderer.load(res, R.drawable.car_1);
        cars[2] = Renderer.load(res, R.drawable.car_2);
        truckRear = Renderer.load(res, R.drawable.truck_rear);
        fuscaRear = Renderer.load(res, R.drawable.fusca_rear);
        policeFront[0] = Renderer.load(res, R.drawable.police_front_0);
        policeFront[1] = Renderer.load(res, R.drawable.police_front_1);
        policeRear[0] = Renderer.load(res, R.drawable.police_rear_0);
        policeRear[1] = Renderer.load(res, R.drawable.police_rear_1);
        jeepRear = Renderer.load(res, R.drawable.jeep_rear);
        planeRear = Renderer.load(res, R.drawable.plane_rear);
        cone = Renderer.load(res, R.drawable.cone);
        ramp = Renderer.load(res, R.drawable.ramp);
        tree = Renderer.load(res, R.drawable.tree_d);
        lamp = Renderer.load(res, R.drawable.lamp_d);
        lightRed = Renderer.load(res, R.drawable.light_red);
        lightGreen = Renderer.load(res, R.drawable.light_green);
        school = Renderer.load(res, R.drawable.school_d);
        airport = Renderer.load(res, R.drawable.airport);
        mountain = Renderer.load(res, R.drawable.mountain);
        balloon = Renderer.load(res, R.drawable.balloon);
        cloud = Renderer.load(res, R.drawable.cloud_d);
        rock = Renderer.load(res, R.drawable.rock);
        ticket = Renderer.load(res, R.drawable.ticket);
        sign = Renderer.load(res, R.drawable.sign_plane);
        bush = Renderer.load(res, R.drawable.bush_d);
        birds[0] = Renderer.load(res, R.drawable.bird_0);
        birds[1] = Renderer.load(res, R.drawable.bird_1);
        houses[0] = Renderer.load(res, R.drawable.house_d0);
        houses[1] = Renderer.load(res, R.drawable.house_d1);
        buildings[0] = Renderer.load(res, R.drawable.building_d0);
        buildings[1] = Renderer.load(res, R.drawable.building_d1);
        jTree = Renderer.load(res, R.drawable.jt_tree);
        jPalm = Renderer.load(res, R.drawable.jt_palm);
        jFern = Renderer.load(res, R.drawable.jt_fern);
        jVine = Renderer.load(res, R.drawable.jt_vine);
        jFall = Renderer.load(res, R.drawable.jt_fall);
        jJaguar = Renderer.load(res, R.drawable.jt_jaguar);
        jGiraffe = Renderer.load(res, R.drawable.jt_giraffe);
        jZebra = Renderer.load(res, R.drawable.jt_zebra);
        jCroc = Renderer.load(res, R.drawable.jt_croc);
        rwBarrier = Renderer.load(res, R.drawable.rw_barrier);
        tractorRear = Renderer.load(res, R.drawable.tractor_rear);
        busRear = Renderer.load(res, R.drawable.bus_rear);
        busStop = Renderer.load(res, R.drawable.bus_stop);
        // every sprite is named here with R.drawable: the release build keeps what the code names, and a missing one fails to compile
        moto[0] = Renderer.load(res, R.drawable.moto_0);
        moto[1] = Renderer.load(res, R.drawable.moto_1);
        motoBoy[0] = Renderer.load(res, R.drawable.moto_boy_0);
        motoBoy[1] = Renderer.load(res, R.drawable.moto_boy_1);
        motoDad[0] = Renderer.load(res, R.drawable.moto_dad_0);
        motoDad[1] = Renderer.load(res, R.drawable.moto_dad_1);
        flagman[0] = Renderer.load(res, R.drawable.rw_flag_0);
        flagman[1] = Renderer.load(res, R.drawable.rw_flag_1);
        barrel[0] = Renderer.load(res, R.drawable.barrel_0);
        barrel[1] = Renderer.load(res, R.drawable.barrel_1);
        boats[0] = Renderer.load(res, R.drawable.boat_00);
        boats[1] = Renderer.load(res, R.drawable.boat_01);
        boats[2] = Renderer.load(res, R.drawable.boat_10);
        boats[3] = Renderer.load(res, R.drawable.boat_11);
        jMush[0] = Renderer.load(res, R.drawable.jt_mush_0);
        jMush[1] = Renderer.load(res, R.drawable.jt_mush_1);
        jMonkey[0] = Renderer.load(res, R.drawable.jt_monkey_0);
        jMonkey[1] = Renderer.load(res, R.drawable.jt_monkey_1);
        jToucan[0] = Renderer.load(res, R.drawable.jt_toucan_0);
        jToucan[1] = Renderer.load(res, R.drawable.jt_toucan_1);
        jElephant[0] = Renderer.load(res, R.drawable.jt_elephant_0);
        jElephant[1] = Renderer.load(res, R.drawable.jt_elephant_1);
        jLion[0] = Renderer.load(res, R.drawable.jt_lion_0);
        jLion[1] = Renderer.load(res, R.drawable.jt_lion_1);
        jLog = Renderer.load(res, R.drawable.jt_log);
        jBanana = Renderer.load(res, R.drawable.jt_banana);
        // the traffic: one sprite per look and color
        for (int i = 0; i < 3; i++) {
            look[Drive.L_SEDAN][i] = Renderer.load(res, i == 0 ? R.drawable.tr_sedan_0 : i == 1 ? R.drawable.tr_sedan_1 : R.drawable.tr_sedan_2);
            look[Drive.L_HATCH][i] = Renderer.load(res, i == 0 ? R.drawable.tr_hatch_0 : i == 1 ? R.drawable.tr_hatch_1 : R.drawable.tr_hatch_2);
        }
        for (int i = 0; i < 2; i++) {
            look[Drive.L_VAN][i] = Renderer.load(res, i == 0 ? R.drawable.tr_van_0 : R.drawable.tr_van_1);
            look[Drive.L_BOX][i] = Renderer.load(res, i == 0 ? R.drawable.tr_box_0 : R.drawable.tr_box_1);
        }
        look[Drive.L_TAXI][0] = Renderer.load(res, R.drawable.tr_taxi_0);
        look[Drive.L_ICE][0] = Renderer.load(res, R.drawable.tr_ice_0);
        look[Drive.L_BUS][0] = busRear;
        look[Drive.L_STOPBUS][0] = busRear;
        look[Drive.L_TRACTOR][0] = tractorRear;
    }

    void draw(Canvas c, Game g, Drive d) {
        int w = g.viewW, h = Game.H;
        float half = w / 2f, halfH = h / 2f;
        env(d);
        focusSeen = false;
        focusRect.setEmpty();
        if (!d.moto) mateX = Float.NaN;
        if (d.kind == Drive.JEEP) { // the jungle sky is hazy
            eSkyBot = mix(eSkyBot, MIST, 0.45f);
            eSkyTop = mix(eSkyTop, 0xFF6FA88C, 0.25f);
        }
        spr = bmp;
        sky(c, w, d);

        int n = d.segs.size();
        int base = d.segIndex(d.z);
        Drive.Seg baseSeg = d.segs.get(base);
        float basePercent = (d.z % Drive.SEG) / Drive.SEG;
        float camY = d.playerY() + d.camHeight();
        float camX = d.playerX * Drive.ROAD_W;
        float x = 0, dx = -(baseSeg.curve * basePercent);
        float maxy = h;

        for (int i = 0; i < Drive.DRAW; i++) {
            int idx = base + i;
            if (idx >= n) break;
            Drive.Seg s = d.segs.get(idx);
            float z1 = idx * Drive.SEG - d.z, z2 = (idx + 1) * Drive.SEG - d.z;
            s.clip = maxy;
            s.visible = false;
            s.scale = z1 > 1 ? Drive.CAM_DEPTH / z1 : 0;
            if (z1 <= Drive.CAM_DEPTH) {
                x += dx;
                dx += s.curve;
                continue;
            }
            float sc2 = Drive.CAM_DEPTH / z2;
            float sx1 = half + s.scale * (x - camX) * half;
            float sy1 = halfH - s.scale * (s.y1 - camY) * halfH;
            float sw1 = s.scale * Drive.ROAD_W * half;
            float sx2 = half + sc2 * (x + dx - camX) * half;
            float sy2 = halfH - sc2 * (s.y2 - camY) * halfH;
            float sw2 = sc2 * Drive.ROAD_W * half;
            s.sx = sx1;
            s.sy = sy1;
            s.sw = sw1;
            x += dx;
            dx += s.curve;
            if (sy2 >= sy1 || sy2 >= maxy) continue;
            s.visible = true;
            if (sy1 > h + 40 && sy2 > h) continue; // far below the screen (seen from the plane)
            segment(c, w, idx, i, d, sx1, sy1, sw1, sx2, sy2, sw2);
            maxy = sy2;
        }

        if (d.kind == Drive.JEEP) mist(c, w, d);

        // sprites, far to near; from the plane, things already behind it are not drawn (they would fill the screen)
        int behind = d.kind == Drive.PLANE ? d.segIndex(d.z + Drive.PLAYER_Z) : 0;
        for (int i = Drive.DRAW - 1; i > 0; i--) {
            int idx = base + i;
            if (idx >= n || idx < behind) continue;
            Drive.Seg s = d.segs.get(idx);
            if (s.scale <= 0) continue;
            if (s.struct != Drive.S_NONE && s.struct != Drive.S_RIVER && s.visible) {
                spr = paintFor(d, s, Drive.I_BUILDING, i);
                structure(c, w, d, idx, s, i < Drive.DRAW - 1 && idx + 1 < n ? d.segs.get(idx + 1) : null, half, halfH);
            }
            for (Drive.Item it : s.items) {
                if (it.gone) continue;
                if (s.tunnel && it.kind >= Drive.I_TREE && it.kind != Drive.I_MUSH) continue; // no trees inside the mountain
                float sx = s.sx + s.scale * it.offset * Drive.ROAD_W * half;
                spr = paintFor(d, s, it.kind, i);
                item(c, w, d, it, s, sx, half, halfH);
            }
            for (Drive.Traffic t : d.traffic) {
                if (d.segIndex(t.z) != idx) continue;
                float sx = s.sx + s.scale * t.offset * Drive.ROAD_W * half;
                spr = paintFor(d, s, -1, i);
                traffic(c, w, d, t, s, sx, half);
            }
            spr = bmp;
        }

        if (d.police == Drive.P_STOPPED) pulledOver(c, g, d, half);
        headlights(c, g, d, base, half);
        if (d.kind == Drive.PLANE) plane(c, g, d, half);
        else if (d.moto) motoRide(c, g, d, half, baseSeg);
        else vehicle(c, g, d, half, baseSeg);
        overheadShadow(c, d, w);
        effects(c, g, d, w);
        if (d.police != Drive.P_NONE) police(c, g, d, w);
        signals(c, g, d, half);
        hud(c, g, d, w);
        bulb(c, g, d, w);
        card(c, d, w);
        banner(c, g, d, w);
        photo(c, g, d, w);
    }

    // ------------------------------------------------------------------ the look of the moment

    private static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static int alpha(int a, int rgb) {
        return (Math.max(0, Math.min(255, a)) << 24) | (rgb & 0xFFFFFF);
    }

    /** Blends the look of this section with the next one (smooth fade). */
    private void env(Drive d) {
        int a = d.envA, b = d.envB;
        float f = d.envFade;
        eDark = lerp(DARK[a], DARK[b], f);
        eSnow = lerp(SNOW[a], SNOW[b], f);
        eRain = lerp(RAIN[a], RAIN[b], f);
        eFog = lerp(FOG[a], FOG[b], f);
        eTintAmt = lerp(TINT_AMT[a], TINT_AMT[b], f);
        eTint = mix(TINT[a], TINT[b], f);
        eSkyTop = mix(SKY_TOP[a], SKY_TOP[b], f);
        eSkyBot = mix(SKY_BOT[a], SKY_BOT[b], f);
        eSunY = lerp(SUN_Y[a], SUN_Y[b], f);
        eSunA = lerp(SUN_A[a], SUN_A[b], f);
        curK = eDark;
        curFog = eFog * 0.6f;
    }

    private int shade(int col, float k) {
        if (eTintAmt > 0) col = mix(col, eTint, eTintAmt);
        return k > 0 ? mix(col, NIGHT_C, Math.min(1f, k) * 0.92f) : col;
    }

    /** A world color under the current tint, darkness and fog. */
    private int col(int color) {
        int out = shade(color, curK);
        return curFog > 0.01f ? mix(out, FOG_C, curFog) : out;
    }

    /** Like col, but for lines and edges that stay easier to see in the dark. */
    private int colLine(int color) {
        int out = shade(color, curK * 0.25f);
        return curFog > 0.01f ? mix(out, FOG_C, curFog) : out;
    }

    /** A paint that darkens and fogs a sprite (LightingColorFilter), cached by steps. */
    private Paint filter(float k, float fog) {
        int qk = Math.round(Math.max(0f, Math.min(1f, k)) * 8), qf = Math.round(Math.max(0f, Math.min(1f, fog)) * 6);
        if (qk == 0 && qf == 0) return bmp;
        int key = qk * 16 + qf;
        Paint cached = filters.get(key);
        if (cached == null) {
            float kk = qk / 8f, ff = qf / 6f;
            int mr = Math.round(255 * (1 - kk * 0.88f) * (1 - ff * 0.8f));
            int mg = Math.round(255 * (1 - kk * 0.86f) * (1 - ff * 0.8f));
            int mb = Math.round(255 * (1 - kk * 0.70f) * (1 - ff * 0.8f));
            int add = Math.round(ff * 0.8f * 215);
            cached = new Paint(bmp);
            cached.setColorFilter(new LightingColorFilter((mr << 16) | (mg << 8) | mb, (add << 16) | (add << 8) | add));
            filters.put(key, cached);
        }
        return cached;
    }

    /** How dark a sprite looks: rewards and lights glow, the headlight cone lights what is near, obstacles stay readable. */
    private Paint paintFor(Drive d, Drive.Seg s, int kind, int i) {
        boolean glow = kind == Drive.I_MUSH || kind == Drive.I_COIN || kind == Drive.I_FRUIT || kind == Drive.I_TICKET || kind == Drive.I_BOOST
                || kind == Drive.I_LIGHT || kind == Drive.I_LAMP || kind == Drive.I_MOTO || kind == Drive.I_BANANA;
        float fog = eFog * (0.15f + 0.85f * Math.min(1f, i / 60f));
        if (glow) return filter(0, fog * 0.5f);
        float k = s.tunnel ? Math.max(eDark, 0.8f) : eDark;
        if (k > 0 && d.lights > 0) {
            float cone = d.lights == 2 ? CONE_BRIGHT : CONE_DIM;
            if (i < cone) k *= (d.lights == 2 ? 0.25f : 0.5f) + (d.lights == 2 ? 0.75f : 0.5f) * i / cone;
        }
        if (Drive.solid(kind) || kind == Drive.I_RAMP || kind == Drive.I_FLAG || kind < 0) k = Math.min(k, 0.72f);
        return filter(k, fog);
    }

    /** Two red lights on the back of a car when it is dark. */
    private void tailLights(Canvas c, Drive.Seg s, float sx, float half, Bitmap car, float dark, float worldW) {
        if (dark < 0.25f || s.sy > s.clip + 2) return;
        float dw = worldW * s.scale * half;
        if (dw < 1.5f) return;
        float dh = dw * car.getHeight() / car.getWidth();
        float ly = s.sy - dh * 0.32f, rad = Math.max(1f, dw * 0.07f);
        for (int k = -1; k <= 1; k += 2) {
            float lx = sx + k * dw * 0.34f;
            p.setColor(alpha((int) (dark * 90), 0xFF3030));
            c.drawCircle(lx, ly, rad * 2.6f, p);
            p.setColor(0xFFFF3A3A);
            c.drawCircle(lx, ly, rad, p);
        }
    }

    /** A soft mist over the far trees: thicker in the jungle rain. */
    private void mist(Canvas c, int w, Drive d) {
        int a = (int) (70 + 80 * eRain);
        for (int k = 0; k < 5; k++) r.rect(c, 0, 76 + k * 5, w, 5, alpha(a - k * 12, MIST));
        if (eRain > 0.05f) r.rect(c, 0, 0, w, Game.H, alpha((int) (eRain * 38), 0x2E5A44));
    }

    private void sky(Canvas c, int w, Drive d) {
        int bands = 14;
        float bh = 84f / bands;
        for (int i = 0; i < bands; i++) r.rect(c, 0, i * bh, w, bh + 1, mix(eSkyTop, eSkyBot, i / (bands - 1f)));
        float stars = Math.max(0f, Math.min(1f, (eDark - 0.12f) / 0.5f));
        if (stars > 0.02f) {
            int sd = 0x3C7;
            for (int i = 0; i < 30; i++) {
                sd = sd * 1103515245 + 12345;
                float sx = ((sd >>> 8) & 0xFFFF) / 65535f * w;
                sd = sd * 1103515245 + 12345;
                float sy = ((sd >>> 8) & 0xFFFF) / 65535f * 62;
                float tw = 0.6f + 0.4f * (float) Math.sin(d.time * 3 + i);
                r.rect(c, (int) sx, (int) sy, i % 5 == 0 ? 2 : 1, i % 5 == 0 ? 2 : 1, alpha((int) (stars * tw * 255), 0xFFFFFF));
            }
            p.setColor(alpha((int) (stars * 255), 0xFFF3C4));
            c.drawCircle(w * 0.78f, 26, 7, p);
            p.setColor(alpha((int) (stars * 255), mix(eSkyTop, eSkyBot, 0.2f)));
            c.drawCircle(w * 0.78f + 3, 24, 6, p);
        }
        if (eSunA > 0.02f) {
            float sx = w * 0.3f, sy = eSunY, big = d.envA == Drive.E_SUNSET || d.envB == Drive.E_SUNSET ? 12 : 8;
            p.setColor(alpha((int) (eSunA * 90), 0xFFD27A));
            c.drawCircle(sx, sy, big + 6, p);
            p.setColor(alpha((int) (eSunA * 255), mix(0xFFFFE27A, 0xFFFFA45C, (eSunY - 20) / 56f)));
            c.drawCircle(sx, sy, big, p);
        }
        float off = d.skyOffset * 400;
        for (int k = (int) Math.floor(off / 26) - 1; k < off / 26 + w / 26f + 2; k++) {
            float cx = k * 26 - off;
            p.setColor(col(Renderer.CLOUD));
            c.drawCircle(cx, 70, 11 + Math.floorMod(k * 7, 8), p);
        }
        r.rect(c, 0, 70, w, 14, col(Renderer.CLOUD));
        float cOff = d.skyOffset * 700;
        if (d.cityCar()) { // city skyline
            for (int k = (int) Math.floor(cOff / 20) - 1; k < cOff / 20 + w / 20f + 2; k++) {
                float bx = k * 20 - cOff;
                int bh2 = 8 + Math.floorMod(k * 37, 16);
                r.rect(c, bx, 92 - bh2, 18, bh2, col(Renderer.CITY));
                if (eDark > 0.4f) { // lit windows
                    for (int wy = 0; wy < bh2 - 3; wy += 4) {
                        if (Math.floorMod(k * 7 + wy, 3) != 0) r.rect(c, bx + 3, 92 - bh2 + 2 + wy, 2, 2, 0xFFFFE27A);
                        if (Math.floorMod(k * 5 + wy, 4) != 0) r.rect(c, bx + 11, 92 - bh2 + 2 + wy, 2, 2, 0xFFFFE27A);
                    }
                }
            }
        } else { // far blue mountains (plane) or green hills (jeep)
            int color = d.kind == Drive.PLANE ? 0xFF7FA6C9 : JUNGLE_HILL;
            p.setColor(col(color));
            for (int k = (int) Math.floor(cOff / 34) - 1; k < cOff / 34 + w / 34f + 2; k++) {
                float bx = k * 34 - cOff;
                int bh2 = 10 + Math.floorMod(k * 53, 14);
                path.reset();
                path.moveTo(bx - 24, 92);
                path.lineTo(bx, 92 - bh2);
                path.lineTo(bx + 24, 92);
                path.close();
                c.drawPath(path, p);
            }
        }
        int ground = d.kind == Drive.PLANE ? FIELD_A : d.kind == Drive.JEEP ? WOOD_A : GRASS_A;
        if (eSnow > 0) ground = mix(ground, 0xFFF4F8FB, eSnow * 0.95f);
        if (eRain > 0) ground = mix(ground, 0xFF3F7A2A, eRain * 0.3f);
        r.rect(c, 0, 90, w, Game.H - 90, col(ground));
    }

    private void segment(Canvas c, int w, int idx, int i, Drive d, float x1, float y1, float w1, float x2, float y2, float w2) {
        Drive.Seg sg = d.segs.get(idx);
        boolean light = (idx / 3) % 2 == 0;
        float fog = eFog * (0.15f + 0.85f * Math.min(1f, i / 60f));
        curFog = fog;
        curK = sg.tunnel ? Math.max(eDark, 0.82f) : eDark;
        if (sg.tunnel) {
            tunnelSeg(c, w, idx, d, x1, y1, w1, x2, y2, w2);
            return;
        }
        if (d.kind == Drive.PLANE) {
            planeGround(c, w, idx, d, light, x1, y1, w1, x2, y2, w2);
            return;
        }
        boolean jeep = d.kind == Drive.JEEP;
        int grass = jeep ? (light ? WOOD_A : WOOD_B) : (light ? GRASS_A : GRASS_B);
        int road = jeep ? (light ? DIRT_A : DIRT_B) : (light ? ROAD_A : ROAD_B);
        int edge = jeep ? DIRT_EDGE : (light ? RUMBLE_A : RUMBLE_B);
        float bank = 1f / 6f;
        if (eSnow > 0) { // white grass, white road edges
            grass = mix(grass, light ? 0xFFF4F8FB : 0xFFE1EAF3, eSnow * 0.95f);
            road = mix(road, light ? 0xFFC4CCD6 : 0xFFB8C1CC, eSnow * (jeep ? 0.7f : 0.45f));
            edge = mix(edge, light ? 0xFFFFFFFF : 0xFFDDE9F5, eSnow);
            bank = lerp(bank, 0.24f, eSnow);
        }
        if (eRain > 0) { // wet and dark, muddy on the dirt road
            road = mix(road, jeep ? 0xFF5A3C22 : 0xFF3D434C, eRain * 0.55f);
            grass = mix(grass, 0xFF3F7A2A, eRain * 0.3f);
        }
        if (sg.mud) { // a muddy stretch: dark and wet
            road = mix(road, light ? 0xFF4A2E18 : 0xFF3C2412, 0.85f);
            edge = mix(edge, 0xFF3C2412, 0.6f);
        }
        if (sg.ford) { // the river ford: shallow water over the road
            road = light ? 0xFF4C9AD0 : 0xFF5EA9DA;
            edge = 0xFF3C7FB2;
        }
        boolean river = sg.struct == Drive.S_RIVER; // the big city bridge over the water
        boolean bridge = d.isBridge(idx) || river;
        int railCol = river ? 0xFFC9CDD2 : 0xFF5E3C20, plankCol = river ? 0xFF565A62 : 0xFF7A4E2A;
        if (river) {
            grass = (idx / 2) % 2 == 0 ? RIVER_A : RIVER_B;
            road = light ? ROAD_A : ROAD_B;
            edge = 0xFFE8EAEC;
        } else if (bridge) { // a river under the bridge
            grass = light ? RIVER_J : RIVER_JB;
            road = light ? 0xFF9A6A3A : 0xFF8A5C32;
            edge = 0xFF5E3C20;
        }
        r.rect(c, 0, y2, w, y1 - y2 + 1, col(grass));
        float r1 = w1 * bank, r2 = w2 * bank;
        int ec = colLine(edge);
        poly(c, x1 - w1 - r1, y1, x1 - w1, y1, x2 - w2, y2, x2 - w2 - r2, y2, ec);
        poly(c, x1 + w1 + r1, y1, x1 + w1, y1, x2 + w2, y2, x2 + w2 + r2, y2, ec);
        poly(c, x1 - w1, y1, x1 + w1, y1, x2 + w2, y2, x2 - w2, y2, col(road));
        if (idx == d.lightSeg || idx == d.lightSeg + 1) {
            poly(c, x1 - w1, y1, x1 + w1, y1, x2 + w2, y2, x2 - w2, y2, colLine(0xFFF2F2F2)); // stop line
        } else if (bridge) { // planks across the road and a wooden rail on both sides
            if (idx % 2 == 0) poly(c, x1 - w1, y1, x1 + w1, y1, x2 + w2, y2, x2 - w2, y2, col(plankCol));
            for (int k = -1; k <= 1; k += 2) {
                float c1 = x1 + k * w1 * 1.08f, c2 = x2 + k * w2 * 1.08f, h1 = w1 * 0.35f, h2 = w2 * 0.35f;
                poly(c, c1 - w1 * 0.05f, y1 - h1, c1 + w1 * 0.05f, y1 - h1, c2 + w2 * 0.05f, y2 - h2, c2 - w2 * 0.05f, y2 - h2, col(railCol));
                if (idx % 3 == 0) poly(c, c1 - w1 * 0.05f, y1, c1 + w1 * 0.05f, y1, c1 + w1 * 0.05f, y1 - h1, c1 - w1 * 0.05f, y1 - h1, col(railCol));
            }
        } else if (jeep && sg.ford) { // ripples across the water
            if (idx % 2 == 0) poly(c, x1 - w1 * 0.7f, y1, x1 + w1 * 0.7f, y1, x2 + w2 * 0.7f, y2, x2 - w2 * 0.7f, y2, alpha(70, 0xFFFFFF));
            if (idx % 4 == 1) poly(c, x1 - w1 * 0.3f, y1, x1 + w1 * 0.4f, y1, x2 + w2 * 0.4f, y2, x2 - w2 * 0.3f, y2, alpha(90, 0xFFFFFF));
        } else if (jeep) { // two darker tire tracks, and a bumpy stripe of grass in the middle
            float l1 = w1 / 14, l2 = w2 / 14;
            for (int k = -1; k <= 1; k += 2) {
                float c1 = x1 + k * w1 / 2.2f, c2 = x2 + k * w2 / 2.2f;
                poly(c, c1 - l1, y1, c1 + l1, y1, c2 + l2, y2, c2 - l2, y2, col(eRain > 0.3f ? 0xFF3E2A18 : DIRT_EDGE));
            }
            if (idx % 7 == 0) poly(c, x1 - w1 * 0.1f, y1, x1 + w1 * 0.1f, y1, x2 + w2 * 0.1f, y2, x2 - w2 * 0.1f, y2, col(WOOD_B));
        } else if (light) {
            float l1 = w1 / 28, l2 = w2 / 28;
            for (int k = -1; k <= 1; k += 2) {
                float c1 = x1 + k * w1 / 3, c2 = x2 + k * w2 / 3;
                poly(c, c1 - l1, y1, c1 + l1, y1, c2 + l2, y2, c2 - l2, y2, colLine(LANE));
            }
        }
        if (eRain > 0.2f && !jeep && light) { // wet shine in the middle
            float l1 = w1 * 0.55f, l2 = w2 * 0.55f;
            poly(c, x1 - l1, y1, x1 + l1, y1, x2 + l2, y2, x2 - l2, y2, alpha((int) (eRain * 26), 0xFFFFFF));
        }
        if (sg.struct == Drive.S_GALLERY) { // an open gallery: shadow under the roof and bright stripes under the skylights
            boolean sky = idx % 3 == 2;
            float flick = 0.75f + 0.25f * (float) Math.sin(d.time * 14 + idx * 1.7f);
            r.rect(c, 0, y2, w, y1 - y2 + 1, alpha(sky ? 0 : 70, 0x000010));
            poly(c, x1 - w1 * 1.5f, y1, x1 + w1 * 1.5f, y1, x2 + w2 * 1.5f, y2, x2 - w2 * 1.5f, y2, sky ? alpha((int) (70 * flick), 0xFFF2B0) : alpha((int) (80 + 30 * flick), 0x101420));
        }
    }

    /** Inside a tunnel: dark rock around, a ceiling, amber walls and a lamp every few segments. */
    private void tunnelSeg(Canvas c, int w, int idx, Drive d, float x1, float y1, float w1, float x2, float y2, float w2) {
        float halfH = Game.H / 2f, half = w / 2f;
        float k1 = w1 / Drive.ROAD_W * halfH / half, k2 = w2 / Drive.ROAD_W * halfH / half;
        float ct1 = y1 - TUNNEL_H * k1, ct2 = y2 - TUNNEL_H * k2;
        float xl1 = x1 - w1 * 1.45f, xr1 = x1 + w1 * 1.45f, xl2 = x2 - w2 * 1.45f, xr2 = x2 + w2 * 1.45f;
        boolean cave = d.kind == Drive.JEEP;
        boolean first = idx == 0 || !d.segs.get(idx - 1).tunnel;
        if (first) { // the face of the mountain with a concrete frame around the mouth
            float top = ct1 - (y1 - ct1) * 0.45f;
            r.rect(c, x1 - w1 * 3.6f, top, w1 * 7.2f, y1 - top, cave ? 0xFF4A3F66 : 0xFF7A6E60);
            r.rect(c, x1 - w1 * 3.6f, top, w1 * 7.2f, Math.max(1, (y1 - top) * 0.12f), cave ? 0xFF2F2748 : 0xFF5E5448);
            r.rect(c, xl1 - w1 * 0.14f, ct1 - (y1 - ct1) * 0.1f, xr1 - xl1 + w1 * 0.28f, y1 - ct1 + (y1 - ct1) * 0.1f, cave ? 0xFF6A5C8A : 0xFFB5B0A6);
        }
        r.rect(c, 0, y2, w, y1 - y2 + 1, cave ? CAVE_ROCK : TUNNEL_ROCK);
        int pool = idx % 6 == 0 ? 3 : idx % 6 == 1 ? 2 : idx % 6 == 2 ? 1 : 0; // light of the lamp on the road and walls
        float glow = pool * 0.11f;
        int wall = cave ? mix((idx / 2) % 2 == 0 ? 0xFF3A2E52 : 0xFF30264A, 0xFF7AF0E0, glow * 0.5f)
                : mix((idx / 2) % 2 == 0 ? 0xFF3C3F49 : 0xFF33363F, 0xFFFFE9A8, glow * 0.8f);
        poly(c, xl1, y1, xr1, y1, xr2, y2, xl2, y2, mix(0xFF23252C, 0xFFFFE9A8, glow * 0.5f));
        poly(c, xl1, ct1, xl1, y1, xl2, y2, xl2, ct2, wall);
        poly(c, xr1, ct1, xr1, y1, xr2, y2, xr2, ct2, wall);
        float a1 = y1 - (y1 - ct1) * 0.27f, b1 = y1 - (y1 - ct1) * 0.36f, a2 = y2 - (y2 - ct2) * 0.27f, b2 = y2 - (y2 - ct2) * 0.36f;
        int amber = cave ? mix(0xFF2A6A74, 0xFF6AF0D8, glow) : mix(0xFF9A6A24, 0xFFFFC24A, glow);
        poly(c, xl1, b1, xl1, a1, xl2, a2, xl2, b2, amber);
        poly(c, xr1, b1, xr1, a1, xr2, a2, xr2, b2, amber);
        poly(c, xl1, ct1, xr1, ct1, xr2, ct2, xl2, ct2, cave ? 0xFF171226 : 0xFF1D1F26);
        if (idx % 6 == 0 && !cave) { // the lamp, passing by in rhythm
            float lw1 = w1 * 0.5f, lw2 = w2 * 0.5f, t1 = ct1 + (y1 - ct1) * 0.03f, t2 = ct2 + (y2 - ct2) * 0.03f;
            poly(c, x1 - lw1 * 1.5f, ct1, x1 + lw1 * 1.5f, ct1, x2 + lw2 * 1.5f, t2, x2 - lw2 * 1.5f, t2, 0x55FFE9A8);
            poly(c, x1 - lw1, ct1, x1 + lw1, ct1, x2 + lw2, t2, x2 - lw2, t2, 0xFFFFF4C0);
        }
        float bank = w1 / 10, bank2 = w2 / 10;
        int ec = colLine(cave ? DIRT_EDGE : idx % 2 == 0 ? RUMBLE_A : RUMBLE_B);
        poly(c, x1 - w1 - bank, y1, x1 - w1, y1, x2 - w2, y2, x2 - w2 - bank2, y2, ec);
        poly(c, x1 + w1 + bank, y1, x1 + w1, y1, x2 + w2, y2, x2 + w2 + bank2, y2, ec);
        poly(c, x1 - w1, y1, x1 + w1, y1, x2 + w2, y2, x2 - w2, y2, cave ? mix(col(DIRT_B), 0xFF7AF0E0, glow * 0.6f) : mix(col(ROAD_A), 0xFFFFE9A8, glow));
        if ((idx / 3) % 2 == 0 && !cave) {
            float l1 = w1 / 28, l2 = w2 / 28;
            for (int k = -1; k <= 1; k += 2) {
                float c1 = x1 + k * w1 / 3, c2 = x2 + k * w2 / 3;
                poly(c, c1 - l1, y1, c1 + l1, y1, c2 + l2, y2, c2 - l2, y2, colLine(LANE));
            }
        }
    }

    /** Under the plane: fields and a winding river, and the runway at both ends. */
    private void planeGround(Canvas c, int w, int idx, Drive d, boolean light, float x1, float y1, float w1, float x2, float y2, float w2) {
        r.rect(c, 0, y2, w, y1 - y2 + 1, col((idx / 6) % 2 == 0 ? FIELD_A : FIELD_B));
        if (d.isRunway(idx)) {
            poly(c, x1 - w1 * 1.1f, y1, x1 + w1 * 1.1f, y1, x2 + w2 * 1.1f, y2, x2 - w2 * 1.1f, y2, col(RUNWAY));
            float e1 = w1 / 30, e2 = w2 / 30;
            for (int k = -1; k <= 1; k += 2) {
                float c1 = x1 + k * w1, c2 = x2 + k * w2;
                poly(c, c1 - e1, y1, c1 + e1, y1, c2 + e2, y2, c2 - e2, y2, colLine(LANE));
            }
            if (light) poly(c, x1 - e1, y1, x1 + e1, y1, x2 + e2, y2, x2 - e2, y2, colLine(LANE));
            return;
        }
        float k1 = w1 * 0.8f, k2 = w2 * 0.8f, b1 = w1 / 8, b2 = w2 / 8;
        poly(c, x1 - k1 - b1, y1, x1 + k1 + b1, y1, x2 + k2 + b2, y2, x2 - k2 - b2, y2, col(SAND));
        poly(c, x1 - k1, y1, x1 + k1, y1, x2 + k2, y2, x2 - k2, y2, col(light ? RIVER_A : RIVER_B));
    }

    private void poly(Canvas c, float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy, int color) {
        path.reset();
        path.moveTo(ax, ay);
        path.lineTo(bx, by);
        path.lineTo(cx, cy);
        path.lineTo(dx, dy);
        path.close();
        p.setColor(color);
        c.drawPath(path, p);
    }

    private void item(Canvas c, int w, Drive d, Drive.Item it, Drive.Seg s, float sx, float half, float halfH) {
        boolean sky = d.kind == Drive.PLANE;
        switch (it.kind) {
            case Drive.I_COIN:
                if (sky) air(c, w, r.coin, 160, s, sx, half, halfH, it.height + PLANE_MID);
                else sprite(c, w, r.coin, 140, s, sx, half, 0.6f);
                break;
            case Drive.I_FRUIT: sprite(c, w, r.fruit[it.variant + (s.index % 2) * 2], 170, s, sx, half, 0.6f); break;
            case Drive.I_TICKET: {
                float bob = (float) Math.sin(d.time * 6 + s.index) * 0.15f;
                sprite(c, w, ticket, 200, s, sx, half, 0.9f + bob);
                break;
            }
            case Drive.I_CONE: sprite(c, w, cone, 190, s, sx, half, 0); break;
            case Drive.I_ROCK: sprite(c, w, rock, 300, s, sx, half, 0); break;
            case Drive.I_RAMP: sprite(c, w, ramp, 520, s, sx, half, 0); break;
            case Drive.I_BOOST: boostPad(c, s, sx, half, d.time); break;
            case Drive.I_MOUNTAIN: sprite(c, w, mountain, 1450, s, sx, half, 0); break;
            case Drive.I_PEAK: sprite(c, w, mountain, 2800, s, sx, half, 0); break;
            case Drive.I_BIRD: {
                int frame = ((int) (d.time * 8 + it.phase)) % 2;
                air(c, w, birds[frame], 300, s, sx, half, halfH, it.height + PLANE_MID);
                break;
            }
            case Drive.I_BALLOON: air(c, w, balloon, 480, s, sx, half, halfH, it.height + PLANE_MID); break;
            case Drive.I_CLOUD: air(c, w, cloud, 1600, s, sx, half, halfH, it.height); break;
            case Drive.I_TREE: if (d.kind == Drive.JEEP) sprite(c, w, jTree, 1500, s, sx, half, 0); else sprite(c, w, tree, 760, s, sx, half, 0); break;
            case Drive.I_BUSH: if (d.kind == Drive.JEEP) sprite(c, w, jFern, 640, s, sx, half, 0); else sprite(c, w, bush, 500, s, sx, half, 0); break;
            case Drive.I_PALM: sprite(c, w, jPalm, 1000, s, sx, half, 0); break;
            case Drive.I_VINE: air(c, w, jVine, 1300, s, sx, half, halfH, 1650); break;
            case Drive.I_FALL: sprite(c, w, jFall, 2200, s, sx, half, 0); break;
            case Drive.I_MUSH: mushroom(c, w, it, s, sx, half, d.time); break;
            case Drive.I_ANIMAL: animal(c, w, d, it, s, sx, half, halfH); break;
            case Drive.I_HOUSE: sprite(c, w, houses[it.variant], 1300, s, sx, half, 0); break;
            case Drive.I_BUILDING: sprite(c, w, buildings[it.variant], 1000, s, sx, half, 0); break;
            case Drive.I_LAMP: {
                sprite(c, w, lamp, 230, s, sx, half, 0);
                float dw = 230 * s.scale * half;
                if (eDark > 0.3f && dw > 2 && s.sy < s.clip) { // a warm glow on top of the lamp post
                    float gy = s.sy - dw * lamp.getHeight() / lamp.getWidth() * 0.95f;
                    p.setColor(alpha((int) (eDark * 70), 0xFFE27A));
                    c.drawCircle(sx, gy, dw * 0.7f, p);
                    p.setColor(alpha((int) (eDark * 200), 0xFFF0A0));
                    c.drawCircle(sx, gy, dw * 0.22f, p);
                }
                break;
            }
            case Drive.I_PUDDLE: {
                float dw = 520 * s.scale * half;
                if (dw < 2 || s.sy > s.clip + 2) break;
                float dh = Math.max(1.5f, dw * 0.2f);
                r.oval(c, sx, s.sy - dh / 2, dw / 2, dh / 2, shade(d.kind != Drive.JEEP ? 0xFF5C8DB8 : d.envA == Drive.E_RAIN || d.envB == Drive.E_RAIN ? 0xFF4A3420 : 0xFF6B4A2C, eDark));
                r.oval(c, sx - dw * 0.1f, s.sy - dh * 0.6f, dw * 0.22f, dh * 0.18f, shade(0xFF9C7A52, eDark));
                break;
            }
            case Drive.I_HOLE: {
                float dw = 330 * s.scale * half;
                if (dw < 2 || s.sy > s.clip + 2) break;
                float dh = Math.max(1.5f, dw * 0.28f);
                r.oval(c, sx, s.sy - dh / 2, dw / 2, dh / 2, shade(0xFF1E1A1C, eDark));
                r.oval(c, sx, s.sy - dh * 0.4f, dw * 0.42f, dh * 0.34f, shade(0xFF3A3236, eDark));
                r.oval(c, sx - dw * 0.1f, s.sy - dh * 0.7f, dw * 0.2f, dh * 0.12f, shade(0xFF8A8084, eDark));
                break;
            }
            case Drive.I_OIL: {
                float dw = 520 * s.scale * half;
                if (dw < 2 || s.sy > s.clip + 2) break;
                float dh = Math.max(1.5f, dw * 0.22f);
                r.oval(c, sx, s.sy - dh / 2, dw / 2, dh / 2, shade(0xFF14121C, eDark));
                float sh = (float) Math.sin(d.time * 4 + s.index) * 0.5f + 0.5f; // a rainbow shimmer
                r.oval(c, sx - dw * 0.12f, s.sy - dh * 0.55f, dw * 0.2f, dh * 0.16f, shade(sh > 0.5f ? 0xFF6A5ACD : 0xFF3FA9A0, eDark));
                r.oval(c, sx + dw * 0.14f, s.sy - dh * 0.4f, dw * 0.12f, dh * 0.12f, shade(0xFFB06AB8, eDark));
                break;
            }
            case Drive.I_LOG: sprite(c, w, jLog, 560, s, sx, half, 0); break;
            case Drive.I_BANANA: {
                float age = d.time - it.phase;
                if (age < 0) break;
                float drop = Math.max(0f, 1300 - 2600 * age);
                air(c, w, jBanana, 260, s, sx, half, halfH, 60 + drop);
                break;
            }
            case Drive.I_WORKS: sprite(c, w, rwBarrier, 560, s, sx, half, 0); worksLamp(c, s, sx, half, d.time); break;
            case Drive.I_BARREL: sprite(c, w, barrel[((int) (d.time * 9 + it.phase)) % 2], 300, s, sx, half, 0); break;
            case Drive.I_FLAG: flip = it.offset > 0; sprite(c, w, flagman[((int) (d.time * 3 + it.phase)) % 2], 250, s, sx, half, 0); flip = false; break;
            case Drive.I_BUSSTOP: sprite(c, w, busStop, 240, s, sx, half, 0); break;
            case Drive.I_BOAT: sprite(c, w, boats[it.variant * 2 + ((int) (d.time * 1.5f + it.phase)) % 2], 760, s, sx, half, (float) Math.sin(d.time * 2 + it.phase) * 0.03f); break;
            case Drive.I_MOTO: motoGate(c, w, d, it, s, sx, half); break;
            case Drive.I_LIGHT: sprite(c, w, d.lightGreen ? lightGreen : lightRed, 340, s, sx, half, 0); break;
            case Drive.I_SCHOOL: sprite(c, w, school, 3400, s, sx, half, 0); break;
            case Drive.I_AIRPORT: sprite(c, w, airport, 3000, s, sx, half, 0); break;
            case Drive.I_SIGN: sprite(c, w, sign, 330, s, sx, half, 0); break;
            default: break;
        }
    }

    /** Draws a sprite standing on the road at a segment, cut where a hill in front hides it. lift: fraction of its height above the road. */
    private void sprite(Canvas c, int w, Bitmap b, float worldW, Drive.Seg s, float sx, float half, float lift) {
        float dw = worldW * s.scale * half;
        if (dw < 1 || dw > w * 3) return;
        float dh = dw * b.getHeight() / b.getWidth();
        float top = s.sy - dh - dh * lift;
        if (top >= s.clip) return;
        dst.set(Math.round(sx - dw / 2), Math.round(top), Math.round(sx + dw / 2), Math.round(top + dh));
        if (dst.right < 0 || dst.left > w) return;
        c.save();
        c.clipRect(0, 0, w, s.clip);
        if (flip) c.scale(-1, 1, sx, 0);
        if (animLive) alive(c, b);
        else c.drawBitmap(b, null, dst, spr);
        c.restore();
    }

    // the animal of the safari is alive: its head turns and nods (chewing), it waves, its tail flicks.
    // animHead is the head's turn in degrees, animChew the nod (share of the height), animSplit where the head starts
    // (animVertical: a share of the height from the top, like the giraffe; else a share of the width from the left, they face right).
    private boolean animLive, animVertical;
    private float animHead, animChew, animSplit, animTail;

    /** The body and the head are drawn as two pieces: the head pivots at the neck, the tail swings at the back. Works on dst. */
    private void alive(Canvas c, Bitmap b) {
        float neckX = animVertical ? dst.left + dst.width() * 0.45f : dst.left + dst.width() * animSplit;
        float neckY = animVertical ? dst.top + dst.height() * animSplit : dst.top + dst.height() * 0.45f;
        c.save();
        if (animVertical) c.clipRect(dst.left - 4, neckY, dst.right + 4, dst.bottom);
        else c.clipRect(dst.left - 4, dst.top - 4, neckX, dst.bottom);
        c.drawBitmap(b, null, dst, spr);
        c.restore();
        c.save();
        c.rotate(animHead, neckX, neckY);
        c.translate(0, animChew * dst.height());
        if (animVertical) c.clipRect(dst.left - 6, dst.top - 8, dst.right + 6, neckY);
        else c.clipRect(neckX, dst.top - 8, dst.right + 6, dst.bottom);
        c.drawBitmap(b, null, dst, spr);
        c.restore();
        if (animTail != 0 && !animVertical) { // the tail: a small dark tuft swinging at the back
            float tx = dst.left + 1, ty = dst.top + dst.height() * 0.42f, len = dst.width() * 0.16f;
            float ex = tx - (float) Math.cos(animTail) * len * 0.6f, ey = ty + (float) Math.sin(animTail) * len + len * 0.5f;
            p.setStrokeWidth(Math.max(1.5f, dst.width() * 0.03f));
            p.setColor(Renderer.OUTLINE);
            c.drawLine(tx, ty, ex, ey, p);
            c.drawCircle(ex, ey, Math.max(1.5f, dst.width() * 0.035f), p);
        }
    }

    /** Draws a sprite floating in the air, centered at a height (world units) above the ground of its segment. */
    private void air(Canvas c, int w, Bitmap b, float worldW, Drive.Seg s, float sx, float half, float halfH, float height) {
        float dw = worldW * s.scale * half;
        if (dw < 1 || dw > w * 3) return;
        float dh = dw * b.getHeight() / b.getWidth();
        float cy = s.sy - s.scale * height * halfH;
        dst.set(Math.round(sx - dw / 2), Math.round(cy - dh / 2), Math.round(sx + dw / 2), Math.round(cy + dh / 2));
        if (dst.right < 0 || dst.left > w || dst.bottom < 0 || dst.top > Game.H) return;
        c.save();
        if (flip) c.scale(-1, 1, sx, 0);
        c.drawBitmap(b, null, dst, spr);
        c.restore();
    }

    /** A glowing mushroom of the cave: a soft halo that breathes, then the sprite on top. */
    private void mushroom(Canvas c, int w, Drive.Item it, Drive.Seg s, float sx, float half, float time) {
        float dw = 420 * s.scale * half;
        if (dw < 1.5f || s.sy > s.clip + 2) return;
        float pulse = 0.75f + 0.25f * (float) Math.sin(time * 3 + s.index);
        float gy = s.sy - dw * 0.5f;
        p.setColor(alpha((int) (60 * pulse), it.variant == 0 ? 0x5AF0E6 : 0xF078DC));
        c.drawCircle(sx, gy, dw * 1.5f, p);
        p.setColor(alpha((int) (90 * pulse), it.variant == 0 ? 0xA8FFF8 : 0xFFB4EE));
        c.drawCircle(sx, gy, dw * 0.8f, p);
        sprite(c, w, jMush[it.variant], 420, s, sx, half, 0);
    }

    /** A friendly animal: walking (two frames, mirrored when it goes left), swinging, flying or resting. In the safari it is bigger and alive. */
    private void animal(Canvas c, int w, Drive d, Drive.Item it, Drive.Seg s, float sx, float half, float halfH) {
        Drive.Critter cr = null;
        for (Drive.Critter k : d.critters) if (k.it == it) cr = k;
        boolean moving = cr != null && cr.state == 1;
        boolean focus = cr != null && d.safari != null && cr.group == d.safari.group;
        boolean waving = cr != null && cr.wave > 0;
        float zoom = focus ? 1f + 0.4f * d.safariFocus : 1f;
        int frame = moving ? ((int) (d.time * (it.animal == Drive.A_ELEPHANT ? 3 : 7) + it.phase)) % 2 : (focus || waving ? ((int) (d.time * 1.6f + it.phase)) % 2 : 0);
        flip = cr != null && (cr.retreat ? cr.dir > 0 : cr.dir < 0); // it faces the road, and the bush when it leaves
        dst.setEmpty();
        float t = d.time + it.phase;
        animLive = !moving && (focus || waving) && it.animal != Drive.A_MONKEY && it.animal != Drive.A_TOUCAN;
        if (animLive) {
            animVertical = it.animal == Drive.A_GIRAFFE;
            animSplit = animVertical ? 0.3f : it.animal == Drive.A_CROC ? 0.7f : it.animal == Drive.A_ELEPHANT ? 0.62f : 0.64f;
            boolean sound = waving && cr.wave > 0;
            animHead = sound ? (float) Math.sin(t * 13) * 13f : (float) Math.sin(t * 1.7f) * 6f; // waves, or turns the head slowly
            animChew = sound ? 0f : Math.max(0f, (float) Math.sin(t * 11)) * 0.018f;          // chewing
            animTail = (float) Math.sin(t * (sound ? 12 : 5)) * 0.9f;
        }
        float wv = waving ? Math.abs((float) Math.sin(t * 9)) * 0.06f : 0f; // a hop when it waves
        switch (it.animal) {
            case Drive.A_MONKEY: { // swings on a vine high above the road, hangs low and close in the safari
                float sw = (float) Math.sin(d.time * 5 + it.phase) * 140 * (1 - 0.8f * d.safariFocus * (focus ? 1 : 0));
                float high = 1150 + sw - (focus ? 650 * d.safariFocus : 0);
                air(c, w, jMonkey[frame], 560 * zoom, s, sx, half, halfH, high + wv * 900);
                break;
            }
            case Drive.A_TOUCAN: air(c, w, jToucan[frame], 640 * zoom, s, sx, half, halfH, 1500 - (focus ? 750 * d.safariFocus : 0) + (float) Math.sin(d.time * 3 + it.phase) * 110 + wv * 900); break;
            case Drive.A_ELEPHANT: sprite(c, w, jElephant[frame], (it.baby ? 560 : 1050) * zoom, s, sx, half, wv); break;
            case Drive.A_LION: sprite(c, w, jLion[frame], (it.baby ? 520 : 820) * zoom, s, sx, half, moving ? hop(d, it) : wv); break;
            case Drive.A_JAGUAR: flip = it.offset > 0; sprite(c, w, jJaguar, 800 * zoom, s, sx, half, wv); break;
            case Drive.A_GIRAFFE: flip = moving ? cr.dir < 0 : it.offset > 0; sprite(c, w, jGiraffe, (it.baby ? 420 : 700) * zoom, s, sx, half, moving ? hop(d, it) * 0.4f : wv * 0.5f); break;
            case Drive.A_ZEBRA: flip = moving ? cr.dir < 0 : it.offset > 0; sprite(c, w, jZebra, (it.baby ? 560 : 800) * zoom, s, sx, half, moving ? hop(d, it) * 1.6f : wv); break;
            default: flip = it.offset > 0; sprite(c, w, jCroc, 1100 * zoom, s, sx, half, -0.15f + wv * 0.5f); break;
        }
        if (focus && !dst.isEmpty()) { // remember where it is: the name card goes to the other side
            if (focusRect.isEmpty()) focusRect.set(dst);
            else focusRect.union(dst);
            focusSeen = true;
        }
        flip = false;
        animLive = false;
    }

    /** A little bounce for animals that have one walking frame. */
    private static float hop(Drive d, Drive.Item it) {
        return 0.05f * Math.abs((float) Math.sin(d.time * 9 + it.phase));
    }

    private void boostPad(Canvas c, Drive.Seg s, float sx, float half, float time) {
        float dw = 520 * s.scale * half;
        if (dw < 2 || s.sy > s.clip + 2) return;
        float dh = Math.max(2, dw * 0.22f);
        r.rect(c, sx - dw / 2, s.sy - dh, dw, dh, 0xFF1FA9C9);
        int on = ((int) (time * 10)) % 3;
        for (int i = 0; i < 3; i++) {
            float ax = sx - dw / 2 + dw * (0.2f + i * 0.25f);
            r.rect(c, ax, s.sy - dh, Math.max(1, dw * 0.1f), dh, i == on ? 0xFFFFFFFF : 0xFF29E0FF);
        }
    }

    // ------------------------------------------------------------------ the city extras

    private float ex(Drive.Seg s, float off, float half) {
        return s.sx + s.scale * off * Drive.ROAD_W * half;
    }

    private float ey(Drive.Seg s, float height, float halfH) {
        return s.sy - s.scale * height * halfH;
    }

    private void traffic(Canvas c, int w, Drive d, Drive.Traffic t, Drive.Seg s, float sx, float half) {
        if (t.type == Drive.T_TRACTOR) {
            sprite(c, w, tractorRear, 560, s, sx, half, 0);
            float dw = 560 * s.scale * half;
            if (dw > 6 && s.sy < s.clip) { // smoke puffs from the exhaust pipe
                float dh = dw * tractorRear.getHeight() / tractorRear.getWidth();
                for (int q = 0; q < 2; q++) {
                    float u = (d.time * 1.6f + q * 0.5f) % 1f;
                    p.setColor(alpha((int) ((1 - u) * 150), 0x707680));
                    c.drawCircle(sx + dw * 0.2f, s.sy - dh * (1.0f + u * 0.5f), dw * (0.05f + u * 0.07f), p);
                }
            }
        } else if (t.type == Drive.T_BUS) {
            sprite(c, w, busRear, 640, s, sx, half, 0);
            float dw = 640 * s.scale * half;
            if (t.vz < 80 && dw > 6 && s.sy < s.clip && ((int) (d.time * 4)) % 2 == 0) { // hazard lights while stopped
                float dh = dw * busRear.getHeight() / busRear.getWidth();
                p.setColor(alpha(200, 0xFFA020));
                c.drawCircle(sx - dw * 0.42f, s.sy - dh * 0.28f, Math.max(1.5f, dw * 0.05f), p);
                c.drawCircle(sx + dw * 0.42f, s.sy - dh * 0.28f, Math.max(1.5f, dw * 0.05f), p);
            }
        } else {
            Bitmap b = look[t.look][t.color % Drive.LOOK_COLORS[t.look]];
            float ww = Drive.LOOK_WIDTH[t.look];
            sprite(c, w, b, ww, s, sx, half, 0);
            tailLights(c, s, sx, half, b, s.tunnel ? 0.85f : eDark, ww);
            blinker(c, t, s, sx, half, b, ww, d.time);
        }
    }

    /** The amber blinker of a car that is about to change lane: it flashes on the side it will move to. */
    private void blinker(Canvas c, Drive.Traffic t, Drive.Seg s, float sx, float half, Bitmap b, float ww, float time) {
        boolean on = t.blink > 0 || (t.slide > 0 && t.slide < 1f);
        if (!on || ((int) (time * 5)) % 2 != 0 || s.sy > s.clip + 2) return;
        float dw = ww * s.scale * half;
        if (dw < 3) return;
        float dh = dw * b.getHeight() / b.getWidth();
        float side = t.toOffset < t.fromOffset ? -1 : 1;
        float lx = sx + side * dw * 0.46f, ly = s.sy - dh * 0.42f, rad = Math.max(1.5f, dw * 0.07f);
        p.setColor(alpha(110, 0xFFB030));
        c.drawCircle(lx, ly, rad * 2.8f, p);
        p.setColor(0xFFFFC840);
        c.drawCircle(lx, ly, rad, p);
    }

    /** The amber lamp on a road works barrier blinks. */
    private void worksLamp(Canvas c, Drive.Seg s, float sx, float half, float time) {
        float dw = 560 * s.scale * half;
        if (dw < 6 || s.sy > s.clip + 2) return;
        float dh = dw * rwBarrier.getHeight() / rwBarrier.getWidth();
        if (((int) (time * 5)) % 2 == 0) {
            p.setColor(alpha(90, 0xFFC24A));
            c.drawCircle(sx, s.sy - dh * 0.86f, dw * 0.13f, p);
        }
    }

    /** The glowing MOTO pickup: a pulsing pad on the road and a sign with the bike on two posts. */
    private void motoGate(Canvas c, int w, Drive d, Drive.Item it, Drive.Seg s, float sx, float half) {
        float dw = 760 * s.scale * half;
        if (dw < 2 || s.sy > s.clip + 2) return;
        float pulse = 0.6f + 0.4f * (float) Math.sin(d.time * 6 + it.phase);
        float dh = Math.max(2f, dw * 0.28f);
        r.oval(c, sx, s.sy - dh / 2, dw / 2, dh / 2, alpha((int) (120 * pulse), 0xFF7A1A));
        r.oval(c, sx, s.sy - dh / 2, dw * 0.32f, dh * 0.32f, alpha((int) (190 * pulse), 0xFFE27A));
        float postH = dw * 1.45f, bw = dw * 0.92f, bh = dw * 0.6f;
        float top = s.sy - postH - bh * 0.3f;
        p.setColor(alpha((int) (70 * pulse), 0xFFC24A)); // halo
        c.drawCircle(sx, top + bh / 2, dw * 0.85f, p);
        r.rect(c, sx - bw / 2, top + bh * 0.3f, Math.max(1, dw * 0.06f), postH, 0xFFB86A1E);
        r.rect(c, sx + bw / 2 - Math.max(1, dw * 0.06f), top + bh * 0.3f, Math.max(1, dw * 0.06f), postH, 0xFFB86A1E);
        r.rect(c, sx - bw / 2 - 1, top - 1, bw + 2, bh + 2, Renderer.OUTLINE);
        r.rect(c, sx - bw / 2, top, bw, bh, pulse > 0.75f ? 0xFFFFB347 : 0xFFFF9A2A);
        Bitmap ic = moto[((int) (d.time * 10)) % 2];
        float ih = bh * 0.9f, iw = ih * ic.getWidth() / ic.getHeight();
        boolean text = bw > 56;
        float ix = text ? sx - bw / 2 + 2 : sx - iw / 2;
        dst.set(Math.round(ix), Math.round(top + bh * 0.05f), Math.round(ix + iw), Math.round(top + bh * 0.05f + ih));
        c.drawBitmap(ic, null, dst, bmp);
        if (text) r.font.drawCentered(c, "MOTO", sx + iw / 2 + 2, top + bh / 2 - 3, 1, 0xFFFFFFFF, Renderer.OUTLINE);
    }

    /** What is built over the road: an open gallery with arches, an overpass, the rail bridge with a train, a footbridge with people. */
    private void structure(Canvas c, int w, Drive d, int idx, Drive.Seg s, Drive.Seg s2, float half, float halfH) {
        Drive.Structure st = null;
        for (int q = 0; q < d.structures.size(); q++) {
            Drive.Structure cand = d.structures.get(q);
            if (idx >= cand.start && idx <= cand.end) st = cand;
        }
        if (st == null) return;
        boolean two = s2 != null && s2.scale > 0;
        int type = s.struct;
        if (type == Drive.S_GALLERY) {
            float h = 1500f;
            if (two) {
                for (int k = -1; k <= 1; k += 2) { // low walls along the road
                    poly(c, ex(s, k * 1.5f, half), s.sy, ex(s2, k * 1.5f, half), s2.sy, ex(s2, k * 1.5f, half), ey(s2, 380, halfH), ex(s, k * 1.5f, half), ey(s, 380, halfH), col(0xFF9C968A));
                }
                if (idx % 3 != 2) { // the roof between the skylights
                    poly(c, ex(s, -1.55f, half), ey(s, h, halfH), ex(s, 1.55f, half), ey(s, h, halfH), ex(s2, 1.55f, half), ey(s2, h, halfH), ex(s2, -1.55f, half), ey(s2, h, halfH), col(idx % 3 == 1 ? 0xFF77726B : 0xFF5E5A54));
                }
            }
            if (idx % 3 == 0) { // an arch: two columns and a beam
                for (int k = -1; k <= 1; k += 2) {
                    float xa = ex(s, k * 1.55f - 0.14f, half), xb = ex(s, k * 1.55f + 0.14f, half);
                    r.rect(c, Math.min(xa, xb), ey(s, h, halfH), Math.abs(xb - xa), s.sy - ey(s, h, halfH), col(0xFFC2BAA8));
                }
                float x0 = ex(s, -1.69f, half), x1 = ex(s, 1.69f, half), yt = ey(s, h + 380, halfH), yb = ey(s, h, halfH);
                r.rect(c, x0, yt, x1 - x0, yb - yt, col(0xFFD2CABA));
                r.rect(c, x0, yb - Math.max(1, (yb - yt) * 0.18f), x1 - x0, Math.max(1, (yb - yt) * 0.18f), col(0xFF8E8778));
            }
            return;
        }
        float hb = 1450f, th = type == Drive.S_RAIL ? 560f : type == Drive.S_HIGHWAY ? 320f : 230f;
        float wd = type == Drive.S_RAIL ? 9f : type == Drive.S_HIGHWAY ? 3.2f : 2.4f;
        if (two) {
            poly(c, ex(s, -wd, half), ey(s, hb, halfH), ex(s, wd, half), ey(s, hb, halfH), ex(s2, wd, half), ey(s2, hb, halfH), ex(s2, -wd, half), ey(s2, hb, halfH), col(type == Drive.S_RAIL ? 0xFF2F343C : 0xFF4B4E56));
            if (type != Drive.S_FOOT) {
                for (int k = -1; k <= 1; k += 2) { // the inside of the two concrete piers
                    poly(c, ex(s, k * 1.5f, half), s.sy, ex(s2, k * 1.5f, half), s2.sy, ex(s2, k * 1.5f, half), ey(s2, hb, halfH), ex(s, k * 1.5f, half), ey(s, hb, halfH), col(0xFF8D9099));
                }
            }
        }
        boolean first = idx == st.start, last = idx == st.end;
        if (type == Drive.S_FOOT && (first || last)) { // thin pillars
            for (int k = -1; k <= 1; k += 2) {
                float xa = ex(s, k * 1.35f - 0.09f, half), xb = ex(s, k * 1.35f + 0.09f, half);
                r.rect(c, Math.min(xa, xb), ey(s, hb, halfH), Math.max(1, Math.abs(xb - xa)), s.sy - ey(s, hb, halfH), col(0xFFB8BBC2));
            }
        }
        if (!first) return;
        float x0 = ex(s, -wd, half), x1 = ex(s, wd, half), yt = ey(s, hb + th, halfH), yb = ey(s, hb, halfH);
        if (x1 - x0 < 2) return;
        if (type != Drive.S_FOOT) {
            for (int k = -1; k <= 1; k += 2) {
                float xa = ex(s, k * 1.5f - 0.25f, half), xb = ex(s, k * 1.5f + 0.25f, half);
                r.rect(c, Math.min(xa, xb), yb, Math.abs(xb - xa), s.sy - yb, col(0xFFA3A6AE));
            }
        }
        r.rect(c, x0, yt, x1 - x0, yb - yt, col(type == Drive.S_RAIL ? 0xFF3F454F : type == Drive.S_HIGHWAY ? 0xFFA9ACB4 : 0xFFD0D3D8));
        r.rect(c, x0, yb - Math.max(1, (yb - yt) * 0.16f), x1 - x0, Math.max(1, (yb - yt) * 0.16f), col(0xFF6E727B));
        float unit = s.scale * Drive.ROAD_W * half; // pixels per road width
        if (type == Drive.S_HIGHWAY) { // cars cross above
            for (int k = 0; k < 2; k++) {
                float xr = ((d.time * 0.45f + k * 0.5f + idx * 0.07f) % 1f) * (2 * wd + 3) - (wd + 1.5f);
                float bx = ex(s, xr - 0.3f, half), bx2 = ex(s, xr + 0.3f, half), base = yt, ch = Math.max(2, unit * 0.22f);
                r.rect(c, bx, base - ch, bx2 - bx, ch, k == 0 ? 0xFFE04848 : 0xFF3D7BE0);
                r.rect(c, bx + (bx2 - bx) * 0.25f, base - ch * 1.6f, (bx2 - bx) * 0.45f, ch * 0.7f, 0xFFBDE4F8);
                r.rect(c, bx + (bx2 - bx) * 0.12f, base - 1, Math.max(1, ch * 0.5f), Math.max(1, ch * 0.4f), 0xFF22252B);
                r.rect(c, bx2 - (bx2 - bx) * 0.12f - Math.max(1, ch * 0.5f), base - 1, Math.max(1, ch * 0.5f), Math.max(1, ch * 0.4f), 0xFF22252B);
            }
            r.rect(c, x0, yt - Math.max(1, unit * 0.06f), x1 - x0, Math.max(1, unit * 0.06f), col(0xFF7A7D85));
        } else if (type == Drive.S_RAIL) { // steel bracing and a train crossing above
            p.setStrokeWidth(Math.max(1f, unit * 0.04f));
            p.setColor(col(0xFF6A727E));
            for (int j = -9; j < 9; j++) c.drawLine(ex(s, j, half), yt, ex(s, j + 1, half), yb, p);
            float tx = Drive.trainX(st, (d.z + Drive.PLAYER_Z) / Drive.SEG);
            float tt = ey(s, hb + th + 430, halfH);
            for (int k = 0; k < 5; k++) {
                float xc = tx + (k - 2) * 1.4f;
                if (xc < -wd - 1 || xc > wd + 1) continue;
                float a = ex(s, xc - 0.66f, half), b = ex(s, xc + 0.66f, half);
                r.rect(c, a, tt, b - a, yt - tt, col(k == 4 ? 0xFFE8742A : k % 2 == 0 ? 0xFF4C86C8 : 0xFF6FA0D8));
                r.rect(c, a, tt + (yt - tt) * 0.2f, b - a, (yt - tt) * 0.28f, col(0xFFCDEBFF));
                r.rect(c, a, yt - (yt - tt) * 0.2f, b - a, (yt - tt) * 0.12f, col(0xFF2B3140));
                if (k == 4) r.rect(c, b, tt + (yt - tt) * 0.35f, Math.max(1, (b - a) * 0.12f), (yt - tt) * 0.65f, col(0xFFE8742A));
            }
        } else { // a footbridge: a railing and people waving
            float rt = ey(s, hb + th + 360, halfH);
            r.rect(c, x0, rt, x1 - x0, Math.max(1, unit * 0.04f), col(0xFF5C6068));
            p.setStrokeWidth(Math.max(1f, unit * 0.025f));
            p.setColor(alpha(190, 0x6A6E77));
            for (float xr = -wd + 0.15f; xr < wd; xr += 0.3f) c.drawLine(ex(s, xr, half), rt, ex(s, xr, half), yt, p);
            if (unit > 20) {
                int[] shirts = {0xFFE04848, 0xFF35B86A, 0xFFFFC53A};
                for (int k = 0; k < 3; k++) {
                    float xr = -0.85f + k * 0.85f, px = ex(s, xr, half), hr = Math.max(1.2f, unit * 0.07f);
                    float sh = ey(s, hb + th + 560, halfH), hy = ey(s, hb + th + 660, halfH);
                    r.rect(c, px - hr * 1.1f, sh, hr * 2.2f, rt - sh, shirts[k]);
                    p.setColor(0xFFF0C090);
                    c.drawCircle(px, hy, hr, p);
                    p.setColor(0xFF5A3A22);
                    c.drawArc(px - hr, hy - hr, px + hr, hy + hr, 180, 180, true, p);
                    float wave = (float) Math.sin(d.time * 9 + k * 1.7f);
                    p.setStrokeWidth(Math.max(1f, hr * 0.5f));
                    p.setColor(0xFFF0C090);
                    c.drawLine(px + hr * 1.1f, sh + hr * 0.4f, px + hr * (2.3f + wave * 0.7f), sh - hr * 1.9f, p);
                    c.drawLine(px - hr * 1.1f, sh + hr * 0.4f, px - hr * (2.3f - wave * 0.7f), sh - hr * 1.5f, p);
                }
            }
        }
    }

    /** The shadow of the bridge passing over the vehicle (and the whole road): strongest in the middle. */
    private void overheadShadow(Canvas c, Drive d, int w) {
        int t = d.underStruct;
        if (t != Drive.S_HIGHWAY && t != Drive.S_RAIL && t != Drive.S_FOOT) return;
        float a = (float) Math.sin(Math.PI * Math.min(1f, d.underDepth));
        r.rect(c, 0, 56, w, Game.H - 56, alpha((int) (25 + 80 * a), 0x000018));
        r.rect(c, 0, Game.H - 74, w, 74, alpha((int) (70 * a), 0x000018));
    }

    /** The motorbike from behind: the boy rides his own small bike (the one you steer) and dad rides a bigger one beside him, both
     *  with helmets. They lean in curves and rear up when boosting. */
    private void motoRide(Canvas c, Game g, Drive d, float half, Drive.Seg here) {
        int fr = ((int) (d.time * 18)) % 2;
        float steer = (Drive.LANES[d.lane] - d.playerX) * 50 - here.curve * 3;
        float cx = half + steer, wh = d.wheelie;
        float lean = Math.max(-24f, Math.min(24f, (Drive.LANES[d.lane] - d.playerX) * 38 + here.curve * 2.4f));
        if (d.spinTime > 0) lean += (float) Math.sin(d.time * 28) * 16; // a hit: it wobbles
        // dad rides beside and a little behind the boy, on the side with more room, and follows with a small delay
        if (cx > half + 40) mateSide = -1;
        else if (cx < half - 40) mateSide = 1;
        float want = Math.max(44f, Math.min(g.viewW - 44f, cx + mateSide * 66f));
        mateX = Float.isNaN(mateX) ? want : mateX + (want - mateX) * 0.12f;
        float mateLean = lean * 0.8f + (float) Math.sin(d.time * 3f) * 2f;
        bike(c, d, motoDad[fr], mateX, Game.H - 3 - 13 - d.jumpY * 0.8f, 1.65f, mateLean, wh, new float[]{-10.5f, 10.5f}, 6f, 13f, true);
        bike(c, d, motoBoy[fr], cx, Game.H - 3 - d.jumpY, 2.05f, lean, wh, new float[]{4f}, 3f, 7f, true);
        if (d.spinTime > 0) r.dizzy(c, g, cx, Game.H - 3 - d.jumpY - motoBoy[0].getHeight() * 2.05f - 4);
    }

    /** One bike with its rider: shadow, dust, the sprite leaning, flames from the pipes (x offsets in sprite pixels) and the tail light. */
    private void bike(Canvas c, Drive d, Bitmap b, float cx, float baseY, float k, float lean, float wh, float[] pipes, float flameY, float tailY, boolean dust) {
        float tw = b.getWidth() * k, th = b.getHeight() * k;
        float bounce = d.speed > 100 && ((int) (d.time * 26)) % 2 == 0 ? 1 : 0;
        float bottom = baseY + bounce - wh * 4;
        r.oval(c, cx, baseY, tw / 2.6f - d.jumpY / 6, 3, 0x66000000);
        if (dust && d.speed > 600) { // dust and spray from the rear tire, more with speed
            for (int q = 0; q < 4; q++) {
                float t = (d.time * 4 + q * 0.25f) % 1f;
                p.setColor(alpha((int) ((1 - t) * 120), d.envA == Drive.E_SNOW ? 0xFFFFFF : 0xD8D8D8));
                c.drawCircle(cx + (q % 2 == 0 ? -1 : 1) * (tw * 0.1f + t * 8), bottom - 2 - t * 8, 1.5f + t * 4, p);
            }
        }
        c.save();
        c.rotate(lean, cx, bottom);
        c.scale(1f, 1f + 0.16f * wh, cx, bottom);
        dst.set(Math.round(cx - tw / 2), Math.round(bottom - th), Math.round(cx + tw / 2), Math.round(bottom));
        c.drawBitmap(b, null, dst, filter(Math.max(eDark, d.inTunnel ? 0.8f : 0f) * 0.3f, 0));
        if (d.boostTime > 0) { // flames from the pipes
            float f = ((int) (d.time * 24)) % 2 == 0 ? 9 : 5;
            for (float off : pipes) {
                float fx = cx + off * k, fy = bottom - flameY * k;
                p.setColor(0xCCFF7A1A);
                c.drawRect(fx - 2, fy, fx + 2, fy + f, p);
                p.setColor(0xFFFFE27A);
                c.drawRect(fx - 1, fy, fx + 1, fy + f * 0.6f, p);
            }
        }
        float tl = d.lights == 2 || d.inTunnel || eDark > 0.25f ? 1f : 0.55f; // red tail light, glowing
        p.setColor(alpha((int) (110 * tl), 0xFF3030));
        c.drawCircle(cx, bottom - tailY * k, 5 * k / 1.9f + 2, p);
        c.restore();
    }

    /** The bike timer: a small badge with a bar that shrinks, blinking at the end. */
    private void motoBadge(Canvas c, Drive d, float x, float y) {
        float left = Math.max(0f, Math.min(1f, d.motoTime / Drive.MOTO_TIME));
        boolean blink = d.motoTime < 4f && ((int) (d.time * 6)) % 2 == 0;
        r.rect(c, x - 1, y - 1, 50, 14, Renderer.OUTLINE);
        r.rect(c, x, y, 48, 12, 0xFF2B1D1A);
        r.rect(c, x + 1, y + 7, 46 * left, 4, blink ? 0xFFFF4A3A : 0xFFFF9A2A);
        r.font.draw(c, "MOTO", x + 2, y + 1, 1, 0xFFFFFFFF, Renderer.OUTLINE);
    }

    /** The pickup or the jeep, seen from behind at the bottom of the screen. */
    private void vehicle(Canvas c, Game g, Drive d, float half, Drive.Seg here) {
        boolean jeep = d.kind == Drive.JEEP, fusca = d.kind == Drive.FUSCA;
        Bitmap b = jeep ? jeepRear : fusca ? fuscaRear : truckRear;
        float k = jeep || fusca ? 1.6f : 1.45f;
        float tw = b.getWidth() * k, th = b.getHeight() * k;
        float steer = (Drive.LANES[d.lane] - d.playerX) * 50 - here.curve * 3;
        int rattle = jeep ? 12 : 18;
        float bounce = d.speed > 100 && ((int) (d.time * rattle)) % 2 == 0 ? (jeep ? 3 : 1) : 0;
        float cx = half + steer, bottom = Game.H - 3 - d.jumpY + bounce;
        r.oval(c, half + steer, Game.H - 3, tw / 2 - d.jumpY / 6, 3, 0x66000000);
        if (d.boostTime > 0) { // exhaust flames
            float f = ((int) (d.time * 20)) % 2 == 0 ? 6 : 3;
            r.rect(c, cx - 14, bottom - 2, 5, f, 0xFFFF9C2A);
            r.rect(c, cx + 9, bottom - 2, 5, f, 0xFFFF9C2A);
        }
        if (jeep && d.speed > 600) { // a big trail of dust from the dirt road (mud in the rain)
            boolean wet = d.envA == Drive.E_RAIN;
            for (int q = 0; q < 4; q++) {
                float t = (d.time * 3 + q * 0.25f) % 1f;
                p.setColor(alpha((int) ((1 - t) * (wet ? 150 : 130)), wet ? 0x7A5A3A : 0xD8B88A));
                c.drawCircle(cx - tw / 2 - t * 12, bottom - 3 - t * 9, 2 + t * 6, p);
                c.drawCircle(cx + tw / 2 + t * 12, bottom - 3 - t * 9, 2 + t * 6, p);
            }
        } else if (d.speed > 800 && (d.envA == Drive.E_RAIN || d.envA == Drive.E_SNOW)) { // spray from the wet road
            for (int q = 0; q < 2; q++) {
                float t = (d.time * 4 + q * 0.5f) % 1f;
                p.setColor(alpha((int) ((1 - t) * 110), d.envA == Drive.E_SNOW ? 0xFFFFFF : 0xB8D8F0));
                c.drawCircle(cx - tw / 2 - t * 5, bottom - 2 - t * 5, 1.5f + t * 3, p);
                c.drawCircle(cx + tw / 2 + t * 5, bottom - 2 - t * 5, 1.5f + t * 3, p);
            }
        }
        c.save();
        if (d.spinTime > 0) c.rotate((float) Math.sin(d.time * 30) * 14, cx, bottom - th / 2);
        if (jeep) riders(c, g, d, cx - tw / 2, bottom - th, k);
        dst.set(Math.round(cx - tw / 2), Math.round(bottom - th), Math.round(cx + tw / 2), Math.round(bottom));
        c.drawBitmap(b, null, dst, filter(Math.max(eDark, d.inTunnel ? 0.8f : 0f) * 0.3f, 0));
        if (!jeep) cabin(c, g, d, cx - tw / 2, bottom - th, k, fusca);
        if (eDark > 0.25f || d.inTunnel || d.lights > 0) { // red tail lights, brighter with the lights on
            float a = d.lights == 2 ? 1f : d.lights == 1 ? 0.7f : 0.35f;
            for (int sd = -1; sd <= 1; sd += 2) {
                float lx = cx + sd * tw * 0.36f, ly = bottom - th * 0.32f;
                p.setColor(alpha((int) (a * 110), 0xFF3030));
                c.drawCircle(lx, ly, 3.5f * k / 1.5f + 2, p);
                p.setColor(0xFFFF4040);
                c.drawCircle(lx, ly, 1.8f, p);
            }
        }
        c.restore();
        if (d.spinTime > 0) { // skid smoke
            p.setColor(0xCCFFFFFF);
            float t = (d.time * 9) % 1f;
            c.drawCircle(cx - tw / 2 - 2, bottom - 4 - t * 6, 3 + t * 3, p);
            c.drawCircle(cx + tw / 2 + 2, bottom - 4 - t * 6, 3 + t * 3, p);
            r.dizzy(c, g, cx, bottom - th - 4);
        }
    }

    // hair colors seen from behind, in the order of Game.C_*
    private static final int[] HAIR = {0xFF28201C, 0xFFF0CE78, 0xFF1C1A1E, 0xFF54341F, 0xFFECECEC, 0xFF964228, 0xFF6E4628, 0xFF2A2030, 0xFF6E4628};
    private static final int KID_HAIR = 0xFF7A4A26, BOW = 0xFFDE202C;

    /** The heads of who is in the open jeep, seen from behind: the companion drives, the boy sits beside (Beatriz in the middle). */
    private void riders(Canvas c, Game g, Drive d, float left, float top, float k) {
        float jig = ((int) (d.time * 8)) % 2 == 0 ? 0 : k * 0.6f; // bumpy dirt road
        head(c, left + 13 * k, top + 13 * k - jig, 5.2f * k, HAIR[g.companion], g.companion == Game.C_BIA);
        if (g.companion == Game.C_TRIO) head(c, left + 21 * k, top + 14 * k, 4.2f * k, HAIR[Game.C_BIA], true);
        head(c, left + 29 * k, top + 14 * k + jig, 4.4f * k, KID_HAIR, false);
    }

    /** The heads seen through the rear window of the pickup or the little green car, behind a light glass tint. */
    private void cabin(Canvas c, Game g, Drive d, float left, float top, float k, boolean fusca) {
        // window box in sprite pixels: pickup (7..38, 3..10), little car (12..27, 4..13)
        float wl = fusca ? 12 : 7, wr = fusca ? 27 : 38, wt = fusca ? 4 : 3, wb = fusca ? 13 : 10;
        c.save();
        c.clipRect(left + wl * k, top + wt * k, left + wr * k, top + wb * k);
        float jig = d.speed > 100 && ((int) (d.time * 6)) % 2 == 0 ? k * 0.4f : 0;
        float bottom = top + (wb + 1) * k;
        boolean trio = g.companion == Game.C_TRIO;
        float a = fusca ? 15.5f : 14, m = fusca ? 19.5f : 22.5f, b = fusca ? 23.5f : 31;
        head(c, left + a * k, bottom - jig, (fusca ? 3.4f : 3.8f) * k, HAIR[g.companion], g.companion == Game.C_BIA);
        if (trio) head(c, left + m * k, bottom, 3f * k, HAIR[Game.C_BIA], true);
        head(c, left + b * k, bottom + jig, (fusca ? 3f : 3.3f) * k, KID_HAIR, false);
        p.setColor(0x3390D8F0);
        c.drawRect(left + wl * k, top + wt * k, left + wr * k, top + wb * k, p);
        c.restore();
    }

    private void head(Canvas c, float cx, float bottom, float r, int hair, boolean bow) {
        float cy = bottom - r;
        p.setColor(Renderer.OUTLINE);
        c.drawCircle(cx, cy, r + 1, p);
        p.setColor(0xFFE8B48C); // ears and neck
        c.drawRect(cx - r - 1, cy, cx + r + 1, cy + r * 0.45f, p);
        c.drawRect(cx - r * 0.45f, cy, cx + r * 0.45f, bottom + 1, p);
        p.setColor(hair);
        c.drawCircle(cx, cy, r, p);
        if (bow) {
            p.setColor(BOW);
            c.drawRect(cx + r * 0.2f, cy - r - 1, cx + r + 1, cy - r * 0.3f, p);
        }
    }

    /** The plane: on the runway its wheels touch the ground, in the air it banks into the turns and lane changes. */
    private void plane(Canvas c, Game g, Drive d, float half) {
        float k = 1.7f;
        float pw = planeRear.getWidth() * k, ph = planeRear.getHeight() * k;
        float wheels = Game.H / 2f + Drive.PLANE_CAM / Drive.CAM_H * Game.H / 2f; // where the plane's height projects
        float shift = (Drive.LANES[d.lane] - d.playerX) * 40;
        float cx = half + shift;
        float bob = d.altitude > 0 ? (float) Math.sin(d.time * 3) * 2 : 0;
        float bottom = wheels + 4 + bob;
        float ground = Game.H / 2f + (d.altitude + Drive.PLANE_CAM) / Drive.CAM_H * Game.H / 2f;
        if (ground < Game.H + 4) r.oval(c, cx, Math.min(Game.H - 2, ground + 3), pw / 2 * (1 - d.altitude / Drive.CRUISE * 0.6f), 3, 0x55000000);
        float bank = (Drive.LANES[d.lane] - d.playerX) * 55 + d.segs.get(d.segIndex(d.z + Drive.PLAYER_Z)).curve * 3;
        if (d.spinTime > 0) bank += (float) Math.sin(d.time * 26) * 18;
        c.save();
        c.rotate(bank, cx, bottom - ph / 2);
        dst.set(Math.round(cx - pw / 2), Math.round(bottom - ph), Math.round(cx + pw / 2), Math.round(bottom));
        c.drawBitmap(planeRear, null, dst, bmp);
        // spinning propeller blur in the middle
        p.setColor(((int) (d.time * 30)) % 2 == 0 ? 0x88FFFFFF : 0x44FFFFFF);
        c.drawCircle(cx, bottom - ph * 0.45f, 10, p);
        c.restore();
        if (d.altitude > 0 && d.speed > 3000) { // wing tip trails
            p.setColor(0x99FFFFFF);
            float t = (d.time * 5) % 1f;
            c.drawRect(cx - pw / 2 + 1, bottom - ph * 0.36f + t * 8, cx - pw / 2 + 3, bottom - ph * 0.36f + t * 8 + 6, p);
            c.drawRect(cx + pw / 2 - 3, bottom - ph * 0.36f + t * 8, cx + pw / 2 - 1, bottom - ph * 0.36f + t * 8 + 6, p);
        }
        if (d.spinTime > 0) r.dizzy(c, g, cx, bottom - ph - 2);
    }

    /** The cone of light of the headlights on the road, following the curves; brighter and longer when bright. */
    private void headlights(Canvas c, Game g, Drive d, int base, float half) {
        if (d.lights == 0 || d.kind == Drive.PLANE) return;
        boolean bright = d.lights == 2;
        int far = Math.min(d.segs.size() - 1, base + (int) (bright ? CONE_BRIGHT : CONE_DIM));
        Drive.Seg s = d.segs.get(far);
        float cx = half + (Drive.LANES[d.lane] - d.playerX) * 50, topX = half, topY = 96, topW = 18;
        if (s.scale > 0 && s.visible) {
            topX = s.sx + s.scale * d.playerX * Drive.ROAD_W * half;
            topY = s.sy;
            topW = Math.max(10f, s.sw * 0.55f);
        }
        float flick = bright ? 1f : 0.9f + 0.1f * (float) Math.sin(d.time * 9);
        float k = Math.max(0.25f, Math.min(1f, curKForLights(d)));
        float boost = bright ? 1.9f : 1f;
        float[] widths = {1f, 0.66f, 0.36f};
        int[] alphas = {22, 26, 34};
        float botW = bright ? 82 : 56;
        for (int i = 0; i < 3; i++) {
            int a = (int) (alphas[i] * boost * flick * (0.5f + 0.5f * k));
            poly(c, cx - botW * widths[i], Game.H, cx + botW * widths[i], Game.H, topX + topW * widths[i], topY, topX - topW * widths[i], topY, alpha(a, 0xFFF0B0));
        }
        if (bright) { // a sparkle of light at the end of the cone
            float tw = (float) Math.sin(d.time * 12);
            p.setColor(alpha((int) (80 + 40 * tw), 0xFFFFFF));
            c.drawCircle(topX, topY + 2, 3 + tw, p);
        }
    }

    private float curKForLights(Drive d) {
        return Math.max(eDark, d.inTunnel ? 0.8f : 0f) + 0.3f;
    }

    private void effects(Canvas c, Game g, Drive d, int w) {
        weatherFall(c, d, w);
        if ((d.level > 0 || d.moto) && d.kind != Drive.PLANE) speedLines(c, d, w);
        if (d.boostTime > 0) { // speed lines
            p.setColor(0xAAFFFFFF);
            for (int i = 0; i < 10; i++) {
                double a = (i * 0.63 + d.time * 0.7) % (Math.PI * 2);
                float k = (float) ((d.time * 3 + i * 0.37) % 1.0);
                float cx = w / 2f + (float) Math.cos(a) * (40 + k * 200);
                float cy = 90 + (float) Math.sin(a) * (20 + k * 90);
                c.drawRect(cx, cy, cx + 6 + k * 10, cy + 1, p);
            }
        }
        for (Drive.Fx f : d.fx) {
            if (f.kind == 0) r.sprite(c, r.star, f.x - 3, f.y - 3);
            else if (f.kind == 4) { // mud or water drops
                p.setColor(d.envA == Drive.E_RAIN || d.envA == Drive.E_SNOW ? 0xFFB8D8F0 : 0xFF7A5230);
                c.drawRect(f.x, f.y, f.x + 3, f.y + 3, p);
            } else if (f.kind == 6) { // +1 coin for a near miss
                r.font.drawCentered(c, "+1", f.x, f.y, 1, 0xFFFFD23A, Renderer.OUTLINE);
            } else if (f.kind == 2) { // feathers
                p.setColor(0xFFFFFFFF);
                c.drawRect(f.x, f.y, f.x + 3, f.y + 1, p);
            } else {
                Bitmap b = f.kind == 3 ? rock : f.kind == 7 ? rwBarrier : f.kind == 8 ? barrel[0] : cone;
                c.save();
                c.rotate(f.life * 900, f.x, f.y);
                r.sprite(c, b, f.x - b.getWidth() / 2f, f.y - b.getHeight() / 2f);
                c.restore();
            }
        }
        if (d.hintTime > 0 && ((int) (d.time * 4)) % 2 == 0) { // tap left or right
            arrow(c, 14 + g.safeL, 100, -1);
            arrow(c, w - 14 - g.safeR, 100, 1);
        }
    }

    /** Rain, snow, depending on the section (drawn from the time only, nothing to keep). */
    private void weatherFall(Canvas c, Drive d, int w) {
        float t = d.time;
        if (eRain > 0.02f) {
            int n = (int) (70 * eRain);
            p.setStrokeWidth(1f);
            p.setColor(alpha((int) (150 * eRain), 0xB4D8FF));
            for (int i = 0; i < n; i++) {
                float fx = (i * 0.6180339f) % 1f, sp = 1.5f + (i % 5) * 0.12f;
                float y = ((i * 0.37f + t * sp) % 1f) * Game.H, x = fx * w - y * 0.08f;
                c.drawLine(x, y, x - 1.5f, y + 5, p);
            }
        }
        if (eSnow > 0.02f) {
            int n = (int) (64 * eSnow);
            p.setColor(0xFFFFFFFF);
            for (int i = 0; i < n; i++) {
                float fx = (i * 0.7548777f) % 1f, sp = 0.12f + (i % 4) * 0.035f;
                float y = ((i * 0.31f + t * sp) % 1f) * Game.H;
                float x = fx * w + (float) Math.sin(t * 1.4f + i) * 6;
                float sz = i % 3 == 0 ? 2 : 1;
                c.drawRect(x, y, x + sz, y + sz, p);
            }
        }
    }

    /** White streaks flying out from the middle toward the edges; more of them with every speed step. */
    private void speedLines(Canvas c, Drive d, int w) {
        int n = 3 + d.level * 3 + (d.moto ? 16 : 0);
        p.setStrokeWidth(d.moto ? 1.5f : 1f);
        for (int i = 0; i < n; i++) {
            float ang = (i * 2.399963f) % 6.2831f;
            float cs = (float) Math.cos(ang), sn = (float) Math.sin(ang);
            if (Math.abs(cs) < 0.35f) continue; // only toward the sides
            float k = (d.time * (1.2f + d.level * 0.15f + (d.moto ? 1.6f : 0f)) + i * 0.173f) % 1f;
            float r0 = w * 0.30f + k * w * 0.26f, r1 = r0 + 6 + k * 18;
            float x0 = w / 2f + cs * r0, y0 = 96 + sn * r0 * 0.45f, x1 = w / 2f + cs * r1, y1 = 96 + sn * r1 * 0.45f;
            p.setColor(alpha(40 + d.level * 22 + (d.moto ? 40 : 0), 0xFFFFFF));
            c.drawLine(x0, y0, x1, y1, p);
        }
    }

    // ------------------------------------------------------------------ the HUD of the drive

    /** The speedometer (bottom right), the overtake count, and the small icon of a new section. */
    private void hud(Canvas c, Game g, Drive d, int w) {
        if (d.kind != Drive.PLANE) {
            float cx = w - 30 - g.safeR, cy = Game.H - 8, rad = 22;
            p.setColor(0x88101820);
            c.drawCircle(cx, cy, rad + 2, p);
            float kmh = d.speed / 40f;
            float frac = Math.max(0f, Math.min(1f, d.speed / (d.maxSpeed * 1.5f)));
            int ticks = 10;
            for (int i = 0; i < ticks; i++) {
                float a = (float) Math.PI * (1 + (i + 0.5f) / ticks);
                boolean on = (i + 0.5f) / ticks <= frac + 0.05f;
                int color = i < 5 ? 0xFF35C759 : i < 8 ? 0xFFFFD23A : 0xFFFF4A3A;
                p.setColor(on ? color : 0xFF3A4450);
                float px = cx + (float) Math.cos(a) * (rad - 4), py = cy + (float) Math.sin(a) * (rad - 4);
                c.drawRect(px - 1.5f, py - 1.5f, px + 1.5f, py + 1.5f, p);
            }
            float na = (float) Math.PI * (1 + frac);
            p.setStrokeWidth(1.5f);
            p.setColor(0xFFFFFFFF);
            c.drawLine(cx, cy, cx + (float) Math.cos(na) * (rad - 7), cy + (float) Math.sin(na) * (rad - 7), p);
            r.font.drawCentered(c, String.valueOf(Math.round(kmh)), cx, cy - 11, 1, 0xFFFFFFFF, Renderer.OUTLINE);
            if (d.level > 0) r.font.drawCentered(c, "x" + d.level, cx, cy - 26, 1, 0xFFFFD23A, Renderer.OUTLINE);
            if (d.cityCar()) r.font.draw(c, "ULTRAPASSE " + d.overtakes + " DE " + d.goal, 6 + g.safeL, Game.H - 10, 1, 0xFFFFFFFF, Renderer.OUTLINE);
            else if (d.overtakes > 0) r.font.draw(c, "CARROS " + d.overtakes, 6 + g.safeL, Game.H - 10, 1, 0xFFFFFFFF, Renderer.OUTLINE);
        }
        if (d.envIconTime > 0) envIcon(c, d, 20 + g.safeL, 34, d.envShown, Math.min(1f, d.envIconTime));
        if (d.moto) motoBadge(c, d, 8 + g.safeL, 52);
    }

    /** Sun, moon, snowflake, rain cloud, fog: a small round icon that pops up for a moment. */
    private void envIcon(Canvas c, Drive d, float x, float y, int env, float fade) {
        float pop = 1 + 0.25f * (float) Math.max(0, Math.sin(d.envIconTime * 10)) * (d.envIconTime > 2.4f ? 1 : 0);
        float rad = 13 * pop;
        p.setColor(alpha((int) (150 * fade), 0x101820));
        c.drawCircle(x, y, rad + 2, p);
        int a = (int) (255 * fade);
        switch (env) {
            case Drive.E_MORNING: case Drive.E_NOON: case Drive.E_SUNSET:
                p.setColor(alpha(a, env == Drive.E_SUNSET ? 0xFF9A3A : 0xFFD23A));
                c.drawCircle(x, y, 5, p);
                p.setStrokeWidth(1.5f);
                for (int i = 0; i < 8; i++) {
                    double an = i * Math.PI / 4 + d.time;
                    c.drawLine(x + (float) Math.cos(an) * 7, y + (float) Math.sin(an) * 7, x + (float) Math.cos(an) * 10, y + (float) Math.sin(an) * 10, p);
                }
                break;
            case Drive.E_NIGHT:
                p.setColor(alpha(a, 0xFFF3C4));
                c.drawCircle(x, y, 7, p);
                p.setColor(alpha(a, 0x101820));
                c.drawCircle(x + 4, y - 3, 6, p);
                break;
            case Drive.E_SNOW:
                p.setColor(alpha(a, 0xFFFFFF));
                p.setStrokeWidth(1.5f);
                for (int i = 0; i < 3; i++) {
                    double an = i * Math.PI / 3 + d.time * 0.5;
                    c.drawLine(x - (float) Math.cos(an) * 9, y - (float) Math.sin(an) * 9, x + (float) Math.cos(an) * 9, y + (float) Math.sin(an) * 9, p);
                }
                break;
            default: { // rain and fog: a cloud
                p.setColor(alpha(a, env == Drive.E_RAIN ? 0xB8C4D0 : 0xE0E6EA));
                c.drawCircle(x - 3, y - 3, 4, p);
                c.drawCircle(x + 3, y - 4, 5, p);
                c.drawRect(x - 7, y - 3, x + 8, y + 1, p);
                if (env == Drive.E_RAIN) {
                    p.setColor(alpha(a, 0x5CB4FF));
                    for (int i = 0; i < 3; i++) c.drawRect(x - 5 + i * 5, y + 3 + ((d.time * 8 + i) % 3), x - 4 + i * 5, y + 6 + ((d.time * 8 + i) % 3), p);
                } else {
                    p.setColor(alpha(a, 0xFFFFFF));
                    c.drawRect(x - 8, y + 3, x + 8, y + 4, p);
                    c.drawRect(x - 5, y + 6, x + 5, y + 7, p);
                }
            }
        }
    }

    /** The big round light bulb button: LIGUE OS FARÓIS! Tap it for bright lights (the taps outside still steer). */
    private void bulb(Canvas c, Game g, Drive d, int w) {
        if (!d.bulb) return;
        float cx = w / 2f, cy = Drive.BULB_Y;
        float pulse = 1 + 0.08f * (float) Math.sin(d.time * 10);
        float rad = Drive.BULB_R * pulse;
        for (int i = 0; i < 8; i++) { // rays
            double an = i * Math.PI / 4 + d.time * 2;
            p.setColor(0xFFFFE066);
            p.setStrokeWidth(2f);
            c.drawLine(cx + (float) Math.cos(an) * (rad + 3), cy + (float) Math.sin(an) * (rad + 3), cx + (float) Math.cos(an) * (rad + 9), cy + (float) Math.sin(an) * (rad + 9), p);
        }
        p.setColor(Renderer.OUTLINE);
        c.drawCircle(cx, cy, rad + 2, p);
        p.setColor(0xFFFFE23A);
        c.drawCircle(cx, cy, rad, p);
        p.setColor(0xFFFFF7B0);
        c.drawCircle(cx - rad * 0.2f, cy - rad * 0.2f, rad * 0.6f, p);
        p.setColor(0x99FFFFFF);
        c.drawCircle(cx - rad * 0.45f, cy - rad * 0.5f, rad * 0.16f, p);
        // filament
        p.setColor(0xFFE08A1E);
        p.setStrokeWidth(1.5f);
        c.drawLine(cx - 5, cy + 6, cx - 2, cy - 2, p);
        c.drawLine(cx - 2, cy - 2, cx + 2, cy + 3, p);
        c.drawLine(cx + 2, cy + 3, cx + 5, cy - 4, p);
        r.rect(c, cx - 6, cy + rad - 1, 12, 5, Renderer.OUTLINE); // the screw base
        r.rect(c, cx - 5, cy + rad, 10, 3, 0xFFB0B8C0);
        // how long it waits before the lights turn on by themselves
        float left = Math.max(0f, 1f - d.bulbTime / Drive.AUTO_LIGHTS);
        r.rect(c, cx - 22, cy + rad + 7, 44, 4, Renderer.OUTLINE);
        r.rect(c, cx - 21, cy + rad + 8, 42 * left, 2, 0xFFFFE23A);
        if (((int) (d.time * 4)) % 2 == 0) r.font.drawCentered(c, "LIGUE OS FARÓIS!", cx, cy + rad + 13, 1, 0xFFFFFFFF, Renderer.OUTLINE);
    }

    private void arrow(Canvas c, float x, float y, int dir) {
        path.reset();
        path.moveTo(x + dir * 10, y);
        path.lineTo(x - dir * 6, y - 13);
        path.lineTo(x - dir * 6, y + 13);
        path.close();
        p.setColor(0xCC2B1D1A);
        c.drawPath(path, p);
        path.reset();
        path.moveTo(x + dir * 7, y);
        path.lineTo(x - dir * 4, y - 9);
        path.lineTo(x - dir * 4, y + 9);
        path.close();
        p.setColor(0xEEFFD23A);
        c.drawPath(path, p);
    }

    private void signals(Canvas c, Game g, Drive d, float half) {
        if (!d.cityCar()) return;
        float pz = d.z + Drive.PLAYER_Z, light = d.lightSeg * Drive.SEG;
        boolean near = pz > light - 45 * Drive.SEG && pz < light + 4 * Drive.SEG;
        if (!near) return;
        if (!d.lightGreen || d.speed < d.maxSpeed * 0.5f) r.bigSignal(c, half, 46, d.lightGreen, false, false, g.time);
    }

    /** Police chase: red and blue flashes on the screen edges and the police car growing in the rear view mirror. */
    private void police(Canvas c, Game g, Drive d, int w) {
        int on = ((int) (d.time * 6)) % 2;
        int left = on == 0 ? 0x88FF3030 : 0x883060FF, right = on == 0 ? 0x883060FF : 0x88FF3030;
        r.rect(c, 0, 0, 4, Game.H, left);
        r.rect(c, w - 4, 0, 4, Game.H, right);
        if (d.police != Drive.P_CHASE) return;
        float mw = 64, mh = 30, mx = w / 2f - mw / 2 - (d.bulb ? 66 : 0), my = 20;
        r.rf.set(mx - 2, my - 2, mx + mw + 2, my + mh + 2);
        p.setColor(Renderer.OUTLINE);
        c.drawRoundRect(r.rf, 8, 8, p);
        r.rf.set(mx, my, mx + mw, my + mh);
        p.setColor(Renderer.SKY);
        c.drawRoundRect(r.rf, 7, 7, p);
        r.rect(c, mx + 4, my + mh * 0.55f, mw - 8, mh * 0.45f - 2, ROAD_A);
        float near = Math.max(0, Math.min(1, 1 - d.policeGap)); // 1 = right behind you
        float pw = 18 + near * 40, ph = pw * 32 / 44f;
        c.save();
        c.clipRect(mx + 2, my + 2, mx + mw - 2, my + mh - 2);
        dst.set(Math.round(mx + mw / 2 - pw / 2), Math.round(my + mh - 2 - ph), Math.round(mx + mw / 2 + pw / 2), Math.round(my + mh - 2));
        c.drawBitmap(policeFront[on], null, dst, bmp);
        c.restore();
        // how far the police is: a bar that fills up as you get away
        float bw = mw - 8;
        r.rect(c, mx + 4, my + mh + 4, bw, 4, Renderer.OUTLINE);
        r.rect(c, mx + 5, my + mh + 5, (bw - 2) * Math.max(0, Math.min(1, d.policeGap)), 2, 0xFF35C759);
    }

    /** The car is stopped and the police car parks beside it. */
    private void pulledOver(Canvas c, Game g, Drive d, float half) {
        int on = ((int) (d.time * 6)) % 2;
        float k = Math.min(1f, d.policeTime / 1.2f);
        float pw = policeRear[0].getWidth() * 1.45f, ph = policeRear[0].getHeight() * 1.45f;
        float cx = half + 70 + (1 - k) * 80, bottom = Game.H - 8;
        dst.set(Math.round(cx - pw / 2), Math.round(bottom - ph), Math.round(cx + pw / 2), Math.round(bottom));
        c.drawBitmap(policeRear[on], null, dst, bmp);
    }

    /** Big word in the middle of the sky: AVIÃO!, NOITE!, MAIS RÁPIDO!, PASSOU 10 CARROS!, JIPE! */
    /** The animal name card: the name in Portuguese (big), English and Spanish under it. It stands on the side of the screen away from
     *  the animal, never over it. */
    private void card(Canvas c, Drive d, int w) {
        if (d.cardTime <= 0 || d.card == null) return;
        float fade = Math.min(1f, d.cardTime * 2.5f), pop = Math.min(1f, d.cardShown * 5);
        float y = 34 + (1 - pop) * -8;
        int[] cols = {0xFFFFD23A, 0xFFFFFFFF, 0xFFFF9A5A};
        int[] sizes = {3, 2, 2};
        float boxW = 0;
        for (int i = 0; i < 3; i++) {
            while (sizes[i] > 1 && PixelFont.width(d.card[i], sizes[i]) > 150) sizes[i]--;
            boxW = Math.max(boxW, PixelFont.width(d.card[i], sizes[i]));
        }
        float bh = 8 * sizes[0] + 8 * sizes[1] + 8 * sizes[2] + 16;
        float cx = cardX(w, boxW + 16, y - 4, bh);
        p.setColor(alpha((int) (140 * fade), 0x102418));
        c.drawRect(cx - boxW / 2 - 8, y - 4, cx + boxW / 2 + 8, y - 4 + bh, p);
        float yy = y;
        for (int i = 0; i < 3; i++) {
            r.font.drawCentered(c, d.card[i], cx, yy, sizes[i], cols[i], Renderer.OUTLINE);
            yy += 8 * sizes[i] + 4;
        }
    }

    /** The middle of the card: on the side opposite to the animal (the left side when the animal is in the middle). */
    private float cardX(int w, float boxW, float top, float height) {
        float left = Math.max(boxW / 2 + 4, w * 0.27f), right = Math.min(w - boxW / 2 - 4, w * 0.73f);
        if (!focusSeen) return left;
        float mid = (focusRect.left + focusRect.right) / 2f;
        float first = mid > w / 2f ? left : right, second = first == left ? right : left;
        return hits(first, boxW, top, height) && !hits(second, boxW, top, height) ? second : first;
    }

    private boolean hits(float cx, float boxW, float top, float height) {
        return cx - boxW / 2 < focusRect.right && cx + boxW / 2 > focusRect.left && top < focusRect.bottom && top + height > focusRect.top;
    }

    /** The camera button (pulsing, bottom left), the flash of a picture, and the photo album counter (top right). */
    private void photo(Canvas c, Game g, Drive d, int w) {
        if (d.kind != Drive.JEEP) return;
        if (d.photoTotal > 0) {
            String t = "FOTOS " + d.photos + " DE " + d.photoTotal;
            float tw = PixelFont.width(t, 1);
            float x = PhotoCounterLayout.textX(w, g.safeR, tw), y = PhotoCounterLayout.textY();
            r.rect(c, x - 3, y - 2, tw + 6, 12, Renderer.OUTLINE);
            r.rect(c, x - 2, y - 1, tw + 4, 10, 0xFF1F2F3A);
            r.font.draw(c, t, x, y, 1, d.photos > 0 ? 0xFFFFD23A : 0xFFFFFFFF, Renderer.OUTLINE);
        }
        if (d.photoOpen()) {
            float cx = d.photoX(), cy = Drive.PHOTO_Y, pulse = 1f + 0.12f * (float) Math.sin(d.time * 8);
            float rad = Drive.PHOTO_R * pulse;
            p.setColor(alpha(110, 0xFFFFFF));
            c.drawCircle(cx, cy, rad + 5 + 3 * (float) Math.sin(d.time * 8), p);
            p.setColor(Renderer.OUTLINE);
            c.drawCircle(cx, cy, rad + 2, p);
            p.setColor(0xFFE23A3A);
            c.drawCircle(cx, cy, rad, p);
            p.setColor(0x55FFFFFF);
            c.drawCircle(cx - rad * 0.3f, cy - rad * 0.35f, rad * 0.5f, p);
            float s = rad / Drive.PHOTO_R; // the camera icon: a body, the bump of the flash, the lens
            r.rect(c, cx - 13 * s, cy - 7 * s, 26 * s, 17 * s, Renderer.OUTLINE);
            r.rect(c, cx - 12 * s, cy - 6 * s, 24 * s, 15 * s, 0xFFF2F2F2);
            r.rect(c, cx - 6 * s, cy - 11 * s, 12 * s, 5 * s, 0xFFF2F2F2);
            r.rect(c, cx + 6 * s, cy - 5 * s, 4 * s, 3 * s, 0xFFFFD23A);
            p.setColor(Renderer.OUTLINE);
            c.drawCircle(cx - 1 * s, cy + 2 * s, 6.5f * s, p);
            p.setColor(0xFF3D8BFF);
            c.drawCircle(cx - 1 * s, cy + 2 * s, 4.8f * s, p);
            p.setColor(0xAAFFFFFF);
            c.drawCircle(cx - 2.6f * s, cy * 1f + 0.4f * s, 1.6f * s, p);
            r.font.drawCentered(c, "FOTO", cx, cy - rad - 12, 1, 0xFFFFFFFF, Renderer.OUTLINE);
        }
        if (d.flashTime > 0) { // the flash: a white screen that fades, with a frame like a picture
            float f = Math.min(1f, d.flashTime / 0.45f);
            p.setColor(alpha((int) (210 * f), 0xFFFFFF));
            c.drawRect(0, 0, w, Game.H, p);
            if (f < 0.8f) {
                p.setColor(alpha(200, 0xFFFFFF));
                float m = 10;
                c.drawRect(m, m, w - m, m + 3, p);
                c.drawRect(m, Game.H - m - 3, w - m, Game.H - m, p);
                c.drawRect(m, m, m + 3, Game.H - m, p);
                c.drawRect(w - m - 3, m, w - m, Game.H - m, p);
            }
        }
    }

    private void banner(Canvas c, Game g, Drive d, int w) {
        if (d.bannerTime <= 0 || d.banner == null) return;
        float pop = Math.min(1f, (1.6f - d.bannerTime) * 6);
        int scale = pop < 1 ? 2 : 3;
        while (scale > 1 && PixelFont.width(d.banner, scale) > w - 12) scale--;
        float y = (d.bulb ? 88 : 30) - (float) Math.abs(Math.sin(d.time * 5)) * 3;
        int color = 0xFFFFD23A;
        for (int e = 0; e < Drive.ENV_BANNER.length; e++) if (Drive.ENV_BANNER[e].equals(d.banner)) color = BANNER_COL[e];
        if (d.banner.startsWith("CHUVA")) color = BANNER_COL[Drive.E_RAIN];
        else if (d.banner.startsWith("PASSOU") || d.banner.startsWith("META")) color = 0xFF7CF08A;
        else if (d.banner.startsWith("ÓLEO") || d.banner.startsWith("BURACO") || d.banner.startsWith("FAIXA")) color = 0xFFFF9A5A;
        else if (d.banner.startsWith("MAIS")) color = 0xFFFF8A3A;
        r.font.drawCentered(c, d.banner, w / 2f, y, scale, color, Renderer.OUTLINE);
    }
}
