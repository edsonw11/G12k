package com.g12k.papai;

/** Make the bed bonus: the contract every bonus follows, plus the rules of the blanket, the pillow and the toys. */
public final class BedBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("bed", BedBonus::new);
        blanketStretchesOnlyForward(k);
        pillowSnapsOnlyWhenClose(k);
        toysGoIntoTheBoxOnlyWhenDroppedThere(k);
        k.finish("BedBonusTest");
    }

    static void blanketStretchesOnlyForward(BonusKit k) {
        BedBonus b = new BedBonus(BonusKit.game(320), 7);
        float p0 = b.progress();
        b.onDown(b.blanketX, BedBonus.KNOB_Y);
        b.onMove(b.blanketX - 30, BedBonus.KNOB_Y);
        float p1 = b.progress();
        b.onMove(b.blanketX + 40, BedBonus.KNOB_Y); // pushing back to the right does nothing
        float p2 = b.progress();
        b.onUp(b.blanketX, BedBonus.KNOB_Y);
        k.check(p1 > p0, "pulling the blanket edge left covers the bed and moves the progress bar");
        k.check(p2 == p1, "pushing the blanket edge back to the right does nothing");
        k.check(!b.blanketDone, "a blanket pulled 30 px is not fully stretched yet");
    }

    static void pillowSnapsOnlyWhenClose(BonusKit k) {
        BedBonus b = new BedBonus(BonusKit.game(320), 7);
        float hx = b.headX(), hy = BedBonus.HEAD_Y;
        b.onDown(b.pillowX, b.pillowY);
        b.onMove(hx + 40, hy);
        b.onUp(hx + 40, hy);
        k.check(!b.pillowSnapped, "dropping the pillow 40 px from the head of the bed does not snap it");
        b.onDown(b.pillowX, b.pillowY);
        b.onMove(hx + 8, hy);
        b.onUp(hx + 8, hy);
        k.check(b.pillowSnapped && b.pillowX == hx, "dragging the pillow within 24 px of the head snaps it there");
    }

    static void toysGoIntoTheBoxOnlyWhenDroppedThere(BonusKit k) {
        BedBonus b = new BedBonus(BonusKit.game(320), 7);
        float bx = b.toyBoxCx(), by = 156;
        b.onDown(b.toyX[0], b.toyY[0]);
        b.onMove(bx, by);
        b.onUp(bx, by);
        k.check(b.toyIn[0], "dragging a toy into the toy box puts it away");
        b.onDown(b.toyX[1], b.toyY[1]);
        b.onMove(b.cx + 60, 150);
        b.onUp(b.cx + 60, 150);
        k.check(!b.toyIn[1] && b.toysInBox() == 1, "a toy dropped on the floor, away from the box, stays out");
    }
}
