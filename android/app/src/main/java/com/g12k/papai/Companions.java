package com.g12k.papai;

/** Everybody on the picker, in the order of Game.C_*. Their lines are keys of the lines files (companion.<who>.spring, stomp, boost, bump). */
final class Companions {
    static final Companion[] ALL = {
        new Companion("PAPAI", "FILHO", new String[]{"companion.dad.spring", "companion.dad.stomp", "companion.dad.boost", "companion.dad.bump"}, 32, false, false, false),
        new Companion("MAMÃE", "FILHO", new String[]{"companion.mom.spring", "companion.mom.stomp", "companion.mom.boost", "companion.mom.bump"}, 32, false, false, false),
        new Companion("VOVÓ", "NETINHO", new String[]{"companion.grandma_a.spring", "companion.grandma_a.stomp", "companion.grandma_a.boost", "companion.grandma_a.bump"}, 34, true, false, false),
        new Companion("VOVÓ", "NETINHO", new String[]{"companion.grandma_b.spring", "companion.grandma_b.stomp", "companion.grandma_b.boost", "companion.grandma_b.bump"}, 25, true, false, false),
        new Companion("VOVÔ", "NETINHO", new String[]{"companion.grandpa.spring", "companion.grandpa.stomp", "companion.grandpa.boost", "companion.grandpa.bump"}, 34, false, true, false),
        new Companion("TIA", "SOBRINHO", new String[]{"companion.aunt.spring", "companion.aunt.stomp", "companion.aunt.boost", "companion.aunt.bump"}, 32, false, false, false),
        new Companion("PEDRO", "PRIMO", new String[]{"companion.pedro.spring", "companion.pedro.stomp", "companion.pedro.boost", "companion.pedro.bump"}, 24, false, false, true),
        new Companion("BIA", "PRIMO", new String[]{"companion.bia.spring", "companion.bia.stomp", "companion.bia.boost", "companion.bia.bump"}, 24, false, false, true),
        new Companion("PRIMOS", "PRIMO", new String[]{"companion.cousins.spring", "companion.cousins.stomp", "companion.cousins.boost", "companion.cousins.bump"}, 24, false, false, true, true, "OS 3"),
    };

    private Companions() {
    }

    static Companion get(int i) {
        return ALL[i];
    }
}
