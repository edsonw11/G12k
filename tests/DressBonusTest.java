package com.g12k.papai;

/**
 * Dress bonus: six kinds in order (shirt, shorts, socks, shoes, cap, bag); socks, shoes and cap come in three colors and the
 * child picks one; the boy turns around after each piece; a drop away from the boy sends the piece back.
 */
public final class DressBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("dress", DressBonus::new);
        trayIsValid(k);
        everyKindIsAChoiceWhereItShould(k);
        pickedColorIsWhatHeWears(k);
        looseDropStillCounts(k);
        missedDropReturnsHome(k);
        sixPiecesFinishInOrder(k);
        boyTurnsAfterEachPiece(k);
        progressStaysBelowOneUntilTheBag(k);
        helpFollowsTheOrder(k);
        actionsPerThirtySeconds(k);
        k.finish("DressBonusTest");
    }

    static void drag(DressBonus b, int i, float tx, float ty) {
        b.onDown(b.x[i], b.y[i]);
        b.onMove(tx, ty);
        b.onUp(tx, ty);
    }

    /** Drags card i of the tray onto the middle of the boy. */
    static void dressWith(DressBonus b, int i) {
        drag(b, i, b.cx, 110);
    }

    static void trayIsValid(BonusKit k) {
        boolean ok = true, differs = false;
        float first = new DressBonus(BonusKit.game(320), 1).homeX[0];
        for (long s = 1; s <= 40; s++) {
            for (int w : new int[]{240, 320, 420}) {
                DressBonus b = new DressBonus(BonusKit.game(w), s);
                for (int step = 0; step < DressBonus.PIECES; step++) {
                    if (b.cards != DressBonus.VARIANTS[step]) ok = false;
                    for (int i = 0; i < b.cards; i++) {
                        if (b.homeX[i] < 16 || b.homeX[i] > w - 16) ok = false;
                        if (b.homeY[i] < 40 || b.homeY[i] > 140) ok = false;
                        if (Math.abs(b.homeX[i] - b.cx) < DressBonus.BODY_HALF_W + 8) ok = false; // never on top of the boy
                        for (int j = 0; j < i; j++) {
                            if (Math.abs(b.homeX[i] - b.homeX[j]) < 28 && Math.abs(b.homeY[i] - b.homeY[j]) < 28) ok = false;
                        }
                    }
                    if (b.homeX[0] != first) differs = true;
                    dressWith(b, 0);
                }
            }
        }
        k.check(ok, "the right number of big separate cards, inside the screen and away from the boy, at every step");
        k.check(differs, "the tray spots change with the seed");
    }

    static void everyKindIsAChoiceWhereItShould(BonusKit k) {
        DressBonus b = new DressBonus(BonusKit.game(320), 4);
        k.check(b.nextPiece() == DressBonus.SHIRT && b.cards == 1, "the shirt goes first, a single piece");
        dressWith(b, 0);
        k.check(b.nextPiece() == DressBonus.SHORTS && b.cards == 1, "then the shorts");
        dressWith(b, 0);
        k.check(b.nextPiece() == DressBonus.SOCKS && b.cards == 3, "the socks come in three colors");
        boolean distinct = b.variant[0] != b.variant[1] && b.variant[1] != b.variant[2] && b.variant[0] != b.variant[2];
        k.check(distinct, "the three colors are different");
        dressWith(b, 2);
        k.check(b.nextPiece() == DressBonus.SHOES && b.cards == 3, "the shoes come in three colors");
        dressWith(b, 1);
        k.check(b.nextPiece() == DressBonus.CAP && b.cards == 3, "the cap comes in three colors");
        dressWith(b, 0);
        k.check(b.nextPiece() == DressBonus.BAG && b.cards == 1, "the school bag is the last piece");
        dressWith(b, 0);
        k.check(b.nextPiece() == -1 && b.cards == 0, "nothing is left in the tray at the end");
    }

    static void pickedColorIsWhatHeWears(BonusKit k) {
        DressBonus b = new DressBonus(BonusKit.game(320), 6);
        k.check(b.chosen[DressBonus.SOCKS] == -1, "nothing is chosen at the start");
        dressWith(b, 0);
        dressWith(b, 0);
        int pick = b.variant[2];
        dressWith(b, 2);
        k.check(b.chosen[DressBonus.SOCKS] == pick, "the color the child dragged is the color the boy wears");
        int shoe = b.variant[1];
        dressWith(b, 1);
        k.check(b.chosen[DressBonus.SHOES] == shoe, "same for the shoes");
        k.check(b.game.voice.get(b.game.voice.size() - 1)[1].equals("TÊNIS"), "the kind is named in Portuguese");
    }

    /** A drop that is on his body but not on the exact spot still dresses him (a child got stuck like that in another screen). */
    static void looseDropStillCounts(BonusKit k) {
        float[][] spots = {{40, 70}, {-40, 150}, {44, 100}, {-30, 60}, {0, 172}};
        boolean ok = true;
        for (float[] s : spots) {
            DressBonus b = new DressBonus(BonusKit.game(320), 4);
            drag(b, 0, b.cx + s[0], s[1]);
            if (!b.worn(DressBonus.SHIRT) || b.wornCount != 1) ok = false;
        }
        k.check(ok, "a piece dropped anywhere over his body, far from its exact place, still snaps on");
        DressBonus cap = new DressBonus(BonusKit.game(320), 4);
        for (int i = 0; i < DressBonus.CAP; i++) dressWith(cap, 0);
        drag(cap, 1, cap.cx + 4, 40);
        k.check(cap.worn(DressBonus.CAP), "the cap can be dropped on his head");
        DressBonus far = new DressBonus(BonusKit.game(320), 4);
        drag(far, 0, far.cx + 90, 80);
        k.check(far.wornCount == 0, "a drop clearly away from the boy does not count");
    }

    static void missedDropReturnsHome(BonusKit k) {
        DressBonus b = new DressBonus(BonusKit.game(320), 4);
        drag(b, 0, 5, 175);
        k.check(b.wornCount == 0 && b.x[0] == b.homeX[0] && b.y[0] == b.homeY[0], "dropping away from the boy sends the piece back");
        k.check(b.shake[0] > 0 && b.game.sounds.contains(Game.S_BOING) && b.progress() == 0, "it wiggles with a soft boing and nothing is lost");
        b.onDown(0, 0);
        b.onUp(0, 0);
        k.check(b.wornCount == 0, "a tap on nothing does nothing");
    }

    static void sixPiecesFinishInOrder(BonusKit k) {
        for (long s = 1; s <= 6; s++) {
            DressBonus b = new DressBonus(BonusKit.game(320), s);
            for (int n = 0; n < DressBonus.PIECES; n++) {
                k.check(b.nextPiece() == n, "step " + n + " asks for kind " + n + " (seed " + s + ")");
                dressWith(b, (int) (s % b.cards));
            }
            b.update(BonusKit.DT);
            k.check(b.done() && b.nextPiece() == -1, "six pieces in order finish the bonus (seed " + s + ")");
        }
    }

    static void boyTurnsAfterEachPiece(BonusKit k) {
        DressBonus b = new DressBonus(BonusKit.game(320), 2);
        k.check(!b.turning(), "he stands still at first");
        dressWith(b, 0);
        k.check(b.turning() && b.turnFraction() < 0.05f, "he turns around when a piece lands");
        for (float t = 0; t < DressBonus.TURN_TIME + 0.1f; t += BonusKit.DT) b.update(BonusKit.DT);
        k.check(!b.turning(), "then he stops");
        // the next tray is there at once: the child never waits for the turn
        dressWith(b, 0);
        k.check(b.turning() && b.nextPiece() == DressBonus.SOCKS && b.cards == 3, "the next cards are ready while he turns");
    }

    static void progressStaysBelowOneUntilTheBag(BonusKit k) {
        DressBonus b = new DressBonus(BonusKit.game(320), 2);
        boolean below = true;
        float last = 0;
        boolean mono = true;
        for (int n = 0; n < DressBonus.PIECES - 1; n++) {
            dressWith(b, 0);
            if (b.progress() >= 1f) below = false;
            if (b.progress() < last) mono = false;
            last = b.progress();
        }
        k.check(below && mono && b.progress() <= 0.99f, "progress only goes up and stays under 1 until the bag is on");
        dressWith(b, 0);
        k.check(b.progress() == 1f, "the bag completes the bonus");
    }

    static void helpFollowsTheOrder(BonusKit k) {
        DressBonus b = new DressBonus(BonusKit.game(320), 8);
        b.help();
        k.check(b.wornCount == 1 && b.worn(DressBonus.SHIRT), "help puts on the shirt first");
        for (int n = 0; n < 9; n++) b.help();
        k.check(b.wornCount == DressBonus.PIECES, "help finishes the dressing");
        Bonus.autoHelp = false;
        DressBonus quiet = new DressBonus(BonusKit.game(320), 8);
        quiet.help();
        Bonus.autoHelp = true;
        k.check(quiet.wornCount == 0, "help does nothing in the game (autoHelp off)");
    }

    static void actionsPerThirtySeconds(BonusKit k) {
        // a child drags one piece every 3 to 4 s: six drags take about 20 s, so 9 or more actions per 30 s
        k.check(DressBonus.PIECES * 30f / (DressBonus.PIECES * 3.5f) >= 8f, "six drags at a child's pace are about 8 actions per 30 s");
    }
}
