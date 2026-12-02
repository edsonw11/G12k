package com.g12k.papai;

/** MotoRules: the hop, the short wheelie boost with its rest, the gentle crash and what a hop can clear. */
public class MotoRulesTest {
    static boolean failed;
    static final float DT = 1f / 60f;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (!ok) failed = true;
    }

    public static void main(String[] args) {
        MotoRules r = new MotoRules();
        check("a hop starts on the road", r.hop(0, 0));
        check("no second hop in the air", !r.hop(10, 50));
        check("no second hop right after on the ground (short gap)", !r.hop(0, 0));
        r.update(MotoRules.HOP_GAP + 0.01f, false, true);
        check("a hop is possible again after the gap", r.hop(0, 0));

        MotoRules b = new MotoRules();
        check("the boost is ready at the start", b.ready() && !b.boosting() && b.charge() == 1f);
        b.update(DT, true, true);
        check("holding the button starts the boost with a speed gain", b.boosting() && b.speedFactor() == MotoRules.BOOST_SPEED && b.speedFactor() > 1.1f);
        float t = 0;
        while (b.boosting() && t < 5f) {
            b.update(DT, true, true);
            t += DT;
        }
        check("the boost is short (about " + MotoRules.BOOST_TIME + " s)", t > MotoRules.BOOST_TIME - 0.1f && t < MotoRules.BOOST_TIME + 0.1f);
        check("after the boost it needs a rest even when the button stays held", !b.boosting() && !b.ready() && b.speedFactor() == 1f);
        for (int i = 0; i < (int) ((MotoRules.COOLDOWN - 0.2f) / DT); i++) b.update(DT, true, true);
        boolean stillResting = !b.boosting();
        float rest = 0;
        while (!b.boosting() && rest < 10f) {
            b.update(DT, true, true);
            rest += DT;
        }
        check("the rest is gentle: the boost is back in about " + MotoRules.COOLDOWN + " s", stillResting && rest < 1f && b.boosting());

        MotoRules s = new MotoRules();
        s.update(DT, true, true);
        for (int i = 0; i < 12; i++) s.update(DT, true, true);
        s.update(DT, false, true);
        check("letting go early ends the boost", !s.boosting());
        float shortRest = 0;
        while (!s.ready() && shortRest < 10f) {
            s.update(DT, false, true);
            shortRest += DT;
        }
        check("a short boost gets a short rest (no punishment spiral)", shortRest < MotoRules.COOLDOWN * 0.5f);

        MotoRules a = new MotoRules();
        a.update(DT, true, false);
        check("the boost does not start in the air", !a.boosting());

        MotoRules c = new MotoRules();
        c.update(DT, true, true);
        c.crash();
        check("a crash ends the boost and the rest is at most one second", !c.boosting());
        float crashRest = 0;
        while (!c.ready() && crashRest < 10f) {
            c.update(DT, false, true);
            crashRest += DT;
        }
        check("after a crash the boost is back within a second", crashRest <= 1.05f);

        check("a crash costs a few coins", MotoRules.coinLoss(10) == 3 && MotoRules.coinLoss(2) == 2 && MotoRules.coinLoss(0) == 0);
        check("the stagger is shorter and the slowdown softer than the car's", MotoRules.STAGGER < 0.9f && MotoRules.STAGGER_SPEED > 0.45f);
        check("a low hop clears a log and a cone", MotoRules.clears(Drive.I_LOG, 6) && MotoRules.clears(Drive.I_CONE, 6));
        check("a tall thing needs more height than a log", !MotoRules.clears(Drive.I_BARREL, 6) && MotoRules.clears(Drive.I_BARREL, 12));
        check("a hop is high enough for the tallest thing", MotoRules.HOP_VY * MotoRules.HOP_VY / (2 * 320f) > MotoRules.TALL_CLEAR * 2);
        System.out.println(failed ? "MOTO RULES FAILED" : "MOTO RULES PASSED");
        if (failed) System.exit(1);
    }
}
