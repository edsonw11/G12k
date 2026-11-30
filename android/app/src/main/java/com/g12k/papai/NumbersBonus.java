package com.g12k.papai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Numbers in English and Spanish for a child who cannot read, with Portuguese as the bridge. 3 rounds (4 at the last
 * levels) of three kinds, mixed: hear a number and tap its digit, count a group and tap its digit, pop balloons in order.
 * The level (1 to 5) comes from the chapter: 1 to 5, 1 to 10, 1 to 10 with more buttons, 1 to 15, 1 to 20.
 * The screen only ends when the child really does the task: help() shows the hint and repeats the number, it never
 * answers. A wrong answer never punishes: a soft boing, a shake and the number is repeated.
 * Rules only, no Android classes. The drawing lives in NumbersBonusView.
 */
final class NumbersBonus extends Bonus {
    static final int LISTEN = 0, COUNT = 1, POP = 2;
    static final int MAX_OBJ = 20, MAX_BALLOONS = 6, TYPES = 9;
    static final float CHIP_Y = 26, AREA_Y = 46, AREA_H = 68, WORD_Y = 116, BTN_Y = 134, BTN_H = 42, GAP = 6;
    static final float COUNT_START = 0.8f;

    static final String[] PT = {"ZERO", "UM", "DOIS", "TRÊS", "QUATRO", "CINCO", "SEIS", "SETE", "OITO", "NOVE", "DEZ",
            "ONZE", "DOZE", "TREZE", "QUATORZE", "QUINZE", "DEZESSEIS", "DEZESSETE", "DEZOITO", "DEZENOVE", "VINTE"};
    static final String[] EN = {"ZERO", "ONE", "TWO", "THREE", "FOUR", "FIVE", "SIX", "SEVEN", "EIGHT", "NINE", "TEN",
            "ELEVEN", "TWELVE", "THIRTEEN", "FOURTEEN", "FIFTEEN", "SIXTEEN", "SEVENTEEN", "EIGHTEEN", "NINETEEN", "TWENTY"};
    static final String[] ES = {"CERO", "UNO", "DOS", "TRES", "CUATRO", "CINCO", "SEIS", "SIETE", "OCHO", "NUEVE", "DIEZ",
            "ONCE", "DOCE", "TRECE", "CATORCE", "QUINCE", "DIECISÉIS", "DIECISIETE", "DIECIOCHO", "DIECINUEVE", "VEINTE"};

    private static final class Later {
        float t;
        final String lang, text;

        Later(float t, String lang, String text) {
            this.t = t;
            this.lang = lang;
            this.text = text;
        }
    }

    /** 1 to 5, the chapter by default. The test can set it and call newRound(). */
    int level;
    int roundsDone, kind = LISTEN, lastKind = -1, objType;
    String lang = "en";
    int answer, n, correct, no;
    final int[] opt = new int[4];
    final float[] shake = new float[4];
    int os = 2;
    final float[] ox = new float[MAX_OBJ], oy = new float[MAX_OBJ], lit = new float[MAX_OBJ];
    final int[] litNum = new int[MAX_OBJ];
    // balloons of the pop round
    int pn, start, next;
    final int[] bval = new int[MAX_BALLOONS];
    final float[] bx = new float[MAX_BALLOONS], by = new float[MAX_BALLOONS], bph = new float[MAX_BALLOONS];
    final float[] bshake = new float[MAX_BALLOONS], bpop = new float[MAX_BALLOONS];
    final boolean[] popped = new boolean[MAX_BALLOONS];
    boolean answered, glow;
    float celeb, roundTime, advanceAt = 4f;
    private int helps;
    private final List<Later> later = new ArrayList<>();
    private int countPos;
    private float countTimer;
    private boolean countingNow;

    NumbersBonus(Game game, long seed) {
        super(game, seed);
        level = Math.max(1, Math.min(5, game.chapterNo));
        newRound();
    }

    @Override
    String title() {
        return Lines.get("bonus.numbers.title");
    }

    /** The biggest number at a level: 5, 10, 10, 15, 20. */
    static int maxNumber(int level) {
        return level <= 1 ? 5 : level <= 3 ? 10 : level == 4 ? 15 : 20;
    }

    /** 3 rounds, 4 at the highest levels. */
    int rounds() {
        return level >= 4 ? 4 : 3;
    }

    /** Buttons per question: 3, 4 from level 3 on. */
    static int buttonsFor(int level) {
        return level <= 2 ? 3 : 4;
    }

    /** How many balloons the pop round has. */
    static int balloonsFor(int level) {
        return level == 1 ? 3 : level == 2 ? 4 : level == 5 ? 6 : 5;
    }

    static String word(String lang, int v) {
        return "es".equals(lang) ? ES[v] : EN[v];
    }

    // rounds

