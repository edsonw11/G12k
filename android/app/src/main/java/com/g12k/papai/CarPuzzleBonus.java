package com.g12k.papai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Build the car in the garage: a different vehicle every time (small car, pickup, jeep, race car, bus, fire truck, ice cream
 * van, tractor). The vehicle is a faint shadow, its pieces lie on the floor, and the child drags each piece onto its glowing
 * spot. A drop near the spot snaps (forgiving), a wrong drop bounces softly back. When the last piece fits the car gets its
 * color, honks, the boy jumps in and it drives off screen. Gives the shield.
 * Rules only, no Android classes: the drawing lives in CarPuzzleBonusView.
 */
final class CarPuzzleBonus extends Bonus {
    static final int WHEEL = 0, BIGWHEEL = 1, DOOR = 2, ROOF = 3, LIGHT = 4, STEER = 5, SPECIAL = 6, LADDER = 7;
    static final int K_CAR = 0, K_PICKUP = 1, K_JEEP = 2, K_RACE = 3, K_BUS = 4, K_FIRE = 5, K_ICE = 6, K_TRACTOR = 7, KINDS = 8;
    static final String[] NAME_EN = {"CAR", "PICKUP", "JEEP", "RACE CAR", "BUS", "FIRE TRUCK", "ICE CREAM", "TRACTOR"};
    static final String[] NAME_ES = {"COCHE", "CAMIONETA", "JEEP", "COCHE DE CARRERAS", "AUTOBÚS", "BOMBEROS", "HELADOS", "TRACTOR"};
    /** Width of each vehicle in virtual pixels. */
    static final float[] WIDTH = {120, 140, 130, 140, 150, 150, 130, 130};
    /**
     * The pieces of each vehicle: {type, x, y, half width, half height}. x is from the left end of the vehicle, y from the
     * ground (negative is up). The view draws every piece at exactly this place.
     */
    static final float[][][] PARTS = {
        /* car */     {{WHEEL, 28, -10, 10, 10}, {WHEEL, 92, -10, 10, 10}, {DOOR, 60, -20, 12, 11}, {ROOF, 58, -44, 28, 13}, {LIGHT, 112, -24, 6, 6}, {STEER, 72, -40, 7, 7}},
        /* pickup */  {{WHEEL, 30, -10, 10, 10}, {WHEEL, 110, -10, 10, 10}, {DOOR, 98, -26, 12, 12}, {LIGHT, 132, -22, 6, 6}, {STEER, 112, -41, 7, 7}, {SPECIAL, 36, -41, 15, 11}},
        /* jeep */    {{WHEEL, 30, -12, 12, 12}, {WHEEL, 100, -12, 12, 12}, {DOOR, 46, -24, 12, 11}, {ROOF, 72, -47, 15, 13}, {LIGHT, 124, -26, 6, 6}, {SPECIAL, 4, -28, 10, 10}},
        /* race */    {{WHEEL, 30, -12, 12, 12}, {WHEEL, 108, -12, 12, 12}, {ROOF, 60, -38, 16, 10}, {SPECIAL, 12, -44, 15, 12}, {LIGHT, 133, -14, 6, 6}, {STEER, 80, -33, 7, 7}},
        /* bus */     {{WHEEL, 34, -11, 11, 11}, {WHEEL, 114, -11, 11, 11}, {DOOR, 128, -27, 11, 17}, {LIGHT, 144, -20, 6, 6}, {STEER, 106, -40, 7, 7}, {SPECIAL, 70, -65, 19, 9}},
        /* fire */    {{WHEEL, 30, -11, 11, 11}, {WHEEL, 120, -11, 11, 11}, {DOOR, 114, -28, 12, 14}, {LIGHT, 144, -24, 6, 6}, {SPECIAL, 118, -59, 8, 8}, {LADDER, 52, -54, 30, 8}},
        /* ice */     {{WHEEL, 34, -11, 11, 11}, {WHEEL, 96, -11, 11, 11}, {DOOR, 98, -33, 11, 15}, {LIGHT, 124, -24, 6, 6}, {ROOF, 46, -52, 25, 9}, {SPECIAL, 66, -78, 10, 16}},
        /* tractor */ {{WHEEL, 106, -9, 9, 9}, {BIGWHEEL, 36, -17, 17, 17}, {ROOF, 38, -52, 24, 13}, {SPECIAL, 96, -53, 5, 13}, {LIGHT, 123, -32, 6, 6}, {STEER, 50, -42, 7, 7}},
    };
    /** Where the boy's head sits when he drives: {x, y, the line under which the head is hidden by the body}. */
    static final float[][] SEAT = {{50, -43, -34}, {98, -44, -35}, {46, -46, -37}, {56, -41, -32}, {90, -45, -36}, {108, -46, -37}, {112, -47, -38}, {34, -51, -42}};

