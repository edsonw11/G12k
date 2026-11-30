package com.g12k.papai;

import java.util.List;

/**
 * Tapping the river life of the bridge: a leaping fish and a flying gull each give a coin when the child taps them, so there is
 * something to do between the jumps. Pure rules, no Android classes. A tap near a creature always counts (generous radius), the
 * nearest one wins, and a creature gives its coin only once.
 */
final class BridgeTaps {
    static final float FISH_R = 17f, GULL_R = 19f;
    static final int NONE = 0, FISH = 1, GULL = 2;

    int fishTapped, gullTapped;
    /** Where the last tap hit (world x, screen y), for the pop the stage shows. */
    float hitX, hitY;

    /** The world x and the screen y of a leaping fish. */
    static float fishX(BridgeStage.Fish f) {
        return f.x0 + f.vx * f.t;
    }

    static float fishY(BridgeStage.Fish f) {
        return BridgeStage.WATER_Y - BridgeStage.fishHeight(f);
    }

    /** True while the fish is in the air (above the water) and not tapped yet. */
    static boolean fishTappable(BridgeStage.Fish f) {
        return !f.tapped && BridgeStage.fishHeight(f) > 4f;
    }

    /** A tap at world x wx, screen y sy. Marks the creature and returns FISH, GULL or NONE. */
    int tap(List<BridgeStage.Fish> fishes, List<BridgeStage.Gull> gulls, float wx, float sy) {
        BridgeStage.Fish bestF = null;
        BridgeStage.Gull bestG = null;
        float best = Float.MAX_VALUE;
        for (BridgeStage.Fish f : fishes) {
            if (!fishTappable(f)) continue;
            float d = dist2(wx - fishX(f), sy - fishY(f));
            if (d <= FISH_R * FISH_R && d < best) {
                best = d;
                bestF = f;
                bestG = null;
            }
        }
        for (BridgeStage.Gull g : gulls) {
            if (g.tapped) continue;
            float d = dist2(wx - g.x, sy - g.y);
            if (d <= GULL_R * GULL_R && d < best) {
                best = d;
                bestG = g;
                bestF = null;
            }
        }
        if (bestF != null) {
            bestF.tapped = true;
            fishTapped++;
            hitX = fishX(bestF);
            hitY = fishY(bestF);
            return FISH;
        }
        if (bestG != null) {
            bestG.tapped = true;
            gullTapped++;
            hitX = bestG.x;
            hitY = bestG.y;
            return GULL;
        }
        return NONE;
    }

    private static float dist2(float dx, float dy) {
        return dx * dx + dy * dy;
    }
}
