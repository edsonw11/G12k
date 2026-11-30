package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Picks the next idle animation at random: never the same one twice in a row, the yawn only at night, the same order for
 * the same seed (so the tests can check it). No Android classes.
 */
final class IdleAnimPicker {
    private final Random rnd;
    private final List<IdleAnim> pool = new ArrayList<>();
    private IdleAnim last;

    IdleAnimPicker(long seed, boolean night) {
        rnd = new Random(seed);
        for (IdleAnim a : IdleAnim.values()) if (night || !a.nightOnly) pool.add(a);
    }

    IdleAnim next() {
        IdleAnim a;
        do {
            a = pool.get(rnd.nextInt(pool.size()));
        } while (a == last && pool.size() > 1);
        last = a;
        return a;
    }

    /** A pause between two animations, 0.8 to 2 seconds. */
    float gap() {
        return 0.8f + rnd.nextFloat() * 1.2f;
    }
}
