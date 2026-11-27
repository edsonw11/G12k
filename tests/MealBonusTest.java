package com.g12k.papai;

/** Meal bonus: drag the healthy foods to the plate, treats bounce back, then tap the plate to eat. */
public final class MealBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("meal", MealBonus::new);
        setupIsValid(k);
        healthyFoodGoesOnThePlate(k);
        treatBouncesBack(k);
        missedDropReturnsHome(k);
        eatingFinishesTheBonus(k);
        helpDoesOneStep(k);
        k.finish("MealBonusTest");
    }

    static void drag(MealBonus b, int i, float tx, float ty) {
        b.onDown(b.x[i], b.y[i]);
        b.onMove(tx, ty);
        b.onUp(tx, ty);
    }

    static int firstTreat(MealBonus b) {
        for (int i = 0; i < b.n; i++) if (b.isTreat(i)) return i;
        return -1;
    }

    static void setupIsValid(BonusKit k) {
        boolean ok = true, differs = false;
        int first = new MealBonus(BonusKit.game(320), 1).meal;
        for (long s = 1; s <= 30; s++) {
            MealBonus b = new MealBonus(BonusKit.game(240), s);
            int treats = 0;
            for (int i = 0; i < b.n; i++) {
                if (b.isTreat(i)) treats++;
                if (b.homeX[i] < 12 || b.homeX[i] > 228) ok = false;
            }
            if (b.n < 6 || b.n > 8 || treats < 1 || treats > 2 || b.need < 3 || b.need > 4) ok = false;
            if (b.meal != first) differs = true;
        }
        k.check(ok, "6 to 8 foods with 1 or 2 treats, 3 to 4 needed, all inside the screen");
        k.check(differs, "the meal changes with the seed");
    }

    static void healthyFoodGoesOnThePlate(BonusKit k) {
        MealBonus b = new MealBonus(BonusKit.game(320), 3);
        int i = b.firstRight();
        drag(b, i, b.plateX, b.plateY);
        k.check(b.placed[i] && b.placedCount == 1, "a healthy food dropped on the plate stays there");
        k.check(b.progress() > 0, "a healthy food on the plate makes progress");
        k.check(b.game.voice.size() == 1 && b.game.voice.get(0)[0].equals("pt"), "the food name is spoken in Portuguese");
        k.check(b.nameT > 0, "the name is shown above the plate");
    }

    static void treatBouncesBack(BonusKit k) {
        MealBonus b = new MealBonus(BonusKit.game(320), 3);
        int t = firstTreat(b);
        drag(b, t, b.plateX, b.plateY);
        k.check(!b.placed[t] && b.placedCount == 0 && b.progress() == 0, "a treat does not count");
        k.check(b.x[t] == b.homeX[t] && b.y[t] == b.homeY[t], "a treat goes back to the tray");
        k.check(b.game.sounds.contains(Game.S_BOING), "a treat bounces with a soft boing");
    }

    static void missedDropReturnsHome(BonusKit k) {
        MealBonus b = new MealBonus(BonusKit.game(320), 3);
        int i = b.firstRight();
        drag(b, i, 20, 60);
        k.check(!b.placed[i] && b.x[i] == b.homeX[i], "dropping far from the plate sends the food back");
    }

    static void eatingFinishesTheBonus(BonusKit k) {
        MealBonus b = new MealBonus(BonusKit.game(320), 5);
        b.onDown(b.plateX, b.plateY);
        k.check(b.bites == 0, "tapping the empty plate does not eat");
        while (!b.eating) drag(b, b.firstRight(), b.plateX, b.plateY);
        k.check(b.placedCount == b.need && Math.abs(b.progress() - 0.6f) < 1e-4f, "serving is 60 percent of the bonus");
        for (int n = 0; n < MealBonus.BITES; n++) {
            b.onDown(b.plateX, b.plateY);
            b.onUp(b.plateX, b.plateY);
            b.update(BonusKit.DT);
        }
        k.check(b.bites == MealBonus.BITES && b.done(), "five taps on the plate finish the bonus");
        k.check(b.game.sounds.contains(Game.S_TALK_LO), "eating makes munch sounds");
    }

    static void helpDoesOneStep(BonusKit k) {
        MealBonus b = new MealBonus(BonusKit.game(320), 9);
        b.help();
        k.check(b.placedCount == 1, "help moves one right food to the plate");
        boolean treatPlaced = false;
        while (!b.eating) {
            b.help();
        }
        for (int i = 0; i < b.n; i++) if (b.placed[i] && b.isTreat(i)) treatPlaced = true;
        k.check(!treatPlaced, "help never picks a treat");
        b.help();
        k.check(b.bites == 1, "help takes one bite when the plate is full");
    }
}
