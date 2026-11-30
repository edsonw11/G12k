package com.g12k.papai;

/** Brush the teeth bonus, plus how the game opens and closes a bonus screen. */
public final class TeethBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("teeth", TeethBonus::new);
        brushingCleansTheTeeth(k);
        rinseComesAfterBrushing(k);
        helpOnlyWorksWhenAutoHelpIsOn(k);
        gameOpensWithWakeUpBeforeThePicker(k);
        noBonusBeforeTheFirstRun(k);
        noBonusInTheMiddleOfAPhase(k);
        nightAndMorningBetweenPhases(k);
        morningRoutinesRotate(k);
        schoolAfterArrivalThenLunch(k);
        everyKindShowsOverTwoGames(k);
        screensDoNotRepeat(k);
        k.finish("TeethBonusTest");
    }

    static void brushingCleansTheTeeth(BonusKit k) {
        TeethBonus b = new TeethBonus(BonusKit.game(320), 7);
        int i = b.firstDirty();
        float x = b.toothX(i) + TeethBonus.TOOTH_W / 2, y = b.toothY(i) + TeethBonus.TOOTH_H / 2;
        int before = b.dirt[i];
        b.onDown(x, y);
        for (int n = 0; n < 40 && b.dirt[i] > 0; n++) {
            b.onMove(x + (n % 2 == 0 ? 6 : -6), y);
            b.update(BonusKit.DT);
        }
        b.onUp(x, y);
        k.check(before > 0 && b.dirt[i] == 0, "scrubbing back and forth cleans a dirty tooth");
        k.check(b.progress() > 0, "cleaning a tooth moves the progress bar");
        TeethBonus far = new TeethBonus(BonusKit.game(320), 7);
        far.onDown(10, 170);
        for (int n = 0; n < 40; n++) far.onMove(10 + (n % 2) * 6, 170);
        k.check(far.progress() == 0, "brushing outside the mouth does nothing");
    }

    /** Cleans every tooth by brushing, the way a child does. */
    static void brushAll(TeethBonus b) {
        for (int i = 0; i < b.dirt.length; i++) {
            float x = b.toothX(i) + TeethBonus.TOOTH_W / 2, y = b.toothY(i) + TeethBonus.TOOTH_H / 2;
            b.onDown(x, y);
            for (int n = 0; n < 80 && b.dirt[i] > 0; n++) b.onMove(x + (n % 2 == 0 ? 6 : -6), y);
            b.onUp(x, y);
        }
    }

    static void rinseComesAfterBrushing(BonusKit k) {
        TeethBonus b = new TeethBonus(BonusKit.game(320), 7);
        k.check(b.stage == TeethBonus.STAGE_BRUSH && !b.rinsed, "the screen starts with the brushing");
        brushAll(b);
        k.check(b.dirtLeft() == 0 && b.stage == TeethBonus.STAGE_RINSE, "when every tooth shines the rinse starts");
        k.check(b.progress() < 1f && !b.done(), "clean teeth are not enough: the rinse is still to do");
        b.onDown(b.glassX, b.glassY);
        b.onMove(20, 170);
        b.onUp(20, 170);
        k.check(!b.rinsed, "dropping the glass away from the mouth does not rinse");
        b.onDown(b.glassX, b.glassY);
        b.onMove(b.cx, TeethBonus.MOUTH_Y);
        b.onUp(b.cx, TeethBonus.MOUTH_Y);
        k.check(b.rinsed && b.progress() >= 1f, "dragging the glass to the mouth rinses and finishes the screen");
        b.update(BonusKit.DT);
        k.check(b.done(), "the bonus is done after the rinse");
        TeethBonus early = new TeethBonus(BonusKit.game(320), 7);
        early.onDown(early.glassX, early.glassY);
        early.onMove(early.cx, TeethBonus.MOUTH_Y);
        k.check(!early.rinsed, "the glass does nothing before the teeth are brushed");
    }

    static void helpOnlyWorksWhenAutoHelpIsOn(BonusKit k) {
        boolean saved = Bonus.autoHelp;
        Bonus.autoHelp = false;
        TeethBonus b = new TeethBonus(BonusKit.game(320), 7);
        float p = b.progress();
        b.help();
        k.check(b.progress() == p, "help() does not do the task for the child in the real game");
        Bonus.autoHelp = true;
        b.help();
        k.check(b.progress() > p, "help() does one step when autoHelp is on (tests)");
        Bonus.autoHelp = saved;
    }

    /** The title tap, the wake up screen (answered at once), the picker. */
    static Game picked(int chapter) {
        Game g = new Game();
        g.onDown(100, 100);
        g.skipBonus();
        for (int i = 0; i < 30; i++) g.update(BonusKit.DT);
        g.chapterNo = chapter;
        float[] r = g.pickRect(Game.C_PAPAI);
        g.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
        return g;
    }

    /** Runs the game until the condition holds, answering the traffic light; false when it never does. */
    static boolean until(Game g, float seconds, java.util.function.BooleanSupplier cond) {
        for (float t = 0; t < seconds; t += BonusKit.DT) {
            if (cond.getAsBoolean()) return true;
            if (g.cross == Game.Cross.WAIT && g.lightIsGreen()) g.onDown(g.viewW / 2f, 60);
            g.update(BonusKit.DT);
        }
        return cond.getAsBoolean();
    }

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

    static void gameOpensWithWakeUpBeforeThePicker(BonusKit k) {
        Game g = new Game();
        g.onDown(100, 100);
        k.check(g.mode == Game.Mode.PLAY && g.transition.active(), "the title tap opens the story: a passage to the wake up screen, before the picker");
        g.transition.finishNow();
        k.check(g.phase == Game.Phase.BONUS && g.bonuses.current != null && g.bonuses.history.get(0) == Bonuses.WAKE, "the first screen is ACORDAR");
        g.skipBonus();
        k.check(g.mode == Game.Mode.PICK && g.bonuses.current == null, "after waking up the picker shows");
        Game off = new Game();
        off.bonuses.on = false;
        off.onDown(100, 100);
        k.check(off.mode == Game.Mode.PICK, "with the bonuses off the title goes straight to the picker");
    }

    static void noBonusBeforeTheFirstRun(BonusKit k) {
        Game g = picked(1);
        for (int i = 0; i < 120; i++) g.update(BonusKit.DT);
        k.check(g.phase == Game.Phase.RUN && g.bonuses.history.size() == 1 && g.bonuses.current == null && !g.transition.active(),
                "phase 1: after the picker the run starts at once, no bonus (only the wake up before)");
    }

    static void noBonusInTheMiddleOfAPhase(BonusKit k) {
        Game g = picked(1);
        g.stagesOn = false;
        for (float t = 0; t < 400 && g.mode != Game.Mode.END; t += BonusKit.DT) {
            if (g.cross == Game.Cross.WAIT && g.lightIsGreen()) g.onDown(g.viewW / 2f, 60);
            g.update(BonusKit.DT);
            if (g.bonuses.history.size() > 1) break; // the school started: everything before it was the journey
        }
        k.check(g.x >= Game.STOP_X - 1 && g.bonuses.history.size() == 2, "the run reaches the school before any bonus (x=" + (int) g.x + ")");
        k.check(Bonuses.in(Bonuses.SCHOOL, g.bonuses.history.get(1)) && g.transition.caption.equals("NA ESCOLA!"), "the first bonus of the phase is a learning screen after arriving, card NA ESCOLA!");
    }

    static void nightAndMorningBetweenPhases(BonusKit k) {
        Game g = picked(1);
        g.stagesOn = false;
        g.nextChapter();
        k.check(g.chapterNo == 2 && g.transition.caption.equals("BOA NOITE!"), "the next phase starts with BOA NOITE!");
        g.transition.finishNow();
        k.check(g.bonuses.history.get(1) == Bonuses.SLEEP && g.phase == Game.Phase.BONUS, "first DORMIR");
        g.bonuses.skipCurrent();
        k.check(g.transition.caption.equals("NO DIA SEGUINTE...") && g.bonuses.history.get(2) == Bonuses.WAKE, "then NO DIA SEGUINTE... and ACORDAR");
        g.bonuses.skipCurrent();
        k.check(g.bonuses.history.get(3) == Bonuses.MEAL && g.transition.caption.equals("HORA DO CAFÉ!"), "then the breakfast in phase 2");
        float x0 = g.x;
        boolean run = until(g, 800, () -> g.phase == Game.Phase.RUN && !g.transition.active() && g.bonuses.current == null);
        k.check(run && g.x >= x0 && g.bonuses.history.size() == 4, "an idle child still finishes the breakfast and the run starts");
        k.check(g.coins >= 5, "5 coins for each screen");
        Game s = picked(1);
        s.nextChapter();
        s.skipBonus();
        k.check(s.phase == Game.Phase.RUN && s.bonuses.history.size() == 4, "skipBonus finishes the night and the morning and goes to the run");
    }

    static void morningRoutinesRotate(BonusKit k) {
        Game g = picked(1);
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        java.util.List<Integer> kinds = new java.util.ArrayList<>();
        boolean repeated = false, wrongKind = false;
        for (int n = 0; n < 8; n++) { // two whole games of phases 2 to 5
            g.chapterNo = n % 4 + 1;
            g.nextChapter();
            g.skipBonus();
            int kind = g.bonuses.history.get(g.bonuses.history.size() - 1);
            wrongKind |= !Bonuses.in(Bonuses.ROUTINE, kind) || (g.chapterNo == 2) != (kind == Bonuses.MEAL);
            repeated |= !kinds.isEmpty() && kinds.get(kinds.size() - 1) == kind;
            kinds.add(kind);
            seen.add(kind);
        }
        k.check(!wrongKind, "one routine screen each morning: breakfast in phase 2, the others after " + kinds);
        k.check(!repeated, "a morning never repeats the last one");
        k.check(seen.size() == Bonuses.ROUTINE.length, "every routine screen shows over two games " + kinds);
    }

    static void schoolAfterArrivalThenLunch(BonusKit k) {
        for (int ch : new int[]{1, 4}) {
            Game g = picked(ch);
            g.stagesOn = false;
            g.cross = Game.Cross.DONE;
            g.x = Game.STOP_X;
            int before = g.bonuses.history.size();
            boolean end = untilSkipping(g, 2000, () -> g.mode == Game.Mode.END);
            java.util.List<Integer> h = g.bonuses.history.subList(before, g.bonuses.history.size());
            k.check(end && h.size() == 2 && Bonuses.in(Bonuses.SCHOOL, h.get(0)) && h.get(1) == Bonuses.LUNCH, "phase " + ch + ": one learning screen, then lunch " + h);
        }
    }

    static void everyKindShowsOverTwoGames(BonusKit k) {
        Game g = picked(1);
        g.stagesOn = false;
        boolean allEnded = true;
        int finales = 0;
        for (int n = 0; n < 2 * Chapter.COUNT; n++) {
            g.cross = Game.Cross.DONE;
            g.x = Game.STOP_X;
            allEnded &= untilSkipping(g, 3000, () -> g.mode == Game.Mode.END);
            if (g.chapterNo == Chapter.COUNT) {
                int h = g.bonuses.history.size();
                finales += g.bonuses.history.get(h - 2) == Bonuses.DINNER && g.bonuses.history.get(h - 1) == Bonuses.SLEEP ? 1 : 0;
            }
            g.nextChapter();
            g.stagesOn = false;
            g.skipBonus();
        }
        k.check(allEnded && finales == 2, "every phase ends; after the last one dinner, then the sleep finale");
        java.util.Set<Integer> seen = new java.util.HashSet<>(g.bonuses.history);
        java.util.List<Integer> missing = new java.util.ArrayList<>();
        for (int kind = 0; kind <= Bonuses.SLEEP; kind++) if (!seen.contains(kind)) missing.add(kind);
        k.check(missing.isEmpty(), "every bonus kind shows over two full games (missing " + missing + ")");
    }

    static void screensDoNotRepeat(BonusKit k) {
        java.util.List<Integer> h = new java.util.ArrayList<>();
        java.util.Random r = new java.util.Random(3);
        boolean twiceInARow = false;
        for (int n = 0; n < 60; n++) {
            int kind = Bonuses.pick(Bonuses.ROUTINE, h, r);
            if (!h.isEmpty() && h.get(h.size() - 1) == kind) twiceInARow = true;
            h.add(kind);
        }
        k.check(!twiceInARow, "a routine screen never shows twice in a row");
        java.util.Set<Integer> kinds = new java.util.HashSet<>(h);
        k.check(kinds.size() == Bonuses.ROUTINE.length, "every routine screen shows up over many games");
        for (int kind : Bonuses.SCHOOL) k.check(Bonuses.create(kind, BonusKit.game(320), 1) != null, "school screen " + kind + " can be built");
        for (int kind : Bonuses.ROUTINE) k.check(!(Bonuses.create(kind, BonusKit.game(320), 1) instanceof TeethBonus) || kind == Bonuses.TEETH,
                "routine screen " + kind + " is its own class");
    }
}
