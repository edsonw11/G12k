package com.g12k.papai;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** The pure map rules: unlock order, flags, replays, chapter complete, save and restore, the hold to walk marker, idle shows, layout. */
public final class MapStateTest {
    private static final float DT = 1f / 60f;
    private static int failures;

    public static void main(String[] args) {
        nodesOfEveryChapter();
        unlockOrderAndFlags();
        replayGivesNoNewFlag();
        chapterComplete();
        saveAndRestore();
        noMovementWithoutPress();
        holdWalksAndReleaseStops();
        neverPastTheFrontierAndBackIsAllowed();
        stopsOnEveryPadAndSnaps();
        staysOnThePath();
        hintNeverWalks();
        idlePickerRules();
        idleShowsStartWhenLeftAlone();
        layoutFitsEveryScreen();
        if (failures > 0) {
            System.out.println("FAILED: " + failures);
            System.exit(1);
        }
        System.out.println("ALL TESTS PASSED (MapStateTest)");
    }

    static MapState map(int chapter, int flags) {
        return new MapState(chapter, Chapter.of(chapter).nodes, flags, 5, false);
    }

    static void nodesOfEveryChapter() {
        for (int ch = 1; ch <= Chapter.COUNT; ch++) {
            List<Node> n = Chapter.of(ch).nodes;
            Chapter c = Chapter.of(ch);
            check(n.get(0).kind == NodeKind.WAKE, "chapter " + ch + ": the day starts with ACORDAR");
            check((c.indexOf(NodeKind.MORNING) >= 0) == (ch > 1), "chapter " + ch + ": a morning routine node only from chapter 2");
            int run = c.indexOf(NodeKind.RUN), run2 = c.indexOf(NodeKind.RUN2), school = c.indexOf(NodeKind.SCHOOL);
            check(run < run2 && run2 < school && n.get(run + 1).kind == NodeKind.ADVENTURE && n.get(run2 + 1).kind == NodeKind.ADVENTURE,
                    "chapter " + ch + ": RUA, AVENTURA 1, RUA 2, AVENTURA 2, then ESCOLA");
            check(n.get(run + 1).stage == c.first && n.get(run2 + 1).stage == c.second, "chapter " + ch + ": the adventures are the chapter's stages");
            check(n.get(school + 1).kind == NodeKind.CLASS && n.get(school + 2).kind == NodeKind.LUNCH && n.get(n.size() - 1).kind == NodeKind.NIGHT,
                    "chapter " + ch + ": AULA, ALMOÇO, NOITE at the end");
            check(n.size() == (ch == 1 ? 9 : 10), "chapter " + ch + ": " + n.size() + " nodes");
        }
        Node night = Chapter.of(1).nodes.get(Chapter.of(1).indexOf(NodeKind.NIGHT));
        check(night.announces(false, Bonuses.SLEEP) && night.announces(false, Bonuses.DINNER) && !night.announces(false, Bonuses.TEETH)
                && !night.announces(true, Stages.BOSS), "a node announces only its own screens");
        Node run = Chapter.of(1).nodes.get(Chapter.of(1).indexOf(NodeKind.RUN));
        check(run.announces(true, Stages.FLIGHT) && run.announces(true, Stages.FINE) && !run.announces(true, Stages.BOTTLE)
                && !run.announces(false, Bonuses.WAKE), "a run announces only the scenes of its ride (flight, fine), no adventure or bonus");
    }

    static void unlockOrderAndFlags() {
        MapState m = map(2, 0);
        check(m.next() == 0 && m.unlocked(0) && !m.unlocked(1) && m.frontier() == 0, "a new map: only the first node is open");
        check(m.complete(0) && m.flagged(0) && m.next() == 1 && m.unlocked(1) && !m.unlocked(2), "a flag on node 1 opens node 2");
        check(m.flagNode == 0 && m.flagFresh && m.celebrating(), "the new flag goes up");
        for (int i = 0; i < 60 * 3; i++) m.update(DT);
        check(!m.celebrating(), "the flag raise ends");
        m.complete(1);
        check(m.flagCount() == 2 && m.walker.max == 2, "two flags, the marker may walk up to node 3");
    }

    static void replayGivesNoNewFlag() {
        MapState m = map(1, 0);
        m.complete(0);
        m.complete(1);
        int flags = m.flags();
        check(m.unlocked(0) && !m.complete(0) && m.flags() == flags && !m.flagFresh, "a replay of a flagged node plants no new flag");
        check(m.next() == 2, "a replay does not change the next node");
    }

    static void chapterComplete() {
        MapState m = map(3, 0);
        for (int i = 0; i < m.size() - 1; i++) {
            m.complete(i);
            check(!m.justCompleted, "not complete before the last flag (" + i + ")");
        }
        m.complete(m.size() - 1);
        check(m.allDone() && m.justCompleted && m.next() < 0 && m.frontier() == m.size() - 1, "every node flagged: the chapter is complete");
        MapState again = map(3, m.flags());
        again.complete(0);
        check(!again.justCompleted, "replaying a complete chapter does not celebrate again");
    }

