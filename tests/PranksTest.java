package com.g12k.papai;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** The trio's pranks: three beats, variety, spacing, short, skippable, choice, rhythm, hiding bonus. */
public class PranksTest {
    static final float DT = 1f / 60f;
    static int failed;

    static void check(boolean ok, String what) {
        System.out.println((ok ? "PASS " : "FAIL ") + what);
        if (!ok) failed++;
    }

    /** What a played run looked like. */
    static final class Log {
        final List<PrankKind> kinds = new ArrayList<>();
        final List<Float> startTimes = new ArrayList<>(), lengths = new ArrayList<>();
        boolean finished, sawChoiceB, choiceMatched = true, sawRhythm, rhythmFull;
        int coins0, hideBonus, banners;
        float maxHold;
    }

    /** Plays the journey. tapper false means the child never taps; forceFast skips the 25 s wait to see all the kinds. */
    static Log play(boolean tapper, boolean hideToo, boolean forceFast) {
        Game g = GameTest.started(Game.C_TRIO);
        Log log = new Log();
        float time = 0, holdStart = -1, tapStart = -1, nextTap = 0;
        Pranks.Phase prev = Pranks.Phase.IDLE;
        int flip = 0;
        for (int i = 0; i < 60 * 600 && g.mode == Game.Mode.PLAY; i++) {
            if (g.phase == Game.Phase.DRIVE) GameTest.steer(g);
            else if (GameTest.shouldJump(g)) g.onDown(150, 100);
            else g.onUp();
            Pranks p = g.pranks;
            float now = time;
            if (tapper && p.target != null) {
                switch (p.phase) {
                    case SETUP:
                        if (p.phaseTime > 0.3f) {
                            boolean right = (flip++ % 2) == 1;
                            p.doIt(right ? g.viewW - 40 : 40, 100);
                            if (p.kind.choice) {
                                if (right) log.sawChoiceB = true;
                                log.choiceMatched &= p.choiceB == right;
                            }
                        }
                        break;
                    case ACTION:
                        if (now >= nextTap) {
                            p.doIt(100, 100);
                            nextTap = now + 0.25f;
                        }
                        break;
                    case HIDE:
                        if (hideToo && p.phaseTime > 0.5f) p.doIt(100, 100);
                        break;
                    default:
                        break;
                }
            }
            if (forceFast && (p.phase == Pranks.Phase.PASSED || p.phase == Pranks.Phase.IDLE)) { // loop the street so the run is long enough for every kind
                p.sinceLast = Pranks.GAP;
                if (g.x > 3000) {
                    g.x = 700;
                    p.phase = Pranks.Phase.IDLE;
                }
            }
            g.update(DT);
            time += DT;
            if (p.phase == Pranks.Phase.SETUP && prev != Pranks.Phase.SETUP) {
                log.kinds.add(p.kind);
                log.startTimes.add(time);
                holdStart = time;
            }
            if (p.phase == Pranks.Phase.ACTION && prev == Pranks.Phase.SETUP) tapStart = time;
            if (p.phase == Pranks.Phase.ACTION && p.kind.taps > 1) log.sawRhythm = true;
            if (p.phase == Pranks.Phase.PAYOFF && prev == Pranks.Phase.ACTION && p.kind.taps > 1 && p.taps >= p.kind.taps) log.rhythmFull = true;
            if (p.phase == Pranks.Phase.PASSED && prev != Pranks.Phase.PASSED && prev != Pranks.Phase.IDLE && holdStart >= 0) {
                log.lengths.add(prev == Pranks.Phase.SETUP || tapStart < holdStart ? 0f : time - tapStart);
                holdStart = -1;
            }
            prev = p.phase;
            log.maxHold = Math.max(log.maxHold, p.target != null ? p.phaseTime : 0);
        }
        log.finished = g.mode == Game.Mode.END;
        log.hideBonus = g.pranks.hidden;
        log.banners = g.pranks.count;
        return log;
    }

