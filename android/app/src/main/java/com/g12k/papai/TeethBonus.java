package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * Brush the teeth: a big smiling mouth with dirty teeth. Drag the toothbrush over the dirty teeth until they shine.
 * This is the reference bonus: the other bonus screens follow the same shape (rules here, drawing in the view).
 */
final class TeethBonus extends Bonus {
    static final int PER_ROW = 6;
    static final float TOOTH_W = 14, TOOTH_H = 14;
    static final float SCRUB_PER_LEVEL = 28; // pixels of brushing over a tooth to clean one level of dirt

    final float cx, topY, bottomY;
    final int[] dirt = new int[PER_ROW * 2]; // 0 = clean, up to 3 = very dirty
    final float[] scrub = new float[PER_ROW * 2];
    final float[] shine = new float[PER_ROW * 2]; // a short shine after a tooth gets clean
    private final int startDirt;
    float brushX, brushY;
    boolean brushing;
    final List<float[]> bubbles = new ArrayList<>(); // x, y, life

    TeethBonus(Game game, long seed) {
        super(game, seed);
        cx = viewW / 2f;
        topY = 78;
        bottomY = 104;
        int total = 0;
        for (int i = 0; i < dirt.length; i++) {
            dirt[i] = rnd.nextInt(10) < 6 ? 1 + rnd.nextInt(3) : 0;
            total += dirt[i];
        }
        if (total == 0) {
            dirt[2] = 3;
            total = 3;
        }
        startDirt = total;
        brushX = viewW - 50;
        brushY = 150;
    }

    @Override
    String title() {
        return "ESCOVAR OS DENTES";
    }

    float toothX(int i) {
        return cx - PER_ROW * TOOTH_W / 2 + (i % PER_ROW) * TOOTH_W;
    }

    float toothY(int i) {
        return i < PER_ROW ? topY : bottomY;
    }

    int dirtLeft() {
        int n = 0;
        for (int d : dirt) n += d;
        return n;
    }

    @Override
    float progress() {
        return 1f - dirtLeft() / (float) startDirt;
    }

    /** The first dirty tooth, or -1: where the hint hand points. */
    int firstDirty() {
        for (int i = 0; i < dirt.length; i++) if (dirt[i] > 0) return i;
        return -1;
    }

    @Override
    void onDown(float x, float y) {
        brushing = true;
        brushX = x;
        brushY = y;
    }

    @Override
    void onMove(float x, float y) {
        if (!brushing) return;
        float dist = (float) Math.hypot(x - brushX, y - brushY);
        brushX = x;
        brushY = y;
        int i = toothAt(x, y);
        if (i < 0 || dirt[i] == 0) return;
        scrub[i] += dist;
        if (rnd.nextFloat() < 0.5f) bubbles.add(new float[]{x + rnd.nextFloat() * 10 - 5, y + rnd.nextFloat() * 6 - 3, 0.8f});
        if (scrub[i] >= SCRUB_PER_LEVEL) {
            scrub[i] = 0;
            clean(i);
            progressed();
        }
    }

    @Override
    void onUp(float x, float y) {
        brushing = false;
    }

    private void clean(int i) {
        dirt[i]--;
        sound(dirt[i] == 0 ? Game.S_FRUIT : Game.S_WHOOSH);
        if (dirt[i] == 0) shine[i] = 0.6f;
    }

    /** Which tooth is under a point (a generous box around each tooth), or -1. */
    int toothAt(float x, float y) {
        for (int i = 0; i < dirt.length; i++) {
            float tx = toothX(i), ty = toothY(i);
            if (x >= tx - 3 && x <= tx + TOOTH_W + 3 && y >= ty - 6 && y <= ty + TOOTH_H + 6) return i;
        }
        return -1;
    }

    @Override
    void help() {
        int i = firstDirty();
        if (i < 0) return;
        brushX = toothX(i) + TOOTH_W / 2;
        brushY = toothY(i) + TOOTH_H / 2;
        clean(i);
    }

    @Override
    void tick(float dt) {
        for (int i = 0; i < shine.length; i++) shine[i] = Math.max(0, shine[i] - dt);
        for (int i = bubbles.size() - 1; i >= 0; i--) {
            float[] b = bubbles.get(i);
            b[2] -= dt;
            b[1] -= 12 * dt;
            if (b[2] <= 0) bubbles.remove(i);
        }
    }
}
