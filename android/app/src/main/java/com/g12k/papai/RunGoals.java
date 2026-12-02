package com.g12k.papai;

import com.g12k.papai.progress.CheckpointCodec;
import com.g12k.papai.progress.ProgressStore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * What a run asks of the child besides running: the letters of the word of the phase (one in each stretch of the run),
 * the coin trails that show the way, the checkpoint flags and the numbers for the level clear card. The glue between
 * Game and the small rule classes (LetterSet, TrailPlanner, CheckpointRules, RunTally, LevelResult). No Android classes.
 */
final class RunGoals {
    static final int WORD_COINS = 10;
    static final int RUN_COIN_GOAL = 20, ADVENTURE_COIN_GOAL = 12;
    /** Letters hang at running height: the pair collects them walking, or jumping over the crate below. */
    static final float LETTER_TOP = Game.GROUND - 36;
    /** A letter left this far behind comes back ahead. */
    static final float RECYCLE_BEHIND = 170f, RECYCLE_AHEAD = 230f, MIN_GAP = 44f;

    final Game g;
    final RunTally tally = new RunTally();
    /** The letters of the run being played, or null (an adventure, a bonus, the map). */
    LetterSet letters;
    CheckpointRules checkpoints;
    /** The word of this run was completed (a flash on the HUD strip). */
    float wordTime = 99f;
    /** Letters that could not come back (no room left ahead): the word cannot be completed in this attempt. */
    private final List<Integer> lost = new ArrayList<>();
    private TrailPlanner field;
    private float runEnd;
    private final Map<Integer, int[]> saved = new HashMap<>();
    private ProgressStore store;
    /** Nodes of a chapter looked at when loading saved checkpoints. */
    private static final int MAX_NODES = 16;
    private Drive lastDrive;
    private int lastPhotos;
    private boolean wordCelebrated;

    RunGoals(Game g) {
        this.g = g;
    }

    /** Connects the store: the checkpoints saved by an earlier run of the app are loaded now, new ones are written to it. */
    void attachStore(ProgressStore s) {
        store = s;
        saved.clear();
        if (s == null) return;
        for (int c = 1; c <= Chapter.COUNT; c++) {
            for (int n = 0; n < MAX_NODES; n++) {
                int[] cp = CheckpointCodec.load(s, c, n);
                if (cp != null) saved.put(c * 100 + n, cp);
            }
        }
    }

    /** The checkpoint kept for a node: {reached, lettersMask}, or null. */
    int[] savedFor(int chapter, int node) {
        return saved.get(chapter * 100 + node);
    }

    private int key() {
        return g.chapterNo * 100 + g.nodeAt;
    }

    /** A node starts: counting begins, nothing is planned yet. */
    void beginNode() {
        tally.begin(g.coins);
        letters = null;
        checkpoints = null;
        field = null;
        lost.clear();
        lastDrive = null;
        lastPhotos = 0;
        wordCelebrated = false;
        wordTime = 99f;
    }

    /** Leaving a node with no flag or the node is over. */
    void clear() {
        letters = null;
        checkpoints = null;
        field = null;
        tally.stop();
    }

    /** The node got its flag: the next time it is played, it starts from the beginning. */
    void nodeFinished(int chapter, int node) {
        saved.remove(chapter * 100 + node);
        if (store != null) CheckpointCodec.clear(store, chapter, node);
    }

    /** A new week: every saved checkpoint of every phase is forgotten. */
    void forgetCheckpoints() {
        if (store != null) {
            for (int c = 1; c <= Chapter.COUNT; c++) for (int n = 0; n < MAX_NODES; n++) CheckpointCodec.clear(store, c, n);
        }
        saved.clear();
    }

    /** True when this node shows the level clear card at its end. */
    static boolean hasCard(Node n) {
        return n != null && (n.kind == NodeKind.RUN || n.kind == NodeKind.RUN2 || n.kind == NodeKind.ADVENTURE);
    }

    // ------------------------------------------------------------------ planning

