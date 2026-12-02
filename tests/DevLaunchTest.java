package com.g12k.papai;

/** DevLaunch: the launch spec of the automated screen checks, and that it really opens the screen. */
public class DevLaunchTest {
    static boolean failed;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (!ok) failed = true;
    }

    private static boolean is(String spec, int type, int kind) {
        int[] p = DevLaunch.parse(spec);
        return p[0] == type && p[1] == kind;
    }

    public static void main(String[] args) {
        check("title", is("title", DevLaunch.TITLE, 0));
        check("pick", is("pick", DevLaunch.PICK, 0));
        check("bonus with a kind", is("bonus:16", DevLaunch.BONUS, 16));
        check("stage with a kind", is("stage:12", DevLaunch.STAGE, 12));
        check("the dive at the boss", is("dive:boss", DevLaunch.DIVE_BOSS, 0));
        check("drive with a kind", is("drive:2", DevLaunch.DRIVE, 2));
        check("moto", is("moto", DevLaunch.MOTO, Drive.CLASSIC_CAR));
        check("skate", is("skate", DevLaunch.SKATE, 0));
        check("finale step", is("finale:2", DevLaunch.FINALE, 2));
        check("map", is("map", DevLaunch.MAP, 0));
        check("map of a chapter", is("map:3", DevLaunch.MAP, 3));
        check("case and spaces do not matter", is(" Bonus:3 ", DevLaunch.BONUS, 3));
        check("unknown spec", is("nothing", DevLaunch.NONE, 0));
        check("null spec", is(null, DevLaunch.NONE, 0));
        check("bad number", is("bonus:x", DevLaunch.NONE, 0));

        Game g = new Game();
        check("unknown spec opens nothing", !DevLaunch.apply(g, "nothing"));
        g.mode = Game.Mode.TITLE;
        check("pick opens the picker", DevLaunch.apply(g, "pick") && g.mode == Game.Mode.PICK);
        g = new Game();
        check("a bonus opens the play mode", DevLaunch.apply(g, "bonus:" + Bonuses.SLEEP) && g.mode == Game.Mode.PLAY);
        g = new Game();
        check("dive:boss opens the play mode", DevLaunch.apply(g, "dive:boss") && g.mode == Game.Mode.PLAY);
        g = new Game();
        check("moto opens a drive that is already on the bike", DevLaunch.apply(g, "moto") && g.mode == Game.Mode.PLAY);
        g = new Game();
        check("a stage opens the play mode", DevLaunch.apply(g, "stage:" + Stages.BOTTLE) && g.mode == Game.Mode.PLAY);
        for (int step = 0; step < 4; step++) {
            g = new Game();
            check("finale:" + step + " opens the finale at that step", DevLaunch.apply(g, "finale:" + step) && g.inStage()
                    && g.stage instanceof FinaleStage && ((FinaleStage) g.stage).step == FinaleStage.Step.values()[step]);
        }
        g = new Game();
        g.chapterNo = 2;
        check("map opens the map of the saved phase", DevLaunch.apply(g, "map") && g.mode == Game.Mode.MAP && g.map.chapter == 2);
        g = new Game();
        check("map:3 opens the map of phase 3", DevLaunch.apply(g, "map:3") && g.mode == Game.Mode.MAP && g.map.chapter == 3 && g.chapterNo == 3);
        DevMenu menu = new DevMenu();
        menu.page = 3;
        boolean listed = false;
        for (DevMenu.Item it : menu.items(g)) listed |= it.type == DevMenu.MAP && it.kind == 3;
        check("the dev menu has MAPA on each phase page", listed);
        if (failed) {
            System.out.println("DEV LAUNCH TEST FAILED");
            System.exit(1);
        }
        System.out.println("DevLaunchTest PASSED");
    }
}
