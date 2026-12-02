package com.g12k.papai;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The flow through the map: TITLE, PICK, the MAP, one node at a time, the flag back on the map, the chapter card, the next
 * map. Nothing starts by itself: the game runs in strict mode, where a bonus or a stage that the node being played does
 * not announce throws. Also: which screens every node shows, the hold to walk marker in the game, SAIR, saving.
 */
public final class MapFlowTest {
    private static final float DT = 1f / 60f;

    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        titlePickerThenMap(k);
        nothingStartsOnTheMapByItself(k);
        theMarkerOnlyWalksWhileHeld(k);
        tapsOnPadsAreHints(k);
        strictModeCatchesScreensOutOfNowhere(k);
        runEndsAtTheParkAndRun2GoesOnFromThere(k);
        eachNodeShowsItsOwnScreens(k);
        morningRoutinesRotate(k);
        replayGivesCoinsNoFlag(k);
        progressIsSavedAndComesBack(k);
        idleChildFinishesTheWholeGameThroughTheMap(k);
        everyKindShowsOverTwoGames(k);
        k.finish("MapFlowTest");
    }

    static Game map(int chapter) {
        Game g = MapBot.toMap(Game.C_PAPAI);
        g.strict = true;
        g.devOpenMap(chapter);
        return g;
    }

    static void titlePickerThenMap(BonusKit k) {
        Game g = new Game();
        g.strict = true;
        g.onDown(100, 100);
        k.check(g.mode == Game.Mode.PICK && !g.transition.active() && g.bonuses.history.isEmpty(), "the title tap opens the picker, no screen before it");
        for (int i = 0; i < 30; i++) g.update(DT);
        float[] r = g.pickRect(Game.C_TIA);
        g.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
        k.check(g.mode == Game.Mode.MAP && g.map.chapter == g.chapterNo && g.companion == Game.C_TIA, "the picker opens the map of the phase");
        k.check(g.map.next() == 0 && g.map.node(0).kind == NodeKind.WAKE && g.map.walker.pad() == 0, "the day starts at ACORDAR, the marker on it");
    }

    static void nothingStartsOnTheMapByItself(BonusKit k) {
        Game g = map(2);
        float p = g.map.walker.pos;
        for (int i = 0; i < 60 * 30; i++) g.update(DT);
        k.check(g.mode == Game.Mode.MAP && !g.transition.active() && g.bonuses.history.isEmpty() && g.stage == null && g.nodeAt < 0,
                "30 s on the map without a touch: nothing starts");
        k.check(g.map.walker.pos == p, "and the marker never walks by itself");
    }

    static void theMarkerOnlyWalksWhileHeld(BonusKit k) {
        Game g = map(3);
        g.flags[3] = 0b111;
        g.devOpenMap(3);
        MapWalker wk = g.map.walker;
        float p0 = wk.pos;
        float[] f = MapBot.mid(g.mapLayout().forwardRect());
        g.onDown(f[0], f[1]);
        for (int i = 0; i < 30; i++) g.update(DT);
        k.check(wk.pos > p0 && wk.moving, "holding the walk on arrow walks (" + p0 + " to " + wk.pos + ")");
        g.onUp(f[0], f[1]);
        float p1 = wk.pos;
        for (int i = 0; i < 120; i++) g.update(DT);
        k.check(wk.pos == p1 || wk.pad() >= 0 && Math.abs(wk.pos - p1) <= MapWalker.SNAP, "letting go stops it");
        k.check(MapBot.walkTo(g, 3) && g.map.enterable() == 3, "holding on reaches the next pad: ENTRAR shows");
        float[] b = MapBot.mid(g.mapLayout().backRect());
        g.onDown(b[0], b[1]);
        for (int i = 0; i < 60 * 8; i++) g.update(DT);
        g.onUp(b[0], b[1]);
        k.check(wk.pos == 0 && g.map.enterable() == 0, "holding the back arrow walks back over the finished nodes");
        MapLayout l = g.mapLayout();
        g.onDown(l.padX(2), l.padY(2) - 6); // a finger held on the path ahead leads the marker there
        for (int i = 0; i < 60 * 5; i++) g.update(DT);
        g.onUp(l.padX(2), l.padY(2) - 6);
        k.check(wk.pad() == 2, "holding a finger on the path ahead walks there (" + wk.pos + ")");
    }

    static void tapsOnPadsAreHints(BonusKit k) {
        Game g = map(1);
        g.flags[1] = 0b11;
        g.devOpenMap(1);
        MapLayout l = g.mapLayout();
        float p = g.map.walker.pos;
        g.onDown(l.padX(2), l.padY(2));
        g.onUp(l.padX(2), l.padY(2));
        for (int i = 0; i < 60; i++) g.update(DT);
        k.check(g.map.walker.pos == p && g.map.hintTime > 0 && g.nodeAt < 0, "a tap on the next pad: a hint hand, no walking, no start");
        g.onDown(l.padX(6), l.padY(6));
        g.onUp(l.padX(6), l.padY(6));
        k.check(g.map.shakeNode == 6 && g.nodeAt < 0, "a tap on a locked pad: it shakes");
        int at = g.map.walker.pad();
        g.onDown(l.padX(at), l.padY(at));
        g.onUp(l.padX(at), l.padY(at));
        k.check(g.nodeAt == at, "a tap on the pad under the marker enters it (one tap)");
    }

    static void strictModeCatchesScreensOutOfNowhere(BonusKit k) {
        Game g = map(1);
        boolean threw = false;
        try {
            g.bonuses.show(Bonuses.SCHOOL, Game.Phase.RUN); // what the old school arrival did
        } catch (IllegalStateException e) {
            threw = true;
        }
        k.check(threw, "strict: a bonus started on the map (outside a node) throws");
        threw = false;
        try {
            g.guardScreen(true, Stages.BOTTLE);
        } catch (IllegalStateException e) {
            threw = true;
        }
        k.check(threw, "strict: a stage outside a node throws");
        Game r = GameTest.started();
        threw = false;
        try {
            r.guardScreen(true, Stages.TAXI);
        } catch (IllegalStateException e) {
            threw = true;
        }
        boolean flight = true;
        try {
            r.guardScreen(true, Stages.FLIGHT);
        } catch (IllegalStateException e) {
            flight = false;
        }
        k.check(threw && flight, "strict: inside a run only the flight and the fine scenes may start, no adventure");
    }

    static void runEndsAtTheParkAndRun2GoesOnFromThere(BonusKit k) {
        Game g = map(1);
        g.bonuses.on = false;
        g.stagesOn = false;
        int run = g.chapter.indexOf(NodeKind.RUN);
        g.flags[1] = (1 << run) - 1;
        g.devOpenMap(1);
        MapBot bot = new MapBot(true, true);
        k.check(MapBot.enter(g, run), "ENTRAR on RUA");
        float lastX = 0;
        for (int i = 0; i < 60 * 200 && g.nodeAt >= 0; i++) {
            if (g.mode == Game.Mode.PLAY && g.phase == Game.Phase.RUN && GameTest.shouldJump(g)) g.onDown(150, 100);
            else g.onUp();
            g.update(DT);
            if (g.mode == Game.Mode.PLAY) lastX = g.x;
        }
        k.check(g.mode == Game.Mode.MAP && g.map.flagged(run) && lastX >= Game.BOTTLE_X && lastX < Game.BOTTLE_X + 120,
                "RUA ends at the park, back on the map with its flag (x=" + (int) lastX + ")");
        int fruits = g.fruits;
        k.check(MapBot.enter(g, run + 1) && bot.play(g, 30), "the adventure node (stages off in this test) is done");
        k.check(MapBot.enter(g, run + 2), "ENTRAR on RUA 2");
        for (int i = 0; i < 60 && g.mode != Game.Mode.PLAY; i++) g.update(DT);
        k.check(g.mode == Game.Mode.PLAY && g.x == Game.BOTTLE_X && g.fruits == fruits
                && (g.cross == Game.Cross.DONE) == (Chapter.CROSSING != Node.NONE),
                "RUA 2 starts at the park with the fruits of the trip (the crossing is the ESCOLA traffic light stage)");
        for (int i = 0; i < 60 * 5 && (g.transition.active() || g.introTime < Game.INTRO_TIME); i++) g.update(DT);
        for (int i = 0; i < 40; i++) g.update(DT); // a few steps on
        float[] back = g.backRect();
        float x0 = g.x;
        g.onDown(back[0] + back[2] / 2, back[1] + back[3] / 2);
        for (int i = 0; i < 60 * 3; i++) g.update(DT);
        g.onUp();
        k.check(g.x <= x0 && g.x >= Game.BOTTLE_X - 41, "holding back in RUA 2 walks back, never behind the park (" + (int) x0 + " to " + (int) g.x + ")");
        k.check(bot.play(g, 400) && g.arrived && g.map.flagged(run + 2), "RUA 2 reaches the school stop and gets its flag");
    }

    /** The bonus kinds and the passage captions of one node, played by a child who answers every screen at once. */
    static MapBot playNode(Game g, int i) {
        MapBot bot = new MapBot(true, true);
        g.flags[g.chapterNo] = (1 << i) - 1;
        g.devOpenMap(g.chapterNo);
        if (!MapBot.enter(g, i)) return null;
        return bot.play(g, 600) ? bot : null;
    }

    static void eachNodeShowsItsOwnScreens(BonusKit k) {
        Game g = map(1);
        MapBot b = playNode(g, 0);
        k.check(b != null && b.bonusKinds.equals(java.util.Arrays.asList(Bonuses.WAKE)), "phase 1: ACORDAR is the wake up screen " + (b == null ? "" : b.bonusKinds));
        g = map(2);
        b = playNode(g, 0);
        k.check(b != null && b.captions.contains("NO DIA SEGUINTE..."), "phase 2: ACORDAR opens with NO DIA SEGUINTE... " + (b == null ? "" : b.captions));
        b = playNode(g, 1);
        k.check(b != null && b.bonusKinds.equals(java.util.Arrays.asList(Bonuses.MEAL)) && b.captions.contains("HORA DO CAFÉ!"), "phase 2: MANHÃ is the breakfast");
        int school = g.chapter.indexOf(NodeKind.SCHOOL);
        b = playNode(g, school);
        java.util.List<Integer> crossing = Chapter.CROSSING == Node.NONE ? new ArrayList<Integer>() : java.util.Arrays.asList(Chapter.CROSSING);
        k.check(b != null && b.bonusKinds.isEmpty() && b.stages.equals(crossing), "ESCOLA: the traffic light crossing, then the arrival, no bonus " + (b == null ? "" : b.stages));
        b = playNode(g, school + 1);
        k.check(b != null && b.bonusKinds.size() == 1 && Bonuses.in(Bonuses.SCHOOL, b.bonusKinds.get(0)) && b.captions.contains("NA ESCOLA!"),
                "AULA: one learning screen, card NA ESCOLA! " + (b == null ? "no end" : b.bonusKinds + " " + b.captions));
        b = playNode(g, school + 2);
        k.check(b != null && b.bonusKinds.equals(java.util.Arrays.asList(Bonuses.LUNCH)) && b.captions.contains("HORA DO ALMOÇO!"), "ALMOÇO: lunch, card HORA DO ALMOÇO!");
        b = playNode(g, g.map.size() - 1);
        k.check(b != null && b.bonusKinds.equals(java.util.Arrays.asList(Bonuses.SLEEP)) && b.captions.contains("BOA NOITE!"), "NOITE: DORMIR, card BOA NOITE!");
        g = map(Chapter.COUNT);
        b = playNode(g, g.map.size() - 1);
        k.check(b != null && b.bonusKinds.equals(java.util.Arrays.asList(Bonuses.DINNER, Bonuses.SLEEP)) && b.captions.contains("HORA DO JANTAR!"),
                "the last phase: NOITE is dinner, then DORMIR " + (b == null ? "" : b.bonusKinds));
        int s5 = g.chapter.indexOf(NodeKind.SCHOOL);
        b = playNode(g, s5);
        List<Integer> gate = new ArrayList<>(crossing);
        gate.add(Stages.BOSS);
        gate.add(Stages.FINALE); // after the boss the week ends with the finale, not at the gate
        k.check(b != null && b.stages.equals(gate), "the last phase: the crossing and the boss at the gate are the ESCOLA node " + (b == null ? "" : b.stages));
    }

    static void morningRoutinesRotate(BonusKit k) {
        Game g = map(2);
        List<Integer> kinds = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        boolean repeated = false, wrong = false;
        for (int n = 0; n < 8; n++) { // two whole games of phases 2 to 5
            g.chapterNo = n % 4 + 2;
            MapBot b = playNode(g, 1);
            int kind = b == null || b.bonusKinds.isEmpty() ? -1 : b.bonusKinds.get(0);
            wrong |= !Bonuses.in(Bonuses.ROUTINE, kind) || (g.chapterNo == 2) != (kind == Bonuses.MEAL);
            repeated |= !kinds.isEmpty() && kinds.get(kinds.size() - 1) == kind;
            kinds.add(kind);
            seen.add(kind);
        }
        k.check(!wrong, "one routine screen each morning: breakfast in phase 2, the others after " + kinds);
        k.check(!repeated, "a morning never repeats the last one");
        k.check(seen.size() == Bonuses.ROUTINE.length, "every routine screen shows over two games " + kinds);
    }

    static void replayGivesCoinsNoFlag(BonusKit k) {
        Game g = map(1);
        MapBot b = playNode(g, 0);
        int flags = g.map.flags(), coins = g.coins;
        k.check(b != null && g.map.flagged(0) && g.map.flagFresh, "ACORDAR done: a new flag");
        k.check(MapBot.enter(g, 0) && new MapBot(true, true).play(g, 300), "ACORDAR can be played again");
        k.check(g.map.flags() == flags && !g.map.flagFresh && g.coins >= coins + Game.NODE_COINS, "a replay: no new flag, coins (" + coins + " to " + g.coins + ")");
    }

    static void progressIsSavedAndComesBack(BonusKit k) {
        Game g = map(2);
        int v = g.saveVersion;
        MapBot b = playNode(g, 0);
        k.check(b != null && g.saveVersion != v && g.flags[2] == g.map.flags() && g.flags[2] == 1, "a flag bumps the save and lands in the saved flags");
        Game again = new Game(); // the app is opened again with what the phone saved
        System.arraycopy(g.flags, 0, again.flags, 0, g.flags.length);
        again.bestChapter = 2;
        again.chapterNo = 2;
        again.coins = g.coins;
        again.onDown(100, 100);
        for (int i = 0; i < 30; i++) again.update(DT);
        float[] r = again.pickRect(Game.C_MAMAE);
        again.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
        k.check(again.mode == Game.Mode.MAP && again.map.chapter == 2 && again.map.flagged(0) && again.map.next() == 1 && again.map.walker.pad() == 0,
                "JOGAR goes back to the map where the child was");
        k.check(again.coins == g.coins, "the coins come back");
    }

    static void idleChildFinishesTheWholeGameThroughTheMap(BonusKit k) {
        Game g = MapBot.toMap(Game.C_PEDRO);
        g.strict = true;
        MapBot child = new MapBot(false, false); // never jumps, never plays a screen (only answers the learning ones): they help by themselves
        boolean all = true;
        int cards = 0;
        for (int ch = 1; ch <= Chapter.COUNT && all; ch++) {
            all = g.chapterNo == ch && child.playChapter(g, 700);
            k.check(all, "an idle child flags every node of phase " + ch + " through the map (" + (int) child.seconds + " s so far)");
            if (!all) break;
            if (ch == Chapter.COUNT) { // the last phase ends with the finale: an idle child ends on the title, the week is new
                k.check(g.mode == Game.Mode.TITLE, "the last phase ends with the finale and the title, for an idle child");
                cards++;
                break;
            }
            k.check(g.bestChapter >= Math.min(Chapter.COUNT, ch + 1), "phase " + ch + " complete: the next phase opens");
            cards++;
            float[] b = MapBot.mid(g.buttonRect());
            for (int i = 0; i < 90; i++) g.update(DT);
            g.onDown(b[0], b[1]);
        }
        k.check(all && cards == Chapter.COUNT, "the whole game is played from the map with no screen out of nowhere");
        k.check(g.mode == Game.Mode.TITLE && g.chapterNo == 1 && g.flags[Chapter.COUNT] == 0, "after the last phase the new week starts clean (the title for an idle child)");
    }

    static void everyKindShowsOverTwoGames(BonusKit k) {
        Game g = MapBot.toMap(Game.C_PAPAI);
        g.strict = true;
        g.stagesOn = false;
        MapBot bot = new MapBot(true, true);
        boolean all = true;
        for (int n = 0; n < 2 * Chapter.COUNT && all; n++) {
            all = bot.playChapter(g, 600);
            float[] b = MapBot.mid(g.buttonRect());
            for (int i = 0; i < 90; i++) g.update(DT);
            g.onDown(b[0], b[1]);
        }
        Set<Integer> seen = new HashSet<>(g.bonuses.history);
        List<Integer> missing = new ArrayList<>();
        for (int kind = 0; kind <= Bonuses.POP; kind++) if (!seen.contains(kind)) missing.add(kind);
        k.check(all, "two whole games through the maps");
        k.check(missing.isEmpty(), "every bonus kind shows over two full games (missing " + missing + ")");
    }
}
