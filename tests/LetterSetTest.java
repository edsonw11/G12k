package com.g12k.papai;

/** The letters of a run: collecting in any order, the mask kept by a checkpoint, the word completing once. */
public final class LetterSetTest {
    public static void main(String[] args) {
        StageKit k = new StageKit();
        LetterSet s = new LetterSet(WordPicker.forChapter(1));
        k.check(s.size() == 6 && s.gotCount() == 0 && !s.complete() && s.mask() == 0, "ESCOLA: six letters, none caught");
        s.place(2, 800, 114);
        k.check(s.x[2] == 800 && s.y[2] == 114, "a letter can be placed");
        k.check(s.collect(3) && s.got(3) && s.gotCount() == 1 && s.letter(3).equals("O"), "the fourth letter is the O");
        k.check(!s.collect(3) && s.gotCount() == 1, "a letter counts once");
        k.check(s.lastIndex == 3 && s.lastTime == 0, "the last one caught pops on the strip");
        s.update(0.5f);
        k.check(s.lastTime == 0.5f, "the pop timer runs");
        s.collect(0);
        k.check(s.mask() == 0b001001, "any order: the mask has bits 0 and 3");
        LetterSet t = new LetterSet(WordPicker.forChapter(1));
        t.restore(s.mask());
        k.check(t.got(0) && t.got(3) && !t.got(1) && t.gotCount() == 2, "restore puts the letters of a checkpoint back");
        t.restore(0);
        k.check(t.gotCount() == 0, "restore of nothing empties it");
        for (int i = 0; i < 6; i++) {
            k.check(!s.complete() || i > 0, "not complete before the last");
            s.collect(i);
        }
        k.check(s.complete() && s.gotCount() == 6, "all six: the word is complete");
        LetterSet papai = new LetterSet(WordPicker.forChapter(4));
        k.check(papai.size() == 5 && papai.letter(0).equals("P") && papai.letter(2).equals("P"), "PAPAI repeats letters: they are told apart by their place");
        papai.collect(0);
        k.check(papai.got(0) && !papai.got(2), "catching the first P does not catch the second");
        k.finish("LetterSetTest");
    }
}