    static void saveAndRestore() {
        MapState m = map(4, 0);
        for (int i = 0; i < 4; i++) m.complete(i);
        MapState back = map(4, m.flags());
        boolean same = true;
        for (int i = 0; i < m.size(); i++) same &= m.flagged(i) == back.flagged(i);
        check(same && back.next() == 4, "the saved flags come back the same");
        check(back.walker.pad() == 3, "the marker stands on the last node played (" + back.walker.pos + ")");
        check(map(4, 0).walker.pad() == 0, "a new map: the marker on the first node");
        check(map(4, -1).allDone() && map(4, -1).flags() == (1 << map(4, 0).size()) - 1, "extra bits of a bad save are dropped");
    }

    static void noMovementWithoutPress() {
        MapState m = map(2, 0b111);
        float p = m.walker.pos;
        for (int i = 0; i < 60 * 10; i++) m.update(DT);
        check(m.walker.pos == p && !m.walker.moving, "nobody touches: the marker never moves");
        m.walker.press(m.frontier());
        for (int i = 0; i < 5; i++) m.update(DT); // less than HOLD_DELAY
        m.walker.release();
        for (int i = 0; i < 60 * 2; i++) m.update(DT);
        check(m.walker.pos == p, "a short tap does not walk");
    }

    static void holdWalksAndReleaseStops() {
        MapState m = map(2, 0b111111);
        m.walker.place(2);
        m.walker.press(m.frontier());
        boolean moved = false, puffs = false;
        for (int i = 0; i < 40; i++) {
            m.update(DT);
            moved |= m.walker.moving;
            puffs |= !m.walker.puffs.isEmpty();
        }
        check(moved && m.walker.pos > 2.2f, "holding walks along the path (" + m.walker.pos + ")");
        m.walker.release();
        float p = m.walker.pos;
        for (int i = 0; i < 60 * 3; i++) m.update(DT);
        check(m.walker.pos == p && !m.walker.moving, "letting go stops the marker right there");
        check(puffs, "dust puffs on the steps while walking");
    }

    static void neverPastTheFrontierAndBackIsAllowed() {
        MapState m = map(1, 0b11); // next node: 3 (index 2)
        m.walker.press(99);
        for (int i = 0; i < 60 * 10; i++) m.update(DT);
        check(Math.abs(m.walker.pos - 2) < 1e-4f, "holding on never walks past the next node (" + m.walker.pos + ")");
        m.walker.release();
        m.walker.press(-5);
        for (int i = 0; i < 60 * 10; i++) m.update(DT);
        check(m.walker.pos == 0, "walking back along the finished nodes is allowed");
        m.walker.release();
    }

    static void stopsOnEveryPadAndSnaps() {
        MapState m = map(2, 0b1111);
        m.walker.place(0);
        m.walker.press(m.frontier());
        boolean paused = false;
        for (int i = 0; i < 60 * 3; i++) {
            m.update(DT);
            if (m.walker.pos == 1f && !m.walker.moving && m.walker.pressTime > MapWalker.HOLD_DELAY) paused = true;
        }
        check(paused, "passing a pad the marker stops on it for a moment");
        m.walker.release();
        m.walker.place(1);
        m.walker.pos = 1.9f;
        m.walker.release();
        check(m.walker.pad() == 2, "let go very close to a pad: it stands on the pad");
        m.walker.pos = 1.5f;
        m.walker.release();
        check(m.walker.pad() == -1 && m.enterable() == -1, "between two pads there is nothing to enter");
    }

    static void staysOnThePath() {
        for (int w : new int[]{240, 320, 420}) {
            MapLayout l = new MapLayout(10, w, 0, 0);
            float[] q = new float[2];
            boolean on = true, near = true;
            for (float p = 0; p <= 9; p += 0.05f) {
                l.point(p, q);
                on &= q[0] >= 2 && q[0] <= w - 2 && q[1] > 30 && q[1] < MapLayout.BAR_Y;
                near &= Math.abs(l.nearest(q[0], q[1]) - p) < 0.1f;
            }
            l.point(-3, q);
            check(Math.abs(q[0] - l.padX(0)) < 1e-3 && Math.abs(q[1] - l.padY(0)) < 1e-3, "a position before the path is the first pad (" + w + ")");
            check(on, "the whole path is on screen above the buttons at " + w);
            check(near, "the nearest path point of a path point is itself at " + w);
        }
        MapState m = map(5, 0b11111);
        MapLayout l = new MapLayout(m.size(), 320, 0, 0);
        m.walker.press(l.nearest(300, 170)); // a finger far from the path still leads along the path
        float[] q = new float[2];
        boolean on = true;
        for (int i = 0; i < 60 * 4; i++) {
            m.update(DT);
            on &= m.walker.pos >= 0 && m.walker.pos <= m.walker.max;
        }
        l.point(m.walker.pos, q);
        check(on && q[1] < MapLayout.BAR_Y, "the marker stays on the path between the first pad and the frontier");
    }

