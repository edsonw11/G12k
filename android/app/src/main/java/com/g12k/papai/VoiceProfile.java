package com.g12k.papai;

/**
 * The voice color of one person: a pitch, a speech rate and the slot used to pick one of the engine voices.
 * People are numbered like Blink: -1 is the boy, 0..7 are the companions (Game.C_PAPAI to Game.C_BIA).
 * The narration keeps the neutral voice.
 */
final class VoiceProfile {
    static final int BOY = -1;
    static final float MIN_PITCH = 0.5f, MAX_PITCH = 1.6f, MIN_RATE = 0.6f, MAX_RATE = 1.3f;

    final String name;
    final float pitch, rate;
    /** Which of the good voices of the language this person prefers (taken modulo the number of voices). */
    final int slot;

    private VoiceProfile(String name, float pitch, float rate, int slot) {
        this.name = name;
        this.pitch = pitch;
        this.rate = rate;
        this.slot = slot;
    }

    /** The neutral, warm voice of the words and the narration. */
    static final VoiceProfile NARRATOR = new VoiceProfile("narrator", 1.08f, 0.9f, 0);

    private static final VoiceProfile[] COMPANIONS = {
        new VoiceProfile("papai", 0.85f, 0.92f, 1), // deep and calm
        new VoiceProfile("mamae", 1.18f, 0.86f, 2), // warm and gentle
        new VoiceProfile("vovo_a", 1.0f, 0.78f, 3), // soft and slow
        new VoiceProfile("vovo_b", 1.25f, 0.78f, 2), // thin and worried
        new VoiceProfile("vovo", 0.65f, 0.72f, 1), // the deepest and slowest
        new VoiceProfile("tia", 1.28f, 1.05f, 3), // bright and lively
        new VoiceProfile("pedro", 1.15f, 1.12f, 0), // the fast prankster
        new VoiceProfile("bia", 1.5f, 0.98f, 2), // high and cheerful
    };
    private static final VoiceProfile BOY_PROFILE = new VoiceProfile("boy", 1.35f, 1.0f, 0); // high and fast, the kid

    /** Number of distinct people with their own voice (the boy and the 8 companions). */
    static final int PEOPLE = 9;

    /** Profile of a person: -1 the boy, 0..7 the companions; anything else (the trio, unknown) is the narrator. */
    static VoiceProfile person(int who) {
        if (who == BOY) return BOY_PROFILE;
        if (who >= 0 && who < COMPANIONS.length) return COMPANIONS[who];
        return NARRATOR;
    }

    /**
     * Who says a speech bubble line. who 0 is the companion (the trio speaks with Pedro), 1 is the boy,
     * 2 is the second cousin of the trio (Bia).
     */
    static VoiceProfile ofBubble(int bubbleWho, int companion) {
        if (bubbleWho == 1) return person(BOY);
        if (bubbleWho == 2) return person(Game.C_BIA);
        return person(companion == Game.C_TRIO ? Game.C_PEDRO : companion);
    }

    /** True when pitch and rate are inside the range every engine plays without distortion. */
    boolean inRange() {
        return pitch >= MIN_PITCH && pitch <= MAX_PITCH && rate >= MIN_RATE && rate <= MAX_RATE;
    }

    /** How far apart two voices sound: pitch and rate differences added up. */
    static float distance(VoiceProfile a, VoiceProfile b) {
        return Math.abs(a.pitch - b.pitch) + Math.abs(a.rate - b.rate);
    }
}
