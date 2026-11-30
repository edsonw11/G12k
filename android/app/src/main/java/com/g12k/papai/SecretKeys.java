package com.g12k.papai;

/**
 * Keys won while playing that open secrets: one flag per node of every phase, "wordComplete" (all the letters of the
 * word of that run were collected). The same bit layout as the map flags (bit i = node i of the phase), so the phone
 * saves one number per phase. No Android classes.
 */
final class SecretKeys {
    private final int[] words;

    SecretKeys(int chapters) {
        words = new int[chapters + 1];
    }

    private boolean valid(int chapter, int node) {
        return chapter >= 1 && chapter < words.length && node >= 0 && node < 31;
    }

    /** The word of this node was completed at least once. */
    boolean wordComplete(int chapter, int node) {
        return valid(chapter, node) && (words[chapter] >> node & 1) != 0;
    }

    /** Records it; true when it was new. */
    boolean setWordComplete(int chapter, int node) {
        if (!valid(chapter, node) || wordComplete(chapter, node)) return false;
        words[chapter] |= 1 << node;
        return true;
    }

    /** The saved number of a phase (bit i = node i). */
    int wordBits(int chapter) {
        return chapter >= 1 && chapter < words.length ? words[chapter] : 0;
    }

    void loadWordBits(int chapter, int bits) {
        if (chapter >= 1 && chapter < words.length) words[chapter] = bits;
    }

    /** How many nodes of the phase have their word completed. */
    int wordCount(int chapter) {
        return Integer.bitCount(wordBits(chapter));
    }

    /** How many words were completed in the whole game. */
    int total() {
        int k = 0;
        for (int c = 1; c < words.length; c++) k += Integer.bitCount(words[c]);
        return k;
    }

    void clear() {
        java.util.Arrays.fill(words, 0);
    }
}