    static void hintNeverWalks() {
        MapState m = map(2, 0b1);
        float p = m.walker.pos;
        m.hint(1);
        for (int i = 0; i < 60 * 2; i++) m.update(DT);
        check(m.walker.pos == p && m.hintAt == 1, "a tap on the next pad shows the hand on the walk on arrow, no walking");
        m.hint(6);
        check(m.shakeNode == 6 && m.shakeTime > 0, "a tap on a locked pad shakes it");
        m.walker.place(1);
        m.hint(1);
        check(m.hintAt == 0 && m.enterable() == 1, "a tap on the pad under the marker points at ENTRAR");
    }

    static void idlePickerRules() {
        IdleAnimPicker day = new IdleAnimPicker(7, false), again = new IdleAnimPicker(7, false), night = new IdleAnimPicker(7, true);
        IdleAnim last = null;
        boolean repeat = false, yawn = false, same = true, gaps = true;
        Set<IdleAnim> seen = EnumSet.noneOf(IdleAnim.class), seenNight = EnumSet.noneOf(IdleAnim.class);
        for (int i = 0; i < 1000; i++) {
            IdleAnim a = day.next();
            same &= a == again.next();
            repeat |= a == last;
            yawn |= a == IdleAnim.YAWN;
            last = a;
            seen.add(a);
            seenNight.add(night.next());
            float gap = day.gap();
            again.gap();
            gaps &= gap >= 0.8f && gap <= 2f;
        }
        check(gaps, "idle gaps are 0.8 to 2 s");
        check(!repeat, "an idle show never repeats right away");
        check(!yawn, "no yawning by day");
        check(seenNight.contains(IdleAnim.YAWN) && seenNight.size() == IdleAnim.values().length, "every show by night, the yawn too");
        check(seen.size() == IdleAnim.values().length - 1, "every day show comes up (" + seen + ")");
        check(same, "the same seed gives the same shows");
        IdleAnimPicker other = new IdleAnimPicker(8, false);
        boolean differs = false;
        IdleAnimPicker base = new IdleAnimPicker(7, false);
        for (int i = 0; i < 20; i++) differs |= base.next() != other.next();
        check(differs, "another seed gives other shows");
    }

    static void idleShowsStartWhenLeftAlone() {
        MapState m = map(1, 0);
        for (int i = 0; i < 60; i++) m.update(DT);
        check(m.idle.anim[MapIdle.BOY] == null, "no idle show in the first second");
        boolean boy = false, comp = false;
        for (int i = 0; i < 60 * 6; i++) {
            m.update(DT);
            boy |= m.idle.anim[MapIdle.BOY] != null;
            comp |= m.idle.anim[MapIdle.COMPANION] != null;
        }
        check(boy && comp, "after about 2 s alone the boy and his companion put on little shows");
        m.walker.press(0);
        m.update(DT);
        check(m.idle.anim[MapIdle.BOY] == null && m.idle.still == 0, "a touch stops the show");
    }

    static void layoutFitsEveryScreen() {
        for (int w : new int[]{240, 270, 320, 360, 420}) {
            for (int n : new int[]{9, 10}) {
                for (int safe : new int[]{0, 12}) {
                    MapLayout l = new MapLayout(n, w, safe, safe);
                    boolean fit = true, apart = true, clearBar = true, found = true;
                    float[][] bar = {l.backRect(), l.forwardRect(), l.enterRect()};
                    for (int i = 0; i < n; i++) {
                        float x = l.padX(i), y = l.padY(i);
                        fit &= x - MapLayout.HIT >= safe && x + MapLayout.HIT <= w - safe && y - MapLayout.HIT > 22;
                        for (int j = i + 1; j < n; j++) apart &= Math.abs(l.padX(j) - x) > 2 * MapLayout.HIT || Math.abs(l.padY(j) - y) > 2 * MapLayout.HIT;
                        for (float[] r : bar) clearBar &= y + MapLayout.HIT < r[1];
                        found &= l.padAt(x, y) == i;
                    }
                    String at = w + " wide, " + n + " nodes, notch " + safe;
                    check(fit, "pads fit the screen at " + at);
                    check(apart, "pad tap boxes never overlap at " + at);
                    check(clearBar, "pads stay above the buttons at " + at);
                    check(found, "a tap on a pad finds it at " + at);
                    boolean buttons = bar[0][0] + bar[0][2] < bar[2][0] && bar[2][0] + bar[2][2] < bar[1][0]
                            && bar[0][0] >= safe && bar[1][0] + bar[1][2] <= w - safe && bar[2][1] + bar[2][3] <= Game.H;
                    check(buttons, "the hold arrows and ENTRAR fit side by side at " + at);
                    check(bar[0][2] >= 40 && bar[0][3] >= 32 && bar[2][3] >= 24, "big buttons for a small finger at " + at);
                }
            }
        }
    }

    static void check(boolean ok, String what) {
        if (!ok) {
            failures++;
            System.out.println("FAIL: " + what);
        } else {
            System.out.println("PASS " + what);
        }
    }
}
