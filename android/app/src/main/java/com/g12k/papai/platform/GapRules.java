package com.g12k.papai.platform;

import java.util.function.IntPredicate;

/** Where the boy can stand: the check made when a jump ends, and when he walks. */
public final class GapRules {
    private GapRules() {
    }

    /** Index of the plank under world x. */
    public static int plankAt(float x, float plankWidth) {
        return (int) Math.floor(x / plankWidth);
    }

    /** True when the plank under x holds a person (the caller knows the planks and the time). */
    public static boolean lands(float x, float plankWidth, IntPredicate standable) {
        return standable.test(plankAt(x, plankWidth));
    }

    /** True when a jump from takeoffX that travels this far ends on a plank that holds. */
    public static boolean clears(float takeoffX, float distance, float plankWidth, IntPredicate standable) {
        return lands(takeoffX + distance, plankWidth, standable);
    }
}
