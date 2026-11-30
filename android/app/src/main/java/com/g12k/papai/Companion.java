package com.g12k.papai;

/** One person who can take the boy to school: name, how they call him, what they say and how they react. */
final class Companion {
    final String name, call;
    /** The keys of what they say on a spring, a stomp, a boost, a bump (Game.E_*), see line(). */
    final String[] lineKeys;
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

    Companion(String name, String call, String[] lineKeys, float height, boolean scaredByThrills, boolean soreBack, boolean mischief) {
        this(name, call, lineKeys, height, scaredByThrills, soreBack, mischief, false, name);
    }

    Companion(String name, String call, String[] lineKeys, float height, boolean scaredByThrills, boolean soreBack, boolean mischief,
              boolean trio, String label) {
        this.name = name;
        this.call = call;
        this.lineKeys = lineKeys;
        this.height = height;
        this.scaredByThrills = scaredByThrills;
        this.soreBack = soreBack;
        this.mischief = mischief;
        this.trio = trio;
        this.label = label;
    }

    /** What they say for the event (Game.E_*), in the language of the game. */
    String line(int event) {
        return Lines.get(lineKeys[event]);
    }
}
