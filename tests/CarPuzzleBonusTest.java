package com.g12k.papai;

/** Car puzzle bonus: parts snap to their places, a wrong drop slides back, the reward is the shield. */
public final class CarPuzzleBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("car", CarPuzzleBonus::new);
        layout(k);
        partSnaps(k);
        wrongDropReturns(k);
        wheelsAreInterchangeable(k);
        completeCarHonksAndStaysOnScreen(k);
        k.check(new CarPuzzleBonus(BonusKit.game(320), 1).reward() == Game.POWER_SHIELD, "the reward is the shield");
        k.finish("CarPuzzleBonusTest");
    }

    static void run(Bonus b, float seconds) {
        for (float t = 0; t < seconds; t += BonusKit.DT) b.update(BonusKit.DT);
    }

    static void drag(CarPuzzleBonus b, int i, float tx, float ty) {
        b.onDown(b.x[i], b.y[i]);
        b.onMove(tx, ty);
        b.onUp(tx, ty);
    }

    static int slotFor(CarPuzzleBonus b, int part) {
        for (int s = 0; s < b.n; s++) if (!b.filled[s] && b.type[s] == b.type[part]) return s;
        return -1;
    }

    static void layout(BonusKit k) {
        boolean ok = true;
        for (int w : new int[]{240, 320, 420}) {
            for (long seed = 1; seed <= 20; seed++) {
                CarPuzzleBonus b = new CarPuzzleBonus(BonusKit.game(w), seed);
                if (b.n < 5 || b.n > 6) ok = false;
                for (int i = 0; i < b.n; i++) {
                    if (b.x[i] < 12 || b.x[i] > w - 12 || b.y[i] < Bonus.TOP + 12 || b.y[i] > Game.H - 8) ok = false;
                    // loose parts stay away from the car so the child sees the empty places
                    if (Math.abs(b.x[i] - w / 2f) < CarPuzzleBonus.CAR_W / 2f && b.y[i] > 60 && b.y[i] < 135) ok = false;
                }
            }
        }
        k.check(ok, "5 or 6 parts, all on screen and around the car");
        boolean colors = false;
        int first = new CarPuzzleBonus(BonusKit.game(320), 1).bodyColor;
        for (long seed = 2; seed <= 12; seed++) if (new CarPuzzleBonus(BonusKit.game(320), seed).bodyColor != first) colors = true;
        k.check(colors, "the car color changes from game to game");
    }

    static void partSnaps(BonusKit k) {
        CarPuzzleBonus b = new CarPuzzleBonus(BonusKit.game(320), 5);
        int s = slotFor(b, 0);
        drag(b, 0, b.slotX[s] + 10, b.slotY[s] - 8);
        k.check(b.placed[0] && b.x[0] == b.slotX[s] && b.y[0] == b.slotY[s], "a part dropped near its place snaps in");
        k.check(b.progress() == 1f / b.n && b.game.sounds.contains(Game.S_UNLOCK), "snapping moves the progress and unlocks");
    }

    static void wrongDropReturns(BonusKit k) {
        CarPuzzleBonus b = new CarPuzzleBonus(BonusKit.game(320), 5);
        float hx = b.homeX[1], hy = b.homeY[1];
        int s = slotFor(b, 1);
        // far from the place: the middle of the screen below the car, and also near a place of another kind
        drag(b, 1, b.slotX[s] + 60, b.slotY[s] + 40);
        k.check(!b.placed[1] && b.progress() == 0, "a part dropped far from its place does not snap");
        run(b, 2f);
        k.check(Math.abs(b.x[1] - hx) < 0.6f && Math.abs(b.y[1] - hy) < 0.6f, "the part slides back to where it started");
        int other = -1;
        for (int i = 0; i < b.n && other < 0; i++) if (b.type[i] != b.type[1]) other = i;
        drag(b, 1, b.slotX[other], b.slotY[other]);
        k.check(!b.placed[1], "a part does not snap into a place of another kind");
    }

    static void wheelsAreInterchangeable(BonusKit k) {
        CarPuzzleBonus b = new CarPuzzleBonus(BonusKit.game(320), 11);
        int w1 = -1, w2 = -1;
        for (int i = 0; i < b.n; i++) if (b.type[i] == CarPuzzleBonus.WHEEL) { if (w1 < 0) w1 = i; else w2 = i; }
        drag(b, w1, b.slotX[w2], b.slotY[w2]);
        drag(b, w2, b.slotX[w1], b.slotY[w1]);
        k.check(b.placed[w1] && b.placed[w2] && b.slotX[w1] != b.slotX[w2], "the two wheels fill the two wheel places in any order");
    }

    static void completeCarHonksAndStaysOnScreen(BonusKit k) {
        for (int w : new int[]{240, 420}) {
            CarPuzzleBonus b = new CarPuzzleBonus(BonusKit.game(w), 3);
            for (int i = 0; i < b.n; i++) {
                int s = slotFor(b, i);
                drag(b, i, b.slotX[s], b.slotY[s]);
            }
            k.check(b.progress() == 1f && b.game.sounds.contains(Game.S_HONK), "all parts in: the car honks (w" + w + ")");
            float max = 0;
            for (float t = 0; t < 3; t += BonusKit.DT) {
                b.update(BonusKit.DT);
                max = Math.max(max, Math.abs(b.driveOffset()));
            }
            k.check(b.done() && max > 5 && b.ox - max >= 0 && b.ox + CarPuzzleBonus.CAR_W + max <= w, "the car drives a bit and stays inside the screen (w" + w + ")");
            k.check(b.driveOffset() < 0.01f || b.doneTime > CarPuzzleBonus.DRIVE_TIME, "the car comes back");
        }
    }
}
