package com.g12k.papai;

/** Meal bonus: three variants (breakfast, lunch, dinner), drag the healthy foods to the boy, he chews each one, treats wait. */
public final class MealBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("meal", MealBonus::new);
        k.contract("lunch", (g, seed) -> new MealBonus(g, seed, MealBonus.LUNCH));
        k.contract("dinner", (g, seed) -> new MealBonus(g, seed, MealBonus.DINNER));
        setupIsValid(k);
        variantsHaveTheirOwnFoodsAndTitle(k);
        namesAreShownInThreeLanguages(k);
        dessertWaitsForTheHealthyFood(k);
        lunchAfterArrivingAtSchool(k);
        dinnerOnlyAfterTheLastPhase(k);
        devMenuListsTheThreeMeals(k);
        healthyFoodFeedsTheBoy(k);
        treatBouncesBack(k);
        looseDropStillFeedsHim(k);
        missedDropReturnsHome(k);
        foodIsSwallowedAfterChewing(k);
        lastFoodFinishesTheBonus(k);
        helpDoesOneStep(k);
        k.finish("MealBonusTest");
    }

    static void drag(MealBonus b, int i, float tx, float ty) {
        b.onDown(b.x[i], b.y[i]);
        b.onMove(tx, ty);
        b.onUp(tx, ty);
    }

    static void toMouth(MealBonus b, int i) {
        drag(b, i, b.cx, MealBonus.MOUTH_Y);
    }

    /** Runs the game clock long enough for him to finish chewing. */
    static void chew(MealBonus b) {
        for (float t = 0; t < MealBonus.CHEW_TIME + 0.2f; t += BonusKit.DT) b.update(BonusKit.DT);
    }

    static int firstTreat(MealBonus b) {
        for (int i = 0; i < b.n; i++) if (b.isTreat(i)) return i;
        return -1;
    }

    static void setupIsValid(BonusKit k) {
        boolean ok = true, tableOk = true;
        for (int meal = 0; meal < 3; meal++) for (long s = 1; s <= 30; s++) {
            for (int w : new int[]{240, 420}) {
                MealBonus b = new MealBonus(BonusKit.game(w), s, meal);
                int treats = 0;
                for (int i = 0; i < b.n; i++) {
                    if (b.isTreat(i)) treats++;
                    if (b.homeX[i] < 12 || b.homeX[i] > w - 12) ok = false;
                    if (b.homeY[i] < MealBonus.TABLE_Y + 8 || b.homeY[i] > Game.H - 8) tableOk = false;
                    for (int j = 0; j < i; j++) {
                        if (Math.abs(b.homeX[i] - b.homeX[j]) < 20 && Math.abs(b.homeY[i] - b.homeY[j]) < 20) tableOk = false;
                    }
                }
                if (b.n < 6 || b.n > 8 || treats < 1 || treats > 2 || b.need != 5 || b.n != b.need + treats) ok = false;
            }
        }
        k.check(ok, "6 to 8 foods: 5 to eat (the dinner dessert included) and 1 or 2 treats, all inside the screen");
        k.check(tableOk, "every food lies on the table, apart from the others");
        k.check(new MealBonus(BonusKit.game(320), 1).meal == MealBonus.BREAKFAST, "the plain constructor is the breakfast of the morning pool");
    }

    static void healthyFoodFeedsTheBoy(BonusKit k) {
        MealBonus b = new MealBonus(BonusKit.game(320), 3);
        int i = b.firstRight();
        toMouth(b, i);
        k.check(b.eaten[i] && b.chewing(), "a healthy food dropped on his mouth is eaten and he chews");
        k.check(b.progress() == 0, "a food only counts when he has swallowed it");
        k.check(b.game.voice.size() == 1 && b.game.voice.get(0)[0].equals("pt"), "the food name is spoken in Portuguese");
        k.check(b.nameT > 0, "the name is shown while he eats");
    }

    static void treatBouncesBack(BonusKit k) {
        MealBonus b = new MealBonus(BonusKit.game(320), 3);
        int t = firstTreat(b);
        toMouth(b, t);
        k.check(!b.eaten[t] && !b.chewing() && b.progress() == 0, "a treat does not count");
        k.check(b.x[t] == b.homeX[t] && b.y[t] == b.homeY[t], "a treat goes back to the table");
        k.check(b.noT > 0 && b.game.sounds.contains(Game.S_BOING), "he shakes his head at a treat, with a soft boing");
    }

    /** A drop on his face or chest, not exactly on the mouth, still feeds him (a child got stuck like that in another screen). */
    static void looseDropStillFeedsHim(BonusKit k) {
        float[][] spots = {{28, MealBonus.MOUTH_Y - 20}, {-28, MealBonus.MOUTH_Y + 18}, {0, 66}, {20, MealBonus.MOUTH_Y + 24}};
        boolean ok = true;
        for (float[] s : spots) {
            MealBonus b = new MealBonus(BonusKit.game(320), 3);
            int i = b.firstRight();
            drag(b, i, b.cx + s[0], s[1]);
            if (!b.eaten[i] || !b.chewing()) ok = false;
        }
        k.check(ok, "a food dropped anywhere on his face or chest still feeds him");
        MealBonus t = new MealBonus(BonusKit.game(320), 3);
        int i = t.firstRight();
        drag(t, i, t.cx, MealBonus.TABLE_Y + 10);
        k.check(!t.eaten[i], "a food left on the table does not feed him");
    }

    static void missedDropReturnsHome(BonusKit k) {
        MealBonus b = new MealBonus(BonusKit.game(320), 3);
        int i = b.firstRight();
        drag(b, i, 20, 60);
        k.check(!b.eaten[i] && b.x[i] == b.homeX[i], "dropping far from his mouth sends the food back");
    }

    static void foodIsSwallowedAfterChewing(BonusKit k) {
        MealBonus b = new MealBonus(BonusKit.game(320), 5);
        int first = b.firstRight();
        toMouth(b, first);
        int second = b.firstRight();
        toMouth(b, second);
        k.check(!b.eaten[second] && b.x[second] == b.homeX[second], "he cannot take a new food while he chews");
        chew(b);
        k.check(b.eatenCount == 1 && !b.chewing() && b.progress() > 0, "after chewing the food is swallowed and counts");
        k.check(b.mouthOpen() == false, "his mouth is closed when nothing is near it");
        int third = b.firstRight();
        b.onDown(b.x[third], b.y[third]);
        b.onMove(b.cx, MealBonus.MOUTH_Y - 20);
        k.check(b.mouthOpen(), "he opens his mouth when a food comes close");
        b.onUp(b.cx, MealBonus.MOUTH_Y - 20);
    }

    static void lastFoodFinishesTheBonus(BonusKit k) {
        MealBonus b = new MealBonus(BonusKit.game(320), 6);
        boolean capped = true;
        for (int n = 0; n < b.need; n++) {
            toMouth(b, b.firstRight());
            if (b.progress() >= 1f) capped = false;
            chew(b);
            if (n < b.need - 1 && b.progress() >= 1f) capped = false;
        }
        k.check(capped, "progress stays under 1 until the last food is swallowed");
        k.check(b.eatenCount == b.need && b.done(), "swallowing the last food finishes the bonus");
    }

    static void helpDoesOneStep(BonusKit k) {
        MealBonus b = new MealBonus(BonusKit.game(320), 9);
        b.help();
        k.check(b.chewing() && b.eatenCount == 0, "help gives him one right food");
        boolean treatEaten = false;
        for (int n = 0; n < 40 && !b.done(); n++) {
            chew(b);
            b.help();
        }
        for (int i = 0; i < b.n; i++) if (b.eaten[i] && b.isTreat(i)) treatEaten = true;
        k.check(!treatEaten, "help never gives him a treat");
        Bonus.autoHelp = false;
        MealBonus quiet = new MealBonus(BonusKit.game(320), 9);
        quiet.help();
        Bonus.autoHelp = true;
        k.check(!quiet.chewing(), "help does nothing in the game (autoHelp off)");
    }

    static java.util.Set<Integer> kinds(MealBonus b) {
        java.util.Set<Integer> out = new java.util.HashSet<>();
        for (int f : b.food) out.add(f);
        return out;
    }

    static void variantsHaveTheirOwnFoodsAndTitle(BonusKit k) {
        String[] title = {"CAFÉ DA MANHÃ", "ALMOÇO", "JANTAR"};
        boolean ok = true;
        for (int m = 0; m < 3; m++) {
            MealBonus b = new MealBonus(BonusKit.game(320), 4, m);
            if (!b.title().equals(title[m])) ok = false;
            for (int f : MealBonus.MEAL_FOODS[m]) if (!kinds(b).contains(f)) ok = false;
            if (m == MealBonus.DINNER && !kinds(b).contains(MealBonus.DESSERT)) ok = false;
        }
        k.check(ok, "each variant has its own title and shows all its own foods");
        MealBonus bf = new MealBonus(BonusKit.game(320), 4, MealBonus.BREAKFAST), lu = new MealBonus(BonusKit.game(320), 4, MealBonus.LUNCH), di = new MealBonus(BonusKit.game(320), 4, MealBonus.DINNER);
        k.check(kinds(bf).contains(0) && kinds(bf).contains(1) && kinds(bf).contains(3), "breakfast has milk, bread and cereal");
        k.check(kinds(lu).contains(5) && kinds(lu).contains(6) && kinds(lu).contains(7), "lunch has rice, beans and chicken");
        k.check(kinds(di).contains(9) && kinds(di).contains(10) && kinds(di).contains(12), "dinner has soup, pasta and water");
        k.check(!kinds(bf).contains(5) && !kinds(lu).contains(0) && !kinds(di).contains(5), "no food of another meal");
        k.check(Bonuses.create(Bonuses.MEAL, BonusKit.game(320), 1) instanceof MealBonus && ((MealBonus) Bonuses.create(Bonuses.MEAL, BonusKit.game(320), 1)).meal == MealBonus.BREAKFAST
            && ((MealBonus) Bonuses.create(Bonuses.LUNCH, BonusKit.game(320), 1)).meal == MealBonus.LUNCH
            && ((MealBonus) Bonuses.create(Bonuses.DINNER, BonusKit.game(320), 1)).meal == MealBonus.DINNER, "Bonuses builds the three kinds");
        k.check(!Bonuses.in(Bonuses.ROUTINE, Bonuses.LUNCH) && !Bonuses.in(Bonuses.ROUTINE, Bonuses.DINNER) && Bonuses.in(Bonuses.ROUTINE, Bonuses.MEAL), "only the breakfast is in the morning pool");
    }

    static void namesAreShownInThreeLanguages(BonusKit k) {
        boolean ok = true;
        for (int f = 0; f < MealBonus.NAME.length; f++) {
            String all = MealBonus.NAME[f] + MealBonus.EN[f] + MealBonus.ES[f];
            if (MealBonus.EN[f].isEmpty() || MealBonus.ES[f].isEmpty() || all.contains("/")) ok = false;
        }
        k.check(ok && MealBonus.EN.length == MealBonus.NAME.length && MealBonus.ES.length == MealBonus.NAME.length && MealBonus.EN[0].equals("MILK") && MealBonus.ES[0].equals("LECHE"),
            "every food has English and Spanish names (MILK, LECHE) and none uses a slash");
    }

    /** The dinner dessert is a treat offered too early: he shakes his head, and it waits until the healthy food is eaten. */
    static void dessertWaitsForTheHealthyFood(BonusKit k) {
        MealBonus b = new MealBonus(BonusKit.game(320), 2, MealBonus.DINNER);
        int d = -1;
        for (int i = 0; i < b.n; i++) if (b.isDessert(i)) d = i;
        toMouth(b, d);
        k.check(!b.eaten[d] && !b.chewing() && b.noT > 0 && b.x[d] == b.homeX[d], "dessert offered too early: he shakes his head and it goes back");
        int healthyBefore = b.healthyLeft();
        k.check(healthyBefore == 4 && b.firstRight() != d, "the hint never points at the dessert while healthy food is left");
        while (b.healthyLeft() > 0) {
            toMouth(b, b.firstRight());
            chew(b);
        }
        k.check(!b.done() && b.progress() < 1f && b.firstRight() == d, "after the healthy food the dessert is the last bite and the screen is not done yet");
        toMouth(b, d);
        k.check(b.eaten[d] && b.chewing() && !b.done(), "now he eats the dessert");
        chew(b);
        k.check(b.eatenCount == b.need && b.done(), "the screen ends only after the last bite (the dessert)");
        MealBonus t = new MealBonus(BonusKit.game(320), 2, MealBonus.DINNER);
        int treat = firstTreat(t);
        while (t.healthyLeft() > 0) {
            toMouth(t, t.firstRight());
            chew(t);
        }
        toMouth(t, treat);
        k.check(!t.eaten[treat], "a plain treat (candy, soda) is never eaten, even at the end");
    }

    /** Plays the game until the condition holds (max seconds). */
    static boolean until(Game g, float seconds, java.util.function.BooleanSupplier cond) {
        for (float t = 0; t < seconds; t += BonusKit.DT) {
            if (cond.getAsBoolean()) return true;
            g.update(BonusKit.DT);
        }
        return cond.getAsBoolean();
    }

    static Game gameAtChapter(int chapter) {
        Game g = new Game();
        g.onDown(100, 100);
        for (int i = 0; i < 30; i++) g.update(BonusKit.DT);
        g.chapterNo = chapter;
        float[] r = g.pickRect(Game.C_MAMAE);
        g.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
        g.skipBonus(); // the morning screen
        g.stagesOn = false;
        g.bonuses.stopsDone = BonusFlow.STOPS.length; // the stops on foot are done: only the meals are left
        g.cross = Game.Cross.DONE;
        return g;
    }

    static int count(Game g, int kind) {
        int n = 0;
        for (int h : g.bonuses.history) if (h == kind) n++;
        return n;
    }

    static void lunchAfterArrivingAtSchool(BonusKit k) {
        for (int chapter : new int[]{1, 3}) {
            Game g = gameAtChapter(chapter);
            g.x = Game.STOP_X;
            boolean lunch = until(g, 10, () -> g.phase == Game.Phase.BONUS && g.bonuses.current instanceof MealBonus);
            k.check(lunch && ((MealBonus) g.bonuses.current).meal == MealBonus.LUNCH, "phase " + chapter + ": lunch starts when the pair arrives at the school");
            k.check(g.transition.caption.equals("HORA DO ALMOÇO!"), "the passage card says HORA DO ALMOÇO!");
            boolean ended = until(g, 400, () -> g.mode == Game.Mode.END);
            k.check(ended && g.phase == Game.Phase.ENDING, "phase " + chapter + ": after lunch the school ending and the end panel come");
            k.check(count(g, Bonuses.LUNCH) == 1 && count(g, Bonuses.DINNER) == 0, "phase " + chapter + ": lunch once, no dinner before the last phase");
        }
        Game boss = gameAtChapter(Chapter.COUNT);
        boss.stagesOn = true;
        boss.x = Game.STOP_X;
        boolean bossFirst = until(boss, 20, () -> boss.phase == Game.Phase.STAGE || (boss.phase == Game.Phase.BONUS && boss.bonuses.current instanceof MealBonus));
        k.check(bossFirst && boss.phase != Game.Phase.BONUS && boss.bonuses.history.indexOf(Bonuses.LUNCH) < 0, "last phase: the boss at the gate comes before lunch");
        boolean lunchAfter = until(boss, 400, () -> boss.phase == Game.Phase.BONUS && boss.bonuses.current instanceof MealBonus
            && ((MealBonus) boss.bonuses.current).meal == MealBonus.LUNCH || boss.mode == Game.Mode.END);
        k.check(lunchAfter && boss.mode != Game.Mode.END, "last phase: lunch comes after the boss (" + boss.phase + ")");
    }

    static void dinnerOnlyAfterTheLastPhase(BonusKit k) {
        Game g = gameAtChapter(Chapter.COUNT);
        g.x = Game.STOP_X;
        boolean lunch = until(g, 10, () -> g.phase == Game.Phase.BONUS);
        boolean dinner = until(g, 400, () -> g.phase == Game.Phase.BONUS && g.bonuses.current instanceof MealBonus && ((MealBonus) g.bonuses.current).meal == MealBonus.DINNER);
        k.check(lunch && dinner, "the last phase shows lunch, then dinner");
        k.check(g.mode != Game.Mode.END && g.transition.caption.equals("HORA DO JANTAR!"), "dinner comes before the final end panel, card HORA DO JANTAR!");
        boolean end = until(g, 400, () -> g.mode == Game.Mode.END);
        k.check(end && count(g, Bonuses.DINNER) == 1 && count(g, Bonuses.LUNCH) == 1, "after dinner the final end panel shows, one lunch and one dinner");
        int dinnerAt = g.bonuses.history.indexOf(Bonuses.DINNER), lunchAt = g.bonuses.history.indexOf(Bonuses.LUNCH);
        k.check(lunchAt >= 0 && lunchAt < dinnerAt, "lunch comes before dinner");
    }

    static void devMenuListsTheThreeMeals(BonusKit k) {
        DevMenu menu = new DevMenu();
        java.util.List<DevMenu.Item> items = menu.items(BonusKit.game(320));
        java.util.Set<String> titles = new java.util.HashSet<>();
        for (DevMenu.Item it : items) if (it.type == DevMenu.BONUS && (it.kind == Bonuses.MEAL || it.kind == Bonuses.LUNCH || it.kind == Bonuses.DINNER)) titles.add(it.text);
        k.check(titles.contains("CAFÉ DA MANHÃ") && titles.contains("ALMOÇO") && titles.contains("JANTAR"), "the dev menu BÔNUS page lists the three meals");
        float[] last = menu.itemRect(items.size() - 1, 320, items.size());
        k.check(last[1] + last[3] <= Game.H, "the menu items fit on the screen");
    }
}
