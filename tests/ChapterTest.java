package com.g12k.papai;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** The 5 phases: random adventures that do not repeat, the boss in the last one, the next phase button. */
public class ChapterTest {
    static int failed;

    static void check(boolean ok, String what) {
        System.out.println((ok ? "PASS " : "FAIL ") + what);
        if (!ok) failed++;
    }

    public static void main(String[] a) {
        Random r = new Random(5);
        List<Integer> recent = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        boolean repeat = false, twoSame = false;
        Chapter prev = null;
        for (int n = 0; n < 60; n++) {
            Chapter c = Chapter.make(n % Chapter.COUNT + 1, r, recent);
            if (c.first == c.second) twoSame = true;
            if (prev != null && (c.first == prev.first || c.first == prev.second || c.second == prev.first || c.second == prev.second)) repeat = true;
            seen.add(c.first);
            seen.add(c.second);
            check(c.boss == (c.number == Chapter.COUNT), "phase " + c.number + ": boss only in the last one");
            prev = c;
        }
        check(!twoSame, "the two adventures of a phase are different");
        check(!repeat, "a phase never repeats an adventure of the phase before");
        check(seen.size() == Stages.ON_FOOT.length, "every adventure shows up over many phases (" + seen.size() + ")");
        for (int k : Stages.ON_FOOT) check(Stages.create(k, BonusKit.game(320), 1) != null, "adventure " + k + " can be built");
        check(Chapter.make(9, r, recent).number == Chapter.COUNT && Chapter.make(-1, r, recent).number == 1, "phase numbers are clamped");
        Game g = new Game();
        g.chapterNo = 4;
        g.nextChapter();
        check(g.chapterNo == 5 && g.chapter.boss, "the end button goes to the next phase");
        check(!g.hasNextChapter(), "the last phase has no next one");
        g.nextChapter();
        check(g.chapterNo == 1, "after the last phase it starts again from the first");
        if (failed > 0) {
            System.out.println("FAILED: " + failed);
            System.exit(1);
        }
        System.out.println("ChapterTest PASSED");
    }
}
