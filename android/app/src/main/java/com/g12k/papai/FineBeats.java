package com.g12k.papai;

/**
 * The tap beats of the fine cutscene: every step after the arrival waits for one big tap on a glowing target (wave to the
 * officer, open the door, stamp the ticket, honk the tow truck, press the hook, send it away, say goodbye). Pure rules, no
 * Android classes. Kind by design: after HINT_AFTER seconds of waiting a hand shows the target, after ASSIST_AFTER seconds the
 * beat is done for the child, so a child who does nothing still sees the whole scene.
 */
final class FineBeats {
    /** Where inside each step it waits (seconds into the step). Negative means no beat in that step. */
    static final float[] HOLD = {-1f, 1.0f, 0.15f, 1.65f, 1.6f, 0.5f, 0.05f, 1.0f};
    static final String[] LABEL = {"", "OI!", "ABRIR!", "CARIMBA!", "BIBI!", "GANCHO!", "VAI!", "TCHAU!"};
    static final float HINT_AFTER = 2f, ASSIST_AFTER = 7f, RADIUS = 30f;

    private final boolean[] taken = new boolean[HOLD.length];
    private float waited;
    private boolean assisted;
    int count, assists;

    /** The seconds a step may run before the beat: HOLD, or no limit when the step has no beat or it was taken. */
    boolean blocks(int step, float stepT) {
        return HOLD[step] >= 0f && !taken[step] && stepT >= HOLD[step];
    }

    /** True while the step stands still on its beat. */
    boolean waiting(int step, float stepT) {
        return blocks(step, stepT);
    }

    /** Time passes on the beat. Returns true when the beat was done for the child (the assist). */
    boolean update(float dt, int step, float stepT) {
        if (!blocks(step, stepT)) {
            waited = 0f;
            return false;
        }
        waited += dt;
        if (waited >= ASSIST_AFTER) {
            take(step);
            assisted = true;
            assists++;
            return true;
        }
        return false;
    }

    /** A tap at x,y. True when it hit the target of the beat the step is waiting on. */
    boolean tap(int step, float stepT, float x, float y, float tx, float ty) {
        if (!blocks(step, stepT)) return false;
        float dx = x - tx, dy = y - ty;
        if (dx * dx + dy * dy > RADIUS * RADIUS) return false;
        take(step);
        return true;
    }

    private void take(int step) {
        taken[step] = true;
        waited = 0f;
        count++;
    }

    boolean hint() {
        return waited >= HINT_AFTER;
    }

    float waited() {
        return waited;
    }

    boolean taken(int step) {
        return taken[step];
    }

    boolean assisted() {
        return assisted;
    }

    static String label(int step) {
        return LABEL[step];
    }

    static int total() {
        int n = 0;
        for (float h : HOLD) if (h >= 0f) n++;
        return n;
    }
}
