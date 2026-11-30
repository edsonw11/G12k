package com.g12k.papai;

/**
 * The map with the special stages on: every node of a chapter in order. The adventures are their own nodes (never in the
 * middle of a run), the flight comes with the airport in RUA 2, and nothing starts without its node (strict).
 */
public final class StageJourneyTest {
    /**
     * The longest node an idle child can take: RUA 2 is a fine, a second ride, the flight and the jeep (up to about 520 s
     * measured over 120 seeds; the game never gets stuck, it is only a long trip). A node over this is a real hang.
     */
    static final float NODE_BUDGET = 600f;
    /** The whole last chapter for an idle child (about 900 s at the worst seed measured). */
    static final float CHAPTER_BUDGET = 1000f;
    /** Seeds that once made RUA 2 run past 400 s (fine, then the flight or the helicopter). */
    static final long[] LONG_RUA2_SEEDS = {0, 3, 11, 20, 23};
    static final int SWEEP_SEEDS = 40;

    /** A game on the map of `chapterNo` with every random pick (stages, flight, roads) drawn from `seed`. */
    static Game seeded(int who, int chapterNo, long seed) {
        Game g = MapBot.toMap(who);
        g.bonuses.rnd = new java.util.Random(seed);
        g.bonuses.on = false;
        g.strict = true;
        if (chapterNo > 1) g.devOpenMap(chapterNo);
        return g;
    }

    /** An idle child plays the whole chapter: the bot with its result and the time of the longest node. */
    static MapBot idleChapter(int who, int chapterNo, long seed) {
        Game g = seeded(who, chapterNo, seed);
        MapBot child = new MapBot(false, true);
        child.finished = child.playChapter(g, NODE_BUDGET);
        return child;
    }

    static void checkSweep(BonusKit k, int who, int chapterNo, long from, long count) {
        int failed = 0;
        long firstBad = -1;
        for (long s = from; s < from + count; s++) {
            MapBot child = idleChapter(who, chapterNo, s);
            if (!child.finished || child.seconds > CHAPTER_BUDGET) {
                failed++;
                if (firstBad < 0) firstBad = s;
            }
        }
        k.check(failed == 0, "an idle child flags every node of chapter " + chapterNo + " within " + (int) NODE_BUDGET
                + " s per node over " + count + " seeds (failed " + failed + ", first seed " + firstBad + ")");
    }

    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        // the bot plays well: fruits, the pickup and the tickets in RUA 2, so the airport flight
        Game g = MapBot.toMap(Game.C_PAPAI);
        g.bonuses.on = false;
        g.strict = true;
        MapBot bot = new MapBot(true, true);
        k.check(bot.playChapter(g, 400), "with the stages on the bot flags every node of chapter 1 (" + (int) bot.seconds + " s)");
        Chapter c = Chapter.of(1);
        k.check(bot.stages.indexOf(c.first) >= 0 && bot.stages.indexOf(c.second) > bot.stages.indexOf(c.first),
                "the two adventures are played from their nodes, in order " + bot.stages);
        k.check(bot.stages.contains(Stages.FLIGHT) || bot.stages.contains(Stages.HELICOPTER) || !g.flew,
                "the flight from the airport is part of RUA 2 " + bot.stages);
        // an idle child on the last chapter: the boss at the school gate, no special stage outside its node
        Game idle = seeded(Game.C_MAMAE, Chapter.COUNT, 1);
        MapBot child = new MapBot(false, true);
        k.check(child.playChapter(idle, NODE_BUDGET), "an idle child flags every node of the last chapter (" + (int) child.seconds + " s)");
        Chapter last = Chapter.of(Chapter.COUNT);
        k.check(child.stages.contains(last.first) && child.stages.contains(last.second) && child.stages.contains(Stages.BOSS),
                "the last chapter: both adventures and the boss at the ESCOLA node " + child.stages);
        // the seeds that used to fail one run in three: RUA 2 with a fine, then the flight or the helicopter
        for (long seed : LONG_RUA2_SEEDS) {
            MapBot slow = idleChapter(Game.C_MAMAE, Chapter.COUNT, seed);
            k.check(slow.finished && slow.seconds <= CHAPTER_BUDGET,
                    "seed " + seed + ": the idle child ends the last chapter (" + (int) slow.seconds + " s) " + slow.stages);
        }
        checkSweep(k, Game.C_MAMAE, Chapter.COUNT, 100, SWEEP_SEEDS);
        checkSweep(k, Game.C_PAPAI, 1, 100, SWEEP_SEEDS);
        k.finish("StageJourneyTest");
    }
}
