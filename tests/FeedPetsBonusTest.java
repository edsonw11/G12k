package com.g12k.papai;

/** Feed the pets bonus: the bag pours in 3 steps, the bottle fills the water bowl, the pets eat, help does one step. */
public final class FeedPetsBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("feed pets", FeedPetsBonus::new);
        titlesMatchThePets(k);
        threePoursFillTheFoodBowl(k);
        wrongBowlsDoNothing(k);
        twoPetsHaveTwoBowlsEach(k);
        helpDoesOneStep(k);
        k.finish("FeedPetsBonusTest");
    }

    /** Drags the item from its current center to a point, then lets go there. */
    static void drag(FeedPetsBonus b, float fromX, float fromY, float toX, float toY) {
        b.onDown(fromX, fromY);
        b.onMove(toX, toY);
        b.onUp(toX, toY);
    }

    static void titlesMatchThePets(BonusKit k) {
        boolean ok = true;
        for (long seed = 1; seed <= 30; seed++) {
            FeedPetsBonus b = new FeedPetsBonus(BonusKit.game(320), seed);
            String t = b.title();
            boolean dogOnly = b.pets == 1 && b.kind[0] == FeedPetsBonus.DOG && t.equals("DAR COMIDA PARA O CACHORRO");
            boolean catOnly = b.pets == 1 && b.kind[0] == FeedPetsBonus.CAT && t.equals("DAR COMIDA PARA O GATO");
            boolean both = b.pets == 2 && t.equals("DAR COMIDA PARA OS DOIS");
            if (!(dogOnly || catOnly || both) || t.length() > 38) ok = false;
        }
        k.check(ok, "the title names the dog, the cat or both, and fits in 38 letters");
    }

    static void threePoursFillTheFoodBowl(BonusKit k) {
        FeedPetsBonus b = new FeedPetsBonus(BonusKit.game(320), 7);
        drag(b, b.bagX, b.bagY, b.bowlX(0), FeedPetsBonus.BOWL_Y);
        drag(b, b.bagX, b.bagY, b.bowlX(0), FeedPetsBonus.BOWL_Y);
        k.check(b.food[0] == 2 && b.progress() > 0, "one pour is one step: the bowl is not full after two");
        drag(b, b.bagX, b.bagY, b.bowlX(0), FeedPetsBonus.BOWL_Y);
        k.check(b.food[0] == 3, "three pours of the food bag fill the food bowl");
        drag(b, b.bagX, b.bagY, b.bowlX(0), FeedPetsBonus.BOWL_Y);
        k.check(b.food[0] == 3, "a full food bowl takes no more food");
    }

    static void wrongBowlsDoNothing(BonusKit k) {
        FeedPetsBonus w = new FeedPetsBonus(BonusKit.game(320), 7);
        drag(w, w.bagX, w.bagY, w.bowlX(w.pets), FeedPetsBonus.BOWL_Y);
        k.check(w.food[0] == 0 && !w.water[0] && w.progress() == 0, "the food bag dropped on a water bowl does nothing");
        drag(w, w.bottleX, w.bottleY, w.bowlX(0), FeedPetsBonus.BOWL_Y);
        k.check(!w.water[0] && w.food[0] == 0, "the water bottle dropped on a food bowl does nothing");
        drag(w, w.bottleX, w.bottleY, w.bowlX(w.pets), FeedPetsBonus.BOWL_Y);
        k.check(w.water[0] && w.progress() > 0, "the water bottle fills the water bowl");
    }

    static void twoPetsHaveTwoBowlsEach(BonusKit k) {
        FeedPetsBonus two = null;
        for (long seed = 1; seed <= 60 && two == null; seed++) {
            FeedPetsBonus c = new FeedPetsBonus(BonusKit.game(320), seed);
            if (c.pets == 2) two = c;
        }
        k.check(two != null, "some seed gives the dog and the cat together");
        if (two == null) return;
        for (int p = 0; p < 2; p++) {
            for (int n = 0; n < FeedPetsBonus.FOOD_STEPS; n++) drag(two, two.bagX, two.bagY, two.bowlX(p), FeedPetsBonus.BOWL_Y);
            drag(two, two.bottleX, two.bottleY, two.bowlX(2 + p), FeedPetsBonus.BOWL_Y);
        }
        k.check(two.eaten[0] && two.eaten[1] && two.progress() == 1f, "both pets eat once each has its food and its water");
    }

    static void helpDoesOneStep(BonusKit k) {
        FeedPetsBonus b = new FeedPetsBonus(BonusKit.game(320), 7);
        int before = b.units();
        b.help();
        k.check(b.units() == before + 1, "help does one step: one pour or one water fill");
    }
}
