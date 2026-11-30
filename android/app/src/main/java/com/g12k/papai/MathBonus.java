package com.g12k.papai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Counting and adding for a child who cannot read: 3 rounds per screen, everything shown with pictures and big digits,
 * the voice reads the question and the numbers. The level (1 to 5) comes from the chapter and makes it harder:
 * 1 count to 5, 2 count to 10, 3 add up to 5 or tap the bigger group, 4 add or take away up to 10, 5 add or find the
 * missing number up to 10. A wrong answer never punishes: the voice counts the objects one by one while they light up.
 * Rules only, no Android classes. The drawing lives in MathBonusView.
 */
final class MathBonus extends Bonus {
    static final int ROUNDS = 3;
    static final int COUNT = 0, ADD = 1, MORE = 2, TAKE = 3, MISSING = 4;
    static final int TYPES = 9;     // object kinds 0..8 are sprites (4 fruits, coin, star, heart, dog, cat)
    static final int BIRD = 9;      // drawn by the view, used by the take away questions
    static final int MAX_OBJ = 10;
    static final float AREA_Y = 30, AREA_H = 68, NUM_Y = 102, BTN_Y = 127, BTN_H = 46, GAP = 6;
    static final float FLY_AT = 2.2f;
    static final float ADVANCE_AT = 2.2f;
    static final float OBJ_HIT = 12f;   // half size of the touch box of an object (at least 24 x 24 virtual pixels)

    static final String[] PT = {"ZERO", "UM", "DOIS", "TRÊS", "QUATRO", "CINCO", "SEIS", "SETE", "OITO", "NOVE", "DEZ"};
    static final String[] EN = {"ZERO", "ONE", "TWO", "THREE", "FOUR", "FIVE", "SIX", "SEVEN", "EIGHT", "NINE", "TEN"};
    static final String[] ES = {"CERO", "UNO", "DOS", "TRES", "CUATRO", "CINCO", "SEIS", "SIETE", "OCHO", "NUEVE", "DIEZ"};

    private static final class Later {
        float t;
        final String lang, text;

        Later(float t, String lang, String text) {
            this.t = t;
            this.lang = lang;
            this.text = text;
        }
    }

    /** 1 to 5, the chapter by default. The test can set it and call newQuestion(). */
    int level;
    int roundsDone, kind = COUNT, lastKind = -1, objType;
    int a, b, sum, answer, n, correct, away;
    final int[] opt = new int[4];
    final float[] shake = new float[4];
    int no, os = 2;
    final float[] ox = new float[MAX_OBJ], oy = new float[MAX_OBJ], lit = new float[MAX_OBJ];
    final int[] group = new int[MAX_OBJ], litNum = new int[MAX_OBJ];
    boolean answered, glow;
    final CountTaps taps = new CountTaps(MAX_OBJ);
    boolean nudgeSpeak = true;
    float nudge;                    // seconds left of the "count first" call after an early answer tap
    float celeb, roundTime, flyT = -1;
    private final List<Later> later = new ArrayList<>();
    private final int[] planObj = new int[MAX_OBJ], planNum = new int[MAX_OBJ];
    private int planLen, planPos;
    private float planTimer;

    MathBonus(Game game, long seed) {
        super(game, seed);
        level = Math.max(1, Math.min(5, game.chapterNo));
        newQuestion();
    }

    @Override
    String title() {
        return level <= 2 ? Lines.get("bonus.math.count_title") : Lines.get("bonus.math.add_title");
    }

    /** The biggest number a question or an answer button may show at a level. */
    static int maxValue(int level) {
        return level == 1 || level == 3 ? 5 : 10;
    }

    // questions

