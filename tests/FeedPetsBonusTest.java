package com.g12k.papai;

/** Feed the dog bonus: the bag pours in 3 steps, the bottle fills the water, the dog eats, the cat drinks, a tap on the dog ends it. */
public final class FeedPetsBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("feed pets", FeedPetsBonus::new);
        titleNamesTheDog(k);
        layoutIsValid(k);
        threePoursFillTheFoodBowl(k);
        looseDropStillCounts(k);
        dropsAwayFromTheBowlsGoBack(k);
        boyWalksWithTheItem(k);
        dogEatsThenIsPetted(k);
        tapBeforeTheMealDoesNotEnd(k);
        progressStaysBelowOneUntilTheLastStep(k);
        helpDoesOneStep(k);
        k.finish("FeedPetsBonusTest");
    }

    /** Drags the item from its current center to a point, then lets go there. */
    static void drag(FeedPetsBonus b, float fromX, float fromY, float toX, float toY) {
        b.onDown(fromX, fromY);
        b.onMove(toX, toY);
        b.onUp(toX, toY);
    }

    /** Lets the boy finish pouring and walk back to a calm state. */
    static void settle(FeedPetsBonus b) {
        for (float t = 0; t < FeedPetsBonus.POUR_TIME + 0.3f; t += BonusKit.DT) b.update(BonusKit.DT);
    }

    static void pourBag(FeedPetsBonus b) {
        drag(b, b.bagX, b.bagY, b.foodX(), FeedPetsBonus.BOWL_Y);
        settle(b);
    }

    static void pourBottle(FeedPetsBonus b) {
        drag(b, b.bottleX, b.bottleY, b.waterX(), FeedPetsBonus.BOWL_Y);
        settle(b);
    }

    static void finishMeal(FeedPetsBonus b) {
        for (float t = 0; t < FeedPetsBonus.EAT_TIME + 0.3f; t += BonusKit.DT) b.update(BonusKit.DT);
    }

    static void titleNamesTheDog(BonusKit k) {
        FeedPetsBonus b = new FeedPetsBonus(BonusKit.game(320), 1);
        k.check(b.title().equals("DAR COMIDA PARA O CACHORRO") && b.title().length() <= 38, "the title names the dog and fits in 38 letters");
    }

    static void layoutIsValid(BonusKit k) {
        boolean ok = true;
        for (long seed = 1; seed <= 10; seed++) {
            for (int w : new int[]{240, 320, 420}) {
                FeedPetsBonus b = new FeedPetsBonus(BonusKit.game(w), seed);
                if (b.foodX() - 14 < 90 || b.waterX() + 14 > w - 30) ok = false;       // bowls inside the screen, away from the boy and the sound button
                if (b.waterX() - b.foodX() < 28) ok = false;                               // the bowls do not touch
                if (b.milkX + 12 > w || b.catX - 20 < b.waterX() + 14 - 8) ok = false;     // the cat and its milk fit and are not on the bowls
                if (b.bagHomeX() > b.foodX() - 14 || b.bottleHomeX() < 4) ok = false;     // the boy starts to the left of the dog
            }
        }
        k.check(ok, "bowls, dog, cat and milk fit on 240, 320 and 420 wide screens, and the boy starts at the left");
    }

    static void threePoursFillTheFoodBowl(BonusKit k) {
        FeedPetsBonus b = new FeedPetsBonus(BonusKit.game(320), 7);
        pourBag(b);
        pourBag(b);
        k.check(b.food == 2 && b.progress() > 0, "one pour is one step: the bowl is not full after two");
        pourBag(b);
        k.check(b.food == 3, "three pours of the food bag fill the food bowl");
        pourBag(b);
        k.check(b.food == 3 && b.bagX == b.bagHomeX(), "a full food bowl takes no more food and the bag goes back to his hand");
    }

    /** A drop anywhere over the dog and bowls area pours (a child got stuck on a strict target in another screen). */
    static void looseDropStillCounts(BonusKit k) {
        FeedPetsBonus probe = new FeedPetsBonus(BonusKit.game(320), 7);
        float[][] spots = {{-30, 66}, {20, 80}, {40, 120}, {0, FeedPetsBonus.BOWL_Y + 20}, {-45, 150}, {45, 100}};
        boolean ok = true;
        for (float[] s : spots) {
            FeedPetsBonus b = new FeedPetsBonus(BonusKit.game(320), 7);
            drag(b, b.bagX, b.bagY, probe.dogX + s[0], s[1]);
            if (b.food != 1) ok = false;
            FeedPetsBonus w = new FeedPetsBonus(BonusKit.game(320), 7);
            drag(w, w.bottleX, w.bottleY, probe.dogX + s[0], s[1]);
            if (!w.water) ok = false;
        }
        k.check(ok, "the bag and the bottle dropped anywhere over the dog and the bowls still pour");
    }

    static void dropsAwayFromTheBowlsGoBack(BonusKit k) {
        FeedPetsBonus far = new FeedPetsBonus(BonusKit.game(320), 7);
        drag(far, far.bagX, far.bagY, 12, 160);
        k.check(far.food == 0 && far.bagX == far.bagHomeX() && far.bagShake > 0, "a drop clearly away from the bowls goes back into his hand");
        drag(far, far.bottleX, far.bottleY, far.dogX, 30);
        k.check(!far.water && far.bottleX == far.bottleHomeX(), "a drop high above the dog also goes back");
        pourBottle(far);
        drag(far, far.bottleX, far.bottleY, far.waterX(), FeedPetsBonus.BOWL_Y);
        k.check(far.water && far.units() == 1, "a full water bowl takes no more water");
    }

    static void boyWalksWithTheItem(BonusKit k) {
        FeedPetsBonus b = new FeedPetsBonus(BonusKit.game(420), 7);
        float x0 = b.boyX;
        b.onDown(b.bagX, b.bagY);
        b.onMove(b.foodX(), FeedPetsBonus.BOWL_Y - 20);
        for (float t = 0; t < 2f; t += BonusKit.DT) b.update(BonusKit.DT);
        k.check(b.boyX > x0 + 40, "the boy walks along with the bag the child drags");
        k.check(Math.abs(b.bagX - (b.boyX + FeedPetsBonus.BAG_DX)) < 1, "the bag stays at the same place in his hand while he walks");
        k.check(Math.abs(b.bottleX - (b.boyX + FeedPetsBonus.BOTTLE_DX)) < 1, "the bottle comes along in his other hand");
        b.onUp(b.foodX(), FeedPetsBonus.BOWL_Y - 20);
        k.check(b.pouring == FeedPetsBonus.BAG && b.pourT > 0, "he pours for a moment over the bowl");
        b.onDown(b.bagX, b.bagY);
        k.check(b.held == FeedPetsBonus.NONE, "nothing can be grabbed while he pours");
        settle(b);
        k.check(b.pouring == FeedPetsBonus.NONE && Math.abs(b.bagX - b.bagHomeX()) < 1, "after pouring the bag is back in his hand");
        for (float t = 0; t < 4f; t += BonusKit.DT) b.update(BonusKit.DT);
        k.check(Math.abs(b.boyX - FeedPetsBonus.BOY_HOME_X) < 1, "then he walks back home, away from the dog");
    }

    static void dogEatsThenIsPetted(BonusKit k) {
        FeedPetsBonus b = new FeedPetsBonus(BonusKit.game(320), 7);
        for (int n = 0; n < FeedPetsBonus.FOOD_STEPS; n++) pourBag(b);
        k.check(!b.eaten, "the dog does not eat with food only");
        pourBottle(b);
        k.check(b.eaten && b.eatT > 0 && b.wordT > 0, "the dog eats once it has its food and its water");
        k.check(b.game.voice.size() == 2 && b.game.voice.get(0)[0].equals("en") && b.game.voice.get(0)[1].equals("DOG")
                && b.game.voice.get(1)[0].equals("es") && b.game.voice.get(1)[1].equals("PERRO"), "the phone says DOG and PERRO");
        k.check(!b.petReady(), "it cannot be petted while it eats");
        finishMeal(b);
        k.check(b.petReady() && !b.done() && b.progress() < 1f, "after the meal the dog waits to be petted");
        for (float t = 0; t < 2f; t += BonusKit.DT) b.update(BonusKit.DT);
        k.check(b.boyX > FeedPetsBonus.BOY_HOME_X + 20 && b.boyX < b.dogX, "the boy walks to the dog to pet it");
        b.onDown(b.dogX, 110);
        b.update(BonusKit.DT);
        k.check(b.petted && b.done() && b.progress() == 1f, "a tap on the dog pets it and ends the bonus");
    }

    static void tapBeforeTheMealDoesNotEnd(BonusKit k) {
        FeedPetsBonus b = new FeedPetsBonus(BonusKit.game(320), 7);
        b.onDown(b.dogX, 110);
        k.check(!b.petted && b.units() == 0 && b.perkT > 0, "a tap on the hungry dog only perks its ears");
        pourBag(b);
        k.check(b.food == 1, "a tap on the dog does not stop the feeding");
    }

    static void progressStaysBelowOneUntilTheLastStep(BonusKit k) {
        FeedPetsBonus b = new FeedPetsBonus(BonusKit.game(320), 7);
        boolean below = true;
        for (int n = 0; n < FeedPetsBonus.FOOD_STEPS; n++) {
            pourBag(b);
            if (b.progress() >= 1f) below = false;
        }
        pourBottle(b);
        finishMeal(b);
        k.check(below && b.eaten && b.progress() <= 0.99f && !b.done(), "progress stays under 1 until the dog is petted");
    }

    static void helpDoesOneStep(BonusKit k) {
        FeedPetsBonus b = new FeedPetsBonus(BonusKit.game(320), 7);
        int before = b.units();
        b.help();
        k.check(b.units() == before + 1, "help does one step: one pour, the water or the petting");
        Bonus.autoHelp = false;
        FeedPetsBonus quiet = new FeedPetsBonus(BonusKit.game(320), 7);
        quiet.help();
        Bonus.autoHelp = true;
        k.check(quiet.units() == 0, "help does nothing in the game (autoHelp off)");
    }
}
