package com.g12k.papai;

/** Dress bonus: right clothes snap on the boy, wrong ones wiggle back and make the weather icon pulse. */
public final class DressBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("dress", DressBonus::new);
        setupIsValid(k);
        rightItemSnapsOnItsSlot(k);
        wrongItemDoesNotProgress(k);
        missedDropReturnsHome(k);
        fourRightItemsFinish(k);
        helpDressesOnlyRightItems(k);
        k.finish("DressBonusTest");
    }

    static void drag(DressBonus b, int i, float tx, float ty) {
        b.onDown(b.x[i], b.y[i]);
        b.onMove(tx, ty);
        b.onUp(tx, ty);
    }

    static int firstWrong(DressBonus b) {
        for (int i = 0; i < b.n; i++) if (!b.fits(i)) return i;
        return -1;
    }

    static void setupIsValid(BonusKit k) {
        boolean ok = true, differs = false;
        int first = new DressBonus(BonusKit.game(320), 1).weather;
        for (long s = 1; s <= 40; s++) {
            for (int w : new int[]{240, 420}) {
                DressBonus b = new DressBonus(BonusKit.game(w), s);
                int right = 0;
                for (int i = 0; i < b.n; i++) {
                    if (b.fits(i)) right++;
                    if (b.homeX[i] < 12 || b.homeX[i] > w - 12) ok = false;
                    for (int j = 0; j < i; j++) {
                        if (Math.abs(b.homeX[i] - b.homeX[j]) < 24 && Math.abs(b.homeY[i] - b.homeY[j]) < 24) ok = false;
                    }
                }
                if (right != DressBonus.NEEDED || b.n - right < 2) ok = false;
                if (b.weather != first) differs = true;
            }
        }
        k.check(ok, "4 right and 2 wrong clothes, big separate targets, all inside the screen");
        k.check(differs, "the weather changes with the seed");
    }

    static void rightItemSnapsOnItsSlot(BonusKit k) {
        DressBonus b = new DressBonus(BonusKit.game(320), 4);
        int i = b.firstRight();
        int slot = DressBonus.SLOT[b.item[i]];
        drag(b, i, b.cx, 90);
        k.check(b.used[i] && b.worn[slot] == b.item[i], "a right item snaps on its body slot");
        k.check(b.progress() > 0 && b.wornCount == 1, "a right item makes progress");
        k.check(b.game.voice.size() == 1 && b.game.voice.get(0)[0].equals("pt"), "the clothing name is spoken in Portuguese");
    }

    static void wrongItemDoesNotProgress(BonusKit k) {
        DressBonus b = new DressBonus(BonusKit.game(320), 4);
        int w = firstWrong(b);
        drag(b, w, b.cx, 90);
        k.check(!b.used[w] && b.wornCount == 0 && b.progress() == 0, "a wrong item does not count");
        k.check(b.x[w] == b.homeX[w] && b.y[w] == b.homeY[w], "a wrong item goes back to the pile");
        k.check(b.pulse > 0 && b.game.sounds.contains(Game.S_BOING), "a wrong item boings and the weather icon pulses");
        boolean empty = true;
        for (int s : b.worn) if (s != -1) empty = false;
        k.check(empty, "a wrong item is never worn");
    }

    static void missedDropReturnsHome(BonusKit k) {
        DressBonus b = new DressBonus(BonusKit.game(320), 4);
        int i = b.firstRight();
        float fx = b.homeX[i] < b.cx ? 5 : 315;
        drag(b, i, fx, 175);
        k.check(!b.used[i] && b.wornCount == 0 && b.x[i] == b.homeX[i], "dropping away from the boy sends the item back");
    }

    static void fourRightItemsFinish(BonusKit k) {
        for (long s = 1; s <= 6; s++) {
            DressBonus b = new DressBonus(BonusKit.game(320), s);
            for (int n = 0; n < DressBonus.NEEDED; n++) drag(b, b.firstRight(), b.cx, 90);
            b.update(BonusKit.DT);
            k.check(b.done(), "four right items finish the bonus (seed " + s + ")");
        }
    }

    static void helpDressesOnlyRightItems(BonusKit k) {
        DressBonus b = new DressBonus(BonusKit.game(320), 8);
        b.help();
        k.check(b.wornCount == 1, "help dresses one right item");
        for (int n = 0; n < 6; n++) b.help();
        boolean wrongWorn = false;
        for (int i = 0; i < b.n; i++) if (b.used[i] && !b.fits(i)) wrongWorn = true;
        k.check(!wrongWorn && b.wornCount == DressBonus.NEEDED, "help never dresses a wrong item");
    }
}
