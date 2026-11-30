package com.g12k.papai;

/** The 32 bit look: how many pixels per game pixel each screen gets (Game.detail) and which twin HdCanvas picks (HdChoice). */
public class HdDetailTest {
    static boolean failed;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (!ok) failed = true;
    }

    private static int detail(boolean hd, Game.Mode mode, Game.Phase phase) {
        Game g = new Game();
        g.hd = hd;
        g.mode = mode;
        g.phase = phase;
        return g.detail();
    }

    public static void main(String[] args) {
        for (Game.Mode m : Game.Mode.values()) {
            for (Game.Phase ph : Game.Phase.values()) {
                check("16 bits is always 1: " + m + "/" + ph, detail(false, m, ph) == 1);
            }
        }
        for (Game.Phase ph : Game.Phase.values()) {
            check("32 bits title is 4 in " + ph, detail(true, Game.Mode.TITLE, ph) == 4);
            check("32 bits picker is 4 in " + ph, detail(true, Game.Mode.PICK, ph) == 4);
            check("32 bits end panel is 4 in " + ph, detail(true, Game.Mode.END, ph) == 4);
            check("32 bits dev menu is 2 in " + ph, detail(true, Game.Mode.DEV, ph) == 2);
            int want = ph == Game.Phase.BONUS ? 4 : 2;
            check("32 bits play " + ph + " is " + want, detail(true, Game.Mode.PLAY, ph) == want);
        }
        // a bonus keeps its 4x frame while the transition runs (no switch back to 2x in the middle of the wipe)
        Game g = new Game();
        g.hd = true;
        g.mode = Game.Mode.PLAY;
        g.phase = Game.Phase.BONUS;
        g.transition.start("x", () -> { });
        check("bonus stays 4 during its transition", g.transition.active() && g.detail() == 4);

        check("no magnification, 1x twin", HdChoice.pick(0.5f) == 1);
        check("1x to 2x on the 32 bit frame: 2x twin", HdChoice.pick(1f) == 2 && HdChoice.pick(2f) == 2);
        check("above 2x: 4x twin", HdChoice.pick(2.01f) == 4 && HdChoice.pick(4f) == 4 && HdChoice.pick(12f) == 4 && HdChoice.pick(24f) == 4);
        // magnification = dst size * canvas scale / source size
        check("a 12 px sprite drawn 3x on the 4x frame is 12x", Math.abs(36f * 4 / 12 - 12f) < 1e-6 && HdChoice.pick(36f * 4 / 12) == 4);
        check("a sprite drawn 1:1 on the 2x frame is 2x", HdChoice.pick(12f * 2 / 12) == 2);
        check("a sprite drawn 1:1 on the 4x frame is 4x", HdChoice.pick(12f * 4 / 12) == 4);

        if (failed) System.exit(1);
        System.out.println("HdDetailTest OK");
    }
}
