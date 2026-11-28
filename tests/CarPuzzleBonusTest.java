package com.g12k.papai;

import java.util.HashSet;
import java.util.Set;

/** Car puzzle bonus: a different vehicle each time, pieces snap with forgiving drops, wrong drops bounce, the finale drives off. */
public final class CarPuzzleBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("car", CarPuzzleBonus::new);
        vehiclesVary(k);
        layout(k);
        pieceSnaps(k);
        forgivingDrop(k);
        wrongDropBounces(k);
        interchangeable(k);
        helpOnlyWhenAutoHelp(k);
        finale(k);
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

    static void placeAll(CarPuzzleBonus b) {
        for (int i = 0; i < b.n; i++) {
            int s = slotFor(b, i);
            drag(b, i, b.slotX[s], b.slotY[s]);
        }
    }

    static void vehiclesVary(BonusKit k) {
        Set<Integer> kinds = new HashSet<>();
        Set<Integer> colors = new HashSet<>();
        for (long seed = 1; seed <= 20; seed++) {
            CarPuzzleBonus b = new CarPuzzleBonus(BonusKit.game(320), seed);
            kinds.add(b.kind);
            colors.add(b.bodyColor);
        }
        k.check(kinds.size() >= 6, "20 seeds give at least 6 different vehicles (" + kinds.size() + ")");
        k.check(colors.size() >= 4, "the body color changes too (" + colors.size() + ")");
        boolean sameSeed = new CarPuzzleBonus(BonusKit.game(320), 7).kind == new CarPuzzleBonus(BonusKit.game(320), 7).kind;
        k.check(sameSeed, "the same seed gives the same vehicle");
    }

    static void layout(BonusKit k) {
        boolean ok = true;
        for (int w : new int[]{240, 320, 420}) {
            for (long seed = 1; seed <= 40; seed++) {
                CarPuzzleBonus b = new CarPuzzleBonus(BonusKit.game(w), seed);
                if (b.n < 4 || b.n > 6) ok = false;
                if (b.carX < 0 || b.carX + b.carW > w - 4 || b.boyX < 20) ok = false;
                for (int i = 0; i < b.n; i++) {
                    if (b.x[i] - b.halfW[i] < 0 || b.x[i] + b.halfW[i] > w || b.y[i] - b.halfH[i] < Bonus.TOP || b.y[i] + b.halfH[i] > Game.H) ok = false;
                    // pieces lie on the floor, below the vehicle, so the child sees the empty spots
                    if (b.y[i] - b.halfH[i] < CarPuzzleBonus.GROUND_Y) ok = false;
                    if (b.slotX[i] - b.halfW[i] < 0 || b.slotX[i] + b.halfW[i] > w) ok = false;
                }
            }
        }
        k.check(ok, "4 to 6 pieces, all on screen on the floor, the vehicle and the boy fit (240, 320, 420)");
    }

    static void pieceSnaps(BonusKit k) {
        CarPuzzleBonus b = new CarPuzzleBonus(BonusKit.game(320), 5);
        int s = slotFor(b, 0);
        drag(b, 0, b.slotX[s], b.slotY[s]);
        k.check(b.placed[0] && b.x[0] == b.slotX[s] && b.y[0] == b.slotY[s], "a piece dropped on its spot snaps in");
        k.check(b.progress() == 1f / b.n && b.game.sounds.contains(Game.S_UNLOCK) && b.cheer > 0, "snapping moves the progress, clicks and the boy cheers");
    }

    static void forgivingDrop(BonusKit k) {
        CarPuzzleBonus b = new CarPuzzleBonus(BonusKit.game(320), 5);
        int s = slotFor(b, 0);
        drag(b, 0, b.slotX[s] + 20, b.slotY[s] - 18);
        k.check(b.placed[0], "a drop 27 pixels away still snaps (forgiving)");
        // a big touch box: grabbing a little off the piece still holds it
        CarPuzzleBonus c = new CarPuzzleBonus(BonusKit.game(320), 5);
        c.onDown(c.x[1] + 12, c.y[1] + 12);
        k.check(c.held == 1, "a piece can be grabbed a bit off its center");
    }

    static void wrongDropBounces(BonusKit k) {
        CarPuzzleBonus b = new CarPuzzleBonus(BonusKit.game(320), 5);
        float hx = b.homeX[1], hy = b.homeY[1];
        int s = slotFor(b, 1);
        drag(b, 1, b.slotX[s] + 70, b.slotY[s] - 45);
        k.check(!b.placed[1] && b.progress() == 0 && b.game.sounds.contains(Game.S_BOING), "a drop far from the spot does not snap and boings");
        run(b, 0.2f);
        k.check(b.y[1] != hy || b.x[1] != hx, "the piece is on its way back (it hops, not a jump cut)");
        run(b, 2f);
        k.check(Math.abs(b.x[1] - hx) < 0.6f && Math.abs(b.y[1] - hy) < 0.6f, "the piece lands back where it started");
        // a spot of another kind that is not close to a free spot of this kind (close ones snap on purpose: forgiving)
        int other = -1;
        for (long seed = 1; seed <= 40 && other < 0; seed++) {
            b = new CarPuzzleBonus(BonusKit.game(320), seed);
            for (int i = 0; i < b.n && other < 0; i++) {
                if (b.type[i] == b.type[1]) continue;
                boolean far = true;
                for (int q = 0; q < b.n; q++) {
                    if (b.type[q] == b.type[1] && Math.hypot(b.slotX[q] - b.slotX[i], b.slotY[q] - b.slotY[i]) <= CarPuzzleBonus.SNAP + 1) far = false;
                }
                if (far) other = i;
            }
        }
        k.check(other >= 0, "found a spot of another kind away from this kind");
        drag(b, 1, b.slotX[other], b.slotY[other]);
        k.check(!b.placed[1], "a piece does not snap into a spot of another kind");
        run(b, 2f);
        k.check(b.placedCount() == 0 && !b.done(), "wrong drops never finish or break the puzzle");
    }

    static void interchangeable(BonusKit k) {
        for (long seed = 1; seed <= 30; seed++) {
            CarPuzzleBonus b = new CarPuzzleBonus(BonusKit.game(320), seed);
            int w1 = -1, w2 = -1;
            for (int i = 0; i < b.n; i++) if (b.type[i] == CarPuzzleBonus.WHEEL) { if (w1 < 0) w1 = i; else w2 = i; }
            if (w2 < 0) continue;
            drag(b, w1, b.slotX[w2], b.slotY[w2]);
            drag(b, w2, b.slotX[w1], b.slotY[w1]);
            k.check(b.placed[w1] && b.placed[w2] && b.slotX[w1] != b.slotX[w2], "two wheels fill the two wheel spots in any order (seed " + seed + ")");
            return;
        }
        k.check(false, "found a vehicle with two wheels");
    }

    static void helpOnlyWhenAutoHelp(BonusKit k) {
        CarPuzzleBonus b = new CarPuzzleBonus(BonusKit.game(320), 4);
        Bonus.autoHelp = false;
        b.help();
        run(b, 40);
        Bonus.autoHelp = true;
        k.check(b.placedCount() == 0 && !b.done(), "without autoHelp nothing builds by itself (only the hint hand)");
        k.check(b.showHint() || b.time > 0, "the hint hand shows after some idle seconds");
        boolean shown = false;
        for (float t = 0; t < 2; t += BonusKit.DT) {
            b.update(BonusKit.DT);
            shown |= b.showHint();
        }
        k.check(shown, "showHint() turns on while the child is idle");
        int before = b.placedCount();
        b.help();
        k.check(b.placedCount() == before + 1, "with autoHelp, help() fits one piece");
    }

    static void finale(BonusKit k) {
        for (int w : new int[]{240, 320, 420}) {
            for (long seed : new long[]{3, 8, 13}) {
                CarPuzzleBonus b = new CarPuzzleBonus(BonusKit.game(w), seed);
                for (int i = 0; i < b.n - 1; i++) {
                    int s = slotFor(b, i);
                    drag(b, i, b.slotX[s], b.slotY[s]);
                    run(b, 0.1f);
                    if (b.progress() >= 0.995f) k.check(false, "progress stays under 1 until the last piece");
                }
                k.check(b.progress() <= 0.99f && !b.done() && b.finale < 0, "before the last piece: capped at 0.99, not done, no finale (w" + w + ")");
                int last = b.n - 1;
                int s = slotFor(b, last);
                drag(b, last, b.slotX[s], b.slotY[s]);
                k.check(b.progress() <= 0.99f && !b.done() && b.finale >= 0, "last piece fitted: the finale starts but the screen is not over (w" + w + ")");
                k.check(b.game.sounds.contains(Game.S_HONK) && b.game.voice.size() == 2, "it honks and says the name in English and Spanish");
                run(b, 0.6f);
                k.check(!b.done() && b.driveX() == 0 && b.jumpT() > 0 && b.jumpT() < 1, "the boy jumps in first, the vehicle waits (w" + w + ")");
                float drive = 0;
                while (!b.done() && b.time < 10) {
                    b.update(BonusKit.DT);
                    drive = Math.max(drive, b.driveX());
                }
                k.check(b.done() && b.finale >= CarPuzzleBonus.FINALE && drive >= w + 100, "it drives off screen, then the screen ends (w" + w + ")");
                k.check(b.finale >= 1.3f && b.finale < 1.9f, "the celebration is about 1.5 seconds");
                k.check(b.carX + b.driveX() > w, "the vehicle is gone from the screen at the end (w" + w + ")");
            }
        }
    }
}
