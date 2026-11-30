package com.g12k.papai;

/** The word keys: one flag per node and phase, saved as one number per phase like the map flags. */
public final class SecretKeysTest {
    public static void main(String[] args) {
        StageKit k = new StageKit();
        SecretKeys s = new SecretKeys(Chapter.COUNT);
        k.check(s.total() == 0 && !s.wordComplete(1, 2) && s.wordBits(1) == 0, "starts with no key");
        k.check(s.setWordComplete(1, 2) && s.wordComplete(1, 2), "a completed word sets its node");
        k.check(!s.setWordComplete(1, 2), "the same key is not new the second time");
        k.check(!s.wordComplete(1, 3) && !s.wordComplete(2, 2), "other nodes and phases stay without a key");
        k.check(s.wordBits(1) == 4, "node 2 is bit 2");
        s.setWordComplete(1, 4);
        s.setWordComplete(5, 9);
        k.check(s.wordCount(1) == 2 && s.total() == 3, "counts per phase and in total");
        SecretKeys t = new SecretKeys(Chapter.COUNT);
        for (int c = 1; c <= Chapter.COUNT; c++) t.loadWordBits(c, s.wordBits(c));
        k.check(t.wordComplete(1, 2) && t.wordComplete(1, 4) && t.wordComplete(5, 9) && t.total() == 3, "what the phone saved loads back");
        k.check(!s.setWordComplete(0, 1) && !s.setWordComplete(6, 1) && !s.setWordComplete(1, -1) && !s.setWordComplete(1, 31), "out of range is ignored");
        k.check(!s.wordComplete(0, 0) && !s.wordComplete(99, 0) && s.wordBits(99) == 0, "reading out of range is false");
        s.loadWordBits(99, 5);
        k.check(s.total() == 3, "loading out of range is ignored");
        s.clear();
        k.check(s.total() == 0, "clear forgets every key");
        k.finish("SecretKeysTest");
    }
}
