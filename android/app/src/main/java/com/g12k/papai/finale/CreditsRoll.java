package com.g12k.papai.finale;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * End credits that scroll up like in films. Data driven: a list of lines, each with a kind (title, heading, name, thanks, gap).
 * The scroll position is a function of the time played. The first tap speeds the roll up, the second one skips it.
 * The finished event fires once. No Android classes, no link to the game class.
 */
public final class CreditsRoll {
    public static final int TITLE = 0, HEADING = 1, NAME = 2, THANKS = 3, GAP = 4;
    /** Pixels per second at the normal pace and after the first tap. */
    public static final float SLOW = 24f, FAST = 110f;
    /** The height a line takes, by kind. */
    private static final float[] HEIGHT = {22f, 14f, 12f, 20f, 14f};

    /** One line of the credits. */
    public static final class Line {
        public final int kind;
        public final String text;

        public Line(int kind, String text) {
            this.kind = kind;
            this.text = text;
        }
    }

    private final List<Line> lines;
    private final float[] top;
    private final float total;
    private final float viewH;
    private float scroll;
    private boolean fast, skipped, finished, eventPending;

    /** viewH: the height of the screen; the first line starts just below it. */
    public CreditsRoll(List<Line> lines, float viewH) {
        this.lines = Collections.unmodifiableList(new ArrayList<>(lines));
        this.viewH = viewH;
        top = new float[lines.size()];
        float y = 0;
        for (int i = 0; i < top.length; i++) {
            top[i] = y;
            y += heightOf(this.lines.get(i).kind);
        }
        total = y;
    }

    public static float heightOf(int kind) {
        return HEIGHT[Math.max(0, Math.min(HEIGHT.length - 1, kind))];
    }

    public int count() {
        return lines.size();
    }

    public Line line(int i) {
        return lines.get(i);
    }

    /** Pixels the credits must move from the first frame to the end: the screen height plus all the lines. */
    public float distance() {
        return viewH + total;
    }

    /** Seconds the whole roll takes with no tap. */
    public float duration() {
        return distance() / SLOW;
    }

    public void update(float dt) {
        if (finished) return;
        scroll += (fast ? FAST : SLOW) * dt;
        if (scroll >= distance()) finish();
    }

    /** First tap: faster. Second tap: skip to the end. */
    public void tap() {
        if (finished) return;
        if (fast) {
            skipped = true;
            finish();
        } else {
            fast = true;
        }
    }

    private void finish() {
        scroll = distance();
        finished = true;
        eventPending = true;
    }

    /** How far the credits have moved up, in pixels. */
    public float scroll() {
        return scroll;
    }

    /** The top of line i on the screen. */
    public float y(int i) {
        return viewH - scroll + top[i];
    }

    /** True when line i has any part inside the screen. */
    public boolean visible(int i) {
        float y = y(i);
        return y < viewH && y + heightOf(lines.get(i).kind) > 0;
    }

    public boolean fast() {
        return fast;
    }

    public boolean skipped() {
        return skipped;
    }

    public boolean finished() {
        return finished;
    }

    /** True once, the first time it is asked after the roll ended. */
    public boolean takeFinished() {
        boolean e = eventPending;
        eventPending = false;
        return e;
    }
}
