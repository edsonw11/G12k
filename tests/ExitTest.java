package com.g12k.papai;

/** Plain JVM test of the exit option: chip, confirm, frozen game, grace, back button, SAIR to the map and to the title. Run with: bash scripts/test.sh */
public final class ExitTest {
    private static final float DT = 1f / 60f;
    private static int failures;

    public static void main(String[] args) {
        chipOnlyDuringPlayAndFits();
        confirmFreezesTime();
        buttonsMapToActions();
        otherTapsAreSwallowed();
        continueGivesGrace();
        leaveGoesToTitle();
        leaveInsideANodeGoesToTheMapWithoutAFlag();
        backButtonPerMode();
        backInsideStageAndBonusAsksToo();
        if (failures > 0) {
            System.out.println("FAILED: " + failures);
            System.exit(1);
        }
        System.out.println("ALL TESTS PASSED (ExitTest)");
    }

    private static Game playing() {
        Game g = new Game();
        g.bonuses.on = false; // no wake up screen before the picker
        g.onDown(100, 100);
        for (int i = 0; i < 30; i++) g.update(DT);
        float[] r = g.pickRect(0);
        g.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
        g.playWholeRun(); // inside a node of the map
        for (int i = 0; i < 5; i++) g.update(DT);
        return g;
    }

    private static float[] mid(float[] r) {
        return new float[]{r[0] + r[2] / 2, r[1] + r[3] / 2};
    }

    static void chipOnlyDuringPlayAndFits() {
        for (int w : new int[]{240, 320, 420}) {
            float[] r = Exit.chipRect(w, 0), m = new Game().muteRect();
            check(r[2] >= 18 && r[3] >= 18, "chip is at least 18x18 at " + w);
            check(r[0] >= 0 && r[0] + r[2] <= w && r[1] >= 0, "chip is on screen at " + w);
            float mx = w - 26;
            check(r[0] + r[2] <= mx, "chip does not cover the sound chip at " + w + " " + m[0]);
        }
        check(!Exit.chipVisible(Game.Mode.TITLE) && !Exit.chipVisible(Game.Mode.DEV) && !Exit.chipVisible(Game.Mode.PICK)
                && !Exit.chipVisible(Game.Mode.END), "chip hidden on title, picker, dev menu, end panel");
        check(Exit.chipVisible(Game.Mode.PLAY) && Exit.chipVisible(Game.Mode.MAP), "chip shown in play and on the map");
        Game g = new Game();
        float[] r = mid(Exit.chipRect(g.viewW, g.safeR));
        g.onDown(r[0], r[1]);
        check(!g.exit.open && g.mode != Game.Mode.TITLE || g.mode == Game.Mode.PICK, "chip does nothing on the title");
    }

    static void confirmFreezesTime() {
        Game g = playing();
        check(g.mode == Game.Mode.PLAY, "playing");
        float[] r = mid(Exit.chipRect(g.viewW, g.safeR));
        g.onDown(r[0], r[1]);
        check(g.exit.open, "tapping the chip opens the confirm");
        float t = g.time, x = g.x;
        for (int i = 0; i < 300; i++) g.update(DT);
        check(g.time == t && g.x == x, "time and the player are frozen while the confirm is open");
    }

    static void buttonsMapToActions() {
        Exit e = new Exit();
        check(e.tap(100, 100, 320) == Exit.Action.NONE, "closed confirm: no action");
        e.show();
        float[] c = mid(Exit.continueRect(320)), l = mid(Exit.leaveRect(320));
        check(e.tap(c[0], c[1], 320) == Exit.Action.CONTINUE, "left button continues");
        check(e.tap(l[0], l[1], 320) == Exit.Action.LEAVE, "right button leaves");
        for (int w : new int[]{240, 320, 420}) {
            float[] a = Exit.continueRect(w), b = Exit.leaveRect(w);
            check(a[0] >= 0 && b[0] + b[2] <= w && a[0] + a[2] < b[0], "buttons fit and do not overlap at " + w);
        }
    }

    static void otherTapsAreSwallowed() {
        Game g = playing();
        float[] r = mid(Exit.chipRect(g.viewW, g.safeR));
        g.onDown(r[0], r[1]);
        float vy = g.vy;
        g.onDown(10, 150);
        check(g.exit.open && g.vy == vy && g.mode == Game.Mode.PLAY, "a tap elsewhere does nothing (no jump)");
    }

