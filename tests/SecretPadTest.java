package com.g12k.papai;

import java.util.HashSet;
import java.util.Set;

/**
 * The secret pads of the map: the pure model (visible only after the key, never a lock), their place on every layout, the
 * saved stars, and the flow in the game (tap when the marker is next to it, a random bonus of the pool, a star and coins,
 * replay, SAIR, strict mode never trips, an idle child still finishes every phase).
 */
public final class SecretPadTest {
    private static final float DT = 1f / 60f;

    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        doorsAreSavedPerPhase(k);
        padsShowOnlyAfterTheKey(k);
        padsNeverLockTheMainPath(k);
        theMarkerMustBeNextToTheDoor(k);
        layoutKeepsDoorsFreeOfPadsAndPaths(k);
        tapOnTheDoorPlaysARandomBonusOnce(k);
        farTapOnlyHints(k);
        exitInsideGivesNoStar(k);
        strictModeKnowsTheDoor(k);
        theDoorOpensOnlyItsPool(k);
        anIdleChildStillFinishesEveryPhase(k);
        k.finish("SecretPadTest");
    }

    static MapState map(int chapter, int flags, SecretKeys keys, SecretDoors doors) {
        return new MapState(chapter, Chapter.of(chapter).nodes, flags, 5, false, keys, doors);
    }

    static void doorsAreSavedPerPhase(BonusKit k) {
        SecretDoors d = new SecretDoors(Chapter.COUNT);
        k.check(!d.opened(2, 3) && d.bits(2) == 0, "no door opened at the start");
        k.check(d.markOpened(2, 3) && !d.markOpened(2, 3) && d.opened(2, 3) && !d.opened(3, 3), "a door keeps its star, only once per phase");
        SecretDoors back = new SecretDoors(Chapter.COUNT);
        back.load(2, d.bits(2));
        k.check(back.opened(2, 3) && !back.opened(2, 2), "the saved number brings the star back");
        k.check(!d.markOpened(0, 1) && !d.markOpened(99, 1) && !d.markOpened(2, -1) && !d.markOpened(2, 40), "bad phase or node is ignored");
        d.clear();
        k.check(!d.opened(2, 3), "clear forgets the stars");
    }

    static void padsShowOnlyAfterTheKey(BonusKit k) {
        for (int ch = 1; ch <= Chapter.COUNT; ch++) {
            Chapter c = Chapter.of(ch);
            SecretKeys keys = new SecretKeys(Chapter.COUNT);
            SecretDoors doors = new SecretDoors(Chapter.COUNT);
            MapState m = map(ch, 0, keys, doors);
            k.check(m.secrets.isEmpty(), "ch" + ch + ": no key, no pad");
            int run = c.indexOf(NodeKind.RUN), run2 = c.indexOf(NodeKind.RUN2);
            keys.setWordComplete(ch, c.indexOf(NodeKind.WAKE));
            keys.setWordComplete(ch, c.indexOf(NodeKind.CLASS));
            k.check(!m.syncSecrets(keys, doors) && m.secrets.isEmpty(), "ch" + ch + ": a key on a node that is not a run gives no pad");
            keys.setWordComplete(ch, run);
            k.check(m.syncSecrets(keys, doors) && m.secrets.size() == 1 && m.secretOf(run) != null && m.secretOf(run2) == null,
                    "ch" + ch + ": the key of RUA shows one pad next to RUA");
            SecretPad p = m.secretOf(run);
            k.check(p.revealing() && p.reveal == 0 && !p.opened, "ch" + ch + ": the new pad pops out");
            k.check(!m.syncSecrets(keys, doors) && m.secrets.size() == 1, "ch" + ch + ": syncing again adds nothing");
            keys.setWordComplete(ch, run2);
            k.check(m.syncSecrets(keys, doors) && m.secrets.size() == 2, "ch" + ch + ": the key of RUA 2 shows a second pad");
            for (int i = 0; i < 90; i++) m.update(DT);
            k.check(!p.revealing() && p.reveal == SecretPad.REVEAL_TIME, "ch" + ch + ": after a moment the pad is fully there");
            // a map opened later shows them at once, with the stars of the doors already played
            doors.markOpened(ch, run);
            MapState later = map(ch, 0, keys, doors);
            k.check(later.secrets.size() == 2 && !later.secretOf(run).revealing() && later.secretOf(run).opened && !later.secretOf(run2).opened,
                    "ch" + ch + ": a map opened later has the pads and their stars at once");
        }
    }

    static void padsNeverLockTheMainPath(BonusKit k) {
        for (int ch = 1; ch <= Chapter.COUNT; ch++) {
            SecretKeys keys = new SecretKeys(Chapter.COUNT);
            Chapter c = Chapter.of(ch);
            for (int i = 0; i < c.nodes.size(); i++) keys.setWordComplete(ch, i);
            MapState with = map(ch, 0, keys, new SecretDoors(Chapter.COUNT));
            MapState without = map(ch, 0, null, null);
            boolean same = with.next() == without.next() && with.frontier() == without.frontier() && with.size() == without.size();
            for (int n = 0; n < with.size() && !with.allDone(); n++) {
                int i = with.next();
                same &= i == without.next() && with.unlocked(i) == without.unlocked(i) && with.enterable() == without.enterable();
                with.complete(i);
                without.complete(i);
            }
            k.check(same && with.allDone() && without.allDone() && with.justCompleted == without.justCompleted,
                    "ch" + ch + ": with every key the nodes unlock and complete exactly as without pads");
        }
    }

    static void theMarkerMustBeNextToTheDoor(BonusKit k) {
        SecretKeys keys = new SecretKeys(Chapter.COUNT);
        Chapter c = Chapter.of(2);
        int run = c.indexOf(NodeKind.RUN);
        keys.setWordComplete(2, run);
        MapState m = map(2, (1 << (run + 2)) - 1, keys, new SecretDoors(Chapter.COUNT));
        SecretPad p = m.secretOf(run);
        m.walker.place(0);
        k.check(!p.near(m.walker.pos) && !m.secretReady(p), "far from its node a door is not ready");
        m.walker.place(run);
        k.check(p.near(m.walker.pos) && m.secretReady(p), "standing on its node a door is ready");
        m.walker.place(run + 1);
        k.check(!p.near(m.walker.pos), "one node further it is not");
        m.walker.place(run);
        p.reveal = 0;
        k.check(!m.secretReady(p), "a door still popping out is not ready");
        p.reveal = SecretPad.REVEAL_TIME;
        m.secretDone(p);
        k.check(m.celebrating() && !m.secretReady(p), "while the star and coins show nothing else can be tapped");
        for (int i = 0; i < 120; i++) m.update(DT);
        k.check(!m.celebrating() && m.secretReady(p) && p.opened, "afterwards the door is there again with its star (it can be played again)");
        k.check(!m.secretDone(p), "a second time is not a new star");
    }

    static void layoutKeepsDoorsFreeOfPadsAndPaths(BonusKit k) {
        boolean ok = true, distinct = true, band = true, sep = true;
        String bad = "";
        for (int ch = 1; ch <= Chapter.COUNT; ch++) {
            Chapter c = Chapter.of(ch);
            for (int w : new int[]{240, 320, 420}) {
                for (int safe : new int[]{0, 24}) {
                    MapLayout l = new MapLayout(c.nodes.size(), w, safe, safe);
                    Set<Long> places = new HashSet<>();
                    for (int i = 0; i < c.nodes.size(); i++) {
                        if (!c.nodes.get(i).isRun()) continue;
                        float x = l.secretX(i), y = l.secretY(i);
                        ok &= x > safe + MapLayout.SECRET_R && x < w - safe - MapLayout.SECRET_R && y > Bonus.TOP + 20 && y < MapLayout.BAR_Y - 14;
                        band &= y > MapLayout.ROW1 + 12 && y < MapLayout.ROW2 - 12;
                        distinct &= places.add(Math.round(x * 10) * 1000L + Math.round(y));
                        for (int j = 0; j < c.nodes.size(); j++) {
                            float d = (float) Math.hypot(x - l.padX(j), y - l.padY(j));
                            if (d < MapLayout.PAD_R + MapLayout.SECRET_R + 2) {
                                sep = false;
                                bad = "ch" + ch + " w" + w + " door " + i + " near pad " + j;
                            }
                        }
                        k.check(l.secretAt(i, x, y) && !l.secretAt(i, x + MapLayout.SECRET_HIT + 2, y) && !l.secretAt(i, x, y + MapLayout.SECRET_HIT + 2),
                                "ch" + ch + " w" + w + ": the tap box of a door");
                    }
                }
            }
        }
        k.check(ok, "every door is on the screen, clear of the title and of the bottom buttons");
        k.check(band, "every door hangs in the free band between the two rows");
        k.check(distinct, "two doors of one map never share a place");
        k.check(sep, "a door never touches a pad " + bad);
    }

    /** A game on the map of a phase with the run nodes played and their keys won; the marker stands on `at`. */
    static Game keyedMap(int chapter, boolean bonusesOn) {
        Game g = MapBot.toMap(Game.C_PAPAI);
        g.strict = true;
        Chapter c = Chapter.of(chapter);
        g.chapterNo = chapter;
        g.flags[chapter] = (1 << (c.indexOf(NodeKind.RUN2) + 1)) - 1;
        for (int i = 0; i < c.nodes.size(); i++) if (c.nodes.get(i).isRun()) g.secretKeys.setWordComplete(chapter, i);
        g.devOpenMap(chapter);
        for (SecretPad p : g.map.secrets) p.reveal = SecretPad.REVEAL_TIME;
        return g;
    }

    static void tap(Game g, float x, float y) {
        g.onDown(x, y);
        g.onUp(x, y);
    }

    static void tapOnTheDoorPlaysARandomBonusOnce(BonusKit k) {
        Game g = keyedMap(2, true);
        int run = g.chapter.indexOf(NodeKind.RUN);
        k.check(g.map.secrets.size() == 2, "phase 2 map with the keys of both runs shows two doors");
        k.check(MapBot.walkTo(g, run), "walk to RUA");
        MapLayout l = g.mapLayout();
        int flags = g.map.flags(), coins = g.coins, v = g.saveVersion, history = g.bonuses.history.size();
        tap(g, l.secretX(run), l.secretY(run));
        k.check(g.nodeAt == run && g.secretIn != null && g.secretIn.anchor == run, "a tap on the door next to the marker goes in");
        MapBot bot = new MapBot(true, true);
        k.check(bot.play(g, 300), "the secret bonus is played to its end");
        k.check(g.bonuses.history.size() == history + 1 && Bonuses.in(Bonuses.SECRET, bot.bonusKinds.get(0)), "exactly one bonus of the POP and learning pool played " + bot.bonusKinds);
        k.check(bot.captions.contains("PORTA SECRETA!"), "the passage card says PORTA SECRETA!");
        k.check(g.mode == Game.Mode.MAP && g.nodeAt < 0 && g.secretIn == null, "back on the map");
        k.check(g.map.flags() == flags, "no flag changes: the main path does not care");
        SecretPad p = g.map.secretOf(run);
        k.check(p.opened && g.secretDoors.opened(2, run) && g.map.secretFresh, "the door keeps its star");
        k.check(g.coins >= coins + SecretPad.COINS && g.saveVersion != v, "extra coins and a save (" + coins + " to " + g.coins + ")");
        k.check(g.map.celebrating(), "the star and coins show");
        for (int i = 0; i < 150; i++) g.update(DT);
        // played again: coins again, no new star
        int coins2 = g.coins;
        tap(g, l.secretX(run), l.secretY(run));
        k.check(g.nodeAt == run && new MapBot(true, true).play(g, 300) && g.coins >= coins2 + SecretPad.COINS && !g.map.secretFresh, "it can be played again: coins, no new star");
        // the other door is not entered from here
        tap(g, l.secretX(g.chapter.indexOf(NodeKind.RUN2)), l.secretY(g.chapter.indexOf(NodeKind.RUN2)));
        k.check(g.nodeAt < 0, "the door of another node does not open from here");
    }

    static void farTapOnlyHints(BonusKit k) {
        Game g = keyedMap(3, true);
        int run2 = g.chapter.indexOf(NodeKind.RUN2);
        MapLayout l = g.mapLayout();
        MapBot.walkTo(g, 0);
        float p0 = g.map.walker.pos;
        tap(g, l.secretX(run2), l.secretY(run2));
        for (int i = 0; i < 30; i++) g.update(DT);
        k.check(g.nodeAt < 0 && g.secretIn == null && g.map.walker.pos == p0 && g.map.hintTime > 0 && g.map.hintAt > 0,
                "a tap on a door the marker is far from: only the hint hand toward it, no walking, no start");
    }

    static void exitInsideGivesNoStar(BonusKit k) {
        Game g = keyedMap(1, true);
        int run = g.chapter.indexOf(NodeKind.RUN);
        MapBot.walkTo(g, run);
        MapLayout l = g.mapLayout();
        int coins = g.coins;
        tap(g, l.secretX(run), l.secretY(run));
        for (int i = 0; i < 120; i++) g.update(DT);
        k.check(g.nodeAt == run && g.secretIn != null && g.mode == Game.Mode.PLAY, "inside the secret bonus");
        g.onBack(); // the confirm
        for (int i = 0; i < 20; i++) g.update(DT);
        float[] yes = Exit.leaveRect(g.viewW);
        tap(g, yes[0] + yes[2] / 2, yes[1] + yes[3] / 2);
        for (int i = 0; i < 60; i++) g.update(DT);
        k.check(g.mode == Game.Mode.MAP && g.secretIn == null && !g.map.secretOf(run).opened && !g.secretDoors.opened(1, run) && g.coins == coins,
                "SAIR inside the door goes back to the map: no star, no coins");
    }

    static void strictModeKnowsTheDoor(BonusKit k) {
        Game g = keyedMap(1, true);
        boolean threw = false;
        try {
            g.guardScreen(false, Bonuses.POP);
        } catch (IllegalStateException e) {
            threw = true;
        }
        k.check(threw, "strict: a pop bonus out of nowhere on the map still throws");
        g.secretIn = g.map.secrets.get(0);
        boolean ok = true;
        for (int kind : Bonuses.SECRET) {
            try {
                g.guardScreen(false, kind);
            } catch (IllegalStateException e) {
                ok = false;
            }
        }
        k.check(ok, "strict: the door announces every bonus of its pool");
        threw = false;
        try {
            g.guardScreen(false, Bonuses.WAKE);
        } catch (IllegalStateException e) {
            threw = true;
        }
        boolean stage = false;
        try {
            g.guardScreen(true, Stages.TAXI);
        } catch (IllegalStateException e) {
            stage = true;
        }
        k.check(threw && stage, "strict: the door announces no day cycle screen and no stage");
    }

    static void theDoorOpensOnlyItsPool(BonusKit k) {
        Game g = keyedMap(4, true);
        Set<Integer> seen = new HashSet<>();
        int run = g.chapter.indexOf(NodeKind.RUN);
        for (int n = 0; n < 24; n++) {
            MapBot.walkTo(g, run);
            MapLayout l = g.mapLayout();
            tap(g, l.secretX(run), l.secretY(run));
            MapBot bot = new MapBot(true, true);
            if (g.nodeAt != run || !bot.play(g, 300)) {
                k.check(false, "the door could not be played on try " + n);
                return;
            }
            seen.addAll(bot.bonusKinds);
            for (int i = 0; i < 120; i++) g.update(DT);
        }
        boolean pool = true;
        for (int kind : seen) pool &= Bonuses.in(Bonuses.SECRET, kind);
        k.check(pool && seen.contains(Bonuses.POP), "24 visits: only pool screens, the pop screen among them " + seen);
        k.check(seen.size() >= Bonuses.SECRET.length - 1, "the door cycles the pool, not the same screen " + seen);
    }

    static void anIdleChildStillFinishesEveryPhase(BonusKit k) {
        Game g = MapBot.toMap(Game.C_PEDRO);
        g.strict = true;
        MapBot child = new MapBot(false, false);
        boolean all = true;
        for (int ch = 1; ch <= Chapter.COUNT && all; ch++) {
            Chapter c = Chapter.of(ch);
            for (int i = 0; i < c.nodes.size(); i++) if (c.nodes.get(i).isRun()) g.secretKeys.setWordComplete(ch, i); // every door is there, never entered
            g.devOpenMap(ch);
            all = child.playChapter(g, 700);
            if (all && ch == Chapter.COUNT) { // the finale ends the last phase on the title: no map left to count the doors on
                k.check(g.mode == Game.Mode.TITLE, "phase " + ch + ": an idle child finishes it, the finale ends the week");
                break;
            }
            k.check(all && g.map.secrets.size() == 2, "phase " + ch + ": an idle child finishes it with the doors showing and never enters them");
            float[] b = MapBot.mid(g.buttonRect());
            for (int i = 0; i < 90; i++) g.update(DT);
            g.onDown(b[0], b[1]);
        }
        k.check(all, "all five phases with doors, strict never tripped");
    }
}