    /** Starts a fresh round for the current level. */
    void newRound() {
        answered = false;
        glow = false;
        celeb = 0;
        roundTime = 0;
        helps = 0;
        countingNow = false;
        countPos = 0;
        later.clear();
        java.util.Arrays.fill(shake, 0);
        java.util.Arrays.fill(lit, 0);
        int k;
        do {
            k = rnd.nextInt(3);
        } while (k == lastKind);
        kind = k;
        lastKind = kind;
        lang = rnd.nextBoolean() ? "en" : "es";
        int max = maxNumber(level);
        if (kind == POP) {
            newPop(max);
            return;
        }
        n = buttonsFor(level);
        answer = 1 + rnd.nextInt(max);
        if (kind == COUNT) {
            no = answer;
            objType = rnd.nextInt(TYPES);
            layoutObjects();
        } else {
            no = 0;
        }
        buildOptions(max);
        if (kind == LISTEN) later(0.5f, lang, word(lang, answer));
        else later(0.5f, lang, "es".equals(lang) ? "CUÁNTOS HAY?" : "HOW MANY?");
    }

    private void buildOptions(int max) {
        List<Integer> others = new ArrayList<>();
        for (int v = 1; v <= max; v++) if (v != answer) others.add(v);
        Collections.shuffle(others, rnd);
        // numbers close to the answer first: they make a better question
        List<Integer> near = new ArrayList<>(), far = new ArrayList<>();
        for (int v : others) (Math.abs(v - answer) <= 3 ? near : far).add(v);
        near.addAll(far);
        correct = rnd.nextInt(n);
        int at = 0;
        for (int i = 0; i < n; i++) opt[i] = i == correct ? answer : near.get(at++);
    }