    static final float GRAB = 16, SNAP = 34, GROUND_Y = 136, BOY_FEET = 148;
    static final float FLIGHT = 0.5f;
    // the finale: the color comes, the horn, the jump in, the drive off (about 1.6 seconds)
    static final float T_JUMP = 0.35f, T_GO = 0.95f, FINALE = 1.6f;
    static final int[] COLORS = {0xFFE0403A, 0xFF3DA9F5, 0xFFF2C230, 0xFF7BC74D, 0xFF9B6BD6, 0xFFF29A2E, 0xFFFF7FB0, 0xFF26B5A6};

    final int kind;
    final float carX;                 // the left end of the vehicle, in screen coordinates
    final float carW;
    final float boyX;
    final int bodyColor;
    final int n;
    final int[] type;                 // a piece i and its spot i have the same kind: pieces of one kind are interchangeable
    final float[] slotX, slotY, halfW, halfH;
    final float[] x, y, homeX, homeY;
    final boolean[] placed;
    final boolean[] filled;           // spots already taken
    final float[] pop;                // sparkle time left at a spot
    final float[] flight;             // seconds of the bounce back left for a piece
    private final float[] fromX, fromY;
    int held = -1;
    float cheer;                      // the boy cheers while this is above 0
    float finale = -1;                // seconds since the last piece fitted, -1 before
    private float grabDx, grabDy;
    private int placedCount;
    private boolean jumped, went;