    public static void main(String[] args) {
        Log fast = play(true, true, true);
        Set<PrankKind> seen = EnumSet.noneOf(PrankKind.class);
        seen.addAll(fast.kinds);
        check(fast.kinds.size() >= 12, "a street looped many times gives many pranks (" + fast.kinds.size() + ")");
        check(seen.size() >= 6, "at least 6 different prank kinds in one run (" + seen + ")");
        boolean twice = false;
        for (int i = 1; i < fast.kinds.size(); i++) if (fast.kinds.get(i) == fast.kinds.get(i - 1)) twice = true;
        check(!twice, "never the same prank twice in a row");
        float longest = 0;
        for (float l : fast.lengths) longest = Math.max(longest, l);
        check(!fast.lengths.isEmpty() && longest < 6f, "each prank, from the first tap to the run, is under 6 s (longest " + longest + " s)");
        check(fast.maxHold <= Pranks.SETUP_MAX + 0.01f + 3f, "the trio never waits too long in one beat");
        check(fast.sawRhythm && fast.rhythmFull, "the chalk drawing is a three tap rhythm and full taps are noticed");
        check(!fast.sawChoiceB || fast.choiceMatched, "the second icon is picked by tapping the right half");
        check(fast.hideBonus >= 1, "hiding in time gives a bonus (" + fast.hideBonus + " times)");

        Log normal = play(true, false, false);
        boolean spaced = true;
        for (int i = 1; i < normal.startTimes.size(); i++) spaced &= normal.startTimes.get(i) - normal.startTimes.get(i - 1) >= Pranks.GAP;
        check(normal.finished && normal.kinds.size() >= 2, "a normal run has a few pranks (" + normal.kinds.size() + ")");
        check(spaced, "at most one prank every " + (int) Pranks.GAP + " s of run");
        check(normal.hideBonus == 0, "no tap on the bush means no hiding bonus, and nobody is punished");

        Log idle = play(false, false, false);
        check(idle.finished, "a child who never taps skips every prank and still reaches the school");
        check(idle.maxHold <= Pranks.SETUP_MAX + 0.05f, "an ignored prank is skipped after " + Pranks.SETUP_MAX + " s (" + idle.maxHold + ")");

        Game g = GameTest.started(Game.C_TRIO);
        g.pranks.sinceLast = Pranks.GAP;
        for (int i = 0; i < 60 * 30 && g.pranks.target == null; i++) { GameTest.shouldJump(g); g.update(DT); }
        check(g.pranks.target != null && g.pranks.phase == Pranks.Phase.SETUP, "they stop in front of the prank, SETUP");
        int coins = g.coins;
        float x0 = g.x;
        PrankKind k = g.pranks.kind;
        g.onDown(150, 100); // the old one tap path: the first icon
        check(g.pranks.phase == Pranks.Phase.ACTION || g.pranks.phase == Pranks.Phase.PAYOFF, "one tap starts the ACTION");
        for (int i = 0; i < 60 && g.pranks.phase != Pranks.Phase.PAYOFF; i++) {
            if (k.taps > 1) g.pranks.doIt(100, 100);
            g.update(DT);
        }
        check(g.pranks.phase == Pranks.Phase.PAYOFF && g.coins > coins && g.pranks.bannerTime > 0 && g.pranks.banner.startsWith("TRAVESSURA"),
                "PAYOFF: coins and the TRAVESSURA! banner");
        check(g.x == x0, "they stand still during the show");
        for (int i = 0; i < 60 * 6 && g.pranks.target != null; i++) g.update(DT);
        check(g.pranks.target == null && g.boostTime > 0, "after the hiding window they run off");
        check(g.pranks.combo == 1, "combo counts the pranks done");

        if (failed > 0) {
            System.out.println("FAILED: " + failed);
            System.exit(1);
        }
        System.out.println("PranksTest PASSED");
    }
}
