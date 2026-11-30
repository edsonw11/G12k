package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * A run with everything on: the letters of the word, the coin trails, the checkpoint flags and the level clear card.
 * An idle child still finishes every run; a child who plays collects the word, gets the key and four stars.
 */
public final class RunGoalsTest {
    static final float DT = 1f / 60f;

    /** What happened while a node was played. */
    static final class Log {
        boolean sawCard, finished;
        LevelResult card;
        float cardSeconds, seconds;
        int maxFlag = -1, maxLetters;
        int coinsStart;
    }

    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        idleChildFinishesRuaWithEverythingOn(k);
        childWhoPlaysGetsTheWordAndTheKey(k);
        restartContinuesFromTheLastFlag(k);
        theCardIsSkippableAndAdventuresHaveOne(k);
        run2HasItsOwnLettersAndFlags(k);
        lettersNeverSitOnObstacles(k);
        idleChildInEveryPhase(k);
        k.finish("RunGoalsTest");
    }

    static Game atNode(int chapter, int who, NodeKind kind) {
        Game g = MapBot.toMap(who);
        g.strict = true;
        g.bonuses.on = false;
        g.stagesOn = false;
        int node = Chapter.of(chapter).indexOf(kind);
        g.flags[chapter] = (1 << node) - 1;
        g.devOpenMap(chapter);
        if (!MapBot.enter(g, node)) return null;
        if (kind != NodeKind.ADVENTURE && kind != NodeKind.WAKE) { // those two end at once (stages and bonuses are off): the test plays them from the start
            for (int i = 0; i < 60 * 6 && (g.transition.active() || g.introTime < Game.INTRO_TIME); i++) g.update(DT);
        }
        return g;
    }

    /** Plays the node being played to its end, watching the run goals; smart jumps when an obstacle is near, otherwise nothing. */
    static Log play(Game g, boolean smart, boolean tapCard) {
        Log l = new Log();
        l.coinsStart = g.coins;
        for (float t = 0; t < 400 && g.nodeAt >= 0; t += DT) {
            if (g.mode == Game.Mode.PLAY && g.phase == Game.Phase.RUN && smart && GameTest.shouldJump(g)) g.onDown(150, 100);
            else if (g.mode == Game.Mode.PLAY && g.phase != Game.Phase.CLEAR) g.onUp();
            if (g.mode == Game.Mode.PLAY && g.phase == Game.Phase.CLEAR && g.clearCard != null) {
                if (!l.sawCard) l.card = g.clearCard.result;
                l.sawCard = true;
                l.cardSeconds += DT;
                if (tapCard && g.clearCard.time > 1.5f) g.onDown(100, 100);
            }
            g.update(DT);
            l.seconds += DT;
            if (g.goals.checkpoints != null) l.maxFlag = Math.max(l.maxFlag, g.goals.checkpoints.reached());
            if (g.goals.letters != null) l.maxLetters = Math.max(l.maxLetters, g.goals.letters.gotCount());
        }
        l.finished = g.nodeAt < 0 && g.mode != Game.Mode.PLAY;
        return l;
    }

    static int coinThings(Game g) {
        int n = 0;
        for (Thing t : g.things) if (t.kind == Game.COIN && !t.gone) n++;
        return n;
    }

    static void idleChildFinishesRuaWithEverythingOn(BonusKit k) {
        Game fresh = new Game();
        int baseline = coinThings(fresh);
        Game g = atNode(1, Game.C_PAPAI, NodeKind.RUN);
        k.check(g != null && g.nodeAt >= 0, "RUA: ENTRAR works");
        if (g == null) return;
        int run = g.nodeAt;
        k.check(g.goals.letters != null && g.goals.letters.size() == 6 && g.goals.letters.pick.word.equals("ESCOLA"), "RUA phase 1: six letters, E S C O L A");
        k.check(g.goals.checkpoints != null && g.goals.checkpoints.count() == 2, "RUA: two checkpoint flags");
        k.check(coinThings(g) > baseline + 10, "RUA: the coin trails add coins to the path (" + baseline + " to " + coinThings(g) + ")");
        Log l = play(g, false, false);
        k.check(l.finished && g.map.flagged(run), "idle child: RUA ends back on the map with its flag (" + (int) l.seconds + " s)");
        k.check(l.seconds < Stage.MAX_IDLE, "idle child: finishes in under " + (int) Stage.MAX_IDLE + " s");
        k.check(l.sawCard && l.cardSeconds >= 1.5f && l.cardSeconds <= 7f, "idle child: the clear card shows and goes away by itself (" + l.cardSeconds + " s)");
        k.check(l.card != null && l.card.stars() >= 1, "idle child: at least one star");
        k.check(l.maxFlag == 1, "idle child: both checkpoint flags are passed on the way");
        k.check(l.maxLetters >= 1, "idle child: collects some letters just by running (" + l.maxLetters + " of 6)");
        k.check(g.coins >= l.coinsStart, "idle child: the coins never go down over a whole run");
        k.check(g.goals.letters == null && g.goals.checkpoints == null, "after the node the run goals are gone");
    }

    static void childWhoPlaysGetsTheWordAndTheKey(BonusKit k) {
        Game g = atNode(1, Game.C_PAPAI, NodeKind.RUN);
        if (g == null) {
            k.check(false, "RUA: ENTRAR works");
            return;
        }
        int run = g.nodeAt, saves = g.saveVersion;
        Log l = play(g, true, false);
        k.check(l.finished, "player: RUA finishes");
        k.check(l.maxLetters == 6, "player: collects all six letters of ESCOLA (" + l.maxLetters + ")");
        k.check(g.secretKeys.wordComplete(1, run), "player: the completed word is recorded as a key for the secret door");
        k.check(g.saveVersion > saves, "player: the key makes the game save");
        k.check(l.card != null && l.card.wordComplete() && l.card.stars() >= 3, "player: the card shows the word and " + (l.card == null ? 0 : l.card.stars()) + " stars");
        k.check(l.card != null && l.card.coins >= RunGoals.WORD_COINS, "player: the card counts the word bonus coins (" + (l.card == null ? 0 : l.card.coins) + ")");
        boolean said = false, school = false;
        for (String[] v : g.voice) {
            said |= v[0].equals("pt") && v[1].equals("E");
            school |= v[0].equals("en") && v[1].equals("SCHOOL");
        }
        k.check(said && school, "player: the letters are spoken, and the word in English when it is complete");
        // the second time the key is not new
        int again = g.saveVersion;
        g.secretKeys.setWordComplete(1, run);
        k.check(g.saveVersion == again, "the same key does not save again");
    }

    static void restartContinuesFromTheLastFlag(BonusKit k) {
        Game g = atNode(1, Game.C_PAPAI, NodeKind.RUN);
        if (g == null) {
            k.check(false, "RUA: ENTRAR works");
            return;
        }
        int run = g.nodeAt;
        CheckpointRules cp = g.goals.checkpoints;
        float first = cp.at(0), second = cp.at(1);
        for (float t = 0; t < 120 && g.goals.checkpoints.reached() < 0; t += DT) {
            if (GameTest.shouldJump(g)) g.onDown(150, 100);
            else g.onUp();
            g.update(DT);
        }
        k.check(g.goals.checkpoints.reached() == 0 && g.x >= first, "the first flag is reached (x " + (int) g.x + ")");
        int mask = g.goals.letters.mask();
        g.onUp();
        g.onBack(); // SAIR
        float[] leave = Exit.leaveRect(g.viewW);
        g.onDown(leave[0] + leave[2] / 2, leave[1] + leave[3] / 2);
        k.check(g.mode == Game.Mode.MAP && g.nodeAt < 0 && !g.map.flagged(run), "SAIR goes back to the map with no flag");
        k.check(MapBot.enter(g, run), "ENTRAR on RUA again");
        for (int i = 0; i < 60 * 6 && (g.transition.active() || g.introTime < Game.INTRO_TIME); i++) g.update(DT);
        k.check(Math.abs(g.x - first) < 4, "the run goes on from the first flag, not from the house (x " + (int) g.x + ")");
        k.check(g.goals.checkpoints.reached() == 0 && g.goals.checkpoints.restartX() == first, "the flag is still passed");
        k.check(g.goals.letters.mask() == mask, "the letters caught before the flag are kept");
        boolean ahead = true;
        for (int i = 0; i < g.goals.letters.size(); i++) if (!g.goals.letters.got(i) && g.goals.letters.x[i] < g.x + 100) ahead = false;
        k.check(ahead, "the letters still to catch are all ahead of the flag");
        Log l = play(g, true, false);
        k.check(l.finished && g.map.flagged(run), "the resumed run finishes and gets its flag");
        k.check(l.maxLetters == 6 && g.secretKeys.wordComplete(1, run), "the resumed run can still complete the word (" + l.maxLetters + ")");
        // the flag is forgotten once the node is done: replaying starts at the house
        if (MapBot.enter(g, run)) {
            for (int i = 0; i < 60 * 6 && (g.transition.active() || g.introTime < Game.INTRO_TIME); i++) g.update(DT);
            k.check(Math.abs(g.x - Game.START_X) < 4 && g.goals.checkpoints.reached() == -1, "a replay of a finished node starts from the beginning (x " + (int) g.x + ")");
        } else {
            k.check(false, "a finished RUA can be entered again");
        }
        k.check(second > first && first > Game.START_X, "sanity: the flags are in order");
    }

    static void theCardIsSkippableAndAdventuresHaveOne(BonusKit k) {
        Game g = atNode(1, Game.C_PAPAI, NodeKind.RUN);
        if (g == null) {
            k.check(false, "RUA: ENTRAR works");
            return;
        }
        Log slow = play(g, true, false);
        Game h = atNode(1, Game.C_PAPAI, NodeKind.RUN);
        Log fast = play(h, true, true);
        k.check(fast.sawCard && fast.finished && fast.cardSeconds < slow.cardSeconds - 0.5f, "tapping the card goes on sooner (" + fast.cardSeconds + " s against " + slow.cardSeconds + " s)");

        Game a = atNode(1, Game.C_PAPAI, NodeKind.ADVENTURE);
        k.check(a != null, "ADVENTURE: ENTRAR works");
        if (a == null) return;
        int adv = a.nodeAt;
        Log l = play(a, false, false);
        k.check(l.finished && a.map.flagged(adv), "ADVENTURE ends with its flag");
        k.check(l.sawCard && l.card != null && l.card.lettersTotal == 0 && l.card.stars() >= 1, "ADVENTURE: the clear card too, with no letters");
        Game w = atNode(1, Game.C_PAPAI, NodeKind.WAKE);
        k.check(w != null, "ACORDAR: ENTRAR works");
        if (w != null) {
            Log wl = play(w, false, false);
            k.check(wl.finished && !wl.sawCard, "a bonus node (ACORDAR) has no clear card");
        }
    }

    static void run2HasItsOwnLettersAndFlags(BonusKit k) {
        Game g = atNode(1, Game.C_PAPAI, NodeKind.RUN2);
        k.check(g != null, "RUA 2: ENTRAR works");
        if (g == null) return;
        k.check(g.goals.letters != null && g.goals.letters.size() == 6 && g.goals.checkpoints.count() == 2, "RUA 2: letters and two flags");
        boolean inside = true;
        for (int i = 0; i < 6; i++) inside &= g.goals.letters.x[i] > Game.BOTTLE_X + 100 && g.goals.letters.x[i] < Game.GARAGE_X - 40;
        k.check(inside, "RUA 2: the letters are on the walk before the garage");
        k.check(g.goals.checkpoints.at(0) > Game.BOTTLE_X && g.goals.checkpoints.at(1) < Game.GARAGE_X, "RUA 2: the flags too");
        int run2 = g.nodeAt;
        Log l = play(g, true, false);
        k.check(l.finished && g.map.flagged(run2) && g.arrived, "RUA 2 still reaches the school stop (" + (int) l.seconds + " s)");
        k.check(l.sawCard && l.card.lettersTotal == 6, "RUA 2 ends with the clear card");
        k.check(g.secretKeys.wordComplete(1, run2) == (l.maxLetters == 6), "RUA 2: the key matches the word being complete (" + l.maxLetters + " letters)");
    }

    static void lettersNeverSitOnObstacles(BonusKit k) {
        int checked = 0, bad = 0, unordered = 0, off = 0;
        for (int ch = 1; ch <= Chapter.COUNT; ch++) {
            for (int who = 0; who < Game.COMPANIONS; who += 2) {
                for (NodeKind kind : new NodeKind[]{NodeKind.RUN, NodeKind.RUN2}) {
                    Game g = atNode(ch, who, kind);
                    if (g == null) {
                        bad++;
                        continue;
                    }
                    LetterSet ls = g.goals.letters;
                    float lo = kind == NodeKind.RUN ? Game.START_X : Game.BOTTLE_X, hi = kind == NodeKind.RUN ? Game.BOTTLE_X : Game.GARAGE_X;
                    for (int i = 0; i < ls.size(); i++) {
                        checked++;
                        if (ls.x[i] < lo || ls.x[i] > hi) off++;
                        if (i > 0 && ls.x[i] - ls.x[i - 1] < 20) unordered++;
                        float l = ls.x[i] - LetterSet.W / 2, r = ls.x[i] + LetterSet.W / 2, t = RunGoals.LETTER_TOP, b = t + LetterSet.H;
                        for (Thing th : g.things) {
                            if (th.kind == Game.COIN || th.kind == Game.FRUIT || th.kind == Game.LOOSE) continue;
                            float drift = th.kind == Game.DOG ? TrailPlanner.DOG_DRIFT : th.kind == Game.ZOMBIE || th.kind == Game.MONSTER || th.kind == Game.THIEF ? TrailPlanner.WALKER_DRIFT : 0;
                            if (l < th.x + th.w && r > th.x - drift && t < th.y + th.h && b > th.y) bad++;
                        }
                    }
                }
            }
        }
        k.check(checked >= 5 * 5 * 2 * 4 && bad == 0, "no letter is inside an obstacle or a walking friend's path in any phase or companion (" + checked + " letters, " + bad + " bad)");
        k.check(unordered == 0 && off == 0, "the letters come one after the other inside their run (" + unordered + " close, " + off + " outside)");
    }

    static void idleChildInEveryPhase(BonusKit k) {
        List<String> slow = new ArrayList<>();
        int done = 0;
        for (int ch = 1; ch <= Chapter.COUNT; ch++) {
            for (int who : new int[]{Game.C_PAPAI, Game.C_PEDRO, Game.C_TRIO}) {
                Game g = atNode(ch, who, NodeKind.RUN);
                if (g == null) {
                    slow.add("enter " + ch + "/" + who);
                    continue;
                }
                Log l = play(g, false, false);
                if (l.finished && l.sawCard && l.seconds < Stage.MAX_IDLE && l.maxFlag == 1) done++;
                else slow.add(ch + "/" + who + " " + (int) l.seconds + "s flag " + l.maxFlag);
            }
        }
        k.check(slow.isEmpty() && done == 15, "an idle child finishes RUA with the card in every phase and with Papai, Pedro and the trio " + slow);
    }
}
