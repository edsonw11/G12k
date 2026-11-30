package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * When the bonus screens show: never in the middle of a phase, they follow the day. The game opens with ACORDAR before the
 * picker. Every phase ends at the school with one learning screen ("NA ESCOLA!") and lunch. Between phases: "BOA NOITE!",
 * DORMIR, "NO DIA SEGUINTE...", ACORDAR and one morning routine screen (breakfast in phase 2, then the others in turn).
 * After the last phase: dinner and DORMIR. The screens read game.chapterNo, so they get harder phase after phase.
 */
final class BonusFlow {
    static final float CELEBRATION = 1.6f;
    static final int COINS = 5;

    private final Game g;
    boolean on = true; // the journey tests turn them off
    Bonus current;
    int done;
    /** The school and the dinner happen once per phase; the ending is entered again when they finish. */
    boolean schoolDone, dinnerDone;
    /** The screens still to come in this sequence, and what happens when the last one ends. */
    private final List<Integer> next = new ArrayList<>();
    private final List<String> nextCaps = new ArrayList<>();
    private Runnable afterAction;
    /** Kept across replays, so the next game picks other screens. */
    final List<Integer> history = new ArrayList<>();
    /** The two screens of the last morning: the next morning picks others. */
    private final List<Integer> lastMorning = new ArrayList<>();
    private Game.Phase after = Game.Phase.RUN;
    /** Seeded by the clock: every time the app opens the morning is different. */
    Random rnd = new Random(System.nanoTime());

    BonusFlow(Game g) {
        this.g = g;
    }

    void clear() {
        current = null;
        next.clear();
        nextCaps.clear();
        done = 0;
        schoolDone = false;
        dinnerDone = false;
        afterAction = null;
    }

    boolean active() {
        return g.phase == Game.Phase.BONUS && current != null;
    }

    /** The story opening: the boy wakes up, before the picker. False when the bonuses are off. */
    boolean wakeUp(Runnable resume) {
        if (!on) return false;
        sequence(resume, Bonuses.WAKE, null);
        return true;
    }

    /**
     * The evening and the next morning (phases 2 to 5): sleep, wake up, one routine screen. Breakfast in phase 2, then the
     * others in turn (the ones never shown come first, never the one of the last morning).
     */
    boolean night(int chapterNo, Runnable resume) {
        if (!on) return false;
        int kind;
        if (chapterNo <= 2) {
            kind = Bonuses.MEAL;
        } else {
            List<Integer> skip = new ArrayList<>(lastMorning);
            skip.add(Bonuses.MEAL);
            kind = fresh(Bonuses.ROUTINE, skip);
        }
        lastMorning.clear();
        lastMorning.add(kind);
        sequence(resume, Bonuses.SLEEP, "BOA NOITE!", Bonuses.WAKE, "NO DIA SEGUINTE...", kind, null);
        return true;
    }

    /** Arrival at the school: one learning screen, then lunch, then `resume` (the ending). Once per phase. */
    boolean school(Runnable resume) {
        if (!on || schoolDone) return false;
        schoolDone = true;
        sequence(resume, fresh(Bonuses.SCHOOL, new ArrayList<Integer>()), "NA ESCOLA!", Bonuses.LUNCH, null);
        return true;
    }

    /** Dinner at home, the whole family at the table, then the boy goes to sleep, after the last phase is won. Once. */
    boolean dinner(Runnable resume) {
        if (!on || dinnerDone) return false;
        dinnerDone = true;
        sequence(resume, Bonuses.DINNER, null, Bonuses.SLEEP, "BOA NOITE!");
        return true;
    }

    /** What the passage card says: the meals announce their hour, the others use the screen title. */
    static String caption(int kind, Bonus b) {
        switch (kind) {
            case Bonuses.MEAL: return "HORA DO CAFÉ!";
            case Bonuses.LUNCH: return "HORA DO ALMOÇO!";
            case Bonuses.DINNER: return "HORA DO JANTAR!";
            case Bonuses.SLEEP: return "BOA NOITE!";
            default: return b.title();
        }
    }

    /** A single screen from a pool, then back to the given phase. */
    void show(int[] pool, Game.Phase then) {
        after = then;
        sequence(null, pick(pool), null);
    }

    private int pick(int[] pool) {
        return Bonuses.pick(pool, history, rnd);
    }

    /** A kind of the pool that was never shown yet when there is one, else the usual pick; never one of `skip`. */
    private int fresh(int[] pool, List<Integer> skip) {
        List<Integer> unseen = new ArrayList<>(), others = new ArrayList<>();
        for (int k : pool) {
            if (skip.contains(k)) continue;
            (history.contains(k) ? others : unseen).add(k);
        }
        if (!unseen.isEmpty()) return unseen.get(rnd.nextInt(unseen.size()));
        List<Integer> recent = new ArrayList<>(skip);
        for (int i = history.size() - 1; i >= 0 && recent.size() < skip.size() + pool.length / 2; i--) {
            if (Bonuses.in(pool, history.get(i)) && !recent.contains(history.get(i))) recent.add(history.get(i));
        }
        List<Integer> pickFrom = new ArrayList<>();
        for (int k : others) if (!recent.contains(k)) pickFrom.add(k);
        if (pickFrom.isEmpty()) pickFrom = others;
        return pickFrom.get(rnd.nextInt(pickFrom.size()));
    }

    /** Plays screens one after the other: pairs of (kind, card caption; null: the usual card), then `resume`. */
    private void sequence(Runnable resume, Object... kindsAndCaptions) {
        next.clear();
        nextCaps.clear();
        for (int i = 0; i < kindsAndCaptions.length; i += 2) {
            next.add((Integer) kindsAndCaptions[i]);
            nextCaps.add((String) kindsAndCaptions[i + 1]);
        }
        afterAction = resume;
        launchNext();
    }

    private void launchNext() {
        launch(next.remove(0), nextCaps.remove(0));
    }

    private void launch(int kind, String caption) {
        Bonus b = Bonuses.create(kind, g, rnd.nextLong());
        history.add(kind);
        g.transition.start(caption != null ? caption : caption(kind, b), () -> { // the screen changes behind the closed circle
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
        if (!next.isEmpty()) { // the next screen of the same sequence
            current = null;
            launchNext();
            return;
        }
        Runnable resume = afterAction;
        afterAction = null;
        if (resume != null) {
            g.transition.start("", () -> {
                current = null;
                g.phase = after;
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

    /** For the tests: finish the screens of this sequence at once. */
    void skip() {
        g.transition.finishNow();
        while (active()) skipCurrent();
    }

    /** For the tests: finish the screen on show (the next one of the sequence, if any, starts). */
    void skipCurrent() {
        g.transition.finishNow();
        if (active()) end();
        g.transition.finishNow();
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
