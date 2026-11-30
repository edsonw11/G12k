package com.g12k.papai;

/** Finds the view that draws a bonus screen. */
final class BonusViews {
    private final BonusView teeth = new TeethBonusView(), bed = new BedBonusView(), shower = new ShowerBonusView(),
            hair = new HairBonusView(), dress = new DressBonusView(), meal = new MealBonusView(), pets = new FeedPetsBonusView(),
            language = new LanguageBonusView(), memory = new MemoryBonusView(), car = new CarPuzzleBonusView(), math = new MathBonusView(), numbers = new NumbersBonusView(),
            letters = new LettersBonusView(), wake = new WakeBonusView(), sleep = new SleepBonusView(), pop = new PopBonusView();

    BonusView of(Bonus b) {
        if (b instanceof TeethBonus) return teeth;
        if (b instanceof WakeBonus) return wake;
        if (b instanceof SleepBonus) return sleep;
        if (b instanceof MathBonus) return math;
        if (b instanceof NumbersBonus) return numbers;
        if (b instanceof LettersBonus) return letters;
        if (b instanceof PopBonus) return pop;
        if (b instanceof BedBonus) return bed;
        if (b instanceof ShowerBonus) return shower;
        if (b instanceof HairBonus) return hair;
        if (b instanceof DressBonus) return dress;
        if (b instanceof MealBonus) return meal;
        if (b instanceof FeedPetsBonus) return pets;
        if (b instanceof LanguageBonus) return language;
        if (b instanceof MemoryBonus) return memory;
        if (b instanceof CarPuzzleBonus) return car;
        return null;
    }
}
