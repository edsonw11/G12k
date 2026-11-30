package com.g12k.papai;

/** The clear card timeline: it fills in, ends by itself in at most 6 s, and a tap skips ahead (never before the guard). */
public final class ClearCardTest {
    static final float DT = 1f / 60f;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        for (int stars = 1; stars <= 4; stars++) {
            LevelResult r = stars == 1 ? new LevelResult(0, 20, 0, 6, 9, 0) : stars == 2 ? new LevelResult(25, 20, 0, 6, 9, 0)
                    : stars == 3 ? new LevelResult(25, 20, 0, 6, 0, 0) : new LevelResult(25, 20, 6, 6, 0, 2);
            ClearCard c = new ClearCard(r);
            k.check(r.stars() == stars, "the test result has " + stars + " stars");
            k.check(c.starsShown() == 0 && c.coinsShown() == 0 && c.lettersShown() == 0 && !c.allShown() && !c.done(), stars + " stars: starts empty");
            int shownLast = 0, coinLast = 0, letterLast = 0;
            boolean grows = true, flagDrops = c.flag() == 0;
            float t = 0;
            for (; t < 12 && !c.done(); t += DT) {
                c.update(DT);
                grows &= c.starsShown() >= shownLast && c.coinsShown() >= coinLast && c.lettersShown() >= letterLast && c.starsShown() - shownLast <= 1;
                shownLast = c.starsShown();
                coinLast = c.coinsShown();
                letterLast = c.lettersShown();
            }
            k.check(c.done() && t <= ClearCard.MAX + 0.05f, stars + " stars: ends by itself at " + t + " s (max " + ClearCard.MAX + ")");
            k.check(grows, stars + " stars: stars, coins and letters only grow, one star at a time");
            k.check(c.starsShown() == stars && c.coinsShown() == r.coins && c.lettersShown() == r.lettersGot && c.allShown(), stars + " stars: everything is shown at the end");
            k.check(flagDrops && c.flag() == 1f, stars + " stars: the flag drops in");
            k.check(c.endAt() <= ClearCard.MAX && c.endAt() > c.allShownAt() - 0.001f, stars + " stars: it waits a moment after everything is shown");
        }
        LevelResult r = new LevelResult(25, 20, 6, 6, 0, 0);
        ClearCard c = new ClearCard(r);
        c.update(0.2f);
        c.tap();
        k.check(c.time == 0.2f && !c.done() && !c.allShown(), "a tap in the first moments is ignored (the tap that ended the run)");
        c.update(1.0f);
        c.tap();
        k.check(c.allShown() && !c.done() && c.starsShown() == 4 && c.lettersShown() == 6 && c.coinsShown() == 25, "the first tap shows everything at once");
        c.tap();
        k.check(c.done(), "the next tap goes on");
        ClearCard idle = new ClearCard(new LevelResult(0, 20, 0, 0, 3, 0));
        float s = 0;
        while (!idle.done() && s < 20) {
            idle.update(DT);
            s += DT;
        }
        k.check(idle.done() && s < 6.1f, "a child who never taps leaves the card by itself (" + s + " s)");
        k.check(idle.lettersShown() == 0, "an adventure without letters shows none");
        k.finish("ClearCardTest");
    }
}
