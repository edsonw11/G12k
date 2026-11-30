package com.g12k.papai;

/**
 * Which secret doors of the map were entered and finished (they keep a star): one bit per node of every phase, the same
 * layout as the map flags and SecretKeys (bit i = node i). The phone saves one number per phase. No Android classes.
 */
final class SecretDoors {
    private final int[] bits;

    SecretDoors(int chapters) {
        bits = new int[chapters + 1];
    }

    private boolean valid(int chapter, int node) {
        return chapter >= 1 && chapter < bits.length && node >= 0 && node < 31;
    }

    boolean opened(int chapter, int node) {
        return valid(chapter, node) && (bits[chapter] >> node & 1) != 0;
    }

    /** Records it; true when it is the first time. */
    boolean markOpened(int chapter, int node) {
        if (!valid(chapter, node) || opened(chapter, node)) return false;
        bits[chapter] |= 1 << node;
        return true;
    }

    int bits(int chapter) {
        return chapter >= 1 && chapter < bits.length ? bits[chapter] : 0;
    }

    void load(int chapter, int value) {
        if (chapter >= 1 && chapter < bits.length) bits[chapter] = value;
    }

    void clear() {
        java.util.Arrays.fill(bits, 0);
    }
}
