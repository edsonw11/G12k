package com.g12k.papai;

/**
 * The idle shows on the map: when nobody touches the screen for AFTER seconds and the marker stands still, the boy and
 * his companion each play random little animations (IdleAnimPicker), with pauses in between. Any touch or step stops
 * them. No Android classes.
 */
final class MapIdle {
    static final float AFTER = 2f;
    /** Actors: the boy and the companion. */
    static final int BOY = 0, COMPANION = 1;

    private final IdleAnimPicker[] pickers;
    final IdleAnim[] anim = new IdleAnim[2];
    final float[] time = new float[2];
    private final float[] gap = new float[2];
    /** Seconds without a touch or a step. */
    float still;

    MapIdle(long seed, boolean night) {
        pickers = new IdleAnimPicker[]{new IdleAnimPicker(seed, night), new IdleAnimPicker(seed * 31 + 7, night)};
        gap[COMPANION] = 0.7f; // the companion starts a little later, so the two are not in step
    }

    /** busy: a finger is down or the marker walks. */
    void update(float dt, boolean busy) {
        if (busy) {
            still = 0;
            for (int i = 0; i < 2; i++) {
                anim[i] = null;
                time[i] = 0;
            }
            gap[COMPANION] = 0.7f;
            gap[BOY] = 0;
            return;
        }
        still += dt;
        if (still < AFTER) return;
        for (int i = 0; i < 2; i++) {
            if (anim[i] != null) {
                time[i] += dt;
                if (time[i] >= anim[i].duration) {
                    anim[i] = null;
                    gap[i] = pickers[i].gap();
                }
            } else if ((gap[i] -= dt) <= 0) {
                anim[i] = pickers[i].next();
                time[i] = 0;
            }
        }
    }

    /** 0..1 through the current animation of an actor (0 when none). */
    float progress(int actor) {
        return anim[actor] == null ? 0 : Math.min(1f, time[actor] / anim[actor].duration);
    }
}
