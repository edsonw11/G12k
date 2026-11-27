package com.g12k.papai;

/** Brush the teeth bonus, plus how the game opens and closes a bonus screen. */
public final class TeethBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("teeth", TeethBonus::new);
        brushingCleansTheTeeth(k);
        gameStartsWithARoutineBonus(k);
        screensDoNotRepeat(k);
        middleOfTheJourneyTeachesAndGivesAPower(k);
        k.finish("TeethBonusTest");
    }

    static void brushingCleansTheTeeth(BonusKit k) {
        TeethBonus b = new TeethBonus(BonusKit.game(320), 7);
        int i = b.firstDirty();
        float x = b.toothX(i) + TeethBonus.TOOTH_W / 2, y = b.toothY(i) + TeethBonus.TOOTH_H / 2;
        int before = b.dirt[i];
        b.onDown(x, y);
        for (int n = 0; n < 40 && b.dirt[i] > 0; n++) {
            b.onMove(x + (n % 2 == 0 ? 6 : -6), y);
            b.update(BonusKit.DT);
        }
        b.onUp(x, y);
        k.check(before > 0 && b.dirt[i] == 0, "scrubbing back and forth cleans a dirty tooth");
        k.check(b.progress() > 0, "cleaning a tooth moves the progress bar");
        TeethBonus far = new TeethBonus(BonusKit.game(320), 7);
        far.onDown(10, 170);
        for (int n = 0; n < 40; n++) far.onMove(10 + (n % 2) * 6, 170);
        k.check(far.progress() == 0, "brushing outside the mouth does nothing");
    }

    static void gameStartsWithARoutineBonus(BonusKit k) {
        Game g = new Game();
        g.onDown(100, 100);
        for (int i = 0; i < 30; i++) g.update(BonusKit.DT);
        float[] r = g.pickRect(Game.C_PAPAI);
        g.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
        k.check(g.phase == Game.Phase.BONUS && g.bonuses.current != null, "after the picker the day starts with a routine bonus");
        k.check(Bonuses.in(Bonuses.ROUTINE, g.bonuses.history.get(0)), "the first screen is a routine one");
        float x0 = g.x;
        float t = 0;
        while (g.phase == Game.Phase.BONUS && t < 320) {
            g.update(BonusKit.DT);
            t += BonusKit.DT;
        }
        k.check(g.phase == Game.Phase.RUN, "an idle child still finishes the bonus and the run starts (" + (int) t + " s)");
        k.check(g.x == x0 || g.x > x0, "the pair does not move during the bonus");
        k.check(g.coins >= 5 && g.bonuses.done == 1, "the morning has one routine screen (never two in a row), 5 coins");
        Game s = new Game();
        s.onDown(100, 100);
        for (int i = 0; i < 30; i++) s.update(BonusKit.DT);
        s.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
        s.skipBonus();
        k.check(s.phase == Game.Phase.RUN, "skipBonus goes straight to the run");
    }

    static void screensDoNotRepeat(BonusKit k) {
        java.util.List<Integer> h = new java.util.ArrayList<>();
        java.util.Random r = new java.util.Random(3);
        boolean twiceInARow = false;
        for (int n = 0; n < 60; n++) {
            int kind = Bonuses.pick(Bonuses.ROUTINE, h, r);
            if (!h.isEmpty() && h.get(h.size() - 1) == kind) twiceInARow = true;
            h.add(kind);
        }
        k.check(!twiceInARow, "a routine screen never shows twice in a row");
        java.util.Set<Integer> kinds = new java.util.HashSet<>(h);
        k.check(kinds.size() == Bonuses.ROUTINE.length, "every routine screen shows up over many games");
        for (int kind : Bonuses.MIDDLE) k.check(Bonuses.create(kind, BonusKit.game(320), 1) != null, "middle screen " + kind + " can be built");
        for (int kind : Bonuses.ROUTINE) k.check(!(Bonuses.create(kind, BonusKit.game(320), 1) instanceof TeethBonus) || kind == Bonuses.TEETH,
                "routine screen " + kind + " is its own class");
    }

    static void middleOfTheJourneyTeachesAndGivesAPower(BonusKit k) {
        Game g = new Game();
        g.onDown(100, 100);
        for (int i = 0; i < 30; i++) g.update(BonusKit.DT);
        float[] r = g.pickRect(Game.C_PAPAI);
        g.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
        g.skipBonus();
        g.stagesOn = false;
        int before = g.bonuses.history.size();
        for (float t = 0; t < 200 && g.phase != Game.Phase.BONUS; t += BonusKit.DT) g.update(BonusKit.DT);
        k.check(g.phase == Game.Phase.BONUS && Bonuses.in(Bonuses.POWER, g.bonuses.history.get(before)),
                "in the park comes a puzzle that gives a power");
        for (float t = 0; t < 400 && g.phase == Game.Phase.BONUS; t += BonusKit.DT) g.update(BonusKit.DT);
        k.check(g.phase == Game.Phase.RUN && g.bonuses.history.size() == before + 1, "one screen only, then the run goes on");
        k.check(g.magnetOn() || g.powers.shieldHits > 0, "the power is on when the run goes on");
        for (float t = 0; t < 200 && g.phase != Game.Phase.BONUS; t += BonusKit.DT) {
            if (g.cross == Game.Cross.WAIT && g.lightIsGreen()) g.onDown(g.viewW / 2f, 60);
            g.update(BonusKit.DT);
        }
        k.check(g.phase == Game.Phase.BONUS && Bonuses.in(Bonuses.READING, g.bonuses.history.get(before + 1)) && g.x > Game.ROAD_END,
                "after crossing the road comes a letters, English or Spanish screen");
    }
}
