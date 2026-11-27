package com.g12k.papai;

import java.util.Random;

/**
 * Weather and time of day rules: no android imports. The view draws it with WeatherView.
 * Drops and flakes live in 0..1 screen space so they can be drawn at any viewW.
 */
final class Weather {
    static final int DAY = 0, SUNSET = 1, NIGHT = 2, RAIN = 3, SNOW = 4, STORM = 5;
    static final int KINDS = 6;
    static final int MAX_DROPS = 110;

    private static final String[] PT = {"DIA", "PÔR DO SOL", "NOITE", "CHUVA", "NEVE", "TEMPESTADE"};
    private static final String[] EN = {"DAY", "SUNSET", "NIGHT", "RAIN", "SNOW", "STORM"};
    private static final String[] ES = {"DÍA", "ATARDECER", "NOCHE", "LLUVIA", "NIEVE", "TORMENTA"};

    private static final int[] SKY_TOP = {0xFF5EC3F0, 0xFF6A5ACD, 0xFF0B1033, 0xFF7F8FA3, 0xFFB8C6D6, 0xFF2E3445};
    private static final int[] SKY_BOTTOM = {0xFFBDE9FF, 0xFFFFA45C, 0xFF2A3F7A, 0xFFB5C0CC, 0xFFE8EFF5, 0xFF59627A};
    private static final float[] DARK = {0f, 0.2f, 0.55f, 0.25f, 0.1f, 0.4f};

    final int kind;
    final Random rnd;

    /** Active drops (0 for dry weather). Positions in 0..1, speed in screen heights per second, size 1 or 2 pixels. */
    final int count;
    final float[] x = new float[MAX_DROPS];
    final float[] y = new float[MAX_DROPS];
    final float[] speed = new float[MAX_DROPS];
    final float[] size = new float[MAX_DROPS];
    private final float[] phase = new float[MAX_DROPS];

    private float time;
    private float flash;
    private float nextBolt;
    private final float windBase;

    Weather(int kind, long seed) {
        this.kind = Math.max(0, Math.min(KINDS - 1, kind));
        this.rnd = new Random(seed);
        this.count = this.kind == RAIN ? 90 : this.kind == STORM ? 110 : this.kind == SNOW ? 70 : 0;
        boolean rain = wet();
        for (int i = 0; i < count; i++) {
            x[i] = rnd.nextFloat();
            y[i] = rnd.nextFloat();
            phase[i] = rnd.nextFloat() * 6.28f;
            if (rain) {
                speed[i] = 1.6f + rnd.nextFloat() * 0.8f;
                size[i] = 1;
            } else {
                speed[i] = 0.12f + rnd.nextFloat() * 0.14f;
                size[i] = rnd.nextInt(3) == 0 ? 2 : 1;
            }
        }
        windBase = this.kind == STORM ? 0.25f : this.kind == RAIN ? 0.1f : this.kind == SNOW ? 0.04f : 0f;
        nextBolt = 2f + rnd.nextFloat() * 3f;
    }

    void update(float dt) {
        if (dt <= 0) return;
        if (dt > 0.1f) dt = 0.1f;
        time += dt;
        float w = wind();
        boolean rain = wet();
        for (int i = 0; i < count; i++) {
            y[i] += speed[i] * dt;
            if (rain) x[i] += w * dt * 0.6f;
            else x[i] += (w + (float) Math.sin(time * 1.5f + phase[i]) * 0.04f) * dt;
            if (y[i] > 1f) {
                y[i] -= 1f;
                x[i] = rnd.nextFloat();
            }
            if (x[i] > 1f) x[i] -= 1f;
            if (x[i] < 0f) x[i] += 1f;
            if (y[i] < 0f) y[i] = 0f;
        }
        if (kind == STORM) {
            nextBolt -= dt;
            if (nextBolt <= 0) {
                flash = 1f;
                nextBolt = 2.5f + rnd.nextFloat() * 5f;
            }
        }
        if (flash > 0) flash = Math.max(0f, flash - dt * 3.5f);
    }

    /** Base darkness 0..1 (does not include the lightning flash). */
    float darkness() {
        return DARK[kind];
    }

    /** Lightning flash 0..1 (0 when no bolt right now). */
    float flash() {
        return Math.max(0f, Math.min(1f, flash));
    }

    boolean wet() {
        return kind == RAIN || kind == STORM;
    }

    boolean snowy() {
        return kind == SNOW;
    }

    boolean night() {
        return kind == NIGHT;
    }

    int skyTop() {
        return SKY_TOP[kind];
    }

    int skyBottom() {
        return SKY_BOTTOM[kind];
    }

    /** Horizontal drift in screen widths per second (positive blows to the right). */
    float wind() {
        return windBase * (1f + 0.3f * (float) Math.sin(time * 0.7f));
    }

    static String namePt(int kind) {
        return PT[Math.max(0, Math.min(KINDS - 1, kind))];
    }

    static String nameEn(int kind) {
        return EN[Math.max(0, Math.min(KINDS - 1, kind))];
    }

    static String nameEs(int kind) {
        return ES[Math.max(0, Math.min(KINDS - 1, kind))];
    }

    /** Picks a weather for the chapter 1..5: later chapters get more night, rain, snow and storm. Chapter 5 is never DAY. */
    static int random(Random r, int chapter) {
        int ch = Math.max(1, Math.min(5, chapter));
        //                       DAY SUNSET NIGHT RAIN SNOW STORM
        int[][] w = {
            {70, 15, 5, 10, 0, 0},
            {40, 15, 15, 15, 10, 5},
            {20, 15, 20, 20, 10, 15},
            {10, 10, 25, 20, 15, 20},
            {0, 10, 25, 20, 20, 25},
        };
        int[] row = w[ch - 1];
        int total = 0;
        for (int v : row) total += v;
        int pick = r.nextInt(total);
        for (int k = 0; k < KINDS; k++) {
            pick -= row[k];
            if (pick < 0) return k;
        }
        return NIGHT;
    }
}
