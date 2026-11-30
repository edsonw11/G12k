package com.g12k.papai;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * English or Spanish words for a child who cannot read: five rounds picked at random from five kinds (listen and tap,
 * learn then find, colors, count, phrases). The voice says the word, the child taps the picture. Wrong taps never punish.
 * Rules only, no Android classes. The drawing lives in LanguageBonusView and WordArt.
 */
final class LanguageBonus extends Bonus {
    static final int ROUNDS = 5;
    static final int LISTEN = 0, LEARN = 1, COLOR = 2, COUNT = 3, PHRASE = 4, TYPES = 5;
    static final int P_LEARN = 0, P_ASK = 1;
    static final float ART_Y = 112, CARD_Y = 78, CARD_H = 88;
    static final float INTRO_DELAY = 0.4f;

    private static final class Later {
        float t;
        final String lang, text;

        Later(float t, String lang, String text) {
            this.t = t;
            this.lang = lang;
            this.text = text;
        }
    }

    final String lang;
    final int[] types = new int[ROUNDS];
    private final Set<String> used = new HashSet<>();
    private final List<Later> later = new ArrayList<>();
    int roundsDone, type, phase, n, correct;
    Words.Word target;
    final Words.Word[] opt = new Words.Word[4];
    final float[] shake = new float[4];
    boolean answered;
    float celeb, roundTime, advanceAt;

    LanguageBonus(Game game, long seed, String lang) {
        super(game, seed);
        this.lang = lang;
        pickTypes();
        startRound();
    }

    @Override
    String title() {
        return Lines.get("en".equals(lang) ? "bonus.language.en_title" : "bonus.language.es_title");
    }

    /** Random kinds of round: never the same twice in a row and at most two of each. */
    private void pickTypes() {
        while (true) {
            int[] count = new int[TYPES];
            boolean ok = true;
            for (int i = 0; i < ROUNDS; i++) {
                types[i] = rnd.nextInt(TYPES);
                if (i > 0 && types[i] == types[i - 1]) ok = false;
                if (++count[types[i]] > 2) ok = false;
            }
            if (ok) return;
        }
    }

    private Words.Word pick(List<Words.Word> pool) {
        List<Words.Word> free = new ArrayList<>();
        for (Words.Word w : pool) if (!used.contains(w.id)) free.add(w);
        Words.Word w = free.get(rnd.nextInt(free.size()));
        used.add(w.id);
        return w;
    }

    private void later(float t, String l, String text) {
        later.add(new Later(t, l, text));
    }

    private void startRound() {
        type = types[roundsDone];
        answered = false;
        celeb = 0;
        roundTime = 0;
        Arrays.fill(shake, 0);
        Arrays.fill(opt, null);
        later.clear();
        advanceAt = (type == PHRASE ? 1.9f : 1.2f) + 1.3f;
        switch (type) {
            case LEARN:
                phase = P_LEARN;
                n = 0;
                target = pick(Words.nouns());
                later(INTRO_DELAY, lang, target.in(lang));
                later(INTRO_DELAY + 2f, lang, target.in(lang));
                return;
            case COLOR:
                target = pick(Words.colors());
                buildOptions(Words.colors(), 3 + rnd.nextInt(2));
                break;
            case COUNT:
                target = pick(Words.numbers());
                buildOptions(Words.numbers(), 3 + rnd.nextInt(2));
                break;
            case PHRASE:
                target = pick(Words.phrases());
                buildOptions(Words.phrases(), 2);
                break;
            default:
                target = pick(Words.nouns());
                buildOptions(Words.nouns(), 2 + rnd.nextInt(3));
        }
        phase = P_ASK;
        later(INTRO_DELAY, lang, target.in(lang));
    }

    private void buildOptions(List<Words.Word> pool, int count) {
        List<Words.Word> others = new ArrayList<>(pool);
        others.remove(target);
        Collections.shuffle(others, rnd);
        n = count;
        correct = rnd.nextInt(n);
        int next = 0;
        for (int i = 0; i < n; i++) opt[i] = i == correct ? target : others.get(next++);
    }

    /** After the learn screen: the same word must be found among other pictures. */
    private void enterAsk() {
        phase = P_ASK;
        buildOptions(Words.nouns(), 2 + rnd.nextInt(3));
        later.clear();
        later(0.3f, lang, target.in(lang));
        sound(Game.S_BUTTON);
    }

    // layout, virtual pixels

    float cellW() {
        return Math.min(type == PHRASE ? 112f : 70f, (viewW - 8f) / Math.max(1, n));
    }

    float cellCx(int i) {
        return viewW / 2f + (i - (n - 1) / 2f) * cellW();
    }

    float[] cellRect(int i) {
        float w = cellW();
        return new float[]{cellCx(i) - w / 2, CARD_Y, w, CARD_H};
    }

    float[] speakerRect() {
        return new float[]{viewW / 2f - 20, 29, 40, 30};
    }

    float[] learnPicRect() {
        return new float[]{viewW / 2f - 50, 40, 100, 100};
    }

    float[] continueRect() {
        return new float[]{viewW - 52, 70, 44, 44};
    }

    /** Everything the child can touch right now: x, y, w, h. */
    List<float[]> targets() {
        List<float[]> out = new ArrayList<>();
        if (phase == P_LEARN) {
            out.add(learnPicRect());
            out.add(continueRect());
            return out;
        }
        out.add(speakerRect());
        for (int i = 0; i < n; i++) out.add(cellRect(i));
        return out;
    }

    /** Where the hint hand points. */
    float[] hintAt() {
        if (phase == P_LEARN) {
            float[] r = continueRect();
            return new float[]{r[0] + r[2] / 2, r[1] + r[3] / 2};
        }
        return new float[]{cellCx(correct), ART_Y + 12};
    }

    private static boolean in(float[] r, float x, float y) {
        return x >= r[0] && x <= r[0] + r[2] && y >= r[1] && y <= r[1] + r[3];
    }

    @Override
    void onDown(float x, float y) {
        if (done() || answered) return;
        if (phase == P_LEARN) {
            if (in(continueRect(), x, y)) {
                enterAsk();
                progressed();
            } else if (in(learnPicRect(), x, y)) {
                say(lang, target.in(lang));
                progressed();
            }
            return;
        }
        if (in(speakerRect(), x, y)) {
            say(lang, target.in(lang));
            return;
        }
        for (int i = 0; i < n; i++) {
            if (in(cellRect(i), x, y)) {
                choose(i, false);
                return;
            }
        }
    }

    private void choose(int i, boolean auto) {
        if (i == correct) {
            answered = true;
            celeb = 0;
            roundsDone++;
            sound(Game.S_COIN);
            say(lang, target.in(lang));
            later(type == PHRASE ? 1.9f : 1.2f, "pt", target.pt);
            if (!auto) progressed();
        } else {
            shake[i] = 0.5f;
            sound(Game.S_BOING);
            say(lang, target.in(lang));
        }
    }

    @Override
    float progress() {
        int d = roundsDone;
        // the last round counts only after its celebration, so the voice can finish
        if (answered && roundsDone == ROUNDS && celeb < advanceAt) d--;
        return d / (float) ROUNDS;
    }

    @Override
    void help() {
        if (answered || done()) return;
        if (phase == P_LEARN) enterAsk();
        else choose(correct, true);
    }

    @Override
    void tick(float dt) {
        roundTime += dt;
        for (int i = 0; i < shake.length; i++) shake[i] = Math.max(0, shake[i] - dt);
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
            if (celeb >= advanceAt && roundsDone < ROUNDS) startRound();
        }
    }
}
