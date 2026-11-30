package com.g12k.papai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Letters and letter sounds for a child who is learning to read: 3 rounds per screen in Portuguese, English or Spanish
 * (a random language each round). The voice says the letter and its sound ("A. A IS FOR APPLE"). A round is one of:
 * LETTER (a big letter, tap the picture that starts with it), PICTURE (a picture, tap the letter it starts with) or
 * SYLLABLE (a picture, tap its first syllable). The level (1 to 5) comes from the chapter: 1 vowels, 2 common consonants,
 * 3 all letters, 4 and 5 also the first syllable.
 * After a right answer the child traces the big letter with a finger (dots that light up); a child who does not trace is let
 * go after TRACE_MAX seconds, the answer already counted. Then ADVANCE_AT seconds of cheering and the next round.
 * The screen ends only when the child really answers: help() only shows a hint, it never answers.
 * Rules only, no Android classes. The drawing lives in LettersBonusView.
 */
final class LettersBonus extends Bonus {
    static final int ROUNDS = 3, N = 3;
    static final int LETTER = 0, PICTURE = 1, SYLLABLE = 2;
    static final String[] LANGS = {"pt", "en", "es"};
    static final String VOWELS = "AEIOU", CONSONANTS = "BCDFGLMNPSTV", ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    static final float ADVANCE_AT = 1.5f, TRACE_MAX = 8f, TRACE_CELL = 9f, CARD_Y = 84, CARD_H = 84, BTN_Y = 122, BTN_H = 48, GAP = 6;

    /** A picture and its word. */
    static final class Item {
        final String pic, text;

        Item(String pic, String text) {
            this.pic = pic;
            this.text = text;
        }

        char letter() {
            return norm(text.charAt(0));
        }

        /** The first syllable (consonant + plain vowel) or null when the word does not start that way. */
        String syllable() {
            if (text.length() < 2) return null;
            char a = norm(text.charAt(0)), v = text.charAt(1);
            if (VOWELS.indexOf(a) >= 0 || VOWELS.indexOf(v) < 0 || ALPHABET.indexOf(a) < 0) return null;
            return "" + a + v;
        }
    }

    private static final Map<String, List<Item>> BANK = new HashMap<>();

    static {
        for (String l : LANGS) BANK.put(l, new ArrayList<>());
        for (Words.Word w : Words.nouns()) {
            BANK.get("pt").add(new Item(w.pic, w.pt));
            BANK.get("en").add(new Item(w.pic, w.en));
            BANK.get("es").add(new Item(w.pic, w.es));
        }
        // pictures the view draws itself, so every vowel has a word in every language
        extra("x_star", "ESTRELA", "STAR", "ESTRELLA");
        extra("x_grapes", "UVA", "GRAPES", "UVA");
        extra("x_egg", "OVO", "EGG", "HUEVO");
        extra("x_igloo", "IGLU", "IGLOO", "IGLÚ");
        extra("x_umbrella", "SOMBRINHA", "UMBRELLA", "PARAGUAS");
        extra("x_icecream", "SORVETE", "ICE CREAM", "HELADO");
    }

    private static void extra(String pic, String pt, String en, String es) {
        BANK.get("pt").add(new Item(pic, pt));
        BANK.get("en").add(new Item(pic, en));
        BANK.get("es").add(new Item(pic, es));
    }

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
    int roundsDone, kind = LETTER, lastKind = -1;
    String lang = "pt", lastLang = "";
    String letter = "A";
    Item target;
    String syllable;
    final String[] optText = new String[N];
    final String[] optPic = new String[N];   // null when the option is a letter or a syllable
    int correct;
    final float[] shake = new float[N];
    boolean answered, glow;
    float celeb, lastSpoke = -99;
    /** The letter to trace after a right answer, and the seconds spent tracing and since the tracing ended. */
    LetterTrace trace;
    float traceT, afterTrace;
    boolean traceEnded;
    private float lastX, lastY;
    private boolean stroking;
    private final Set<String> used = new HashSet<>();
    private final List<Later> later = new ArrayList<>();

    LettersBonus(Game game, long seed) {
        super(game, seed);
        level = Math.max(1, Math.min(5, game.chapterNo));
        newRound();
    }

    @Override
    String title() {
        return Lines.get("bonus.letters.title");
    }

    // the word bank

    static List<Item> bank(String lang) {
        return Collections.unmodifiableList(BANK.get(lang));
    }

    /** The first letter without accent: Á is A, Ç is C, Ñ is N. */
    static char norm(char ch) {
        switch (ch) {
            case 'Á': case 'À': case 'Â': case 'Ã': return 'A';
            case 'É': case 'Ê': return 'E';
            case 'Í': return 'I';
            case 'Ó': case 'Ô': case 'Õ': return 'O';
            case 'Ú': return 'U';
            case 'Ç': return 'C';
            case 'Ñ': return 'N';
            default: return ch;
        }
    }

    /** The letters a level may ask for. */
    static String pool(int level) {
        return level == 1 ? VOWELS : level == 2 ? CONSONANTS : ALPHABET;
    }