    /**
     * The run starts: plans the checkpoints, the letters and the trails of RUA (the house to the park) or RUA 2 (the park
     * to the garage and on). Returns where the pair starts: the first pad, or the last checkpoint of an earlier try.
     */
    float beginRun(boolean second) {
        float start = second ? Game.BOTTLE_X : Game.START_X;
        float stretchEnd = second ? Game.GARAGE_X - 40 : Game.BOTTLE_X;
        runEnd = second ? Game.STOP_X - 150 : Game.BOTTLE_X;
        int[] s = saved.get(key());
        checkpoints = new CheckpointRules(start, stretchEnd, s == null ? -1 : s[0], s == null ? 0 : s[1]);
        letters = new LetterSet(WordPicker.forChapter(g.chapterNo));
        letters.restore(s == null ? 0 : checkpoints.lettersMask());
        float from = checkpoints.restartX();
        field = TrailPlanner.fromThings(g.things);
        Random r = new Random(g.bonuses.rnd.nextLong());
        List<Integer> todo = new ArrayList<>();
        for (int i = 0; i < letters.size(); i++) if (!letters.got(i)) todo.add(i);
        placeLetters(todo, Math.max(start + 150, from + 120), stretchEnd - 100, r);
        List<float[]> jump = new ArrayList<>();
        for (Thing t : g.things) {
            boolean still = t.kind == Game.BOX || t.kind == Game.PUDDLE || t.kind == Game.HOLE;
            if (still && t.x > from && t.x < runEnd) jump.add(new float[]{t.x + t.w / 2, t.y});
        }
        List<float[]> leads = new ArrayList<>();
        for (int i = 0; i < letters.size(); i++) if (!letters.got(i)) leads.add(new float[]{letters.x[i], LETTER_TOP});
        for (float[] d : field.plan(r.nextLong(), Math.max(start + 60, from + 40), runEnd, jump, leads)) {
            Thing t = new Thing();
            t.kind = Game.COIN;
            t.x = d[0];
            t.y = d[1];
            t.w = 10;
            t.h = 10;
            g.things.add(t);
        }
        if (s != null && checkpoints.reached() >= 0) {
            g.speech.clear();
            g.speech.say(0, Lines.get("run.back_to_the_flag"), 1.4f);
        }
        return from;
    }

    /** Spreads the letters in `todo` over [lo, hi], one in each stretch, on a free spot. */
    private void placeLetters(List<Integer> todo, float lo, float hi, Random r) {
        if (todo.isEmpty()) return;
        float seg = Math.max(1f, (hi - lo) / todo.size());
        for (int k = 0; k < todo.size(); k++) {
            int i = todo.get(k);
            float a = lo + seg * k, b = a + seg - 6;
            float want = a + seg * (0.3f + 0.4f * r.nextFloat());
            float x = field.freeX(want, a, Math.max(a, b), LetterSet.W / 2 + 2, LETTER_TOP, LETTER_TOP + LetterSet.H);
            if (Float.isNaN(x)) x = field.freeX(want, lo, hi, LetterSet.W / 2 + 2, LETTER_TOP, LETTER_TOP + LetterSet.H);
            if (Float.isNaN(x)) x = want;
            letters.place(i, x, LETTER_TOP);
            field.keepAt(x - LetterSet.W / 2, LETTER_TOP, LetterSet.W, LetterSet.H);
        }
    }

    // ------------------------------------------------------------------ per frame

    /** Every frame of the run on foot: collect a letter, bring a missed one back, plant the checkpoint flags. */
    void update(float dt) {
        wordTime += dt;
        if (letters == null) return;
        letters.update(dt);
        // the pick up box of the coins, but deeper below the feet: a letter is caught running through it and also jumping over it
        float ql = g.x - 18, qr = g.x + 21, qt = g.feetY - 44, qb = g.feetY + 62;
        for (int i = 0; i < letters.size(); i++) {
            if (letters.got(i) || lost.contains(i)) continue;
            float lx = letters.x[i] - LetterSet.W / 2;
            if (Game.overlap(ql, qr, qt, qb, lx, lx + LetterSet.W, LETTER_TOP, LETTER_TOP + LetterSet.H)) {
                collect(i);
            } else if (g.x > letters.x[i] + RECYCLE_BEHIND) {
                bringBack(i);
            }
        }
        if (checkpoints != null) {
            int c = checkpoints.update(g.x, letters.mask());
            if (c >= 0) reached(c);
        }
    }

