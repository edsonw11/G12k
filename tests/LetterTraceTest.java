package com.g12k.papai;

/** The letter shapes and the finger tracing of a big dotted letter. */
public final class LetterTraceTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        boolean grids = true, counts = true;
        for (char ch = 'A'; ch <= 'Z'; ch++) {
            String[] r = LetterShapes.rows(ch);
            grids &= r != null && r.length == LetterShapes.H;
            for (String row : r) grids &= row.length() == LetterShapes.W && row.matches("[#.]+");
            int n = LetterShapes.pixels(ch);
            counts &= n >= 7 && n <= 21;
        }
        k.check(grids, "all 26 letters are 5 by 7 grids");
        k.check(counts, "every letter has between 7 and 21 pixels (enough to trace, not too many)");
        k.check(LetterShapes.rows('1') == null && !LetterShapes.has('a') && LetterShapes.pixels('?') == 0, "only A to Z have shapes");
        // the shapes of a few letters, to catch a typo that turns an L into an I
        k.check(LetterShapes.rows('L')[0].equals("#....") && LetterShapes.rows('L')[6].equals("#####"), "the L has its foot");
        k.check(LetterShapes.rows('I')[3].equals("..#.."), "the I has its stem");
        k.check(LetterShapes.rows('O')[3].equals("#...#") && !LetterShapes.rows('O')[3].equals(LetterShapes.rows('D')[0]), "the O is round");
        LetterTrace t = new LetterTrace('L', 100, 40, 9f);
        k.check(t.size() == LetterShapes.pixels('L') && t.litCount == 0 && !t.complete() && t.fraction() == 0f, "L starts with no dot lit");
        boolean inArea = true;
        for (int i = 0; i < t.size(); i++) inArea &= t.x[i] >= 100 && t.x[i] <= 145 && t.y[i] >= 40 && t.y[i] <= 103;
        k.check(inArea, "the dots lie in the 45 by 63 area");
        k.check(t.touch(5, 5) == 0, "a finger far away lights nothing");
        int first = t.touch(t.x[0], t.y[0]);
        k.check(first >= 1 && t.lit[0] && t.litCount == first, "a finger on a dot lights it");
        k.check(t.touch(t.x[0], t.y[0]) == 0, "a lit dot is not counted twice");
        int next = t.next();
        k.check(next > 0 && !t.lit[next], "the hint points at a dot not lit yet");
        // a stroke along the whole letter leaves no gaps even when the finger jumps fast
        LetterTrace s = new LetterTrace('A', 100, 40, 9f);
        s.stroke(100, 40, 100, 103);
        s.stroke(100, 103, 145, 103);
        s.stroke(145, 103, 145, 40);
        s.stroke(100, 72, 145, 72);
        s.stroke(100, 40, 145, 40);
        k.check(s.complete(), "strokes along the outline complete an A");
        LetterTrace few = new LetterTrace('H', 0, 0, 9f);
        int need = (int) Math.ceil(LetterTrace.NEED * few.size());
        for (int i = 0; i < need - 1; i++) {
            few.lit[i] = true;
            few.litCount++;
        }
        k.check(!few.complete(), "one dot short of the needed part is not complete");
        few.lit[need - 1] = true;
        few.litCount++;
        k.check(few.complete() && few.fraction() >= LetterTrace.NEED && few.fraction() < 1f, "most of the dots are enough, a small finger need not be exact");
        LetterTrace wide = new LetterTrace('I', 0, 0, 9f);
        wide.touch(wide.x[0], wide.y[0]);
        k.check(wide.litCount > 1, "a finger also lights the dots next to it (small hands are not exact)");
        LetterTrace none = new LetterTrace('?', 0, 0, 9f);
        k.check(none.size() == 0 && none.complete(), "a character without a shape is complete at once");
        t.lightAll();
        k.check(t.complete() && t.next() == -1, "lightAll lights everything");
        k.finish("LetterTraceTest");
    }
}
