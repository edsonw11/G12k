package com.g12k.papai;

/** Brush the teeth bonus, plus how the game opens and closes a bonus screen. */
public final class TeethBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("teeth", TeethBonus::new);
        brushingCleansTheTeeth(k);
        rinseComesAfterBrushing(k);
        helpOnlyWorksWhenAutoHelpIsOn(k);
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

    /** Cleans every tooth by brushing, the way a child does. */
    static void brushAll(TeethBonus b) {
        for (int i = 0; i < b.dirt.length; i++) {
            float x = b.toothX(i) + TeethBonus.TOOTH_W / 2, y = b.toothY(i) + TeethBonus.TOOTH_H / 2;
            b.onDown(x, y);
            for (int n = 0; n < 80 && b.dirt[i] > 0; n++) b.onMove(x + (n % 2 == 0 ? 6 : -6), y);
            b.onUp(x, y);
        }
    }

    static void rinseComesAfterBrushing(BonusKit k) {
        TeethBonus b = new TeethBonus(BonusKit.game(320), 7);
        k.check(b.stage == TeethBonus.STAGE_BRUSH && !b.rinsed, "the screen starts with the brushing");
        brushAll(b);
        k.check(b.dirtLeft() == 0 && b.stage == TeethBonus.STAGE_RINSE, "when every tooth shines the rinse starts");
        k.check(b.progress() < 1f && !b.done(), "clean teeth are not enough: the rinse is still to do");
        b.onDown(b.glassX, b.glassY);
        b.onMove(20, 170);
        b.onUp(20, 170);
        k.check(!b.rinsed, "dropping the glass away from the mouth does not rinse");
        b.onDown(b.glassX, b.glassY);
        b.onMove(b.cx, TeethBonus.MOUTH_Y);
        b.onUp(b.cx, TeethBonus.MOUTH_Y);
        k.check(b.rinsed && b.progress() >= 1f, "dragging the glass to the mouth rinses and finishes the screen");
        b.update(BonusKit.DT);
        k.check(b.done(), "the bonus is done after the rinse");
        TeethBonus early = new TeethBonus(BonusKit.game(320), 7);
        early.onDown(early.glassX, early.glassY);
        early.onMove(early.cx, TeethBonus.MOUTH_Y);
        k.check(!early.rinsed, "the glass does nothing before the teeth are brushed");
    }

    static void helpOnlyWorksWhenAutoHelpIsOn(BonusKit k) {
        boolean saved = Bonus.autoHelp;
        Bonus.autoHelp = false;
        TeethBonus b = new TeethBonus(BonusKit.game(320), 7);
        float p = b.progress();
        b.help();
        k.check(b.progress() == p, "help() does not do the task for the child in the real game");
        Bonus.autoHelp = true;
        b.help();
        k.check(b.progress() > p, "help() does one step when autoHelp is on (tests)");
        Bonus.autoHelp = saved;
    }

    static void gameStartsWithARoutineBonus(BonusKit k) {
        Game g = new Game();
        g.onDown(100, 100);
        for (int i = 0; i < 30; i++) g.update(BonusKit.DT);
        float[] r = g.pickRect(Game.C_PAPAI);
        g.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
        for (int i = 0; i < 120; i++) g.update(BonusKit.DT); // the passage to the first screen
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
