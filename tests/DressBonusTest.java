package com.g12k.papai;

/** Dress bonus: the four pieces snap on the boy in order (shirt, shorts, socks, shoes); a piece out of order wiggles back. */
public final class DressBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("dress", DressBonus::new);
        setupIsValid(k);
        nextPieceSnapsOn(k);
        outOfOrderPieceDoesNotCount(k);
        looseDropStillCounts(k);
        missedDropReturnsHome(k);
        fourPiecesFinishInOrder(k);
        progressStaysBelowOneUntilTheShoes(k);
        helpFollowsTheOrder(k);
        k.finish("DressBonusTest");
    }

    static void drag(DressBonus b, int i, float tx, float ty) {
        b.onDown(b.x[i], b.y[i]);
        b.onMove(tx, ty);
        b.onUp(tx, ty);
    }

    /** Drags the next needed piece onto the middle of the boy. */
    static void dressNext(DressBonus b) {
        drag(b, b.itemOf(b.nextPiece()), b.cx, 110);
    }

    static void setupIsValid(BonusKit k) {
        boolean ok = true, differs = false;
        int first = new DressBonus(BonusKit.game(320), 1).order[0];
        for (long s = 1; s <= 40; s++) {
            for (int w : new int[]{240, 420}) {
                DressBonus b = new DressBonus(BonusKit.game(w), s);
                boolean[] seen = new boolean[DressBonus.PIECES];
                for (int i = 0; i < DressBonus.PIECES; i++) {
                    seen[b.order[i]] = true;
                    if (b.homeX[i] < 16 || b.homeX[i] > w - 16) ok = false;
                    if (Math.abs(b.homeX[i] - b.cx) < DressBonus.BODY_HALF_W + 8) ok = false; // never on top of the boy
                    for (int j = 0; j < i; j++) {
                        if (Math.abs(b.homeX[i] - b.homeX[j]) < 28 && Math.abs(b.homeY[i] - b.homeY[j]) < 28) ok = false;
                    }
                }
                for (boolean s2 : seen) if (!s2) ok = false;
                if (b.order[0] != first) differs = true;
            }
        }
        k.check(ok, "four different pieces, big separate targets, inside the screen and away from the boy");
        k.check(differs, "the tray order changes with the seed");
    }

    static void nextPieceSnapsOn(BonusKit k) {
        DressBonus b = new DressBonus(BonusKit.game(320), 4);
        k.check(b.nextPiece() == DressBonus.SHIRT, "the shirt goes first");
        dressNext(b);
        k.check(b.worn(DressBonus.SHIRT) && b.wornCount == 1 && b.nextPiece() == DressBonus.SHORTS, "the shirt snaps on and the shorts are next");
        k.check(b.snapT > 0 && b.sparkY > 0, "a snap makes a sparkle");
        k.check(b.progress() > 0, "a piece makes progress");
        k.check(b.game.voice.size() == 1 && b.game.voice.get(0)[0].equals("pt"), "the piece name is spoken in Portuguese");
    }

    static void outOfOrderPieceDoesNotCount(BonusKit k) {
        DressBonus b = new DressBonus(BonusKit.game(320), 4);
        int shoes = b.itemOf(DressBonus.SHOES);
        drag(b, shoes, b.cx, 110);
        k.check(!b.used[shoes] && b.wornCount == 0 && b.progress() == 0, "the shoes before the shirt do not count");
        k.check(b.x[shoes] == b.homeX[shoes] && b.y[shoes] == b.homeY[shoes], "a piece out of order goes back to the tray");
        k.check(b.pulse > 0 && b.game.sounds.contains(Game.S_BOING), "a piece out of order boings and the next piece pulses");
    }

    /** A drop that is on his body but not on the exact spot still dresses him (a child got stuck like that in another screen). */
    static void looseDropStillCounts(BonusKit k) {
        float[][] spots = {{40, 70}, {-40, 150}, {44, 100}, {-30, 60}, {0, 172}};
        boolean ok = true;
        for (float[] s : spots) {
            DressBonus b = new DressBonus(BonusKit.game(320), 4);
            drag(b, b.itemOf(DressBonus.SHIRT), b.cx + s[0], s[1]);
            if (!b.worn(DressBonus.SHIRT) || b.wornCount != 1) ok = false;
        }
        k.check(ok, "a piece dropped anywhere over his body, far from its exact place, still snaps on");
        DressBonus far = new DressBonus(BonusKit.game(320), 4);
        drag(far, far.itemOf(DressBonus.SHIRT), far.cx + 90, 80);
        k.check(far.wornCount == 0, "a drop clearly away from the boy does not count");
    }

    static void missedDropReturnsHome(BonusKit k) {
        DressBonus b = new DressBonus(BonusKit.game(320), 4);
        int i = b.itemOf(DressBonus.SHIRT);
        drag(b, i, 5, 175);
        k.check(!b.used[i] && b.wornCount == 0 && b.x[i] == b.homeX[i], "dropping away from the boy sends the piece back");
    }

    static void fourPiecesFinishInOrder(BonusKit k) {
        for (long s = 1; s <= 6; s++) {
            DressBonus b = new DressBonus(BonusKit.game(320), s);
            for (int n = 0; n < DressBonus.PIECES; n++) dressNext(b);
            b.update(BonusKit.DT);
            k.check(b.done() && b.nextPiece() == -1, "four pieces in order finish the bonus (seed " + s + ")");
        }
    }

    static void progressStaysBelowOneUntilTheShoes(BonusKit k) {
        DressBonus b = new DressBonus(BonusKit.game(320), 2);
        boolean below = true;
        for (int n = 0; n < DressBonus.PIECES - 1; n++) {
            dressNext(b);
            if (b.progress() >= 1f) below = false;
        }
        k.check(below && b.progress() <= 0.99f, "progress stays under 1 until the shoes are on");
        dressNext(b);
        k.check(b.progress() == 1f, "the shoes complete the bonus");
    }

    static void helpFollowsTheOrder(BonusKit k) {
        DressBonus b = new DressBonus(BonusKit.game(320), 8);
        b.help();
        k.check(b.wornCount == 1 && b.worn(DressBonus.SHIRT), "help puts on the shirt first");
        for (int n = 0; n < 6; n++) b.help();
        k.check(b.wornCount == DressBonus.PIECES, "help finishes the dressing");
        Bonus.autoHelp = false;
        DressBonus quiet = new DressBonus(BonusKit.game(320), 8);
        quiet.help();
        Bonus.autoHelp = true;
        k.check(quiet.wornCount == 0, "help does nothing in the game (autoHelp off)");
    }
}
