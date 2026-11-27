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
        current = Bonuses.create(kind, g, rnd.nextLong());
        history.add(kind);
        after = then;
        g.phase = Game.Phase.BONUS;
        g.flash = 0.4f;
        g.sounds.add(Game.S_UNLOCK);
    }

    void update(float dt) {
        current.update(dt);
        if (current.done() && current.doneTime >= CELEBRATION) end();
    }

    private void end() {
        g.powers.give(current.reward());
        done++;
        g.coins += COINS;
        current = null;
        if (!next.isEmpty()) { // the next screen of the same stop
            start(next.remove(0), after);
            return;
        }
        g.phase = after;
        g.flash = 0.4f;
        if (g.phase == Game.Phase.RUN) g.go();
    }

    /** For the tests: finish the screens of this stop at once. */
    void skip() {
        while (active()) end();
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
