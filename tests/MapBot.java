package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/** A child on the map: holds the walk on arrow to the next pad, lets go, taps ENTRAR, then plays the node (well or idle). */
final class MapBot {
    static final float DT = 1f / 60f;

    /** The stages and bonus screens seen while playing, in order. */
    final List<Integer> stages = new ArrayList<>();
    final List<Integer> bonusKinds = new ArrayList<>();
    final List<String> captions = new ArrayList<>();
    boolean smart, skipBonuses;
    /** An idle child still answers the learning screens (they never answer by themselves, on purpose). */
    boolean answersLearning = true;
    float seconds;
    /** Set by the caller of playChapter: the chapter ended on the END card. */
    boolean finished;

    MapBot(boolean smart, boolean skipBonuses) {
        this.smart = smart;
        this.skipBonuses = skipBonuses;
    }

    static float[] mid(float[] r) {
        return new float[]{r[0] + r[2] / 2, r[1] + r[3] / 2};
    }

    /** From the title: a tap, the picker card, the map. */
    static Game toMap(int who) {
        Game g = new Game();
        g.onDown(100, 100);
        for (int i = 0; i < 30; i++) g.update(DT);
        float[] r = g.pickRect(who);
        g.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
        return g;
    }

    /** Waits for the flag raise, holds the walk on arrow until the marker is on pad i, lets go. False when it never gets there. */
    static boolean walkTo(Game g, int i) {
        for (int k = 0; k < 60 * 6 && g.mode == Game.Mode.MAP && (g.map.celebrating() || g.transition.active()); k++) g.update(DT);
        if (g.mode != Game.Mode.MAP) return false;
        MapWalker wk = g.map.walker;
        if (wk.pad() == i) return true;
        float[] r = mid(i > wk.pos ? g.mapLayout().forwardRect() : g.mapLayout().backRect());
        g.onDown(r[0], r[1]);
        for (int k = 0; k < 60 * 30 && Math.abs(wk.pos - i) > 1e-4f; k++) g.update(DT);
        g.onUp(r[0], r[1]);
        return wk.pad() == i;
    }

    /** Walks to the next node and taps ENTRAR. */
    static boolean enter(Game g, int i) {
        if (!walkTo(g, i) || g.map.enterable() != i) return false;
        float[] e = mid(g.mapLayout().enterRect());
        g.onDown(e[0], e[1]);
        g.onUp(e[0], e[1]);
        return g.nodeAt == i;
    }

    /** Plays the node being played to its end (back on the map). False when it takes longer than maxSeconds. */
    boolean play(Game g, float maxSeconds) {
        Bonus lastBonus = null;
        Stage lastStage = null;
        String lastCaption = null;
        for (float t = 0; t < maxSeconds; t += DT) {
            if (g.nodeAt < 0 && g.mode != Game.Mode.PLAY) return true;
            if (g.transition.active() && !g.transition.caption.equals(lastCaption)) {
                lastCaption = g.transition.caption;
                if (!lastCaption.isEmpty()) captions.add(lastCaption);
            }
            if (g.bonuses.current != null && g.bonuses.current != lastBonus) {
                lastBonus = g.bonuses.current;
                bonusKinds.add(g.bonuses.history.get(g.bonuses.history.size() - 1));
            }
            if (g.stage != null && g.stage != lastStage) {
                lastStage = g.stage;
                stages.add(kindOf(g.stage));
            }
            if (g.mode == Game.Mode.PLAY && g.phase == Game.Phase.DRIVE) {
                if (smart) GameTest.steer(g);
            } else if (g.mode == Game.Mode.PLAY && g.phase == Game.Phase.RUN && smart && GameTest.shouldJump(g)) {
                g.onDown(150, 100);
            } else if (g.mode == Game.Mode.PLAY && g.phase == Game.Phase.BONUS && g.bonuses.current != null && !g.transition.active()
                    && (skipBonuses || answersLearning && Bonuses.in(Bonuses.SCHOOL, bonusKinds.isEmpty() ? -1 : bonusKinds.get(bonusKinds.size() - 1)))) {
                g.bonuses.skipCurrent();
            } else if (g.mode == Game.Mode.PLAY) {
                g.onUp();
            }
            g.update(DT);
            seconds += DT;
        }
        return g.nodeAt < 0 && g.mode != Game.Mode.PLAY;
    }

    /** Plays every node of the map in order. False when one could not be entered or finished. */
    boolean playChapter(Game g, float maxSecondsPerNode) {
        while (g.mode == Game.Mode.MAP && g.map.next() >= 0) {
            int i = g.map.next();
            if (!enter(g, i) || !play(g, maxSecondsPerNode)) return false;
        }
        for (int k = 0; k < 60 * 6 && g.mode == Game.Mode.MAP; k++) g.update(DT); // the last flag goes up, then the card
        return g.mode == Game.Mode.END || weekEnded(g);
    }

    /** The last phase ends with the finale: the week is over when its question sent the game back to the title or to a new first map. */
    private boolean weekEnded(Game g) {
        return stages.contains(Stages.FINALE) && (g.mode == Game.Mode.TITLE || g.mode == Game.Mode.MAP && g.chapterNo == 1);
    }

    static int kindOf(Stage s) {
        for (int k = 0; k < 40; k++) {
            Stage probe = Stages.create(k, BonusKit.game(320), 1);
            if (probe != null && probe.getClass() == s.getClass() && probe.title().equals(s.title())) return k;
        }
        return -1;
    }
}
