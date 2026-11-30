package com.g12k.papai;

/** The journey with the special stages on: the bottle climb in the park, the flight from the airport, the taxi on foot. */
public final class StageJourneyTest {
    private static final float DT = 1f / 60f;

    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        // the bot with enough fruits takes the pickup and the tickets: bottle, then the flight, then the jeep to school
        Game g = play(Game.C_PAPAI, true, false);
        k.check(g.mode == Game.Mode.END, "with the stages on the bot still reaches the school");
        k.check(g.bottleDone, "the boy gets hungry in the park and the bottle climb happens");
        k.check(g.flew && g.cameByJeep, "from the airport they fly (side view flight) and then take the jeep");
        // without fruits there is no pickup: the idle child walks all the way and gets the bottle and the taxi
        Game idle = play(Game.C_MAMAE, false, true);
        k.check(idle.mode == Game.Mode.END, "an idle child still reaches the school with the stages on");
        k.check(idle.bottleDone && idle.taxiDone, "on foot they get the bottle climb and the taxi");
        k.finish("StageJourneyTest");
    }

    static Game play(int who, boolean bot, boolean noFruits) {
        Game g = new Game();
        g.bonuses.on = false;
        g.onDown(100, 100);
        for (int i = 0; i < 30; i++) g.update(DT);
        float[] r = g.pickRect(who);
        g.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
        if (noFruits) for (Thing t : g.things) if (t.kind == Game.FRUIT) t.gone = true;
        for (int i = 0; i < 60 * 1500 && g.mode == Game.Mode.PLAY; i++) {
            if (bot && g.phase == Game.Phase.DRIVE) GameTest.steer(g);
            else if (bot && g.phase == Game.Phase.RUN && GameTest.shouldJump(g)) g.onDown(150, 100);
            else g.onUp();
            g.update(DT);
        }
        return g;
    }
}
