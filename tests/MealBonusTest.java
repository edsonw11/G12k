package com.g12k.papai;

/**
 * Meal bonus: three variants (breakfast, lunch, dinner). Everybody at the table is fed: each person shows a thought
 * bubble with the food they want, the child drags it to them, the wrong person refuses, then a dessert round for all,
 * then HUMMM! and the end.
 */
public final class MealBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("meal", MealBonus::new);
        k.contract("lunch", (g, seed) -> new MealBonus(g, seed, MealBonus.LUNCH));
        k.contract("dinner", (g, seed) -> new MealBonus(g, seed, MealBonus.DINNER));
        for (int n : new int[]{1, 2, 4}) {
            final int diners = n;
            k.contract("meal for " + n, (g, seed) -> new MealBonus(g, seed, MealBonus.LUNCH, diners));
        }
        setupIsValid(k);
        everybodyAtTheTableIsSeated(k);
        variantsHaveTheirOwnFoodsAndTitle(k);
        namesAreShownInThreeLanguages(k);
        bubbleShowsPortugueseEnglishSpanish(k);
        rightPersonIsFed(k);
        wrongPersonRefuses(k);
        looseDropStillFeeds(k);
        missedDropReturnsHome(k);
        everyoneEatsBeforeDessert(k);
        dessertForAllThenEnd(k);
        worksFor1And2And4Diners(k);
        helpFeedsOnePerson(k);
        lunchAfterArrivingAtSchool(k);
        dinnerOnlyAfterTheLastPhase(k);
        devMenuListsTheThreeMeals(k);
        k.finish("MealBonusTest");
    }

    static void drag(MealBonus b, int i, float tx, float ty) {
        b.onDown(b.x[i], b.y[i]);
        b.onMove(tx, ty);
        b.onUp(tx, ty);
    }

    /** Drags the food a person wants to their mouth. */
    static void feed(MealBonus b, int d) {
        drag(b, b.itemFor(d), b.seatX[d], b.mouthY(d));
    }

    /** Runs the game clock long enough for everybody to finish chewing. */
    static void chew(MealBonus b) {
        for (float t = 0; t < MealBonus.CHEW_TIME + 0.2f; t += BonusKit.DT) b.update(BonusKit.DT);
    }

    /** Feeds every person who still waits, one after the other, until the round changes or the screen ends. */
    static void feedRound(MealBonus b) {
        int round = b.round;
        for (int d = 0; d < b.diners; d++) {
            if (b.round != round) break;
            if (!b.fed[d]) {
                feed(b, d);
                chew(b);
            }
        }
    }

    static boolean has(java.util.List<String[]> voice, String lang, String text) {
        for (String[] v : voice) if (v[0].equals(lang) && v[1].equals(text)) return true;
        return false;
    }

    static void setupIsValid(BonusKit k) {
        boolean wants = true, table = true, seats = true;
        for (int meal = 0; meal < 3; meal++) for (int diners = 1; diners <= 4; diners++) for (long s = 1; s <= 12; s++) {
            for (int w : new int[]{240, 420}) {
                MealBonus b = new MealBonus(BonusKit.game(w), s, meal, diners);
                java.util.Set<Integer> seen = new java.util.HashSet<>();
                for (int d = 0; d < b.diners; d++) {
                    seen.add(b.want[d]);
                    boolean inPool = false;
                    for (int f : MealBonus.MEAL_FOODS[meal]) if (f == b.want[d]) inPool = true;
                    if (!inPool || b.itemFor(d) < 0) wants = false;
                    if (b.seatX[d] < 14 || b.seatX[d] > w - 14) seats = false;
                    for (int e = 0; e < d; e++) if (Math.abs(b.seatX[d] - b.seatX[e]) < 40) seats = false;
                }
                if (seen.size() != b.diners || b.diners != diners || b.need != diners * 2) wants = false;
                if (b.n != diners + (MealBonus.MEAL_FOODS[meal].length > diners ? 1 : 0)) table = false;
                for (int i = 0; i < b.n; i++) {
                    if (b.homeX[i] < 14 || b.homeX[i] > w - 14 || b.homeY[i] < MealBonus.TABLE_Y + 8 || b.homeY[i] > Game.H - 8) table = false;
                    for (int j = 0; j < i; j++) if (Math.abs(b.homeX[i] - b.homeX[j]) < 26) table = false;
                }
            }
        }
        k.check(wants, "every person wants a different food of the meal and it is on the table");
        k.check(table, "the table holds the wished foods and one more, each on its own spot inside the screen");
        k.check(seats, "everybody sits inside the screen, apart from the others");
        k.check(new MealBonus(BonusKit.game(320), 1).meal == MealBonus.BREAKFAST, "the plain constructor is the breakfast of the morning pool");
    }

    static void everybodyAtTheTableIsSeated(BonusKit k) {
        Game g = BonusKit.game(420);
        g.companion = Game.C_MAMAE;
        MealBonus two = new MealBonus(g, 1, MealBonus.LUNCH);
        k.check(two.diners == 2 && count(two.who, MealBonus.BOY) == 1 && count(two.who, Game.C_MAMAE) == 1, "lunch with one companion: the boy and the companion are fed");
        g.companion = Game.C_TRIO;
        MealBonus trio = new MealBonus(g, 1, MealBonus.LUNCH);
        k.check(trio.diners == 3 && count(trio.who, Game.C_PEDRO) == 1 && count(trio.who, Game.C_BIA) == 1 && count(trio.who, MealBonus.BOY) == 1, "with the trio: the boy, Pedro and Bia are all fed");
        g.companion = Game.C_PAPAI;
        MealBonus dinner = new MealBonus(g, 1, MealBonus.DINNER);
        boolean once = true;
        for (int w : dinner.who) if (count(dinner.who, w) != 1) once = false;
        k.check(dinner.diners == 4 && once && count(dinner.who, Game.C_PAPAI) == 1, "dinner: the family joins the table and nobody sits twice");
        MealBonus alone = new MealBonus(g, 1, MealBonus.BREAKFAST, 1);
        k.check(alone.diners == 1 && alone.who[0] == MealBonus.BOY, "one person at the table is the boy");
        MealBonus narrow = new MealBonus(BonusKit.game(240), 1, MealBonus.DINNER);
        k.check(narrow.diners == 3, "dinner on a narrow screen seats three");
    }

    static int count(int[] a, int v) {
        int n = 0;
        for (int x : a) if (x == v) n++;
        return n;
    }

    static void bubbleShowsPortugueseEnglishSpanish(BonusKit k) {
        MealBonus b = new MealBonus(BonusKit.game(320), 5, MealBonus.BREAKFAST, 2);
        boolean ok = true;
        for (int d = 0; d < b.diners; d++) {
            String[] w = b.bubbleWords(d);
            int f = b.want[d];
            if (w == null || w.length != 3 || !w[0].equals(MealBonus.NAME[f]) || !w[1].equals(MealBonus.EN[f]) || !w[2].equals(MealBonus.ES[f])) ok = false;
            if (w != null && (w[0].equals(w[1]) && !w[0].equals("BANANA") && !w[0].equals("CEREAL"))) ok = false;
        }
        k.check(ok, "each bubble shows the Portuguese word, then the English and the Spanish one");
        feed(b, 0);
        k.check(b.bubbleWords(0) == null && b.bubbleWords(1) != null, "the bubble of a fed person is gone, the other keeps asking");
    }

    static void rightPersonIsFed(BonusKit k) {
        MealBonus b = new MealBonus(BonusKit.game(320), 3, MealBonus.BREAKFAST, 2);
        int i = b.itemFor(1), food = b.food[i];
        feed(b, 1);
        k.check(b.eaten[i] && b.chewing(1) && b.fed[1] && !b.fed[0], "the right food dropped on the right person is eaten and they chew");
        k.check(b.progress() == 0, "a food only counts when it is swallowed");
        k.check(b.game.voice.size() == 1 && has(b.game.voice, "pt", MealBonus.NAME[food]), "the voice says the food in Portuguese");
        chew(b);
        k.check(b.eatenCount == 1 && !b.chewing(1) && b.joy[1] > 0 && b.progress() > 0 && b.progress() < 1, "after chewing it is swallowed, the person celebrates (heart and coin)");
        k.check(b.game.sounds.contains(Game.S_COIN), "a coin sound when they swallow");
    }

    static void wrongPersonRefuses(BonusKit k) {
        MealBonus b = new MealBonus(BonusKit.game(320), 3, MealBonus.LUNCH, 3);
        int i = b.itemFor(0);
        drag(b, i, b.seatX[1], b.mouthY(1));
        k.check(!b.eaten[i] && !b.chewing(1) && !b.fed[1] && b.progress() == 0, "the wrong person does not eat it");
        k.check(b.noT[1] > 0 && b.game.sounds.contains(Game.S_BOING), "the wrong person shakes the head, with a soft boing");
        k.check(has(b.game.voice, "pt", "EU QUERO " + MealBonus.NAME[b.want[1]]), "the wrong person says what they want");
        k.check(b.x[i] == b.homeX[i] && b.y[i] == b.homeY[i], "the food goes back to its plate");
        int decoy = -1;
        for (int j = 0; j < b.n; j++) {
            boolean wished = false;
            for (int d = 0; d < b.diners; d++) if (b.food[j] == b.want[d]) wished = true;
            if (!wished) decoy = j;
        }
        MealBonus e = new MealBonus(BonusKit.game(320), 3, MealBonus.LUNCH, 3);
        int extra = -1;
        for (int j = 0; j < e.n; j++) {
            boolean wished = false;
            for (int d = 0; d < e.diners; d++) if (e.food[j] == e.want[d]) wished = true;
            if (!wished) extra = j;
        }
        drag(e, extra, e.seatX[0], e.mouthY(0));
        k.check(decoy >= 0 && !e.eaten[extra] && e.noT[0] > 0, "a food nobody asked for is refused by everybody");
        // a person who already ate does not take a second food
        MealBonus f = new MealBonus(BonusKit.game(320), 3, MealBonus.LUNCH, 2);
        feed(f, 0);
        chew(f);
        drag(f, f.itemFor(1), f.seatX[0], f.mouthY(0));
        k.check(!f.fed[1] && f.noT[0] > 0, "someone who has eaten refuses another food");
    }

    /** A drop anywhere on the face or chest of a person, not exactly on the mouth, still feeds them. */
    static void looseDropStillFeeds(BonusKit k) {
        float[][] spots = {{20, -22}, {-20, 18}, {0, -40}, {16, 24}};
        boolean ok = true;
        for (float[] s : spots) {
            MealBonus b = new MealBonus(BonusKit.game(420), 3, MealBonus.DINNER, 4);
            int d = 2;
            drag(b, b.itemFor(d), b.seatX[d] + s[0], Math.min(MealBonus.TABLE_Y, b.mouthY(d) + s[1]));
            if (!b.fed[d] || !b.chewing(d)) ok = false;
        }
        k.check(ok, "a food dropped anywhere on the face or chest of the right person still feeds them");
        MealBonus t = new MealBonus(BonusKit.game(420), 3, MealBonus.DINNER, 4);
        drag(t, t.itemFor(1), t.seatX[1], MealBonus.TABLE_Y + 22);
        k.check(!t.fed[1], "a food left on the table does not feed anybody");
    }

    static void missedDropReturnsHome(BonusKit k) {
        MealBonus b = new MealBonus(BonusKit.game(420), 3, MealBonus.BREAKFAST, 2);
        int i = b.itemFor(0);
        drag(b, i, 8, 60);
        k.check(!b.eaten[i] && b.x[i] == b.homeX[i] && b.noT[0] == 0 && b.noT[1] == 0, "dropping far from everybody sends the food back and nobody complains");
    }

    static void everyoneEatsBeforeDessert(BonusKit k) {
        for (int diners : new int[]{1, 2, 4}) {
            MealBonus b = new MealBonus(BonusKit.game(420), 7, MealBonus.LUNCH, diners);
            boolean dessertEarly = false;
            for (int d = 0; d < diners; d++) {
                feed(b, d);
                if (d < diners - 1) {
                    chew(b);
                    if (b.dessertRound()) dessertEarly = true;
                }
            }
            k.check(!dessertEarly && !b.dessertRound() && b.hungry() == 0, diners + " at the table: the dessert waits until every person has taken the food");
            k.check(b.progress() < 1f && !b.done(), diners + " at the table: not finished while the last one chews");
            chew(b);
            k.check(b.dessertRound() && b.hungry() == diners && b.eatenCount == diners, diners + " at the table: after the last swallow the dessert round starts for all");
        }
    }

    static void dessertForAllThenEnd(BonusKit k) {
        MealBonus b = new MealBonus(BonusKit.game(420), 11, MealBonus.DINNER, 3);
        feedRound(b);
        k.check(b.dessertRound() && b.introT > 0 && has(b.game.voice, "pt", "SOBREMESA"), "the dessert round is announced");
        boolean sweets = true;
        java.util.Set<Integer> wanted = new java.util.HashSet<>();
        for (int d = 0; d < b.diners; d++) {
            wanted.add(b.wantOf(d));
            boolean isDessert = false;
            for (int f : MealBonus.DESSERTS) if (f == b.wantOf(d)) isDessert = true;
            String[] w = b.bubbleWords(d);
            if (!isDessert || b.itemFor(d) < 0 || w == null || !w[1].equals(MealBonus.EN[b.wantOf(d)])) sweets = false;
        }
        k.check(sweets && wanted.size() == 3 && b.n == 3, "everyone asks for a different dessert and each one is on the table");
        // the main food does not feed anybody now
        boolean capped = true;
        for (int d = 0; d < b.diners; d++) {
            feed(b, d);
            if (b.progress() >= 1f || b.progress() > 0.99f) capped = false;
            if (d < b.diners - 1) chew(b);
        }
        k.check(capped && !b.done() && !b.yum, "the screen is not done while the last dessert is chewed");
        chew(b);
        k.check(b.eatenCount == b.need && b.yum && has(b.game.voice, "pt", "HUMMM"), "after the last bite: HUMMM!");
        b.update(BonusKit.DT);
        k.check(b.done() && b.progress() == 1f, "the screen ends only after the last bite");
    }

    static void worksFor1And2And4Diners(BonusKit k) {
        for (int diners : new int[]{1, 2, 4}) for (int meal = 0; meal < 3; meal++) {
            for (int w : new int[]{240, 420}) {
                MealBonus b = new MealBonus(BonusKit.game(w), 9 + meal, meal, diners);
                int guard = 0;
                while (!b.done() && guard++ < 30) {
                    feedRound(b);
                    chew(b);
                    b.update(BonusKit.DT);
                }
                k.check(b.done() && b.eatenCount == diners * 2 && b.hungry() == 0, "meal " + meal + " for " + diners + " (w" + w + ") is finished by feeding everybody twice");
            }
        }
    }

    static void helpFeedsOnePerson(BonusKit k) {
        MealBonus b = new MealBonus(BonusKit.game(320), 9, MealBonus.LUNCH, 3);
        b.help();
        k.check(b.chewing(0) && !b.chewing(1) && b.eatenCount == 0, "help feeds one hungry person with the food they want");
        Bonus.autoHelp = false;
        MealBonus quiet = new MealBonus(BonusKit.game(320), 9, MealBonus.LUNCH, 3);
        quiet.help();
        Bonus.autoHelp = true;
        k.check(!quiet.anyChewing(), "help does nothing in the game (autoHelp off)");
        MealBonus idle = new MealBonus(BonusKit.game(320), 9, MealBonus.DINNER, 4);
        k.check(BonusKit.idleUntilDone(idle, 600) > 0, "with autoHelp on a child who does nothing still finishes");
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
            for (int f : kinds(b)) {
                boolean mine = false;
                for (int g : MealBonus.MEAL_FOODS[m]) if (g == f) mine = true;
                if (!mine) ok = false;
            }
        }
        k.check(ok, "each variant has its own title and only its own foods");
        boolean all = true;
        for (int m = 0; m < 3; m++) {
            java.util.Set<Integer> seen = new java.util.HashSet<>();
            for (long s = 1; s <= 60; s++) seen.addAll(kinds(new MealBonus(BonusKit.game(420), s, m, 2)));
            for (int f : MealBonus.MEAL_FOODS[m]) if (!seen.contains(f)) all = false;
        }
        k.check(all, "over many tables every food of the meal shows up");
        MealBonus bf = new MealBonus(BonusKit.game(320), 4, MealBonus.BREAKFAST, 1);
        k.check(MealBonus.MEAL_FOODS[0][0] == 0 && MealBonus.MEAL_FOODS[1][0] == 5 && MealBonus.MEAL_FOODS[2][0] == 9 && bf.diners == 1, "breakfast has milk, lunch rice, dinner soup");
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
        k.check(ok && MealBonus.EN.length == MealBonus.NAME.length && MealBonus.ES.length == MealBonus.NAME.length
            && MealBonus.EN[0].equals("MILK") && MealBonus.ES[0].equals("LECHE"), "every food has English and Spanish names (MILK, LECHE), and none uses a slash");
    }

    /** Plays the game until the condition holds (max seconds). */
    /** Like until, but the child answers every bonus screen at once (the learning ones need a real answer). */
    static boolean untilSkipping(Game g, float seconds, java.util.function.BooleanSupplier cond) {
        for (float t = 0; t < seconds; t += BonusKit.DT) {
            if (cond.getAsBoolean()) return true;
            if (g.cross == Game.Cross.WAIT && g.lightIsGreen()) g.onDown(g.viewW / 2f, 60);
            if (g.phase == Game.Phase.BONUS && g.bonuses.current != null && !g.transition.active()) g.bonuses.skipCurrent();
            g.update(BonusKit.DT);
        }
        return cond.getAsBoolean();
    }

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
        g.skipBonus(); // the wake up before the picker
        for (int i = 0; i < 30; i++) g.update(BonusKit.DT);
        g.chapterNo = chapter;
        float[] r = g.pickRect(Game.C_MAMAE);
        g.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
        g.stagesOn = false;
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
            boolean lunch = untilSkipping(g, 1000, () -> g.phase == Game.Phase.BONUS && g.bonuses.current instanceof MealBonus);
            k.check(lunch && ((MealBonus) g.bonuses.current).meal == MealBonus.LUNCH, "phase " + chapter + ": lunch starts when the pair arrives at the school");
            k.check(g.transition.caption.equals("HORA DO ALMOÇO!"), "the passage card says HORA DO ALMOÇO!");
            boolean ended = untilSkipping(g, 1000, () -> g.mode == Game.Mode.END);
            k.check(ended && g.phase == Game.Phase.ENDING, "phase " + chapter + ": after lunch the school ending and the end panel come");
            k.check(count(g, Bonuses.LUNCH) == 1 && count(g, Bonuses.DINNER) == 0, "phase " + chapter + ": lunch once, no dinner before the last phase");
        }
        Game boss = gameAtChapter(Chapter.COUNT);
        boss.stagesOn = true;
        boss.x = Game.STOP_X;
        boolean bossFirst = until(boss, 20, () -> boss.phase == Game.Phase.STAGE || (boss.phase == Game.Phase.BONUS && boss.bonuses.current instanceof MealBonus));
        k.check(bossFirst && boss.phase != Game.Phase.BONUS && boss.bonuses.history.indexOf(Bonuses.LUNCH) < 0, "last phase: the boss at the gate comes before lunch");
        boolean lunchAfter = untilSkipping(boss, 1000, () -> boss.phase == Game.Phase.BONUS && boss.bonuses.current instanceof MealBonus
            && ((MealBonus) boss.bonuses.current).meal == MealBonus.LUNCH || boss.mode == Game.Mode.END);
        k.check(lunchAfter && boss.mode != Game.Mode.END, "last phase: lunch comes after the boss (" + boss.phase + ")");
    }

    static void dinnerOnlyAfterTheLastPhase(BonusKit k) {
        Game g = gameAtChapter(Chapter.COUNT);
        g.x = Game.STOP_X;
        boolean lunch = untilSkipping(g, 1000, () -> g.phase == Game.Phase.BONUS);
        boolean dinner = untilSkipping(g, 1000, () -> g.phase == Game.Phase.BONUS && g.bonuses.current instanceof MealBonus && ((MealBonus) g.bonuses.current).meal == MealBonus.DINNER);
        k.check(lunch && dinner, "the last phase shows lunch, then dinner");
        k.check(g.mode != Game.Mode.END && g.transition.caption.equals("HORA DO JANTAR!"), "dinner comes before the final end panel, card HORA DO JANTAR!");
        boolean end = untilSkipping(g, 1000, () -> g.mode == Game.Mode.END);
        k.check(end && count(g, Bonuses.DINNER) == 1 && count(g, Bonuses.LUNCH) == 1, "after dinner the final end panel shows, one lunch and one dinner");
        k.check(g.bonuses.history.get(g.bonuses.history.size() - 1) == Bonuses.SLEEP && count(g, Bonuses.SLEEP) == 1, "the finale after dinner is DORMIR (BOA NOITE!)");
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