    private void collect(int i) {
        letters.collect(i);
        String l = letters.letter(i);
        g.sounds.add(Game.S_FRUIT);
        g.voice.add(new String[]{"pt", WordPicker.spoken(l)});
        g.fx.text(letters.x[i] - 4, LETTER_TOP - 12, l);
        for (int k = 0; k < 8; k++) g.fx.sparkle(letters.x[i], LETTER_TOP + 7, 70);
        g.meterPop = 0.3f;
        if (letters.complete() && !wordCelebrated) celebrate();
    }

    /** The whole word: confetti, coins, an extra star (see LevelResult) and a key for the secret door. */
    private void celebrate() {
        wordCelebrated = true;
        wordTime = 0;
        WordPicker.Pick p = letters.pick;
        g.coins += WORD_COINS;
        g.coinPop = 0.6f;
        g.flash = 0.35f;
        g.sounds.add(Game.S_HOORAY);
        g.fx.confetti(g.camX(), g.viewW, 60);
        g.fx.text(g.x, g.feetY - 56, p.word + "!");
        g.speech.clear();
        g.speech.say(0, Lines.get("run.word_well_done", "word", p.word), 1.8f);
        g.voice.add(new String[]{"pt", p.word});
        g.voice.add(new String[]{"en", p.en});
        g.voice.add(new String[]{"es", p.es});
        if (g.nodeAt >= 0 && g.secretKeys.setWordComplete(g.chapterNo, g.nodeAt)) g.saveVersion++;
    }

    /** A letter was missed: it comes back ahead on a free spot (the word can always be completed while there is road). */
    private void bringBack(int i) {
        float lo = g.x + RECYCLE_AHEAD, hi = checkpoints == null ? runEnd : checkpoints.end - 100;
        for (int k = 0; k < letters.size() && !Float.isNaN(lo); k++) { // keep a gap from the other letters waiting ahead
            if (k != i && !letters.got(k) && !lost.contains(k) && Math.abs(letters.x[k] - lo) < MIN_GAP && letters.x[k] > g.x) lo = letters.x[k] + MIN_GAP;
        }
        if (lo > hi) {
            lost.add(i);
            return;
        }
        float x = field == null ? lo : field.freeX(lo, lo, hi, LetterSet.W / 2 + 2, LETTER_TOP, LETTER_TOP + LetterSet.H);
        if (Float.isNaN(x)) {
            lost.add(i);
            return;
        }
        letters.place(i, x, LETTER_TOP);
        if (field != null) field.keepAt(x - LetterSet.W / 2, LETTER_TOP, LetterSet.W, LetterSet.H);
    }

    private void reached(int c) {
        saved.put(key(), new int[]{checkpoints.reached(), checkpoints.lettersMask()});
        if (store != null) CheckpointCodec.save(store, g.chapterNo, g.nodeAt, checkpoints.reached(), checkpoints.lettersMask());
        g.sounds.add(Game.S_UNLOCK);
        g.fx.text(checkpoints.at(c) - 20, Game.GROUND - 70, "BANDEIRA!");
        for (int k = 0; k < 10; k++) g.fx.sparkle(checkpoints.at(c), Game.GROUND - 40, 70);
        g.speech.clear();
        g.speech.say(0, c == 0 ?  Lines.get("run.a_flag")  :  Lines.get("run.almost_there"), 1.2f);
    }

    /** Every frame of a node: the coins gained, the hits of the cars and stages, the photos of the safari. */
    void observe() {
        tally.observe(g.coins, g.phase != Game.Phase.RUN);
        Drive d = g.drive;
        if (d != lastDrive) {
            lastDrive = d;
            lastPhotos = 0;
        }
        if (d != null && d.photos > lastPhotos) {
            tally.photos += d.photos - lastPhotos;
            lastPhotos = d.photos;
        }
    }

    // ------------------------------------------------------------------ result

    /** The numbers of the clear card for the node being played. */
    LevelResult result() {
        Node n = g.node();
        boolean run = n != null && n.isRun();
        return new LevelResult(tally.gained, run ? RUN_COIN_GOAL : ADVENTURE_COIN_GOAL,
                letters == null ? 0 : letters.gotCount(), letters == null ? 0 : letters.size(), tally.hits, tally.photos);
    }
}
