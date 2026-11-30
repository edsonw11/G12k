package com.g12k.papai;

/** Wake up bonus: the contract every bonus follows, the order of the steps, forgiving taps, the words and the progress cap. */
public final class WakeBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("wake", WakeBonus::new);
        stepsGoInOrder(k);
        forgivingTouches(k);
        curtainsOpenByDragOrTap(k);
        wordsAreShown(k);
        idleChildFinishesWithHelp(k);
        helpOnlyWorksWhenAutoHelpIsOn(k);
        progressStaysBelowOneUntilTheEnd(k);
        k.finish("WakeBonusTest");
    }

    static void run(Bonus b, float seconds) {
        for (float t = 0; t < seconds; t += BonusKit.DT) b.update(BonusKit.DT);
    }

    static WakeBonus fresh() {
        return new WakeBonus(BonusKit.game(320), 7);
    }

    static void stopClock(WakeBonus b) {
        b.onDown(b.clockX(), b.clockY());
        b.onUp(b.clockX(), b.clockY());
    }

    static void wakeBoy(WakeBonus b) {
        b.onDown(b.bedL + 34, 98);
        b.onUp(b.bedL + 34, 98);
        run(b, WakeBonus.T_SIT + 0.2f);
    }

    static void openCurtains(WakeBonus b) {
        b.onDown(b.windowCx(), 60);
        b.onMove(b.windowCx() - 60, 60);
        b.onUp(b.windowCx() - 60, 60);
    }

    static void stepsGoInOrder(BonusKit k) {
        WakeBonus b = fresh();
        k.check(b.stage() == WakeBonus.ST_ALARM && b.alarmOn && b.progress() == 0, "it starts with the alarm clock ringing");
        k.check(b.title().equals("HORA DE ACORDAR") && b.title().length() <= 38, "the title fits");
        // out of order touches do nothing
        b.onDown(b.bedL + 34, 98);
        b.onUp(b.bedL + 34, 98);
        k.check(!b.wakeStarted, "the boy does not wake while the alarm still rings");
        b.onDown(b.windowCx(), 60);
        b.onMove(b.windowCx() - 60, 60);
        k.check(b.curtain == 0, "the curtains do not open before the boy is awake");
        stopClock(b);
        k.check(!b.alarmOn && b.stage() == WakeBonus.ST_WAKE && b.progress() > 0, "tapping the clock stops it and moves the progress bar");
        b.onDown(b.windowCx(), 60);
        b.onMove(b.windowCx() - 60, 60);
        k.check(b.curtain == 0, "the curtains do not open before the boy is awake (after the alarm)");
        b.onDown(b.bedL + 34, 98);
        b.onUp(b.bedL + 34, 98);
        k.check(b.wakeStarted && !b.woke, "tapping the boy starts the stretch and the yawn");
        float p = b.progress();
        b.onDown(b.windowCx(), 60);
        b.onMove(b.windowCx() - 60, 60);
        k.check(b.curtain == 0 && b.progress() == p, "the curtains wait until the boy sits up");
        run(b, WakeBonus.T_SIT + 0.2f);
        k.check(b.woke && b.stage() == WakeBonus.ST_CURTAINS, "after the stretch the boy is awake and the curtains are next");
        openCurtains(b);
        k.check(b.curtain == 1 && b.stage() == WakeBonus.ST_JUMP, "dragging the curtains open floods the room with sun");
        run(b, WakeBonus.SUN_PAUSE + 0.3f);
        k.check(b.jumping, "then the boy jumps out of bed");
        run(b, WakeBonus.JUMP_TIME + WakeBonus.HOLD + 0.3f);
        k.check(b.done() && b.finished, "the screen ends after the cheer");
    }

    static void forgivingTouches(BonusKit k) {
        WakeBonus b = fresh();
        b.onDown(b.clockX() - 24, b.clockY() + 26);
        k.check(!b.alarmOn, "a tap near the clock, not right on it, stops the alarm");
        WakeBonus far = fresh();
        far.onDown(far.gx + 20, 160);
        far.onUp(far.gx + 20, 160);
        k.check(far.alarmOn && far.progress() == 0, "a tap far from the clock does nothing and does not punish");
        WakeBonus c = fresh();
        stopClock(c);
        c.onDown(c.bedL + 100, 80);
        k.check(c.wakeStarted, "a tap on any part of the bed wakes the boy");
        for (int w : new int[]{240, 420}) {
            WakeBonus n = new WakeBonus(BonusKit.game(w), 3);
            k.check(n.clockX() + 26 <= w && n.boyLandX() + 16 <= n.gx + 240 && n.gx >= 0, "everything fits on a " + w + " px screen");
        }
    }

    static void curtainsOpenByDragOrTap(BonusKit k) {
        WakeBonus b = fresh();
        stopClock(b);
        wakeBoy(b);
        b.onDown(b.windowCx(), 60);
        b.onMove(b.windowCx() + 20, 60);
        float half = b.curtain;
        k.check(half > 0 && half < 1, "a short drag opens the curtains a little");
        b.onMove(b.windowCx() - 10, 60);
        k.check(b.curtain >= half, "the curtains never close again");
        b.onUp(b.windowCx(), 60);
        WakeBonus t = fresh();
        stopClock(t);
        wakeBoy(t);
        for (int i = 0; i < 4 && t.curtain < 1; i++) {
            t.onDown(t.windowCx(), 60);
            t.onUp(t.windowCx(), 60);
        }
        k.check(t.curtain == 1, "a few taps on the curtains open them too");
    }

    static void wordsAreShown(BonusKit k) {
        WakeBonus b = fresh();
        stopClock(b);
        k.check(b.wordT > 0 && b.words[0].equals("DESPERTADOR") && b.words[1].equals("ALARM CLOCK") && b.words[2].equals("DESPERTADOR"),
                "stopping the clock shows DESPERTADOR, ALARM CLOCK, DESPERTADOR");
        boolean en = false, es = false;
        for (String[] v : b.game.voice) {
            if (v[0].equals("en") && v[1].equals("ALARM CLOCK")) en = true;
            if (v[0].equals("es") && v[1].equals("DESPERTADOR")) es = true;
        }
        k.check(en && es, "the clock words are spoken in English and Spanish");
        wakeBoy(b);
        openCurtains(b);
        k.check(b.words[0].equals("SOL") && b.words[1].equals("SUN") && b.words[2].equals("SOL"), "the open curtains show SOL, SUN, SOL");
        run(b, WakeBonus.SUN_PAUSE + 0.2f);
        k.check(b.words[0].equals("BOM DIA!") && b.words[1].equals("GOOD MORNING") && b.words[2].equals("BUENOS DÍAS"),
                "the jump shows BOM DIA!, GOOD MORNING, BUENOS DÍAS");
        run(b, 0.5f);
        k.check(b.wordT > 0, "the banner stays for a while");
        k.check(b.seen.size() == 3, "three words were shown in all");
    }

    static void idleChildFinishesWithHelp(BonusKit k) {
        boolean saved = Bonus.autoHelp;
        Bonus.autoHelp = true;
        WakeBonus b = fresh();
        float t = BonusKit.idleUntilDone(b, 120);
        k.check(t > 0 && t < 90, "a child who does nothing finishes with autoHelp in " + (int) t + " s");
        k.check(b.seen.contains("DESPERTADOR") && b.seen.contains("SOL") && b.seen.contains("BOM DIA!"), "all the words were shown by the end");
        Bonus.autoHelp = saved;
    }

    static void helpOnlyWorksWhenAutoHelpIsOn(BonusKit k) {
        boolean saved = Bonus.autoHelp;
        Bonus.autoHelp = false;
        WakeBonus b = fresh();
        b.help();
        k.check(b.alarmOn && b.progress() == 0, "help() does nothing in the real game");
        Bonus.autoHelp = true;
        b.help();
        k.check(!b.alarmOn, "help() does one step when autoHelp is on (tests)");
        Bonus.autoHelp = saved;
    }

    static void progressStaysBelowOneUntilTheEnd(BonusKit k) {
        WakeBonus b = fresh();
        boolean below = true, monotonic = true;
        float last = 0;
        stopClock(b);
        wakeBoy(b);
        openCurtains(b);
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
