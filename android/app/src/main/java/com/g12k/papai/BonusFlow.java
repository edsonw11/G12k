package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * When the bonus screens show: one routine task in the morning, then single screens spread along the way (never two in
 * a row): a puzzle that gives a power in the park, letters or a language screen after the crossing, math or numbers near the end.
 * The screens read game.chapterNo, so they get harder phase after phase.
 */
final class BonusFlow {
    static final float CELEBRATION = 1.6f;
    static final int COINS = 5;

    private final Game g;
    boolean on = true; // the journey tests turn them off
    Bonus current;
    int done;
    boolean middleDone;
    /** Where the stops on foot are, and which screens each one picks from. */
    static final float[] STOPS = {1500f, Game.ROAD_END + 30, 5900f};
    static final int[][] STOP_POOLS = {Bonuses.POWER, Bonuses.READING, Bonuses.COUNTING};
    int stopsDone;
    /** The meals of the journey: lunch once per phase at the school, dinner once after the last phase. */
    boolean lunchDone, dinnerDone;
    /** What happens when the screen ends (the meals resume the ending), instead of going back to a phase. */
    private Runnable afterAction;
    /** Kept across replays, so the next game picks other screens. */
    final List<Integer> history = new ArrayList<>();
    private final List<Integer> next = new ArrayList<>();
    private Game.Phase after = Game.Phase.RUN;
    /** Seeded by the clock: every time the app opens the morning is different. */
    Random rnd = new Random(System.nanoTime());

    BonusFlow(Game g) {
        this.g = g;
    }

    void clear() {
        current = null;
        next.clear();
        middleDone = false;
        stopsDone = 0;
        done = 0;
        lunchDone = false;
        dinnerDone = false;
        afterAction = null;
    }

    boolean active() {
        return g.phase == Game.Phase.BONUS && current != null;
    }

    /** The morning at home: one routine task. Returns false when the bonuses are off. */
    boolean morning() {
        if (!on) return false;
        start(pick(Bonuses.ROUTINE), Game.Phase.RUN);
        return true;
    }

    /** On foot: the next stop shows one screen when the pair reaches it. True when a screen started. */
    boolean checkpoint(float x) {
        if (!on || stopsDone >= STOPS.length || x < STOPS[stopsDone]) return false;
        int[] pool = STOP_POOLS[stopsDone++];
        if (stopsDone == 2) middleDone = true;
        start(pick(pool), Game.Phase.RUN);
        return true;
    }

    /** Lunch at the school, right after arriving: true when it starts (then `resume` runs when it ends). Once per phase. */
    boolean lunch(Runnable resume) {
        if (!on || lunchDone) return false;
        lunchDone = true;
        start(Bonuses.LUNCH, Game.Phase.RUN, resume);
        return true;
    }

    /** Dinner at home, the whole family at the table, after the last phase is won. Once. */
    boolean dinner(Runnable resume) {
        if (!on || dinnerDone) return false;
        dinnerDone = true;
        start(Bonuses.DINNER, Game.Phase.RUN, resume);
        return true;
    }

    /** What the passage card says: the meals announce their hour, the others use the screen title. */
    static String caption(int kind, Bonus b) {
        switch (kind) {
            case Bonuses.MEAL: return "HORA DO CAFÉ!";
            case Bonuses.LUNCH: return "HORA DO ALMOÇO!";
            case Bonuses.DINNER: return "HORA DO JANTAR!";
            default: return b.title();
        }
    }

    /** A single screen from a pool, then back to the given phase. */
    void show(int[] pool, Game.Phase then) {
        start(pick(pool), then);
    }

    private int pick(int[] pool) {
        List<Integer> seen = new ArrayList<>(history);
        seen.addAll(next);
        return Bonuses.pick(pool, seen, rnd);
    }

    private void start(int kind, Game.Phase then) {
        start(kind, then, null);
    }

    private void start(int kind, Game.Phase then, Runnable resume) {
        Bonus b = Bonuses.create(kind, g, rnd.nextLong());
        history.add(kind);
        after = then;
        afterAction = resume;
        g.transition.start(caption(kind, b), () -> { // the screen changes behind the closed circle
            current = b;
            g.phase = Game.Phase.BONUS;
            g.sounds.add(Game.S_UNLOCK);
        });
    }

    void update(float dt) {
        current.update(dt);
        if (current.done() && current.doneTime >= CELEBRATION) end();
    }

    private void end() {
        g.powers.give(current.reward());
        done++;
        g.coins += COINS;
        if (!next.isEmpty()) { // the next screen of the same stop
            current = null;
            start(next.remove(0), after);
            return;
        }
        Runnable resume = afterAction;
        afterAction = null;
        if (resume != null) {
            g.transition.start("", () -> {
                current = null;
                resume.run();
            });
            return;
        }
        g.transition.start("", () -> {
            current = null;
            g.phase = after;
            if (g.phase == Game.Phase.RUN) g.go();
        });
    }

    /** For the tests: finish the screens of this stop at once. */
    void skip() {
        g.transition.finishNow();
        while (active()) {
            end();
            g.transition.finishNow();
        }
    }

    void onDown(float x, float y) {
        if (active()) current.onDown(x, y);
    }

    void onMove(float x, float y) {
        if (active()) current.onMove(x, y);
    }

    void onUp(float x, float y) {
        if (active()) current.onUp(x, y);
    }
}