    /** Starts a fresh question for the current level. */
    void newQuestion() {
        answered = false;
        glow = false;
        celeb = 0;
        roundTime = 0;
        flyT = -1;
        away = 0;
        planLen = 0;
        planPos = 0;
        later.clear();
        java.util.Arrays.fill(shake, 0);
        java.util.Arrays.fill(lit, 0);
        int[] kinds = level <= 2 ? new int[]{COUNT} : level == 3 ? new int[]{ADD, MORE} : level == 4 ? new int[]{ADD, TAKE} : new int[]{ADD, MISSING};
        if (kinds.length == 1) kind = kinds[0];
        else if (lastKind == kinds[0]) kind = kinds[1];
        else if (lastKind == kinds[1]) kind = kinds[0];
        else kind = kinds[rnd.nextInt(2)];
        lastKind = kind;
        objType = kind == TAKE ? BIRD : rnd.nextInt(TYPES);
        int max = maxValue(level);
        switch (kind) {
            case COUNT:
                int lo = level == 1 ? 1 : 3;
                a = lo + rnd.nextInt(max - lo + 1);
                b = 0;
                sum = a;
                answer = a;
                no = a;
                break;
            case ADD:
                sum = 2 + rnd.nextInt(max - 1);
                a = 1 + rnd.nextInt(sum - 1);
                b = sum - a;
                answer = sum;
                no = sum;
                break;
            case MORE:
                a = 1 + rnd.nextInt(5);
                do {
                    b = 1 + rnd.nextInt(5);
                } while (b == a);
                sum = a + b;
                answer = Math.max(a, b);
                no = sum;
                break;
            case TAKE:
                a = 3 + rnd.nextInt(8);
                b = 1 + rnd.nextInt(a - 1);
                sum = a;
                answer = a - b;
                no = a;
                away = b;
                break;
            default: // MISSING: a + ? = sum, the empty places are the answer
                sum = 3 + rnd.nextInt(8);
                a = 1 + rnd.nextInt(sum - 1);
                b = sum - a;
                answer = b;
                no = sum;
        }
        buildOptions(max);
        layout();
        taps.reset(requiredCount());
        nudge = 0;
        speakQuestion(false);
    }

    private void buildOptions(int max) {
        if (kind == MORE) {
            n = 2;
            opt[0] = a;
            opt[1] = b;
            correct = a > b ? 0 : 1;
            return;
        }
        n = level >= 4 ? 4 : 3;
        List<Integer> others = new ArrayList<>();
        for (int v = 1; v <= max; v++) if (v != answer) others.add(v);
        Collections.shuffle(others, rnd);
        // numbers close to the answer first: they make a better question
        List<Integer> near = new ArrayList<>(), far = new ArrayList<>();
        for (int v : others) (Math.abs(v - answer) <= 3 ? near : far).add(v);
        near.addAll(far);
        correct = rnd.nextInt(n);
        int next = 0;
        for (int i = 0; i < n; i++) opt[i] = i == correct ? answer : near.get(next++);
    }

    private void speakQuestion(boolean now) {
        String[] parts;
        float[] at;
        switch (kind) {
            case ADD:
                parts = new String[]{Lines.get("bonus.math.add", "a", PT[a], "b", PT[b])};
                at = new float[]{0.4f};
                break;
            case MORE:
                parts = new String[]{Lines.get("bonus.math.more")};
                at = new float[]{0.4f};
                break;
            case TAKE:
                parts = new String[]{Lines.get("bonus.math.take_start", "a", PT[a]), b == 1 ? Lines.get("bonus.math.take_one") : Lines.get("bonus.math.take_many", "b", PT[b]), Lines.get("bonus.math.take_end")};
                at = new float[]{0.4f, FLY_AT, FLY_AT + 1.4f};
                break;
            case MISSING:
                parts = new String[]{Lines.get("bonus.math.missing", "a", PT[a], "sum", PT[sum])};
                at = new float[]{0.4f};
                break;
            default:
                parts = new String[]{Lines.get("bonus.math.count")};
                at = new float[]{0.4f};
        }
        if (now) {
            StringBuilder s = new StringBuilder();
            for (String p : parts) s.append(s.length() == 0 ? "" : " ").append(p);
            say("pt", s.toString());
            return;
        }
        for (int i = 0; i < parts.length; i++) later(at[i], "pt", parts[i]);
    }

    private void later(float t, String lang, String text) {
        later.add(new Later(t, lang, text));
    }

    // layout, virtual pixels

    private void layout() {
        float cx = viewW / 2f;
        for (int i = 0; i < MAX_OBJ; i++) group[i] = i < a ? 0 : 1;
        switch (kind) {
            case COUNT:
                os = scaleFor(a, 0, viewW - 16, 86);
                place(0, a, 8, 32, viewW - 16, 86);
                break;
            case TAKE:
                os = scaleFor(a, 0, viewW - 16, AREA_H);
                place(0, a, 8, AREA_Y, viewW - 16, AREA_H);
                break;
            case MORE:
                os = scaleFor(a, b, cx - 17, 76);
                place(0, a, 10, 62, cx - 17, 76);
                place(a, b, cx + 7, 62, cx - 17, 76);
                break;
            default: // ADD and MISSING: two groups side by side with a plus between them
                float w = cx - 22;
                os = scaleFor(a, b, w, AREA_H);
                place(0, a, 8, AREA_Y, w, AREA_H);
                place(a, b, cx + 14, AREA_Y, w, AREA_H);
        }
    }