    CarPuzzleBonus(Game game, long seed) {
        super(game, seed);
        rnd.nextInt(); // the first draw of java.util.Random is almost the same for small seeds
        kind = rnd.nextInt(KINDS);
        bodyColor = COLORS[rnd.nextInt(COLORS.length)];
        carW = WIDTH[kind];
        carX = 62 + (viewW - 62 - 8 - carW) / 2f;
        boyX = Math.max(30, carX - 28);
        float[][] parts = PARTS[kind];
        n = parts.length;
        type = new int[n];
        slotX = new float[n];
        slotY = new float[n];
        halfW = new float[n];
        halfH = new float[n];
        x = new float[n];
        y = new float[n];
        homeX = new float[n];
        homeY = new float[n];
        fromX = new float[n];
        fromY = new float[n];
        placed = new boolean[n];
        filled = new boolean[n];
        pop = new float[n];
        flight = new float[n];
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < n; i++) order.add(i);
        Collections.shuffle(order, rnd);   // the pieces lie on the floor in a random order
        for (int i = 0; i < n; i++) {
            type[i] = (int) parts[i][0];
            slotX[i] = carX + parts[i][1];
            slotY[i] = GROUND_Y + parts[i][2];
            halfW[i] = parts[i][3];
            halfH[i] = parts[i][4];
            int pos = order.get(i);
            homeX[i] = 14 + (pos + 0.5f) * (viewW - 28) / n + (rnd.nextFloat() - 0.5f) * 6;
            homeY[i] = (pos % 2 == 0 ? 154 : 166) + (rnd.nextFloat() - 0.5f) * 3;
            homeX[i] = Math.max(halfW[i] + 4, Math.min(viewW - halfW[i] - 4, homeX[i]));
            homeY[i] = Math.min(Game.H - halfH[i] - 2, Math.max(GROUND_Y + halfH[i] + 2, homeY[i]));
            x[i] = homeX[i];
            y[i] = homeY[i];
        }
    }

    @Override
    String title() {
        return Lines.get("bonus.car.title");
    }

    @Override
    int reward() {
        return Game.POWER_SHIELD;
    }

    @Override
    float progress() {
        if (finale >= FINALE) return 1f;
        return Math.min(0.99f, placedCount / (float) n);
    }

    int placedCount() {
        return placedCount;
    }

    /** Index of the loose piece under a point (generous touch box), or -1. */
    int partAt(float px, float py) {
        int best = -1;
        float bestD = 1e9f;
        for (int i = 0; i < n; i++) {
            if (placed[i]) continue;
            float hw = Math.max(halfW[i], GRAB), hh = Math.max(halfH[i], GRAB);
            float dx = Math.abs(px - x[i]), dy = Math.abs(py - y[i]);
            if (dx <= hw && dy <= hh && dx + dy < bestD) {
                bestD = dx + dy;
                best = i;
            }
        }
        return best;
    }

    /** A free spot of the same kind within SNAP of a point, or -1. */
    int placeFor(int part, float px, float py) {
        int best = -1;
        float bestD = SNAP;
        for (int s = 0; s < n; s++) {
            if (filled[s] || type[s] != type[part]) continue;
            float d = (float) Math.hypot(px - slotX[s], py - slotY[s]);
            if (d <= bestD) {
                bestD = d;
                best = s;
            }
        }
        return best;
    }

    @Override
    void onDown(float px, float py) {
        if (finale >= 0) return;
        int i = partAt(px, py);
        if (i < 0) return;
        held = i;
        flight[i] = 0;
        grabDx = x[i] - px;
        grabDy = y[i] - py;
        sound(Game.S_BUTTON);
    }

    @Override
    void onMove(float px, float py) {
        if (held < 0) return;
        x[held] = Math.max(4, Math.min(viewW - 4, px + grabDx));
        y[held] = Math.max(TOP, Math.min(Game.H, py + grabDy));
    }

    @Override
    void onUp(float px, float py) {
        if (held < 0) return;
        int i = held;
        held = -1;
        int s = placeFor(i, x[i], y[i]);
        if (s >= 0) {
            snap(i, s);
        } else {
            // a wrong spot: the piece hops softly back to the floor
            fromX[i] = x[i];
            fromY[i] = y[i];
            flight[i] = FLIGHT;
            sound(Game.S_BOING);
        }
    }

    private void snap(int i, int s) {
        placed[i] = true;
        filled[s] = true;
        x[i] = slotX[s];
        y[i] = slotY[s];
        flight[i] = 0;
        pop[s] = 0.7f;
        cheer = 0.9f;
        placedCount++;
        if (held == i) held = -1;
        sound(Game.S_UNLOCK);
        progressed();
        if (placedCount == n) {
            finale = 0;
            sound(Game.S_HONK);
            say("en", NAME_EN[kind]);
            say("es", NAME_ES[kind]);
        }
    }

    /** The loose piece where the hint hand points. */
    int hintPart() {
        for (int i = 0; i < n; i++) if (!placed[i]) return i;
        return -1;
    }

    /** The spot the hinted piece goes to, or -1. */
    int hintSpot() {
        int i = hintPart();
        if (i < 0) return -1;
        for (int s = 0; s < n; s++) if (!filled[s] && type[s] == type[i]) return s;
        return -1;
    }

    /** Only when autoHelp is on (the tests): in the game the child builds the car, the hint hand only points. */
    @Override
    void help() {
        if (!autoHelp) return;
        int i = hintPart(), s = hintSpot();
        if (i >= 0 && s >= 0) snap(i, s);
    }

    @Override
    void tick(float dt) {
        cheer = Math.max(0, cheer - dt);
        for (int i = 0; i < n; i++) {
            pop[i] = Math.max(0, pop[i] - dt);
            if (placed[i] || i == held || flight[i] <= 0) continue;
            flight[i] = Math.max(0, flight[i] - dt);
            float t = 1 - flight[i] / FLIGHT;
            float e = 1 - (1 - t) * (1 - t);
            x[i] = fromX[i] + (homeX[i] - fromX[i]) * e;
            y[i] = fromY[i] + (homeY[i] - fromY[i]) * e - (float) Math.sin(Math.PI * t) * 9;
            if (flight[i] == 0) {
                x[i] = homeX[i];
                y[i] = homeY[i];
            }
        }
        if (finale >= 0) {
            finale += dt;
            if (!jumped && finale >= T_JUMP) {
                jumped = true;
                sound(Game.S_JUMP);
            }
            if (!went && finale >= T_GO) {
                went = true;
                sound(Game.S_WHOOSH);
            }
        }
    }

    /** 0..1 along the boy's jump into the car (0 before, 1 once he is in). */
    float jumpT() {
        if (finale < 0) return 0;
        return Math.max(0, Math.min(1, (finale - T_JUMP) / (T_GO - 0.25f - T_JUMP)));
    }

    /** 0..1: how much the vehicle has its color (the color arrives in the first moments of the finale). */
    float colorT() {
        if (finale < 0) return Math.min(0.3f, 0.3f * placedCount / n);
        return Math.min(1, 0.3f + finale / 0.3f);
    }

    /** How far the vehicle has driven to the right (it picks up speed and leaves the screen). */
    float driveX() {
        if (finale < T_GO) return 0;
        float t = Math.min(1, (finale - T_GO) / (FINALE - T_GO));
        return t * t * (viewW + 170);
    }
}
