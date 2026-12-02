package com.g12k.papai.combat;

/**
 * The shooting goal of the helicopter stage: rules only, no Android classes. The stage ends when the child has hit
 * TARGET_HITS targets (a correct answer or an enemy drone) or flown to the end, whichever comes first. A wrong
 * answer never counts.
 */
public final class HeliGoalRules {
    public static final int TARGET_HITS = 8;

    private final int goal;
    private int hits;

    public HeliGoalRules() {
        this(TARGET_HITS);
    }

    public HeliGoalRules(int goal) {
        this.goal = Math.max(1, goal);
    }

    /** One more target hit. Returns true only on the hit that reaches the goal. */
    public boolean hit() {
        if (hits >= goal) return false;
        hits++;
        return hits == goal;
    }

    public int hits() {
        return hits;
    }

    public int goal() {
        return goal;
    }

    /** Targets still to hit (the number drawn next to the target icon). */
    public int remaining() {
        return goal - hits;
    }

    public boolean reached() {
        return hits >= goal;
    }
}
