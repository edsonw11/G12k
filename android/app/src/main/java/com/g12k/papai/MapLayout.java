package com.g12k.papai;

/**
 * Where everything sits on the chapter map (virtual pixels, viewW x 180): the level pads on a winding path in two rows
 * (left to right, a bend on the right, then back to the left), the path between them and the big buttons at the bottom.
 * A position on the path is a node index with a fraction ("2.5" is half way from pad 2 to pad 3). No Android classes.
 */
final class MapLayout {
    /** Radius of a level pad and half the size of its tap box (the box is bigger than the pad). */
    static final float PAD_R = 12f, HIT = 16f;
    /** Radius of a secret pad and half the size of its tap box. */
    static final float SECRET_R = 9f, SECRET_HIT = 13f;
    static final float ROW1 = 60f, ROW2 = 112f, WAVE = 5f, MARGIN = 26f;
    /** The bottom bar: hold arrows in the corners, ENTRAR in the middle. */
    static final float BAR_Y = 140f;
    private static final int SAMPLES = 24;

    final int n, w, safeL, safeR;
    private final float[] xs, ys, cx, cy;
    private final float left, right;

    MapLayout(int n, int viewW, int safeL, int safeR) {
        this.n = n;
        this.w = viewW;
        this.safeL = safeL;
        this.safeR = safeR;
        xs = new float[n];
        ys = new float[n];
        left = safeL + MARGIN;
        right = viewW - safeR - MARGIN;
        int top = topRow();
        for (int i = 0; i < n; i++) {
            boolean first = i < top;
            int k = first ? i : i - top, count = first ? top : n - top;
            float t = count <= 1 ? 0.5f : k / (float) (count - 1);
            xs[i] = first ? left + (right - left) * t : right - (right - left) * t;
            ys[i] = (first ? ROW1 : ROW2) + (i % 2 == 0 ? -WAVE : WAVE);
        }
        cx = new float[Math.max(0, n - 1)];
        cy = new float[Math.max(0, n - 1)];
        for (int k = 0; k < n - 1; k++) {
            float mx = (xs[k] + xs[k + 1]) / 2f, my = (ys[k] + ys[k + 1]) / 2f;
            if (k == top - 1) { // the bend on the right side
                cx[k] = Math.min(viewW - safeR - 4f, Math.max(xs[k], xs[k + 1]) + 24f);
                cy[k] = my;
            } else { // a gentle wave up and down between two pads of the same row
                cx[k] = mx;
                cy[k] = my + (k % 2 == 0 ? 9f : -9f);
            }
        }
    }

    /** True when it was made for that map and screen. */
    boolean fits(int n, int viewW, int safeL, int safeR) {
        return this.n == n && w == viewW && this.safeL == safeL && this.safeR == safeR;
    }

    /** Pads in the first row: the first half (the extra one goes on top). */
    int topRow() {
        return (n + 1) / 2;
    }

    float padX(int i) {
        return xs[i];
    }

    float padY(int i) {
        return ys[i];
    }

    /** The point of the path at position pos (clamped to the path) into out[0], out[1]. */
    void point(float pos, float[] out) {
        if (n == 1) {
            out[0] = xs[0];
            out[1] = ys[0];
            return;
        }
        float p = Math.max(0, Math.min(n - 1, pos));
        int k = Math.min(n - 2, (int) Math.floor(p));
        float t = p - k, u = 1 - t;
        out[0] = u * u * xs[k] + 2 * u * t * cx[k] + t * t * xs[k + 1];
        out[1] = u * u * ys[k] + 2 * u * t * cy[k] + t * t * ys[k + 1];
    }

    /** +1 when the path goes to the right at pos, -1 when it goes to the left (for the way the marker faces). */
    int headingX(float pos) {
        float[] a = new float[2], b = new float[2];
        float p = Math.max(0, Math.min(n - 1.01f, pos));
        point(p, a);
        point(p + 0.01f, b);
        return b[0] >= a[0] ? 1 : -1;
    }

    /** The path position nearest to a finger, so "hold on the path ahead" walks there. */
    float nearest(float px, float py) {
        float best = 0, bestD = Float.MAX_VALUE;
        float[] q = new float[2];
        int steps = Math.max(1, (n - 1) * SAMPLES);
        for (int s = 0; s <= steps; s++) {
            float pos = (n - 1) * s / (float) steps;
            point(pos, q);
            float d = (q[0] - px) * (q[0] - px) + (q[1] - py) * (q[1] - py);
            if (d < bestD) {
                bestD = d;
                best = pos;
            }
        }
        return best;
    }

    /**
     * A secret pad hangs in the free band between the two rows, half way to the next pad of the same row (the other way at
     * the end of a row), so it never covers the path or a pad.
     */
    float secretX(int anchor) {
        if (n < 2) return xs[0];
        boolean top = anchor < topRow();
        boolean hasNext = anchor + 1 < n && (anchor + 1 < topRow()) == top;
        int other = hasNext ? anchor + 1 : anchor - 1;
        return (xs[anchor] + xs[other]) / 2f;
    }

    float secretY(int anchor) {
        return (ROW1 + ROW2) / 2f;
    }

    /** The secret pad of a node under a finger (a little bigger than the pad, and it wins over the pads next to it). */
    boolean secretAt(int anchor, float px, float py) {
        return Math.abs(px - secretX(anchor)) <= SECRET_HIT && Math.abs(py - secretY(anchor)) <= SECRET_HIT;
    }

    /** The pad under a finger, or -1. */
    int padAt(float px, float py) {
        for (int i = 0; i < n; i++) if (Math.abs(px - xs[i]) <= HIT && Math.abs(py - ys[i]) <= HIT) return i;
        return -1;
    }

    /** Hold to walk back (bottom left). */
    float[] backRect() {
        return new float[]{left - MARGIN + 4, BAR_Y, 46, 36};
    }

    /** Hold to walk on (bottom right). */
    float[] forwardRect() {
        return new float[]{right + MARGIN - 50, BAR_Y, 46, 36};
    }

    /** ENTRAR: shows when the marker stands on a pad it can play. */
    float[] enterRect() {
        return new float[]{w / 2f - 52, BAR_Y + 6, 104, 28};
    }
}
