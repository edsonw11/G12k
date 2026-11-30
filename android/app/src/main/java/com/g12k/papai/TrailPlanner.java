package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The coin trails that show the way, as in the classic platformers: an arc of coins over a crate, a hole or a puddle
 * (jump here), a line that leads to a letter, a low line or a gentle wave over the empty stretches (run here: it is safe).
 * Seedable. A coin is never put inside an obstacle (nor where a walking friend will be when the pair gets there), never
 * over another coin, and every pattern is dropped whole when one of its coins does not fit. Dots are {x, y}: the top left
 * of a 10 x 10 coin, like the coins of Level. No Android classes.
 */
final class TrailPlanner {
    static final float COIN = 10f;
    /** Air around an obstacle where no coin goes. */
    static final float MARGIN = 4f;
    /** How far a walking friend drifts to the left before the pair gets there: dog, zombie and monster. */
    static final float DOG_DRIFT = 180f, WALKER_DRIFT = 70f;

    private final float ground;
    /** Blocked rectangles {left, right, top, bottom}: obstacles, with their margin and drift. */
    private final List<float[]> blocked = new ArrayList<>();
    /** Things that stay (coins, fruits, letters): nothing is put over them, no margin needed beyond a pixel or two. */
    private final List<float[]> keep = new ArrayList<>();

    TrailPlanner(float ground) {
        this.ground = ground;
    }

    /** The planner of the side scrolling path: blocks every obstacle of the list, keeps the coins and fruits where they are. */
    static TrailPlanner fromThings(List<Thing> things) {
        TrailPlanner p = new TrailPlanner(Game.GROUND);
        for (Thing t : things) {
            if (t.gone) continue;
            if (t.kind == Game.COIN || t.kind == Game.FRUIT || t.kind == Game.LOOSE) {
                p.keep(t.x, t.x + t.w, t.y, t.y + t.h);
            } else if (t.kind == Game.SPRING || t.kind == Game.BOOST) {
                p.block(t.x - 6, t.x + t.w + 6, t.y - 6, t.y + t.h); // a clear spot to land on and take off from
            } else {
                float drift = t.kind == Game.DOG ? DOG_DRIFT : t.kind == Game.ZOMBIE || t.kind == Game.MONSTER || t.kind == Game.THIEF ? WALKER_DRIFT : 0;
                p.block(t.x - drift, t.x + t.w, t.y - 2, t.y + t.h + 2);
            }
        }
        return p;
    }

    void block(float l, float r, float t, float b) {
        blocked.add(new float[]{l - MARGIN, r + MARGIN, t - MARGIN, b + MARGIN});
    }

    void keep(float l, float r, float t, float b) {
        keep.add(new float[]{l - 1, r + 1, t - 1, b + 1});
    }

    /** True when a rectangle touches no obstacle and no kept thing. */
    boolean free(float l, float r, float t, float b) {
        for (float[] o : blocked) if (l < o[1] && r > o[0] && t < o[3] && b > o[2]) return false;
        for (float[] o : keep) if (l < o[1] && r > o[0] && t < o[3] && b > o[2]) return false;
        return true;
    }

    boolean freeDot(float x, float y) {
        return free(x, x + COIN, y, y + COIN);
    }

    /** The free spot nearest to `want` (between lo and hi) for a thing half a width `half` wide at the height top..bottom, or NaN. */
    float freeX(float want, float lo, float hi, float half, float top, float bottom) {
        for (int d = 0; d <= hi - lo; d += 4) {
            for (int s = 0; s < 2; s++) {
                float x = want + (s == 0 ? d : -d);
                if (x < lo || x > hi) continue;
                if (free(x - half, x + half, top, bottom)) return x;
            }
        }
        return Float.NaN;
    }

    /** Remembers a letter (or anything placed later) so no coin goes over it. */
    void keepAt(float x, float y, float w, float h) {
        keep(x, x + w, y, y + h);
    }

    // ------------------------------------------------------------------ patterns

    /** An arc of seven coins over an obstacle centred at cx: rises from the ground height to `apex` above it and comes down. */
    private List<float[]> arc(float cx, float apexTop) {
        List<float[]> d = new ArrayList<>();
        float lowTop = ground - 16;
        for (int i = -3; i <= 3; i++) {
            float k = 1f - (i / 3.4f) * (i / 3.4f);
            d.add(new float[]{cx + i * 13 - COIN / 2, lowTop - (lowTop - apexTop) * k});
        }
        return d;
    }

    private List<float[]> line(float x0, int n, float step, float top) {
        List<float[]> d = new ArrayList<>();
        for (int i = 0; i < n; i++) d.add(new float[]{x0 + i * step, top});
        return d;
    }

    private List<float[]> wave(float x0, int n, float step, Random r) {
        List<float[]> d = new ArrayList<>();
        float mid = ground - 30, amp = 12 + r.nextInt(5);
        for (int i = 0; i < n; i++) d.add(new float[]{x0 + i * step, mid - (float) Math.sin(i * 0.9f) * amp});
        return d;
    }

    private boolean fits(List<float[]> dots, float lo, float hi, List<float[]> already) {
        for (float[] a : dots) {
            if (a[0] < lo || a[0] + COIN > hi || !freeDot(a[0], a[1])) return false;
            for (float[] b : already) if (a[0] < b[0] + COIN + 1 && a[0] + COIN + 1 > b[0] && a[1] < b[1] + COIN + 1 && a[1] + COIN + 1 > b[1]) return false;
        }
        return true;
    }

    /**
     * Plans the trails between x0 and x1. `jumpAt` are the centres of the obstacles to jump (they get an arc unless a coin
     * already hangs above them, see `guided`), `leads` are the letters {x, top}: a line of coins runs up to each.
     */
    List<float[]> plan(long seed, float x0, float x1, List<float[]> jumpAt, List<float[]> leads) {
        Random r = new Random(seed);
        List<float[]> out = new ArrayList<>();
        for (float[] j : jumpAt) {
            float cx = j[0];
            if (cx < x0 + 40 || cx > x1 - 40 || guided(cx)) continue;
            List<float[]> a = arc(cx, ground - 52 - r.nextInt(8));
            if (fits(a, x0, x1, out)) out.addAll(a);
        }
        for (float[] l : leads) { // up to four coins on the way to the letter, as low as the letter hangs
            List<float[]> d = new ArrayList<>();
            for (int i = 4; i >= 1; i--) {
                float[] dot = {l[0] - 8 - i * 15 - COIN / 2, l[1] + (LetterSet.H - COIN) / 2};
                if (fits(java.util.Collections.singletonList(dot), x0, x1, out)) d.add(dot);
            }
            out.addAll(d);
        }
        float x = x0 + 60 + r.nextInt(60);
        while (x < x1 - 120) { // the empty stretches: a low line (safe) or a wave (a few small jumps)
            int kind = r.nextInt(3);
            int n = 4 + r.nextInt(3);
            List<float[]> d = kind == 0 ? wave(x, n, 15, r) : line(x, n, 15, ground - 16);
            float len = n * 15f;
            if (fits(d, x0, x1, out)) {
                out.addAll(d);
                x += len + 120 + r.nextInt(120);
            } else {
                x += 40;
            }
        }
        return out;
    }

    /** A coin already hangs over this x above the ground reach (a hand made arc): no second arc. */
    private boolean guided(float cx) {
        for (float[] k : keep) {
            float mid = (k[0] + k[1]) / 2;
            if (Math.abs(mid - cx) < 36 && k[3] < ground - 36) return true;
        }
        return false;
    }
}
