package com.g12k.papai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Memory game: face down cards, find the pairs. All cards show their faces for a moment at the start. A pair stays face up,
 * a mismatch flips back after a short time. Gives the coin magnet.
 */
final class MemoryBonus extends Bonus {
    static final float PEEK = 2f;           // seconds with all cards face up at the start
    static final float MISMATCH_SHOW = 0.9f; // seconds a wrong pair stays visible
    static final float FLIP_SPEED = 7f;      // flip animation, 1 / seconds
    static final float CARD_W = 48, CARD_H = 58, GAP = 8;
    static final int SYMBOLS = 8 + Game.PEOPLE; // fruit 0..3, dog, cat, coin, heart, then the family members
    static final int[] BACKS = {0xFF3DA9F5, 0xFFE0606A, 0xFF7BC74D, 0xFF9B6BD6, 0xFFF29A2E};

    final int n, cols, backColor;
    final int[] sym;          // symbol id of each card (see MemoryView)
    final boolean[] matched;
    final float[] flip;       // 0 face down .. 1 face up (animated)
    final float[] spark;      // sparkle time left after a pair is found
    final float x0, y0;
    int first = -1, second = -1;
    float wrongTimer;
    private int pairsFound;

    MemoryBonus(Game game, long seed) {
        super(game, seed);
        n = viewW < 300 ? 6 : 8;
        cols = n / 2;
        sym = new int[n];
        matched = new boolean[n];
        flip = new float[n];
        spark = new float[n];
        backColor = BACKS[rnd.nextInt(BACKS.length)];
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < SYMBOLS; i++) all.add(i);
        Collections.shuffle(all, rnd);
        List<Integer> deck = new ArrayList<>();
        for (int i = 0; i < n / 2; i++) {
            deck.add(all.get(i));
            deck.add(all.get(i));
        }
        Collections.shuffle(deck, rnd);
        for (int i = 0; i < n; i++) {
            sym[i] = deck.get(i);
            flip[i] = 1f;
        }
        float total = cols * CARD_W + (cols - 1) * GAP;
        x0 = (viewW - total) / 2f;
        y0 = TOP + (playH() - (2 * CARD_H + GAP)) / 2f + 4;
    }

    @Override
    String title() {
        return Lines.get("bonus.memory.title");
    }

    @Override
    int reward() {
        return Game.POWER_MAGNET;
    }

    float cardX(int i) {
        return x0 + (i % cols) * (CARD_W + GAP);
    }

    float cardY(int i) {
        return y0 + (i / cols) * (CARD_H + GAP);
    }

    boolean peeking() {
        return time < PEEK;
    }

    boolean faceUp(int i) {
        return matched[i] || i == first || i == second || peeking();
    }

    int pairs() {
        return n / 2;
    }

    @Override
    float progress() {
        return pairsFound / (float) pairs();
    }

    /** Card under a point (a generous box around each card), or -1. */
    int cardAt(float x, float y) {
        for (int i = 0; i < n; i++) {
            if (x >= cardX(i) - GAP / 2 && x <= cardX(i) + CARD_W + GAP / 2 && y >= cardY(i) - GAP / 2 && y <= cardY(i) + CARD_H + GAP / 2) return i;
        }
        return -1;
    }

    @Override
    void onDown(float x, float y) {
        if (peeking() || wrongTimer > 0) return;
        int i = cardAt(x, y);
        if (i < 0 || matched[i] || i == first) return;
        if (first < 0) {
            first = i;
            sound(Game.S_BUTTON);
            return;
        }
        second = i;
        if (sym[first] == sym[second]) {
            found(first, second);
        } else {
            wrongTimer = MISMATCH_SHOW;
            sound(Game.S_BUTTON);
        }
    }

    private void found(int a, int b) {
        matched[a] = true;
        matched[b] = true;
        spark[a] = 0.8f;
        spark[b] = 0.8f;
        first = -1;
        second = -1;
        wrongTimer = 0;
        pairsFound++;
        sound(Game.S_UNLOCK);
        progressed();
    }

    /** The card where the hint hand points: the match of the open card, or the first card still down. */
    int hintCard() {
        if (first >= 0) {
            for (int j = 0; j < n; j++) if (j != first && !matched[j] && sym[j] == sym[first]) return j;
        }
        for (int i = 0; i < n; i++) if (!matched[i]) return i;
        return -1;
    }

    @Override
    void help() {
        int a = -1;
        for (int i = 0; i < n && a < 0; i++) if (!matched[i]) a = i;
        if (a < 0) return;
        for (int j = 0; j < n; j++) {
            if (j != a && !matched[j] && sym[j] == sym[a]) {
                found(a, j);
                return;
            }
        }
    }

    @Override
    void tick(float dt) {
        if (wrongTimer > 0) {
            wrongTimer -= dt;
            if (wrongTimer <= 0) {
                wrongTimer = 0;
                first = -1;
                second = -1;
                sound(Game.S_WHOOSH);
            }
        }
        for (int i = 0; i < n; i++) {
            float target = faceUp(i) ? 1f : 0f;
            if (flip[i] < target) flip[i] = Math.min(target, flip[i] + FLIP_SPEED * dt);
            else if (flip[i] > target) flip[i] = Math.max(target, flip[i] - FLIP_SPEED * dt);
            spark[i] = Math.max(0, spark[i] - dt);
        }
    }
}