    private static List<Item> itemsOf(String lang, char letter, boolean needSyllable) {
        List<Item> out = new ArrayList<>();
        for (Item it : BANK.get(lang)) if (it.letter() == letter && (!needSyllable || it.syllable() != null)) out.add(it);
        return out;
    }

    /** The letters of the level's pool that have at least one word in the language. */
    static List<Character> available(String lang, int level) {
        List<Character> out = new ArrayList<>();
        String p = pool(level);
        for (int i = 0; i < p.length(); i++) if (!itemsOf(lang, p.charAt(i), false).isEmpty()) out.add(p.charAt(i));
        return out;
    }

    // rounds

    /** Starts a fresh round for the current level. */
    void newRound() {
        answered = false;
        glow = false;
        celeb = 0;
        trace = null;
        traceT = 0;
        afterTrace = 0;
        traceEnded = false;
        stroking = false;
        later.clear();
        java.util.Arrays.fill(shake, 0);
        do {
            lang = LANGS[rnd.nextInt(LANGS.length)];
        } while (lang.equals(lastLang));
        lastLang = lang;
        kind = pickKind();
        lastKind = kind;
        List<Character> av = available(lang, level);
        List<Character> pickFrom = new ArrayList<>();
        for (char ch : av) {
            if (!itemsOf(lang, ch, kind == SYLLABLE).isEmpty() && !used.contains("" + ch)) pickFrom.add(ch);
        }
        if (pickFrom.isEmpty()) {
            for (char ch : av) if (!itemsOf(lang, ch, kind == SYLLABLE).isEmpty()) pickFrom.add(ch);
        }
        char ch = pickFrom.get(rnd.nextInt(pickFrom.size()));
        used.add("" + ch);
        letter = "" + ch;
        List<Item> cands = itemsOf(lang, ch, kind == SYLLABLE);
        target = cands.get(rnd.nextInt(cands.size()));
        syllable = target.syllable();
        correct = rnd.nextInt(N);
        List<Character> others = new ArrayList<>(av);
        others.remove(Character.valueOf(ch));
        Collections.shuffle(others, rnd);
        java.util.Arrays.fill(optPic, null);
        if (kind == SYLLABLE) {
            String[] d = syllableDistractors();
            int k = 0;
            for (int i = 0; i < N; i++) optText[i] = i == correct ? syllable : d[k++];
        } else {
            int k = 0;
            for (int i = 0; i < N; i++) {
                if (kind == LETTER) {
                    Item it = i == correct ? target : pickItem(others.get(k++));
                    optText[i] = it.text;
                    optPic[i] = it.pic;
                } else {
                    optText[i] = i == correct ? letter : "" + others.get(k++);
                }
            }
        }
        later(0.4f, null, null);
    }

    private Item pickItem(char ch) {
        List<Item> l = itemsOf(lang, ch, false);
        return l.get(rnd.nextInt(l.size()));
    }

    private int pickKind() {
        if (roundsDone == 0 && level <= 3) return level == 1 ? LETTER : (rnd.nextBoolean() ? LETTER : PICTURE);
        int r = rnd.nextInt(100);
        int syl = "en".equals(lang) ? 0 : level == 4 ? 30 : level == 5 ? 50 : 0;
        if (r < syl) return SYLLABLE;
        int pic = level == 1 ? 30 : level <= 3 ? 40 : 30;
        return rnd.nextInt(100) < pic ? PICTURE : LETTER;
    }

    private String[] syllableDistractors() {
        char cons = syllable.charAt(0), vow = syllable.charAt(1);
        List<Character> cs = new ArrayList<>(), vs = new ArrayList<>();
        for (char x : CONSONANTS.toCharArray()) if (x != cons) cs.add(x);
        for (char x : VOWELS.toCharArray()) if (x != vow) vs.add(x);
        Collections.shuffle(cs, rnd);
        Collections.shuffle(vs, rnd);
        if (level >= 5) {
            // one with the same consonant, one with the same vowel
            return new String[]{"" + cons + vs.get(0), "" + cs.get(0) + vow};
        }
        return new String[]{"" + cs.get(0) + vs.get(0), "" + cs.get(1) + vs.get(1)};
    }

    // what the voice says

    /** The sound of the round in its language: "A. A IS FOR APPLE" or the question about the picture. */
    String phrase() {
        String w = target.text;
        if (kind == LETTER) {
            String link = "en".equals(lang) ? " IS FOR " : " DE ";
            return letter + ". " + letter + link + w;
        }
        if (kind == SYLLABLE) return w + ". " + ("es".equals(lang) ? "COMO EMPIEZA?" : "COMO COMEÇA?");
        String q = "en".equals(lang) ? "WHAT LETTER DOES IT START WITH?" : "es".equals(lang) ? "CON QUE LETRA EMPIEZA?" : "COM QUE LETRA COMEÇA?";
        return w + ". " + q;
    }

    private void speak() {
        lastSpoke = time;
        say(lang, phrase());
    }

