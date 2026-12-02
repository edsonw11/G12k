package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The list of bonus screens and the random pick. No Android classes. */
final class Bonuses {
    static final int TEETH = 0, BED = 1, SHOWER = 2, HAIR = 3, DRESS = 4, MEAL = 5, PETS = 6;
    static final int ENGLISH = 7, SPANISH = 8, MEMORY = 9, CAR = 10, MATH = 11, NUMBERS = 12, LETTERS = 13;
    /** Meals shown by the journey, not picked at random: lunch at the school, dinner at home after the last phase. */
    static final int LUNCH = 14, DINNER = 15;
    /** The day cycle screens, not in any random pool: waking up (the opening and every morning) and going to sleep (every night, the finale). */
    static final int WAKE = 16, SLEEP = 17;
    /** ESTOURA A LETRA / ESTOURA A PALAVRA: balloons with letters or words float up, the child taps the right ones. */
    static final int POP = 18;

    /** Morning routine screens at home (one at the start of phases 2 to 5: breakfast first, then the others in turn). */
    static final int[] ROUTINE = {TEETH, BED, SHOWER, HAIR, DRESS, MEAL, PETS};
    /** Screens of the school after arriving (the school is where you learn: one per phase, then lunch). */
    static final int[] SCHOOL = {LETTERS, ENGLISH, SPANISH, MATH, NUMBERS, MEMORY, CAR, POP};
    /** What a secret door of the map plays (once per visit): the pop it screen first, then the learning screens. */
    static final int[] SECRET = {POP, LETTERS, ENGLISH, SPANISH, MATH, NUMBERS, MEMORY, CAR};

    private Bonuses() {
    }

    static Bonus create(int kind, Game g, long seed) {
        switch (kind) {
            case TEETH: return new TeethBonus(g, seed);
            case BED: return new BedBonus(g, seed);
            case SHOWER: return new ShowerBonus(g, seed);
            case HAIR: return new HairBonus(g, seed);
            case DRESS: return new DressBonus(g, seed);
            case MEAL: return new MealBonus(g, seed, MealBonus.BREAKFAST);
            case LUNCH: return new MealBonus(g, seed, MealBonus.LUNCH);
            case DINNER: return new MealBonus(g, seed, MealBonus.DINNER);
            case WAKE: return new WakeBonus(g, seed);
            case SLEEP: return new SleepBonus(g, seed);
            case PETS: return new FeedPetsBonus(g, seed);
            case ENGLISH: return new LanguageBonus(g, seed, "en");
            case SPANISH: return new LanguageBonus(g, seed, "es");
            case MEMORY: return new MemoryBonus(g, seed);
            case CAR: return new CarPuzzleBonus(g, seed);
            case MATH: return new MathBonus(g, seed);
            case NUMBERS: return new NumbersBonus(g, seed);
            case LETTERS: return new LettersBonus(g, seed);
            case POP: return new PopBonus(g, seed);
            default: throw new IllegalArgumentException("unknown bonus kind: " + kind);
        }
    }

    /**
     * A random kind from the pool, leaving out the ones of this pool shown in the last few picks (at most half the pool),
     * so the next games do not feel the same.
     */
    static int pick(int[] pool, List<Integer> history, Random rnd) {
        int keepOut = pool.length / 2;
        List<Integer> recent = new ArrayList<>();
        for (int i = history.size() - 1; i >= 0 && recent.size() < keepOut; i--) {
            if (in(pool, history.get(i)) && !recent.contains(history.get(i))) recent.add(history.get(i));
        }
        List<Integer> fresh = new ArrayList<>();
        for (int k : pool) if (!recent.contains(k)) fresh.add(k);
        return fresh.get(rnd.nextInt(fresh.size()));
    }

    static boolean in(int[] pool, int kind) {
        for (int k : pool) if (k == kind) return true;
        return false;
    }
}
