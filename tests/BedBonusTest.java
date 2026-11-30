package com.g12k.papai;

/** Make the bed bonus: the contract every bonus follows, plus the wake up, and the rules of the blanket, the pillow and the teddy. */
public final class BedBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("bed", BedBonus::new);
        theBoyWakesUpFirst(k);
        blanketStretchesOnlyForward(k);
        pillowSnapsOnlyWhenClose(k);
        teddyGoesOnTheBedOnlyWhenDroppedThere(k);
        helpOnlyWorksWhenAutoHelpIsOn(k);
        tapTheBoyToWakeHim(k);
        toysAndCat(k);
        k.finish("BedBonusTest");
    }

    /** A bed where the boy already jumped out: the child can play. */
    static BedBonus awake(long seed) {
        BedBonus b = new BedBonus(BonusKit.game(320), seed);
        for (float t = 0; t < 6 && !b.ready(); t += BonusKit.DT) b.update(BonusKit.DT);
        return b;
    }

    static void theBoyWakesUpFirst(BonusKit k) {
        BedBonus b = new BedBonus(BonusKit.game(320), 7);
        k.check(!b.ready() && b.progress() == 0, "the screen starts with the boy asleep in the messy bed");
        b.onDown(b.blanketX + 5, 108);
        b.onMove(b.blanketX - 30, 108);
        k.check(b.blanketX == b.startEdge && b.grab == BedBonus.GRAB_NONE, "the child cannot touch the blanket while he is waking up");
        for (float t = 0; t < 3 && !b.ready(); t += BonusKit.DT) {
            b.update(BonusKit.DT);
            if (b.showHint()) k.check(false, "no hint while he wakes up");
        }
        for (float t = 0; t < 6 && !b.ready(); t += BonusKit.DT) b.update(BonusKit.DT);
        k.check(b.ready(), "after a few seconds he jumps out of bed");
        k.check(b.pillowY > 148 && b.teddyY > 148, "the pillow and the teddy are on the floor after he jumps out");
        boolean randomFloor = false;
        for (long seed = 1; seed <= 6; seed++) if (new BedBonus(BonusKit.game(320), seed).pillowFloorX != b.pillowFloorX) randomFloor = true;
        k.check(randomFloor, "the pillow lands in a different place on different seeds");
    }

    static void blanketStretchesOnlyForward(BonusKit k) {
        BedBonus b = awake(7);
        float p0 = b.progress();
        float x0 = b.blanketX;
        b.onDown(x0 + 5, 108);
        b.onMove(x0 - 25, 108);
        float p1 = b.progress();
        b.onMove(x0 + 40, 108); // pushing back to the right does nothing
        float p2 = b.progress();
        b.onUp(x0, 108);
        k.check(p1 > p0, "pulling the blanket left covers the bed and moves the progress bar");
        k.check(p2 == p1, "pushing the blanket back to the right does nothing");
        k.check(!b.blanketDone, "a blanket pulled 30 px is not fully covering the bed yet");
        b.onDown(b.blanketX + 5, 108);
        b.onMove(0, 108);
        b.onUp(0, 108);
        k.check(b.blanketDone && b.blanketX == b.targetEdge, "pulling the blanket all the way covers the whole bed");
        BedBonus far = awake(7);
        far.onDown(far.cx, 170);
        far.onMove(far.cx - 60, 170);
        k.check(far.blanketX == far.startEdge, "dragging on the floor does not pull the blanket");
    }

    static void pillowSnapsOnlyWhenClose(BonusKit k) {
        BedBonus b = awake(7);
        float hx = b.pillowTargetX(), hy = b.pillowTargetY();
        b.onDown(b.pillowX, b.pillowY);
        b.onMove(b.cx + 90, 150);
        b.onUp(b.cx + 90, 150);
        k.check(!b.pillowSnapped, "dropping the pillow on the floor does not snap it");
        BedBonus loose = awake(7);
        loose.onDown(loose.pillowX, loose.pillowY);
        loose.onMove(loose.teddyTargetX() - 30, loose.teddyTargetY() + 18);
        loose.onUp(loose.teddyTargetX() - 30, loose.teddyTargetY() + 18);
        k.check(loose.pillowSnapped && loose.pillowX == hx, "letting go of the pillow anywhere on the bed puts it at the head");
        b.onDown(b.pillowX, b.pillowY);
        b.onMove(hx + 8, hy);
        b.onUp(hx + 8, hy);
        k.check(b.pillowSnapped && b.pillowX == hx, "dragging the pillow within reach of the head snaps it there");
    }

    static void teddyGoesOnTheBedOnlyWhenDroppedThere(BonusKit k) {
        BedBonus b = awake(7);
        b.onDown(b.teddyX, b.teddyY);
        b.onMove(b.cx + 90, 150);
        b.onUp(b.cx + 90, 150);
        k.check(!b.teddySnapped, "a teddy dropped on the floor stays out of the bed");
        b.onDown(b.teddyX, b.teddyY);
        b.onMove(b.teddyTargetX() + 6, b.teddyTargetY() + 4);
        b.onUp(b.teddyTargetX(), b.teddyTargetY());
        k.check(b.teddySnapped && b.teddyX == b.teddyTargetX(), "dragging the teddy onto the bed puts it there");
        BedBonus loose = awake(7);
        loose.onDown(loose.teddyX, loose.teddyY);
        loose.onMove(loose.teddyTargetX() - 32, loose.teddyTargetY() + 18);
        loose.onUp(loose.teddyTargetX() - 32, loose.teddyTargetY() + 18);
        k.check(loose.teddySnapped, "letting go of the teddy a bit off its place on the bed still counts");
        BedBonus all = awake(9);
        all.onDown(all.blanketX + 5, 108);
        all.onMove(0, 108);
        all.onUp(0, 108);
        all.onDown(all.pillowX, all.pillowY);
        all.onMove(all.pillowTargetX(), all.pillowTargetY());
        all.onUp(0, 0);
        all.onDown(all.teddyX, all.teddyY);
        all.onMove(all.teddyTargetX(), all.teddyTargetY());
        all.onUp(0, 0);
        all.update(BonusKit.DT);
        k.check(!all.done() && all.bedMade() && all.progress() < 1f, "a made bed is not enough: the toys are still on the floor");
        for (int i = 0; i < ToyTidy.COUNT; i++) all.onDown(all.toys.x[i], all.toys.y[i]);
        all.update(BonusKit.DT);
        k.check(all.done(), "blanket, pillow, teddy and the toys in the box finish the screen");
    }

    static void helpOnlyWorksWhenAutoHelpIsOn(BonusKit k) {
        boolean saved = Bonus.autoHelp;
        Bonus.autoHelp = false;
        BedBonus b = awake(7);
        b.help();
        k.check(b.blanketX == b.startEdge && b.progress() == 0, "help() does not make the bed for the child in the real game");
        Bonus.autoHelp = true;
        b.help();
        k.check(b.toys.tidiedCount() == 1, "help() does one step when autoHelp is on (tests): first a toy");
        b.help();
        b.help();
        b.help();
        k.check(b.blanketX < b.startEdge, "then the blanket");
        Bonus.autoHelp = saved;
    }

    static void tapTheBoyToWakeHim(BonusKit k) {
        BedBonus slow = new BedBonus(BonusKit.game(320), 3);
        float t = 0;
        while (!slow.ready() && t < 6) {
            slow.update(BonusKit.DT);
            t += BonusKit.DT;
        }
        k.check(t <= 3.3f, "the wake up lasts about 3 s at most (" + t + ")");
        BedBonus b = new BedBonus(BonusKit.game(320), 3);
        for (float u = 0; u < 0.3f; u += BonusKit.DT) b.update(BonusKit.DT);
        b.onDown(b.boy.x, b.boy.y);
        float t2 = 0;
        while (!b.ready() && t2 < 6) {
            b.update(BonusKit.DT);
            t2 += BonusKit.DT;
        }
        k.check(t2 < 1.4f, "a tap on the sleeping boy makes him jump out sooner (" + t2 + ")");
        BedBonus c = new BedBonus(BonusKit.game(320), 3);
        c.onDown(5, 5);
        k.check(c.wake < 0.1f, "a tap far from the boy does not skip the wake up");
    }

    static void toysAndCat(BonusKit k) {
        BedBonus b = awake(4);
        float[] hint = b.nextTarget();
        k.check(hint != null && Math.abs(hint[0] - b.toys.x[0]) < 0.01f, "the first hint points at a toy on the floor");
        float p = b.progress();
        b.onDown(b.toys.x[1], b.toys.y[1]);
        k.check(b.toys.tidied(1) && b.progress() > p && b.idle == 0, "tapping a toy tidies it and moves the progress bar");
        float p1 = b.progress();
        b.onDown(b.cat.x, b.cat.y);
        k.check(b.cat.taps == 1 && b.progress() == p1, "tapping the cat is only for fun: a meow and no progress");
        k.check(b.toys.tap(b.cat.x, b.cat.y) == -1, "the cat is not a toy");
        BedBonus c = awake(4);
        c.onDown(c.pillowX, c.pillowY);
        k.check(c.grab == BedBonus.GRAB_PILLOW, "the pillow can still be grabbed with the toys around");
        boolean clear = true;
        for (long seed = 1; seed <= 20; seed++) {
            BedBonus d = awake(seed);
            for (int i = 0; i < ToyTidy.COUNT; i++) {
                clear &= Math.abs(d.toys.x[i] - d.cat.x) > 30;
                clear &= d.toys.y[i] >= 170 && d.toys.y[i] <= 177;
            }
        }
        k.check(clear, "toys stay on the low floor line and away from the cat");
        // a child that plays the wake, toys, blanket, pillow and teddy needs many actions in a short time
        BedBonus e = awake(8);
        int actions = 0;
        for (int i = 0; i < ToyTidy.COUNT; i++) {
            e.onDown(e.toys.x[i], e.toys.y[i]);
            actions++;
        }
        e.onDown(e.blanketX + 5, 108);
        e.onMove(0, 108);
        e.onUp(0, 108);
        e.onDown(e.pillowX, e.pillowY);
        e.onMove(e.pillowTargetX(), e.pillowTargetY());
        e.onUp(0, 0);
        e.onDown(e.teddyX, e.teddyY);
        e.onMove(e.teddyTargetX(), e.teddyTargetY());
        e.onUp(0, 0);
        actions += 3;
        e.update(BonusKit.DT);
        k.check(e.done() && actions >= 6, "toys, blanket, pillow and teddy are 6 or more actions");
    }
}
