package com.g12k.papai;

/** Rules of the hearts: 3 hearts, one hit costs one, a blink protects, the last one is EMPTY, pickups heal up to 3. */
public final class LivesRulesTest {
    public static void main(String[] args) {
        StageKit k = new StageKit();
        LivesRules l = new LivesRules();
        k.check(l.hearts() == 3 && LivesRules.MAX == 3 && !l.invulnerable() && !l.empty(), "starts with 3 hearts and no blink");
        k.check(l.hit() == LivesRules.Result.HURT && l.hearts() == 2, "a hit costs one heart");
        k.check(l.invulnerable() && Math.abs(l.blinkLeft() - 1.5f) < 0.001f, "a hit opens a 1.5 s blink");
        k.check(l.hit() == LivesRules.Result.IGNORED && l.hearts() == 2, "no second hit while blinking");
        l.tick(1.4f);
        k.check(l.invulnerable() && l.hit() == LivesRules.Result.IGNORED, "still protected at 1.4 s");
        l.tick(0.2f);
        k.check(!l.invulnerable(), "the blink ends after 1.5 s");
        k.check(l.hit() == LivesRules.Result.HURT && l.hearts() == 1, "the next hit costs the second heart");
        l.tick(2f);
        k.check(l.hit() == LivesRules.Result.EMPTY && l.hearts() == 0 && l.empty(), "the third heart lost is EMPTY (restart)");
        k.check(l.hit() == LivesRules.Result.IGNORED && l.hearts() == 0, "nothing below zero");
        k.check(!l.heal(), "an empty player cannot be healed (the stage restarts instead)");
        k.check(l.lost() == 3, "three hearts were lost (" + l.lost() + ")");

        l.refill();
        k.check(l.hearts() == 3 && !l.invulnerable() && l.restarts() == 1, "refill: 3 hearts, no blink, counted as a restart");
        k.check(l.refilling() && l.shown() < 3, "the refill animation starts with fewer hearts lit (" + l.shown() + ")");
        int prev = 0;
        boolean grows = true;
        for (float t = 0; t < LivesRules.REFILL_T + 0.1f; t += 0.05f) {
            l.tick(0.05f);
            grows &= l.shown() >= prev && l.shown() <= 3;
            prev = l.shown();
        }
        k.check(grows && l.shown() == 3 && !l.refilling() && l.refillProgress() == 1f, "hearts light up one by one, then all 3 stay");

        LivesRules h = new LivesRules();
        k.check(!h.heal() && h.hearts() == 3, "a heart pickup never goes above 3");
        h.hit();
        h.tick(2f);
        h.hit();
        k.check(h.hearts() == 1 && h.heal() && h.hearts() == 2 && h.heal() && h.hearts() == 3 && !h.heal(), "pickups heal one at a time up to the cap of 3");
        // a long random play never leaves 0..3
        LivesRules r = new LivesRules();
        java.util.Random rnd = new java.util.Random(4);
        boolean range = true;
        for (int i = 0; i < 5000; i++) {
            int a = rnd.nextInt(4);
            if (a == 0) r.hit();
            else if (a == 1) r.heal();
            else if (a == 2) r.tick(rnd.nextFloat());
            else if (r.empty()) r.refill();
            range &= r.hearts() >= 0 && r.hearts() <= 3;
        }
        k.check(range, "hearts always stay between 0 and 3");
        k.finish("LivesRulesTest");
    }
}
