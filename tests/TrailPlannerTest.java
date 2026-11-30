package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The coin trails: arcs over obstacles, lines to the letters, safe lines and waves; never inside an obstacle, over many seeds. */
public final class TrailPlannerTest {
    static final float G = Game.GROUND;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        syntheticFields(k);
        archOverACrate(k);
        leadsToLetters(k);
        realLevels(k, -1);
        for (long levelSeed : new long[]{0, 41}) realLevels(k, levelSeed); // the seeds whose random extra zombies were stomped out of the way
        sweepLevelSeeds(k);
        k.finish("TrailPlannerTest");
    }

    static boolean overlap(float[] dot, float l, float r, float t, float b) {
        return dot[0] < r && dot[0] + TrailPlanner.COIN > l && dot[1] < b && dot[1] + TrailPlanner.COIN > t;
    }

    static void syntheticFields(StageKit k) {
        int bad = 0, empty = 0, dots = 0, dup = 0, outside = 0;
        for (long seed = 1; seed <= 400; seed++) {
            Random r = new Random(seed * 31);
            TrailPlanner p = new TrailPlanner(G);
            List<float[]> boxes = new ArrayList<>(), jumps = new ArrayList<>();
            for (int i = 0; i < 12; i++) {
                float x = 100 + r.nextInt(2400);
                float w = 8 + r.nextInt(24), h = 4 + r.nextInt(20);
                boxes.add(new float[]{x, x + w, G - h, G});
                p.block(x, x + w, G - h, G);
                if (r.nextBoolean()) jumps.add(new float[]{x + w / 2, G - h});
            }
            for (int i = 0; i < 8; i++) { // coins already there
                float x = 100 + r.nextInt(2400), y = G - 16 - r.nextInt(60);
                boxes.add(new float[]{x, x + 10, y, y + 10});
                p.keep(x, x + 10, y, y + 10);
            }
            List<float[]> leads = new ArrayList<>();
            leads.add(new float[]{600 + r.nextInt(200), G - 36});
            List<float[]> plan = p.plan(seed, 80, 2600, jumps, leads);
            dots += plan.size();
            if (plan.isEmpty()) empty++;
            for (float[] d : plan) {
                for (float[] b : boxes) if (overlap(d, b[0], b[1], b[2], b[3])) bad++;
                if (d[0] < 80 || d[0] + TrailPlanner.COIN > 2600 || d[1] < 0 || d[1] + TrailPlanner.COIN > G) outside++;
            }
            for (int i = 0; i < plan.size(); i++) {
                for (int j = i + 1; j < plan.size(); j++) {
                    float[] a = plan.get(i), b = plan.get(j);
                    if (Math.abs(a[0] - b[0]) < TrailPlanner.COIN && Math.abs(a[1] - b[1]) < TrailPlanner.COIN) dup++;
                }
            }
            List<float[]> again = p.plan(seed, 80, 2600, jumps, leads);
            boolean same = again.size() == plan.size();
            for (int i = 0; same && i < plan.size(); i++) same = again.get(i)[0] == plan.get(i)[0] && again.get(i)[1] == plan.get(i)[1];
            if (!same) bad += 1000;
        }
        k.check(bad == 0, "400 random fields: no coin ever overlaps an obstacle or a coin that was already there (" + bad + ")");
        k.check(dup == 0, "400 random fields: no two planned coins overlap (" + dup + ")");
        k.check(outside == 0, "400 random fields: every coin is on screen height and inside the range (" + outside + ")");
        k.check(empty == 0 && dots > 400 * 8, "every field gets trails (" + dots + " coins, " + empty + " empty)");
        TrailPlanner p = new TrailPlanner(G);
        List<float[]> a = p.plan(1, 0, 3000, new ArrayList<float[]>(), new ArrayList<float[]>());
        List<float[]> b = p.plan(2, 0, 3000, new ArrayList<float[]>(), new ArrayList<float[]>());
        boolean differ = a.size() != b.size();
        for (int i = 0; !differ && i < a.size(); i++) differ = a.get(i)[0] != b.get(i)[0] || a.get(i)[1] != b.get(i)[1];
        k.check(differ, "another seed gives another trail");
        k.check(new TrailPlanner(G).plan(5, 0, 150, new ArrayList<float[]>(), new ArrayList<float[]>()).isEmpty(), "a range too short for a trail gets none");
    }

    static void archOverACrate(StageKit k) {
        TrailPlanner p = new TrailPlanner(G);
        p.block(500, 512, G - 12, G);
        List<float[]> jumps = new ArrayList<>();
        jumps.add(new float[]{506, G - 12});
        List<float[]> plan = p.plan(3, 100, 1000, jumps, new ArrayList<float[]>());
        float apex = G, left = 9999, right = -1;
        int near = 0;
        for (float[] d : plan) {
            if (Math.abs(d[0] - 501) < 45) {
                near++;
                apex = Math.min(apex, d[1]);
                left = Math.min(left, d[0]);
                right = Math.max(right, d[0]);
            }
        }
        k.check(near >= 7 && apex < G - 45 && left < 480 && right > 520, "an arc of seven coins rises over the crate (apex " + apex + ", " + near + " coins)");
        boolean clear = true;
        for (float[] d : plan) clear &= !overlap(d, 500, 512, G - 12, G);
        k.check(clear, "no coin of the arc is inside the crate");
        TrailPlanner q = new TrailPlanner(G);
        q.block(500, 512, G - 12, G);
        q.keep(496, 506, G - 66, G - 56); // a hand made arc hangs there already
        List<float[]> second = q.plan(3, 100, 1000, jumps, new ArrayList<float[]>());
        int over = 0;
        for (float[] d : second) if (Math.abs(d[0] - 501) < 36 && d[1] < G - 36) over++;
        k.check(over == 0, "a crate that already has a hand made arc gets no second one");
        TrailPlanner t = new TrailPlanner(G);
        t.block(500, 512, G - 12, G);
        t.block(530, 560, G - 60, G - 20); // something hangs next to it where the arc would go
        int arcs = 0;
        for (long seed = 1; seed <= 30; seed++) { // a range too short for waves and lines: only the arc could put coins here
            for (float[] d : t.plan(seed, 440, 570, jumps, new ArrayList<float[]>())) arcs++;
        }
        k.check(arcs == 0, "an arc that does not fit is dropped whole, never half an arc (" + arcs + " coins)");
    }

    static void leadsToLetters(StageKit k) {
        TrailPlanner p = new TrailPlanner(G);
        List<float[]> leads = new ArrayList<>();
        leads.add(new float[]{800, G - 36});
        p.keepAt(794, G - 36, 12, 14);
        List<float[]> plan = p.plan(7, 300, 1400, new ArrayList<float[]>(), leads);
        int line = 0;
        boolean level = true, before = true;
        for (float[] d : plan) {
            if (d[0] > 720 && d[0] < 800 && Math.abs(d[1] - (G - 36 + 2)) < 1.5f) line++;
            if (d[0] >= 790 && d[0] <= 810 && d[1] < G - 20) before = false;
        }
        k.check(line >= 4, "four coins lead up to the letter at its height (" + line + ")");
        k.check(before, "no coin sits on the letter itself");
        p.block(740, 780, G - 30, G);
        List<float[]> blocked = p.plan(7, 300, 1400, new ArrayList<float[]>(), leads);
        boolean ok = true;
        for (float[] d : blocked) ok &= !overlap(d, 740, 780, G - 30, G);
        k.check(ok, "the lead in leaves out the coins that would fall in an obstacle");
        float free = p.freeX(760, 700, 900, 8, G - 36, G - 22);
        k.check(!Float.isNaN(free) && (free - 8 >= 784 || free + 8 <= 736) && free >= 700 && free <= 900, "freeX finds the nearest free spot for a letter (" + free + ")");
        k.check(Float.isNaN(p.freeX(760, 745, 775, 8, G - 36, G - 22)), "freeX says NaN when the whole range is taken");
    }

    /** Many random level layouts (the extra zombies, monsters and boxes of the later phases): no trail coin on a thing still there. */
    static void sweepLevelSeeds(StageKit k) {
        int failing = 0;
        for (long levelSeed = 0; levelSeed < 60; levelSeed++) failing += overlaps(levelSeed);
        k.check(failing == 0, "over 60 random level layouts no trail coin overlaps a thing (" + failing + ")");
    }

    static void realLevels(StageKit k, long levelSeed) {
        String tag = levelSeed < 0 ? "" : " (level seed " + levelSeed + ")";
        int bad = overlaps(levelSeed);
        k.check(bad == 0, "real levels: no trail coin overlaps a thing, a coin, or the ground of a walking friend (" + bad + ")" + tag);
        if (levelSeed < 0) realLevelsCounts(k);
    }

    /** Trail coins that overlap a thing still on the level (a thing already gone is not there, the planner skips it too). */
    static int overlaps(long levelSeed) {
        int bad = 0;
        for (int ch = 1; ch <= Chapter.COUNT; ch++) {
            for (int who = 0; who < Game.COMPANIONS; who++) {
                Game g = new Game();
                if (levelSeed >= 0) g.bonuses.rnd = new Random(levelSeed);
                g.chapterNo = ch;
                g.companion = who;
                g.reset();
                TrailPlanner p = TrailPlanner.fromThings(g.things);
                List<float[]> jumps = jumpsOf(g);
                for (long seed = 1; seed <= 6; seed++) {
                    for (float[] d : p.plan(seed * 977 + ch, Game.START_X + 60, Game.STOP_X - 150, jumps, new ArrayList<float[]>())) bad += overlapsThing(g, d);
                }
            }
        }
        return bad;
    }

    static List<float[]> jumpsOf(Game g) {
        List<float[]> jumps = new ArrayList<>();
        for (Thing t : g.things) if (t.kind == Game.BOX || t.kind == Game.PUDDLE || t.kind == Game.HOLE) jumps.add(new float[]{t.x + t.w / 2, t.y});
        return jumps;
    }

    static int overlapsThing(Game g, float[] d) {
        int bad = 0;
        for (Thing t : g.things) {
            if (t.gone) continue;
            float drift = t.kind == Game.DOG ? TrailPlanner.DOG_DRIFT : t.kind == Game.ZOMBIE || t.kind == Game.MONSTER || t.kind == Game.THIEF ? TrailPlanner.WALKER_DRIFT : 0;
            if (t.kind == Game.COIN || t.kind == Game.FRUIT || t.kind == Game.LOOSE) {
                if (overlap(d, t.x, t.x + t.w, t.y, t.y + t.h)) bad++;
            } else if (overlap(d, t.x - drift, t.x + t.w, t.y, t.y + t.h)) {
                bad++;
            }
        }
        return bad;
    }

    static void realLevelsCounts(StageKit k) {
        int total = 0, arcsOverPuddle = 0, levels = 0, tooMany = 0;
        for (int ch = 1; ch <= Chapter.COUNT; ch++) {
            for (int who = 0; who < Game.COMPANIONS; who++) {
                Game g = new Game();
                g.chapterNo = ch;
                g.companion = who;
                g.reset();
                levels++;
                TrailPlanner p = TrailPlanner.fromThings(g.things);
                List<float[]> jumps = jumpsOf(g);
                for (long seed = 1; seed <= 6; seed++) {
                    List<float[]> plan = p.plan(seed * 977 + ch, Game.START_X + 60, Game.STOP_X - 150, jumps, new ArrayList<float[]>());
                    total += plan.size();
                    if (plan.size() > 160) tooMany++;
                    for (float[] d : plan) {
                        for (float[] j : jumps) if (Math.abs(d[0] - j[0]) < 40 && d[1] < G - 40) arcsOverPuddle++;
                    }
                }
            }
        }
        k.check(levels == Chapter.COUNT * Game.COMPANIONS && total > 0, "every phase and companion level gets trails (" + total + " coins)");
        k.check(tooMany == 0, "a trail never floods a level (more than 160 coins in one plan: " + tooMany + ")");
        k.check(arcsOverPuddle > 50, "the obstacles to jump get high coins over them (" + arcsOverPuddle + ")");
    }
}
