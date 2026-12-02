package com.g12k.papai;

import java.util.HashSet;
import java.util.Set;

/** The 5 phases: always the same story in the same order, the boss in the last one, the next phase button. */
public class ChapterTest {
    static int failed;

    static void check(boolean ok, String what) {
        System.out.println((ok ? "PASS " : "FAIL ") + what);
        if (!ok) failed++;
    }

    public static void main(String[] a) {
        Set<Integer> seen = new HashSet<>();
        for (int n = 1; n <= Chapter.COUNT; n++) {
            Chapter c = Chapter.of(n), again = Chapter.of(n);
            check(c.first == again.first && c.second == again.second && c.weather == again.weather, "phase " + n + " is always the same");
            check(c.first != c.second, "phase " + n + " has two different adventures");
            check(c.boss == (n == Chapter.COUNT), "phase " + n + ": boss only in the last one");
            check(c.landmarks.length >= 3, "phase " + n + " has famous places");
            check(c.plan().length > 5, "phase " + n + " has a plan for the menu");
            boolean school = false;
            for (String step : c.plan()) school |= step.equals("ESCOLA: SEMÁFORO" + (c.boss ? ", VILÃO, FESTA" : ""));
            check(school, "phase " + n + " names its school with the crossing and, in the last phase, the finale (ESCOLA: SEMÁFORO, VILÃO, FESTA)");
            check(!seen.contains(c.first) && !seen.contains(c.second), "phase " + n + " shows new adventures");
            seen.add(c.first);
            seen.add(c.second);
        }
        for (int k : Stages.ALL) check(Stages.create(k, BonusKit.game(320), 1) != null && !Stages.label(k).equals("?"), "stage " + k + " can be built and has a name");
        check(Chapter.of(9).number == Chapter.COUNT && Chapter.of(-1).number == 1, "phase numbers are clamped");
        Game g = new Game();
        g.chapterNo = 4;
        g.nextChapter();
        check(g.chapterNo == 5 && g.chapter.boss && g.mode == Game.Mode.MAP && g.map.chapter == 5, "the end button opens the map of the next phase");
        check(!g.hasNextChapter(), "the last phase has no next one");
        g.nextChapter();
        check(g.chapterNo == 1 && g.map.next() == 0, "after the last phase it starts again from the first map, no flags");
        if (failed > 0) {
            System.out.println("FAILED: " + failed);
            System.exit(1);
        }
        System.out.println("ChapterTest PASSED");
    }
}
