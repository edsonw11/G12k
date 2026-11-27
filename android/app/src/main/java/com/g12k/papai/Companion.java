package com.g12k.papai;

/** One person who can take the boy to school: name, how they call him, what they say and how they react. */
final class Companion {
    final String name, call;
    /** What they say on a spring, a stomp, a boost, a bump (Game.E_*). */
    final String[] lines;
    /** Sprite height, for the speech bubble and the joined hands. */
    final float height;
    /** Grandmas: they shake with fright on springs and boosts. */
    final boolean scaredByThrills;
    /** Grandpa: a bump hurts his back. */
    final boolean soreBack;
    /** The cousins: pranks along the way (trash cans, doorbells, shirts, tricycle). */
    final boolean mischief;
    /** Beatriz and Pedro together: double mischief, puddle splashes. */
    final boolean trio;
    /** The text on the picker card (the trio card says OS 3). */
    final String label;

    Companion(String name, String call, String[] lines, float height, boolean scaredByThrills, boolean soreBack, boolean mischief) {
        this(name, call, lines, height, scaredByThrills, soreBack, mischief, false, name);
    }

    Companion(String name, String call, String[] lines, float height, boolean scaredByThrills, boolean soreBack, boolean mischief,
              boolean trio, String label) {
        this.name = name;
        this.call = call;
        this.lines = lines;
        this.height = height;
        this.scaredByThrills = scaredByThrills;
        this.soreBack = soreBack;
        this.mischief = mischief;
        this.trio = trio;
        this.label = label;
    }
}