    private static int[] grid(int count, int s, float aw) {
        int maxCols = Math.max(1, (int) (aw / (12 * s + 4)));
        int rows = (count + maxCols - 1) / maxCols;
        return new int[]{(count + rows - 1) / rows, rows};
    }

    private int scaleFor(int c1, int c2, float aw, float ah) {
        for (int s = 2; s > 1; s--) {
            int rows = Math.max(grid(c1, s, aw)[1], c2 > 0 ? grid(c2, s, aw)[1] : 0);
            if (rows * (16 * s + 4) <= ah) return s;
        }
        return 1;
    }

    /** Puts count objects in a grid centered in the area, from object index "from", with a little random jitter. */
    private void place(int from, int count, float ax, float ay, float aw, float ah) {
        int[] g = grid(count, os, aw);
        int cols = g[0], rows = g[1];
        float cw = 12 * os + 4, ch = 16 * os + 4;
        for (int i = 0; i < count; i++) {
            int r = i / cols, col = i % cols;
            int inRow = Math.min(cols, count - r * cols);
            ox[from + i] = ax + aw / 2 + (col - (inRow - 1) / 2f) * cw + rnd.nextFloat() * 3 - 1.5f;
            oy[from + i] = ay + ah / 2 + (r - (rows - 1) / 2f) * ch + rnd.nextFloat() * 3 - 1.5f;
        }
    }

    float[] buttonRect(int i) {
        float cx = viewW / 2f;
        if (kind == MORE) return new float[]{i == 0 ? 6 : cx + 3, 34, cx - 9, 132};
        float bw = Math.min(64f, (viewW - 8f - (n - 1) * GAP) / n);
        return new float[]{cx - (n * bw + (n - 1) * GAP) / 2 + i * (bw + GAP), BTN_Y, bw, BTN_H};
    }

    /** Where the hint hand points: the middle of the right button. */
    float[] hintAt() {
        float[] r = buttonRect(correct);
        return new float[]{r[0] + r[2] / 2, r[1] + r[3] / 2};
    }

    /** The equation shown with big digits ("2", "+", "1", "=", "?"), or null when the pictures say it all. */
    String[] equation() {
        switch (kind) {
            case ADD:
                return new String[]{String.valueOf(a), "+", String.valueOf(b), "=", "?"};
            case TAKE:
                return new String[]{String.valueOf(a), "-", String.valueOf(b), "=", "?"};
            case MISSING:
                return new String[]{String.valueOf(a), "+", "?", "=", String.valueOf(sum)};
            default:
                return null;
        }
    }

    /** An empty place waiting for the missing objects. */
    boolean ghost(int i) {
        return kind == MISSING && i >= a;
    }

    /** A bird that flies away in a take away question. */
    boolean flies(int i) {
        return kind == TAKE && i >= no - away;
    }

    /** How many objects the child must count by touch before answering: what is left in the picture. MORE (two cards) needs none. */
    int requiredCount() {
        switch (kind) {
            case COUNT: return a;
            case ADD: return sum;
            case TAKE: return a - away;
            case MISSING: return a;
            default: return 0;
        }
    }

    /** True when object i is in the picture and may be counted now (not an empty place, not a bird that flew away or still sits waiting). */
    boolean countable(int i) {
        if (kind == MORE || i >= no || ghost(i)) return false;
        if (kind == TAKE) return flyT >= 0 && !flies(i);
        return true;
    }

    private boolean[] eligible() {
        boolean[] e = new boolean[MAX_OBJ];
        for (int i = 0; i < MAX_OBJ; i++) e[i] = countable(i);
        return e;
    }

    /** The object the hint hand points at while counting, or -1. */
    int nextToCount() {
        return taps.complete() ? -1 : taps.next(eligible());
    }

    /** The counting is done (or not needed): the answer buttons work. */
    boolean countDone() {
        return taps.complete();
    }

    private int objectAt(float x, float y) {
        int best = -1;
        float bd = Float.MAX_VALUE;
        for (int i = 0; i < no; i++) {
            if (!countable(i)) continue;
            float hx = Math.max(OBJ_HIT, 6 * os + 4), hy = Math.max(OBJ_HIT, 8 * os + 4);
            if (Math.abs(x - ox[i]) > hx || Math.abs(y - oy[i]) > hy) continue;
            float d = (x - ox[i]) * (x - ox[i]) + (y - oy[i]) * (y - oy[i]);
            if (d < bd) {
                bd = d;
                best = i;
            }
        }
        return best;
    }

    private void countObject(int i, boolean byChild) {
        int num = taps.tap(i);
        if (num == 0) return;
        lit[i] = 0.7f;
        litNum[i] = num;
        sound(taps.complete() ? Game.S_COIN : Game.S_BUTTON);
        say("pt", PT[Math.min(10, num)]);
        if (byChild) progressed();
    }