    private void newPop(int max) {
        pn = balloonsFor(level);
        start = level <= 3 ? 1 : 1 + rnd.nextInt(max - pn + 1);
        next = 0;
        n = 0;
        answer = start;
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < pn; i++) order.add(i);
        Collections.shuffle(order, rnd);
        float spacing = Math.min(38f, (viewW - 24f) / pn);
        for (int i = 0; i < pn; i++) {
            int lane = order.get(i);
            bval[i] = start + lane;
            bx[i] = viewW / 2f + (i - (pn - 1) / 2f) * spacing;
            by[i] = 70 + rnd.nextInt(50);
            bph[i] = rnd.nextFloat() * 6.28f;
            bshake[i] = 0;
            bpop[i] = 0;
            popped[i] = false;
        }
        later(0.5f, lang, word(lang, start));
    }

    private void later(float t, String lang, String text) {
        later.add(new Later(t, lang, text));
    }

    // layout, virtual pixels

    private static int[] grid(int count, int s, float aw) {
        int maxCols = Math.max(1, (int) (aw / (12 * s + 4)));
        int rows = (count + maxCols - 1) / maxCols;
        return new int[]{(count + rows - 1) / rows, rows};
    }

    private int scaleFor(int count, float aw, float ah) {
        for (int s = 2; s > 1; s--) {
            if (grid(count, s, aw)[1] * (16 * s + 2) <= ah) return s;
        }
        return 1;
    }

    private void layoutObjects() {
        float aw = viewW - 16;
        os = scaleFor(no, aw, AREA_H);
        int[] g = grid(no, os, aw);
        int cols = g[0], rows = g[1];
        float cw = 12 * os + 4, ch = 16 * os + 2;
        for (int i = 0; i < no; i++) {
            int r = i / cols, col = i % cols;
            int inRow = Math.min(cols, no - r * cols);
            ox[i] = 8 + aw / 2 + (col - (inRow - 1) / 2f) * cw + rnd.nextFloat() * 2 - 1;
            oy[i] = AREA_Y + AREA_H / 2f + (r - (rows - 1) / 2f) * ch + rnd.nextFloat() * 2 - 1;
        }
    }

    /** x, y, w, h of an answer button. */
    float[] buttonRect(int i) {
        float cx = viewW / 2f;
        if (kind == LISTEN) {
            if (n == 3) {
                float bw = Math.min(72f, (viewW - 8f - 2 * GAP) / 3);
                return new float[]{cx - (3 * bw + 2 * GAP) / 2 + i * (bw + GAP), 66, bw, 76};
            }
            float bw = Math.min(104f, (viewW - 8f - GAP) / 2);
            return new float[]{cx - (2 * bw + GAP) / 2 + (i % 2) * (bw + GAP), i < 2 ? 50 : 112, bw, 56};
        }
        float bw = Math.min(64f, (viewW - 8f - (n - 1) * GAP) / n);
        return new float[]{cx - (n * bw + (n - 1) * GAP) / 2 + i * (bw + GAP), BTN_Y, bw, BTN_H};
    }

    /** Center of a balloon, bobbing a little. */
    float balloonX(int i) {
        return bx[i];
    }

    float balloonY(int i) {
        return by[i] + (float) Math.sin(time * 1.6f + bph[i]) * 6;
    }

    static final float BALLOON_R = 14;

    /** The balloon that holds the number to pop next. */
    int nextBalloon() {
        for (int i = 0; i < pn; i++) if (bval[i] == start + next) return i;
        return 0;
    }

    /** Where the hint hand points: the right button, or the balloon to pop next. */
    float[] hintAt() {
        if (kind == POP) {
            int i = nextBalloon();
            return new float[]{balloonX(i), balloonY(i)};
        }
        float[] r = buttonRect(correct);
        return new float[]{r[0] + r[2] / 2, r[1] + r[3] / 2};
    }

    /** The number the child is looking for now. */
    int target() {
        return kind == POP ? start + next : answer;
    }

    private static boolean in(float[] r, float x, float y) {
        return x >= r[0] && x <= r[0] + r[2] && y >= r[1] && y <= r[1] + r[3];
    }

    // play

    @Override
    void onDown(float x, float y) {
        if (done() || answered) return;
        if (kind == POP) {
            for (int i = 0; i < pn; i++) {
                if (popped[i]) continue;
                float dx = x - balloonX(i), dy = y - balloonY(i);
                if (dx * dx + dy * dy <= (BALLOON_R + 4) * (BALLOON_R + 4)) {
                    pop(i);
                    return;
                }
            }
            repeat();
            return;
        }
        for (int i = 0; i < n; i++) {
            if (in(buttonRect(i), x, y)) {
                choose(i);
                return;
            }
        }
        repeat(); // tap the picture or the speaker to hear it again
    }

    /** Says the number (or the question) again in the round's language. */
    private void repeat() {
        if (kind == COUNT) say(lang, "es".equals(lang) ? "CUÁNTOS HAY?" : "HOW MANY?");
        else say(lang, word(lang, target()));
    }

    private void choose(int i) {
        if (i == correct) {
            answered = true;
            celeb = 0;
            roundsDone++;
            later.clear();
            sound(Game.S_FRUIT);
            progressed();
            if (kind == LISTEN) {
                say("pt", PT[answer]);
                later(1.2f, "en", EN[answer]);
                later(2.4f, "es", ES[answer]);
                advanceAt = 4f;
            } else {
                // the voice counts the group out loud while each one lights up
                countingNow = true;
                countPos = 0;
                countTimer = COUNT_START;
                advanceAt = COUNT_START + no * countStep() + 1.4f;
            }
        } else {
            shake[i] = 0.5f;
            sound(Game.S_BOING);
            if (kind == LISTEN) {
                say(lang, word(lang, opt[i]));
                later(1.1f, lang, word(lang, answer));
            } else {
                repeat();
            }
        }
    }

    private float countStep() {
        return no > 10 ? 0.5f : 0.7f;
    }

    private void pop(int i) {
        if (bval[i] == start + next) {
            popped[i] = true;
            bpop[i] = 0.5f;
            next++;
            sound(Game.S_FRUIT);
            say(lang, word(lang, bval[i]));
            progressed();
            if (next >= pn) {
                answered = true;
                celeb = 0;
                roundsDone++;
                advanceAt = 1.6f;
            } else {
                later(1.0f, lang, word(lang, start + next));
            }
        } else {
            bshake[i] = 0.5f;
            sound(Game.S_BOING);
            later.clear();
            say(lang, word(lang, start + next));
        }
    }

    @Override
    float progress() {
        int d = roundsDone;
        // the last round counts only after its celebration, so the voice can finish
        if (answered && roundsDone == rounds() && celeb < advanceAt) d--;
        return d / (float) rounds();
    }

    /** Only a hint: highlights the right answer and says the number again. It never answers for the child. */
    @Override
    void help() {
        if (answered || done()) return;
        glow = true;
        if (helps++ % 3 == 0) repeat();
    }

    @Override
    void tick(float dt) {
        roundTime += dt;
        for (int i = 0; i < shake.length; i++) shake[i] = Math.max(0, shake[i] - dt);
        for (int i = 0; i < lit.length; i++) lit[i] = Math.max(0, lit[i] - dt);
        for (int i = 0; i < MAX_BALLOONS; i++) {
            bshake[i] = Math.max(0, bshake[i] - dt);
            bpop[i] = Math.max(0, bpop[i] - dt);
        }
        if (countingNow && countPos < no) {
            countTimer -= dt;
            if (countTimer <= 0) {
                lit[countPos] = 0.7f;
                litNum[countPos] = countPos + 1;
                say(lang, word(lang, countPos + 1));
                countPos++;
                countTimer = countStep();
            }
        }
        for (int i = later.size() - 1; i >= 0; i--) {
            Later l = later.get(i);
            l.t -= dt;
            if (l.t <= 0) {
                say(l.lang, l.text);
                later.remove(i);
            }
        }
        if (answered) {
            celeb += dt;
            if (celeb >= advanceAt && roundsDone < rounds()) newRound();
        }
    }
}