    private void later(float t, String l, String text) {
        later.add(new Later(t, l, text));
    }

    // layout, virtual pixels

    /** The card or button of option i. */
    float[] rect(int i) {
        float cx = viewW / 2f;
        boolean cards = kind == LETTER;
        float w = Math.min(cards ? 76f : 64f, (viewW - 8f - (N - 1) * GAP) / N);
        float x = cx - (N * w + (N - 1) * GAP) / 2 + i * (w + GAP);
        return cards ? new float[]{x, CARD_Y, w, CARD_H} : new float[]{x, BTN_Y, w, BTN_H};
    }

    /** The speaker button that repeats the sound (only on LETTER rounds). */
    float[] speakerRect() {
        return new float[]{8, 30, 26, 24};
    }

    /** The big letter, also a button that repeats the sound. */
    float[] letterRect() {
        return new float[]{viewW / 2f - 28, 28, 56, 50};
    }

    /** Where the hint hand points: the middle of the right option. */
    float[] hintAt() {
        float[] r = rect(correct);
        return new float[]{r[0] + r[2] / 2, r[1] + r[3] / 2};
    }

    private static boolean in(float[] r, float x, float y) {
        return x >= r[0] && x <= r[0] + r[2] && y >= r[1] && y <= r[1] + r[3];
    }

    // play

    /** The big dotted letter the child traces: centered, below the title bar. */
    private LetterTrace makeTrace() {
        char ch = LetterShapes.has(letter.charAt(0)) ? letter.charAt(0) : 'A';
        float left = viewW / 2f - LetterShapes.W * TRACE_CELL / 2f;
        return new LetterTrace(ch, left, 40, TRACE_CELL);
    }

    boolean tracing() {
        return answered && trace != null && !traceEnded;
    }

    @Override
    void onMove(float x, float y) {
        if (!tracing() || !stroking) return;
        if (trace.stroke(lastX, lastY, x, y) > 0) onTraceProgress();
        lastX = x;
        lastY = y;
    }

    @Override
    void onUp(float x, float y) {
        stroking = false;
    }

    private void onTraceProgress() {
        sound(Game.S_BUTTON);
        progressed();
        if (trace.complete()) endTrace(true);
    }

    private void endTrace(boolean traced) {
        if (traceEnded) return;
        traceEnded = true;
        afterTrace = 0;
        if (traced) {
            trace.lightAll();
            sound(Game.S_COIN);
            say(lang, letter);
        }
    }

    @Override
    void onDown(float x, float y) {
        if (done()) return;
        if (tracing()) {
            stroking = true;
            lastX = x;
            lastY = y;
            if (trace.touch(x, y) > 0) onTraceProgress();
            return;
        }
        if (answered) return;
        for (int i = 0; i < N; i++) {
            if (in(rect(i), x, y)) {
                choose(i);
                return;
            }
        }
        boolean repeat = kind == LETTER ? in(letterRect(), x, y) || in(speakerRect(), x, y) : y < BTN_Y;
        if (repeat) speak();
    }

    private void choose(int i) {
        if (i == correct) {
            answered = true;
            celeb = 0;
            roundsDone++;
            later.clear();
            sound(Game.S_FRUIT);
            say(lang, target.text);
            trace = makeTrace();
            traceT = 0;
            progressed();
        } else {
            shake[i] = 0.5f;
            sound(Game.S_BOING);
            if (kind == LETTER) speak();
            else say(lang, target.text);
        }
    }

    @Override
    float progress() {
        if (!answered) return roundsDone / (float) ROUNDS;
        // the answer is half of the round, the tracing the other half; the last round ends after its cheer, so the voice can finish
        float p = (roundsDone - 0.5f + 0.5f * (trace == null || traceEnded ? 1f : trace.fraction())) / ROUNDS;
        if (roundsDone == ROUNDS) return traceEnded && afterTrace >= ADVANCE_AT ? 1f : Math.min(p, (ROUNDS - 0.001f) / ROUNDS);
        return p;
    }

    /** Only a hint: the right answer glows and the sound is said again. It never answers for the child. */
    @Override
    void help() {
        if (done()) return;
        if (answered) return; // tracing is for the child's finger; the screen lets him go on after TRACE_MAX
        glow = true;
        if (time - lastSpoke >= 6f) speak();
    }

    @Override
    void tick(float dt) {
        for (int i = 0; i < shake.length; i++) shake[i] = Math.max(0, shake[i] - dt);
        for (int i = later.size() - 1; i >= 0; i--) {
            Later l = later.get(i);
            l.t -= dt;
            if (l.t <= 0) {
                later.remove(i);
                if (l.lang == null) speak();
                else say(l.lang, l.text);
            }
        }
        if (answered) {
            celeb += dt;
            if (!traceEnded) {
                traceT += dt;
                if (traceT >= TRACE_MAX) endTrace(false); // not traced: the answer was right, so let him go on
            } else {
                afterTrace += dt;
                if (afterTrace >= ADVANCE_AT && roundsDone < ROUNDS) newRound();
            }
        }
    }
}