    private static boolean in(float[] r, float x, float y) {
        return x >= r[0] && x <= r[0] + r[2] && y >= r[1] && y <= r[1] + r[3];
    }

    // play

    @Override
    void onDown(float x, float y) {
        if (done()) return;
        if (answered) { // the happy objects pop for fun while the voice says the number
            int o = objectAt(x, y);
            if (o < 0) o = nearestObject(x, y);
            if (o >= 0 && lit[o] <= 0) {
                lit[o] = 0.5f;
                litNum[o] = taps.number[o] > 0 ? taps.number[o] : o + 1;
                sound(Game.S_COIN);
            }
            return;
        }
        for (int i = 0; i < n; i++) {
            if (in(buttonRect(i), x, y)) {
                if (!taps.complete()) { // count first: the objects call for the child's finger
                    nudge = 1.4f;
                    sound(Game.S_BUTTON);
                    if (nudgeSpeak) say("pt", Lines.get("bonus.math.nudge"));
                    nudgeSpeak = false;
                    return;
                }
                choose(i, false);
                return;
            }
        }
        int o = objectAt(x, y);
        if (o >= 0) {
            countObject(o, true);
            return;
        }
        if (kind != MORE && y < BTN_Y) speakQuestion(true); // tap the picture to hear the question again
    }

    private int nearestObject(float x, float y) {
        int best = -1;
        float bd = 24f * 24f;
        for (int i = 0; i < no; i++) {
            if (ghost(i)) continue;
            float d = (x - ox[i]) * (x - ox[i]) + (y - oy[i]) * (y - oy[i]);
            if (d < bd) {
                bd = d;
                best = i;
            }
        }
        return best;
    }

    private void choose(int i, boolean auto) {
        if (answered || done()) return;
        if (i == correct) {
            answered = true;
            celeb = 0;
            roundsDone++;
            planLen = 0;
            planPos = 0;
            later.clear();
            sound(Game.S_FRUIT);
            say("pt", PT[answer]);
            later(0.7f, "en", EN[answer]);
            later(1.4f, "es", ES[answer]);
            if (!auto) progressed();
        } else if (!auto) {
            shake[i] = 0.5f;
            sound(Game.S_BOING);
            if (!counting()) {
                if (kind != MORE) say("pt", PT[opt[i]]);
                startCount();
            }
        }
    }

    /** The voice counts the objects one by one and each one lights up. */
    private void startCount() {
        planLen = 0;
        planPos = 0;
        int num = 0;
        for (int i = 0; i < no; i++) {
            if (kind == MORE && i == a) num = 0;
            if (kind == TAKE && flies(i)) continue;
            planObj[planLen] = i;
            planNum[planLen++] = ++num;
        }
        planTimer = kind == MORE ? 0.3f : 1f;
    }

    boolean counting() {
        return planPos < planLen;
    }

    @Override
    float progress() {
        if (roundsDone >= ROUNDS) return answered && celeb < ADVANCE_AT ? (ROUNDS - 0.5f) / ROUNDS : 1f; // after the celebration, so the voice can finish
        float part = answered ? 0f : 0.5f * taps.fraction(); // counting the objects is half of a round
        return (roundsDone + part) / ROUNDS;
    }

    @Override
    void help() {
        if (answered || done()) return;
        if (!taps.complete()) {
            int o = taps.next(eligible());
            if (o >= 0) countObject(o, false);
            else taps.reset(0); // nothing countable left (the birds are still sitting): do not wait for them
            return;
        }
        if (!glow) {
            glow = true;
            if (!counting()) startCount();
        } else {
            choose(correct, true);
        }
    }

    @Override
    void tick(float dt) {
        roundTime += dt;
        nudge = Math.max(0, nudge - dt);
        if (nudge <= 0) nudgeSpeak = true;
        if (kind == TAKE && roundTime >= FLY_AT) flyT = roundTime - FLY_AT;
        for (int i = 0; i < shake.length; i++) shake[i] = Math.max(0, shake[i] - dt);
        for (int i = 0; i < lit.length; i++) lit[i] = Math.max(0, lit[i] - dt);
        if (counting()) {
            planTimer -= dt;
            if (planTimer <= 0) {
                int o = planObj[planPos];
                lit[o] = 0.7f;
                litNum[o] = planNum[planPos];
                say("pt", PT[planNum[planPos]]);
                planPos++;
                planTimer = 0.75f;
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
            if (celeb >= ADVANCE_AT && roundsDone < ROUNDS) newQuestion();
        }
    }
}
