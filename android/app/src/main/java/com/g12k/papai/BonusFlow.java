package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Plays the bonus screens of the map nodes (see MapState): ACORDAR, the morning routine (breakfast in phase 2, then the
 * others in turn, never the one of the last morning), one learning screen at the school, lunch, and the night (DORMIR;
 * dinner first after the last phase). A screen only ever starts from its node: Game checks it (Game.guardScreen).
 * The screens read game.chapterNo, so they get harder phase after phase.
 */
final class BonusFlow {
    static final float CELEBRATION = 1.6f;
    static final int COINS = 5;

    private final Game g;
    boolean on = true; // the journey tests turn them off
    Bonus current;
    int done;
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
        afterAction = null;
    }

    boolean active() {
        return g.phase == Game.Phase.BONUS && current != null;
    }

    /** ACORDAR: the boy wakes up (the flow.wake.next_day card from phase 2 on). False when the bonuses are off. */
    boolean wake(int chapterNo, Runnable resume) {
        if (!on) return false;
        sequence(resume, Bonuses.WAKE, chapterNo > 1 ? Lines.get("flow.wake.next_day") : null);
        return true;
    }

    /** The morning routine screen: breakfast in phase 2, then the others in turn (the ones never shown first, never the one of the last morning). */
    boolean morning(int chapterNo, Runnable resume) {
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
        sequence(resume, kind, null);
        return true;
    }

    /** One learning screen at the school (letters, English, Spanish, math, numbers, memory, car puzzle). */
    boolean lesson(Runnable resume) {
        if (!on) return false;
        sequence(resume, fresh(Bonuses.SCHOOL, new ArrayList<Integer>()), Lines.get("flow.school.title"));
        return true;
    }

    /** A secret door of the map: one random screen of the POP and learning pool (never one of the day cycle screens). */
    boolean secret(Runnable resume) {
        if (!on) return false;
        sequence(resume, fresh(Bonuses.SECRET, new ArrayList<Integer>()), Lines.get("flow.secret.title"));
        return true;
    }

    /** Lunch at the school. */
    boolean lunch(Runnable resume) {
        if (!on) return false;
        sequence(resume, Bonuses.LUNCH, null);
        return true;
    }

    /** The night: DORMIR ("BOA NOITE!"); after the last phase dinner with the family first. */
    boolean night(boolean last, Runnable resume) {
        if (!on) return false;
        if (last) sequence(resume, Bonuses.DINNER, null, Bonuses.SLEEP, Lines.get("flow.night.title"));
        else sequence(resume, Bonuses.SLEEP, Lines.get("flow.night.title"));
        return true;
    }

    /** What the passage card says: the meals announce their hour, the others use the screen title. */
    static String caption(int kind, Bonus b) {
        switch (kind) {
            case Bonuses.MEAL: return Lines.get("flow.meal.breakfast");
            case Bonuses.LUNCH: return Lines.get("flow.meal.lunch");
            case Bonuses.DINNER: return Lines.get("flow.meal.dinner");
            case Bonuses.SLEEP: return Lines.get("flow.night.title");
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
        g.guardScreen(false, kind);
        Bonus b = Bonuses.create(kind, g, rnd.nextLong());
        history.add(kind);
        g.transition.start(caption != null ? caption : caption(kind, b), () -> { // the screen changes behind the closed circle
            current = b;
            g.mode = Game.Mode.PLAY;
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
