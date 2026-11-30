package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * Brush the teeth: a close up of the boy with his mouth wide open ("AAA") and dirty teeth. Drag the toothbrush over the
 * dirty teeth until they shine (foam bubbles, the boy giggles), then drag the glass of water to his mouth to rinse.
 * This is the reference bonus: the other bonus screens follow the same shape (rules here, drawing in the view).
 */
final class TeethBonus extends Bonus {
    static final int PER_ROW = 6;
    static final float TOOTH_W = 12, TOOTH_H = 12;
    static final int STAGE_BRUSH = 1, STAGE_RINSE = 2;
    static final float MOUTH_Y = 102;          // middle of the open mouth
    static final float GLASS_HIT = 18;         // half size of the touch box of the glass of water
    static final float RINSE_REACH = 40;       // the glass this close to the mouth rinses it
    static final float W_BRUSH = 0.85f;        // the rest of the progress bar is the rinse
    static final float SCRUB_PER_LEVEL = 28; // pixels of brushing over a tooth to clean one level of dirt

    final float cx, topY, bottomY;
    int stage = STAGE_BRUSH;
    boolean rinsed, glassDown;
    float glassX, glassY, rinseTime, giggle;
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
        topY = 90;
        bottomY = 108;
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
        glassX = viewW - 34;
        glassY = 150;
    }

    @Override
    String title() {
        return Lines.get("bonus.teeth.title");
    }

    float toothX(int i) {
        return cx - PER_ROW * TOOTH_W / 2 + (i % PER_ROW) * TOOTH_W;
    }

    /** -1..1: where the tooth sits along its row, from the left corner of the mouth to the right one. */
    float archPos(int i) {
        return ((i % PER_ROW) - (PER_ROW - 1) / 2f) / ((PER_ROW - 1) / 2f);
    }

    /** The rows follow the smile: the teeth at the corners sit higher (the lower row bends more than the upper one). */
    float toothY(int i) {
        float t = archPos(i);
        return (i < PER_ROW ? topY - 3 * t * t : bottomY - 7 * t * t);
    }

    /** Degrees: the teeth fan out a little along the curve of the mouth. */
    float toothTilt(int i) {
        return -7 * archPos(i);
    }

    int dirtLeft() {
        int n = 0;
        for (int d : dirt) n += d;
        return n;
    }

    @Override
    float progress() {
        if (rinsed && dirtLeft() == 0) return 1f;
        float brushed = W_BRUSH * (1f - dirtLeft() / (float) startDirt);
        return Math.min(0.99f, brushed + (rinsed ? 1 - W_BRUSH : 0));
    }

    /** 0..1: how much of the brushing is done (the foam in the mouth grows with it). */
    float brushedFraction() {
        return 1f - dirtLeft() / (float) startDirt;
    }

    boolean onGlass(float x, float y) {
        return Math.abs(x - glassX) <= GLASS_HIT && Math.abs(y - glassY) <= GLASS_HIT;
    }

    boolean nearMouth(float x, float y) {
        return Math.hypot(x - cx, y - MOUTH_Y) <= RINSE_REACH;
    }

    /** The first dirty tooth, or -1: where the hint hand points. */
    int firstDirty() {
        for (int i = 0; i < dirt.length; i++) if (dirt[i] > 0) return i;
        return -1;
    }

    @Override
    void onDown(float x, float y) {
        if (stage == STAGE_RINSE) {
            glassDown = onGlass(x, y);
            if (glassDown) sound(Game.S_BUTTON);
            return;
        }
        brushing = true;
        brushX = x;
        brushY = y;
    }

    @Override
    void onMove(float x, float y) {
        if (stage == STAGE_RINSE) {
            if (!glassDown) return;
            glassX = Math.max(10, Math.min(viewW - 10, x));
            glassY = Math.max(Bonus.TOP + 10, Math.min(Game.H - 10, y));
            if (nearMouth(glassX, glassY)) rinse();
            return;
        }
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
        if (glassDown && !rinsed) sound(Game.S_BOING);
        brushing = false;
        glassDown = false;
    }

    private void clean(int i) {
        dirt[i]--;
        sound(dirt[i] == 0 ? Game.S_FRUIT : Game.S_WHOOSH);
        giggle = dirt[i] == 0 ? 0.8f : 0.4f;
        if (dirt[i] == 0) shine[i] = 0.6f;
        if (dirtLeft() == 0) {
            stage = STAGE_RINSE;
            brushing = false;
            sound(Game.S_UNLOCK);
        }
    }

    private void rinse() {
        if (rinsed) return;
        rinsed = true;
        glassDown = false;
        giggle = 1.2f;
        sound(Game.S_WHOOSH);
        sound(Game.S_COIN);
        progressed();
    }

    /** Which tooth is under a point (a generous box around each tooth), or -1. */
    int toothAt(float x, float y) {
        int best = -1;
        float bestD = Float.MAX_VALUE;
        for (int i = 0; i < dirt.length; i++) {
            float tx = toothX(i), ty = toothY(i);
            if (x >= tx - 3 && x <= tx + TOOTH_W + 3 && y >= ty - 6 && y <= ty + TOOTH_H + 6) {
                float d = (float) Math.hypot(x - tx - TOOTH_W / 2, y - ty - TOOTH_H / 2);
                if (d < bestD) {
                    bestD = d;
                    best = i;
                }
            }
        }
        return best;
    }

    /** Only the tests (autoHelp) let help() do a step: in the game the child must do it, help() just waits for the hint. */
    @Override
    void help() {
        if (!autoHelp) return;
        if (stage == STAGE_RINSE) {
            glassX = cx;
            glassY = MOUTH_Y;
            rinse();
            return;
        }
        int i = firstDirty();
        if (i < 0) return;
        brushX = toothX(i) + TOOTH_W / 2;
        brushY = toothY(i) + TOOTH_H / 2;
        clean(i);
    }

    @Override
    void tick(float dt) {
        giggle = Math.max(0, giggle - dt);
        if (rinsed) rinseTime += dt;
        for (int i = 0; i < shine.length; i++) shine[i] = Math.max(0, shine[i] - dt);
        for (int i = bubbles.size() - 1; i >= 0; i--) {
            float[] b = bubbles.get(i);
            b[2] -= dt;
            b[1] -= 12 * dt;
            if (b[2] <= 0) bubbles.remove(i);
        }
    }
}
