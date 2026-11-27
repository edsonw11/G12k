package com.g12k.papai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Build the car: drag the loose parts (wheels, door, window, steering wheel, headlight) to their empty places on the dashed
 * car. A part dropped near a place snaps in, any other drop slides back. Gives the shield.
 */
final class CarPuzzleBonus extends Bonus {
    static final int WHEEL = 0, DOOR = 1, CABIN = 2, STEER = 3, LIGHT = 4;
    static final float CAR_W = 140, SNAP = 24, GRAB = 14;
    static final float DRIVE_TIME = BonusFlow.CELEBRATION;
    static final int[] COLORS = {0xFFE0403A, 0xFF3DA9F5, 0xFFF2C230, 0xFF7BC74D, 0xFF9B6BD6, 0xFFF29A2E, 0xFFFF7FB0};
    /** Width and height of each kind of part, also used for the dashed place. */
    static final float[][] SIZE = {{22, 22}, {20, 24}, {52, 22}, {16, 16}, {14, 14}};

    final float ox, groundY = 130;
    final int bodyColor;
    final int n;
    final int[] type;
    final float[] slotX, slotY;    // where each place is (a place is the same index as the kind of part it takes)
    final float[] x, y, homeX, homeY;
    final boolean[] placed;
    final boolean[] filled;        // places already taken
    final float[] pop;             // sparkle time left at a place
    int held = -1;
    private float grabDx, grabDy;
    private int placedCount;

    CarPuzzleBonus(Game game, long seed) {
        super(game, seed);
        ox = viewW / 2f - CAR_W / 2f;
        bodyColor = COLORS[rnd.nextInt(COLORS.length)];
        List<Integer> kinds = new ArrayList<>();
        kinds.add(WHEEL);
        kinds.add(WHEEL);
        kinds.add(DOOR);
        kinds.add(CABIN);
        kinds.add(LIGHT);
        if (rnd.nextBoolean()) kinds.add(STEER);
        Collections.shuffle(kinds, rnd);
        n = kinds.size();
        type = new int[n];
        slotX = new float[n];
        slotY = new float[n];
        x = new float[n];
        y = new float[n];
        homeX = new float[n];
        homeY = new float[n];
        placed = new boolean[n];
        filled = new boolean[n];
        pop = new float[n];
        float cx = viewW / 2f;
        List<float[]> spots = new ArrayList<>();
        for (float sy : new float[]{50, 100, 150}) {
            spots.add(new float[]{28, sy});
            spots.add(new float[]{viewW - 28, sy});
        }
        spots.add(new float[]{cx - 45, 42});
        spots.add(new float[]{cx + 45, 42});
        spots.add(new float[]{cx - 45, 162});
        spots.add(new float[]{cx + 45, 162});
        Collections.shuffle(spots, rnd);
        for (int i = 0; i < n; i++) {
            type[i] = kinds.get(i);
            slotOf(type[i], i);
            // the second wheel gets the other wheel place
            homeX[i] = spots.get(i)[0];
            homeY[i] = spots.get(i)[1];
            x[i] = homeX[i];
            y[i] = homeY[i];
        }
        // places: give the two wheels different places
        boolean firstWheel = true;
        for (int i = 0; i < n; i++) {
            if (type[i] == WHEEL) {
                slotX[i] = ox + (firstWheel ? 30 : 110);
                slotY[i] = groundY - 10;
                firstWheel = false;
            }
        }
    }

    private void slotOf(int kind, int i) {
        switch (kind) {
            case DOOR: slotX[i] = ox + 68; slotY[i] = 106; break;
            case CABIN: slotX[i] = ox + 80; slotY[i] = 80; break;
            case STEER: slotX[i] = ox + 62; slotY[i] = 87; break;
            case LIGHT: slotX[i] = ox + 136; slotY[i] = 102; break;
            default: break;
        }
    }

    @Override
    String title() {
        return "MONTAR O CARRO";
    }

    @Override
    int reward() {
        return Game.POWER_SHIELD;
    }

    @Override
    float progress() {
        return placedCount / (float) n;
    }

    /** Index of the loose part under a point (generous touch box), or -1. */
    int partAt(float px, float py) {
        int best = -1;
        float bestD = 1e9f;
        for (int i = 0; i < n; i++) {
            if (placed[i]) continue;
            float hw = Math.max(SIZE[type[i]][0] / 2f, GRAB), hh = Math.max(SIZE[type[i]][1] / 2f, GRAB);
            float dx = Math.abs(px - x[i]), dy = Math.abs(py - y[i]);
            if (dx <= hw && dy <= hh && dx + dy < bestD) {
                bestD = dx + dy;
                best = i;
            }
        }
        return best;
    }

    /** A free place of the same kind within SNAP of a point, or -1. */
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
        int i = partAt(px, py);
        if (i < 0) return;
        held = i;
        grabDx = x[i] - px;
        grabDy = y[i] - py;
    }

    @Override
    void onMove(float px, float py) {
        if (held < 0) return;
        x[held] = Math.max(0, Math.min(viewW, px + grabDx));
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
        } else if (x[i] != homeX[i] || y[i] != homeY[i]) {
            sound(Game.S_BOING);
        }
    }

    private void snap(int i, int s) {
        placed[i] = true;
        filled[s] = true;
        x[i] = slotX[s];
        y[i] = slotY[s];
        pop[s] = 0.7f;
        placedCount++;
        if (held == i) held = -1;
        if (placedCount == n) sound(Game.S_HONK);
        else sound(Game.S_UNLOCK);
        progressed();
    }

    /** The loose part where the hint hand points. */
    int hintPart() {
        for (int i = 0; i < n; i++) if (!placed[i]) return i;
        return -1;
    }

    @Override
    void help() {
        int i = hintPart();
        if (i < 0) return;
        for (int s = 0; s < n; s++) {
            if (!filled[s] && type[s] == type[i]) {
                snap(i, s);
                return;
            }
        }
    }

    @Override
    void tick(float dt) {
        for (int i = 0; i < n; i++) {
            pop[i] = Math.max(0, pop[i] - dt);
            if (placed[i] || i == held) continue;
            float dx = homeX[i] - x[i], dy = homeY[i] - y[i];
            float d = (float) Math.hypot(dx, dy);
            if (d < 0.5f) {
                x[i] = homeX[i];
                y[i] = homeY[i];
                continue;
            }
            float step = Math.min(d, Math.max(140 * dt, d * 8 * dt));
            x[i] += dx / d * step;
            y[i] += dy / d * step;
        }
    }

    /** Sideways offset of the finished car while it drives a bit and comes back (always inside the screen). */
    float driveOffset() {
        if (!done()) return 0;
        float t = Math.min(1f, doneTime / DRIVE_TIME);
        return 30f * (float) Math.sin(Math.PI * t);
    }
}
