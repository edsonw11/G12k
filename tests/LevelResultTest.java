package com.g12k.papai;

/** Stars of the clear card: one for finishing, one for coins (or half the letters), one for few hits, a bonus for the word. */
public final class LevelResultTest {
    public static void main(String[] args) {
        StageKit k = new StageKit();
        LevelResult worst = new LevelResult(0, 20, 0, 6, 9, 0);
        k.check(worst.stars() == 1, "nothing collected and many hits: still one star (finishing counts)");
        k.check(new LevelResult(0, 20, 0, 0, 5, 0).stars() == 1, "an adventure with no letters, many hits: one star");
        k.check(new LevelResult(20, 20, 0, 6, 9, 0).stars() == 2 && new LevelResult(20, 20, 0, 6, 9, 0).coinStar(), "enough coins: two stars");
        k.check(new LevelResult(19, 20, 0, 6, 9, 0).stars() == 1, "one coin short: no coin star");
        k.check(new LevelResult(0, 20, 3, 6, 9, 0).coinStar() && new LevelResult(0, 20, 3, 6, 9, 0).stars() == 2, "half of the letters count as the coin star");
        k.check(new LevelResult(0, 20, 2, 6, 9, 0).stars() == 1, "a third of the letters is not enough");
        k.check(new LevelResult(0, 20, 0, 6, 1, 0).stars() == 2 && new LevelResult(0, 20, 0, 6, 1, 0).cleanStar(), "one hit or none: the clean star");
        k.check(new LevelResult(0, 20, 0, 6, 2, 0).stars() == 1, "two hits lose it");
        LevelResult best = new LevelResult(30, 20, 6, 6, 0, 0);
        k.check(best.wordComplete() && best.stars() == 4 && best.stars() == LevelResult.MAX_STARS, "everything: four stars, the fourth is the word");
        k.check(new LevelResult(30, 20, 5, 6, 0, 0).stars() == 3, "five letters of six: three stars");
        k.check(new LevelResult(30, 20, 0, 0, 0, 0).stars() == 3 && !new LevelResult(30, 20, 0, 0, 0, 0).wordComplete(), "no letters in the level: the word star does not exist");
        LevelResult odd = new LevelResult(-4, 0, 9, 6, -1, -2);
        k.check(odd.coins == 0 && odd.coinGoal == 1 && odd.lettersGot == 6 && odd.hits == 0 && odd.photos == 0, "odd numbers are clamped");
        int min = 9, max = 0;
        for (int c = 0; c <= 40; c += 5) for (int l = 0; l <= 6; l++) for (int h = 0; h < 6; h++) {
            int s = new LevelResult(c, 20, l, 6, h, 0).stars();
            min = Math.min(min, s);
            max = Math.max(max, s);
        }
        k.check(min == 1 && max == LevelResult.MAX_STARS, "over every combination the stars stay in 1 to 4");
        boolean monotonic = true;
        for (int l = 0; l < 6; l++) for (int h = 0; h < 5; h++) for (int c = 0; c < 40; c++) {
            monotonic &= new LevelResult(c + 1, 20, l, 6, h, 0).stars() >= new LevelResult(c, 20, l, 6, h, 0).stars();
            monotonic &= new LevelResult(c, 20, l + 1, 6, h, 0).stars() >= new LevelResult(c, 20, l, 6, h, 0).stars();
            monotonic &= new LevelResult(c, 20, l, 6, h, 0).stars() >= new LevelResult(c, 20, l, 6, h + 1, 0).stars();
        }
        k.check(monotonic, "more coins or letters never lose a star, more hits never gain one");
        RunTally t = new RunTally();
        t.observe(5, true);
        k.check(t.gained == 0 && t.hits == 0, "a tally that did not begin counts nothing");
        t.begin(10);
        t.observe(14, true);
        t.observe(11, true);
        t.observe(11, true);
        t.observe(16, false);
        t.observe(12, false);
        k.check(t.gained == 9 && t.hits == 1, "the tally counts the rises as coins and a fall as a hit only when asked (" + t.gained + ", " + t.hits + ")");
        t.hit();
        k.check(t.hits == 2, "a hit counted by the rules");
        t.stop();
        t.hit();
        t.observe(99, true);
        k.check(t.hits == 2 && t.gained == 9, "stopped: nothing more is counted");
        k.finish("LevelResultTest");
    }
}
