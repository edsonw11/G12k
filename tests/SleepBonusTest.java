package com.g12k.papai;

/** Good night bonus: the contract every bonus follows, the order of the steps, forgiving drops, the words and the progress cap. */
public final class SleepBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("sleep", SleepBonus::new);
        stepsGoInOrder(k);
        pajamasForgivingDrop(k);
        teddyForgivingDrop(k);
        blanketByDragOrTap(k);
        storyHasThreePages(k);
        wordsAreShown(k);
        idleChildFinishesWithHelp(k);
        helpOnlyWorksWhenAutoHelpIsOn(k);
        progressStaysBelowOneUntilTheEnd(k);
        k.finish("SleepBonusTest");
    }

    static void run(Bonus b, float seconds) {
        for (float t = 0; t < seconds; t += BonusKit.DT) b.update(BonusKit.DT);
    }

    static SleepBonus fresh() {
        return new SleepBonus(BonusKit.game(320), 7);
    }

    static void drag(SleepBonus b, float fx, float fy, float tx, float ty) {
        b.onDown(fx, fy);
        b.onMove(tx, ty);
        b.onUp(tx, ty);
    }

    static void dress(SleepBonus b) {
        drag(b, b.pajX, b.pajY, b.boyX(), 126);
        run(b, SleepBonus.T_DRESS + SleepBonus.T_CLIMB + 0.1f);
    }

    static void teddy(SleepBonus b) {
        drag(b, b.teddyX, b.teddyY, b.teddyTargetX(), b.teddyTargetY());
    }

    static void tuck(SleepBonus b) {
        drag(b, b.bedL + 100, 110, b.bedL + 100, 70);
        run(b, SleepBonus.T_COMPANION + 0.2f);
    }

    static void stepsGoInOrder(BonusKit k) {
        SleepBonus b = fresh();
        k.check(b.stage() == SleepBonus.ST_PAJAMAS && b.progress() == 0, "it starts with the pajamas to drag to the boy");
        k.check(b.title().equals("HORA DE DORMIR") && b.title().length() <= 38, "the title fits");
        // out of order touches do nothing
        b.onDown(b.lampX(), b.lampY());
        k.check(!b.lampOff, "the lamp does nothing before the story");
        b.onDown(b.teddyX, b.teddyY);
        k.check(b.grab == SleepBonus.GRAB_NONE, "the teddy cannot be grabbed before the pajamas");
        dress(b);
        k.check(b.dressed && b.inBed() && b.stage() == SleepBonus.ST_TEDDY && b.progress() > 0, "pajamas on, the boy climbs into bed");
        b.onDown(b.bedL + 100, 110);
        b.onMove(b.bedL + 100, 60);
        k.check(b.cover == 0, "the blanket waits for the teddy");
        teddy(b);
        k.check(b.teddySnapped && b.stage() == SleepBonus.ST_BLANKET, "the teddy goes to the bed, then the blanket");
        tuck(b);
        k.check(b.tucked && b.stage() == SleepBonus.ST_STORY && b.storyOpen(), "the blanket is tucked, the companion opens the book");
        for (int i = 0; i < SleepBonus.PAGES; i++) {
            b.onDown(b.gx + 120, 60);
            b.onUp(b.gx + 120, 60);
        }
        k.check(b.stage() == SleepBonus.ST_LAMP, "three taps read the story, then the lamp");
        b.onDown(b.lampX(), b.lampY());
        k.check(b.lampOff && b.stage() == SleepBonus.ST_END, "tapping the lamp turns the light off");
        run(b, SleepBonus.T_END + 0.2f);
        k.check(b.done(), "the screen ends after the night light");
    }

    static void pajamasForgivingDrop(BonusKit k) {
        SleepBonus a = fresh();
        drag(a, a.pajX, a.pajY, a.gx + 60, 150);
        k.check(!a.dressed && a.pajX == a.pajStartX && a.progress() == 0, "pajamas dropped far from the boy go back and nothing is lost");
        drag(a, a.pajX, a.pajY, a.boyX(), 126);
        k.check(a.dressed, "then dropping them on the boy works");
        SleepBonus b = fresh();
        b.onDown(b.pajX + 12, b.pajY + 10);
        b.onMove(b.boyX() - 30, 150);
        b.onUp(b.boyX() - 30, 150);
        k.check(b.dressed, "letting go of the pajamas a bit beside the boy still counts");
        SleepBonus c = fresh();
        c.onDown(c.pajX + 14, c.pajY + 10);
        k.check(c.grab == SleepBonus.GRAB_PAJAMAS, "the pajamas can be grabbed a bit off the center");
        SleepBonus d = fresh();
        d.onDown(d.gx + 20, 160);
        d.onUp(d.gx + 20, 160);
        k.check(d.grab == SleepBonus.GRAB_NONE && !d.dressed, "touching the empty floor does nothing");
    }

    static void teddyForgivingDrop(BonusKit k) {
        SleepBonus b = fresh();
        dress(b);
        drag(b, b.teddyX, b.teddyY, b.gx + 190, 160);
        k.check(!b.teddySnapped, "a teddy dropped on the floor stays out of the bed");
        drag(b, b.teddyX, b.teddyY, b.bedL + 40, 100);
        k.check(b.teddySnapped, "letting go of the teddy anywhere on the bed puts it there");
        SleepBonus c = fresh();
        dress(c);
        c.onDown(c.teddyX, c.teddyY);
        c.onMove(c.teddyTargetX() + 10, c.teddyTargetY() + 8);
        k.check(c.teddySnapped, "the teddy snaps when it gets close to its place while dragging");
        SleepBonus d = fresh();
        d.onDown(d.pajX, d.pajY);
        d.onMove(d.boyX(), 126);
        d.onUp(d.boyX(), 126);
        d.onDown(d.teddyX, d.teddyY);
        k.check(d.grab == SleepBonus.GRAB_NONE, "the teddy cannot be grabbed while the boy is still climbing into bed");
    }

    static void blanketByDragOrTap(BonusKit k) {
        SleepBonus b = fresh();
        dress(b);
        teddy(b);
        b.onDown(b.bedL + 100, 110);
        b.onMove(b.bedL + 100, 96);
        float half = b.cover;
        k.check(half > 0 && half < 1, "a short drag up tucks the blanket a little");
        b.onMove(b.bedL + 100, 108);
        k.check(b.cover == half, "dragging back down does not undo it");
        b.onMove(b.bedL + 100, 60);
        k.check(b.cover == 1 && b.tucked, "dragging all the way up tucks the boy in");
        SleepBonus t = fresh();
        dress(t);
        teddy(t);
        for (int i = 0; i < 3 && !t.tucked; i++) {
            t.onDown(t.bedL + 80, 100);
            t.onUp(t.bedL + 80, 100);
        }
        k.check(t.tucked, "a few taps on the bed tuck him in too");
        SleepBonus l = fresh();
        dress(l);
        teddy(l);
        l.onDown(l.bedL + 100, 110);
        l.onMove(l.bedL + 40, 110);
        k.check(l.cover > 0, "dragging the blanket to the left counts as well");
    }

    static void storyHasThreePages(BonusKit k) {
        SleepBonus b = fresh();
        dress(b);
        teddy(b);
        b.onDown(b.bedL + 100, 110);
        b.onMove(b.bedL + 100, 60);
        b.onUp(b.bedL + 100, 60);
        b.onDown(b.gx + 100, 60);
        k.check(b.page == 0, "taps are ignored while the companion walks in");
        run(b, SleepBonus.T_COMPANION + 0.2f);
        k.check(b.storyOpen() && b.page == 0 && b.seen.contains("SOL"), "the story opens on the first picture");
        b.onDown(b.gx + 20, 150);
        k.check(b.page == 1, "one tap anywhere turns the page");
        b.onDown(b.gx + 20, 150);
        k.check(b.page == 2, "the second tap shows the third picture");
        float p = b.progress();
        b.onDown(b.gx + 20, 150);
        k.check(b.page == 3 && !b.storyOpen() && b.progress() > p, "the third tap closes the book");
        b.onDown(b.gx + 20, 150);
        k.check(b.page == 3, "no more pages after the story");
    }

    static void wordsAreShown(BonusKit k) {
        SleepBonus b = fresh();
        dress(b);
        teddy(b);
        tuck(b);
        k.check(b.words[0].equals("SOL") && b.words[1].equals("SUN") && b.words[2].equals("SOL"), "the first picture shows SOL, SUN, SOL");
        b.onDown(60, 60);
        k.check(b.words[0].equals("LUA") && b.words[1].equals("MOON") && b.words[2].equals("LUNA"), "the second picture shows LUA, MOON, LUNA");
        b.onDown(60, 60);
        k.check(b.words[0].equals("ESTRELA") && b.words[1].equals("STAR") && b.words[2].equals("ESTRELLA"), "the third picture shows ESTRELA, STAR, ESTRELLA");
        b.onDown(60, 60);
        b.onDown(b.lampX(), b.lampY());
        k.check(b.words[0].equals("BOA NOITE!") && b.words[1].equals("GOOD NIGHT") && b.words[2].equals("BUENAS NOCHES"), "the lamp shows BOA NOITE!, GOOD NIGHT, BUENAS NOCHES");
        boolean moon = false, star = false;
        for (String[] v : b.game.voice) {
            if (v[0].equals("en") && v[1].equals("MOON")) moon = true;
            if (v[0].equals("es") && v[1].equals("ESTRELLA")) star = true;
        }
        k.check(moon && star, "the words are spoken in English and Spanish");
    }

    static void idleChildFinishesWithHelp(BonusKit k) {
        boolean saved = Bonus.autoHelp;
        Bonus.autoHelp = true;
        SleepBonus b = fresh();
        float t = BonusKit.idleUntilDone(b, 140);
        k.check(t > 0 && t < 110, "a child who does nothing finishes with autoHelp in " + (int) t + " s");
        k.check(b.seen.contains("SOL") && b.seen.contains("LUA") && b.seen.contains("ESTRELA") && b.seen.contains("BOA NOITE!"), "all the words were shown by the end");
        Bonus.autoHelp = saved;
    }

    static void helpOnlyWorksWhenAutoHelpIsOn(BonusKit k) {
        boolean saved = Bonus.autoHelp;
        Bonus.autoHelp = false;
        SleepBonus b = fresh();
        b.help();
        k.check(!b.dressed && b.progress() == 0, "help() does nothing in the real game");
        Bonus.autoHelp = true;
        b.help();
        k.check(b.dressed, "help() does one step when autoHelp is on (tests)");
        Bonus.autoHelp = saved;
    }

    static void progressStaysBelowOneUntilTheEnd(BonusKit k) {
        SleepBonus b = fresh();
        boolean below = true, monotonic = true;
        float last = 0;
        dress(b);
        teddy(b);
        tuck(b);
        for (int i = 0; i < 3; i++) b.onDown(60, 60);
        b.onDown(b.lampX(), b.lampY());
        while (!b.done()) {
            b.update(BonusKit.DT);
            if (!b.done() && b.progress() >= 1) below = false;
            if (b.progress() < last - 1e-5f) monotonic = false;
            last = b.progress();
        }
        k.check(below, "the progress stays under 1 until the screen is done");
        k.check(monotonic, "the progress never goes back");
        k.check(b.progress() == 1f, "the progress is 1 at the end");
    }
}
