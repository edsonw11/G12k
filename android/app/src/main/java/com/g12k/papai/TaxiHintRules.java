package com.g12k.papai;

/** What the taxi screen shows and when: one speech bubble at a time, and the hint arrows only once the passenger is on board. No Android classes. */
final class TaxiHintRules {
    static final int NONE = 0, LEARN = 1, ANIMAL = 2, LINE = 3;
    static final float HINT_UNTIL = 9f, IDLE_HINT = 2.5f;

    private TaxiHintRules() {
    }

    /** The single bubble to draw: the drop off card first, then a crossing animal's name, then the passenger line. */
    static int bubble(boolean learn, boolean animal, boolean line) {
        return learn ? LEARN : animal ? ANIMAL : line ? LINE : NONE;
    }

    /** The arrows wait for the end of boarding and for the passenger line to go away; they come back when the child is idle. */
    static boolean showArrows(boolean boarding, boolean riding, boolean finished, boolean lineShown, float time, float idle) {
        if (boarding || !riding || finished || lineShown) return false;
        return time < HINT_UNTIL || idle > IDLE_HINT;
    }
}