    static void continueGivesGrace() {
        Game g = playing();
        float[] r = mid(Exit.chipRect(g.viewW, g.safeR));
        g.onDown(r[0], r[1]);
        float[] c = mid(Exit.continueRect(g.viewW));
        g.onDown(c[0], c[1]);
        check(!g.exit.open && g.exit.grace > 0 && g.mode == Game.Mode.PLAY, "continue closes the confirm and starts the grace");
        float t = g.time;
        for (int i = 0; i < 30; i++) g.update(DT);
        check(g.time == t, "still frozen during the grace");
        check(g.exit.countdown() >= 1, "countdown shows");
        for (int i = 0; i < 60; i++) g.update(DT);
        check(g.time > t, "the game runs again after 1 s");
    }

    static void leaveGoesToTitle() {
        Game g = playing();
        float[] r = mid(Exit.chipRect(g.viewW, g.safeR));
        g.onDown(r[0], r[1]);
        float[] l = mid(Exit.leaveRect(g.viewW));
        g.onDown(l[0], l[1]);
        check(g.mode == Game.Mode.MAP && !g.exit.freezing(), "SAIR inside a node goes back to the map, unfrozen");
        g.onDown(r[0], r[1]);
        check(g.exit.open, "the chip asks on the map too");
        g.onDown(l[0], l[1]);
        check(g.mode == Game.Mode.TITLE && !g.exit.freezing(), "SAIR on the map goes to the title screen, unfrozen");
        float t = g.time;
        g.update(DT);
        check(g.time > t, "title animates");
    }

    static void leaveInsideANodeGoesToTheMapWithoutAFlag() {
        Game g = playing();
        for (int i = 0; i < 60 * 8; i++) g.update(DT);
        int node = g.nodeAt, flags = g.map.flags();
        check(node >= 0 && g.mode == Game.Mode.PLAY, "playing a node");
        check(!g.onBack() && g.exit.open, "back inside a node asks");
        float[] l = mid(Exit.leaveRect(g.viewW));
        g.onDown(l[0], l[1]);
        check(g.mode == Game.Mode.MAP && g.nodeAt < 0 && g.map.flags() == flags && !g.map.flagged(node), "SAIR: back on the map, no flag");
        check(g.map.walker.pad() == node && g.map.enterable() == node, "the marker waits on that node: ENTRAR plays it again");
        check(!g.onBack() && g.exit.open, "back on the map asks too");
        g.onBack();
        check(!g.exit.open && g.mode == Game.Mode.MAP, "back again keeps the map");
    }

    static void backButtonPerMode() {
        Exit e = new Exit();
        check(e.onBack(Game.Mode.TITLE) == Exit.Back.EXIT_APP, "back on the title exits the app");
        check(e.onBack(Game.Mode.PICK) == Exit.Back.TO_TITLE, "back on the picker goes to the title");
        check(e.onBack(Game.Mode.DEV) == Exit.Back.TO_TITLE, "back on the dev menu goes to the title");
        check(e.onBack(Game.Mode.END) == Exit.Back.TO_TITLE, "back on the end panel goes to the title");
        check(e.onBack(Game.Mode.PLAY) == Exit.Back.OPEN, "back in play opens the confirm");
        check(e.onBack(Game.Mode.MAP) == Exit.Back.OPEN, "back on the map opens the confirm");
        e.show();
        check(e.onBack(Game.Mode.PLAY) == Exit.Back.CONTINUE, "back again keeps playing");
        e.resume();
        check(e.onBack(Game.Mode.PLAY) == Exit.Back.IGNORE, "back during the grace is ignored");
        Game g = playing();
        check(!g.onBack() && g.exit.open, "game: back in play opens, does not exit the app");
        check(!g.onBack() && !g.exit.open, "game: back again continues");
        Game t = new Game();
        check(t.onBack(), "game: back on the title asks the app to exit");
    }

    static void backInsideStageAndBonusAsksToo() {
        Game g = playing();
        g.phase = Game.Phase.BONUS;
        check(!g.onBack() && g.exit.open, "back during a bonus screen asks");
        g.exit.close();
        g.phase = Game.Phase.ENDING;
        float[] r = mid(Exit.chipRect(g.viewW, g.safeR));
        g.onDown(r[0], r[1]);
        check(g.exit.open, "chip works in the ending phase");
    }

    private static void check(boolean ok, String what) {
        if (!ok) {
            failures++;
            System.out.println("FAIL: " + what);
        }
    }
}
