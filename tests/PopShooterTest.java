package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Rules of the cannon: cooldown, unlimited ammo, the 3 shot kinds, aiming, enemy foam balls and confetti. */
public final class PopShooterTest {
    private static final float DT = 1f / 60f;

    private static PopTarget balloon(float x, float y) {
        return new PopTarget(PopTarget.BALLOON, PopTargetRules.letter('A'), x, y);
    }

    /** Runs the shots until one target pops or time is over. Returns the targets hit. */
    private static List<PopTarget> fly(PopShooter g, List<PopTarget> ts, float seconds) {
        List<PopTarget> hit = new ArrayList<>();
        for (float t = 0; t < seconds; t += DT) {
            for (PopTarget p : ts) p.move(DT, 1f);
            g.step(DT, ts, (target, shot) -> hit.add(target));
        }
        return hit;
    }

    public static void main(String[] args) {
        StageKit k = new StageKit();
        PopShooter g = new PopShooter();
        k.check(g.ready() && g.fire(0, 80, null) != null, "the first shot is ready");
        k.check(!g.ready() && g.fire(0, 80, null) == null, "no second shot at once");
        g.step(0.39f, new ArrayList<>(), (t, s) -> { });
        k.check(g.fire(0, 80, null) == null, "still cooling down at 0.39 s");
        g.step(0.02f, new ArrayList<>(), (t, s) -> { });
        k.check(g.fire(0, 80, null) != null && Math.abs(PopShooter.COOLDOWN - 0.4f) < 0.001f, "ready again after 0.4 s");

        // unlimited ammo, the 3 kinds in turn
        PopShooter m = new PopShooter();
        boolean kinds = true;
        for (int i = 0; i < 300; i++) {
            PopShooter.Shot s = m.fire(0, 80, null);
            kinds &= s != null && s.kind == i % 3;
            m.step(0.41f, new ArrayList<>(), (t, sh) -> { });
        }
        k.check(kinds && m.fired == 300, "unlimited ammo: confetti ball, water balloon, star missile in turn");

        // each kind hits a target ahead (straight, arc, straight)
        for (int kind = 0; kind < 3; kind++) {
            PopShooter s = new PopShooter();
            s.fired = kind;
            List<PopTarget> ts = new ArrayList<>();
            PopTarget t = balloon(160, 60);
            ts.add(t);
            s.fire(10, 90, t);
            List<PopTarget> hit = fly(s, ts, 2f);
            k.check(hit.size() == 1 && hit.get(0) == t, "shot kind " + kind + " pops a target 150 px ahead and 30 up");
        }
        // an arc really arcs: the water balloon rises first, a star missile is a straight line
        PopShooter wa = new PopShooter();
        wa.fired = PopShooter.WATER;
        PopShooter.Shot ws = wa.fire(10, 90, balloon(160, 90));
        k.check(ws.vy < -10f, "the water balloon leaves upward to arc down (" + ws.vy + ")");
        PopShooter st = new PopShooter();
        st.fired = PopShooter.STAR;
        PopShooter.Shot ss = st.fire(10, 90, balloon(160, 90));
        k.check(Math.abs(ss.vy) < 0.01f && ss.vx > 100f, "the star missile flies straight");

        // aimed shots pass other targets and pop only the chosen one
        PopShooter ap = new PopShooter();
        List<PopTarget> two = new ArrayList<>();
        PopTarget near = balloon(80, 90), far = balloon(170, 90);
        two.add(near);
        two.add(far);
        ap.fire(10, 90, far);
        List<PopTarget> hit = fly(ap, two, 2f);
        k.check(hit.size() == 1 && hit.get(0) == far && !near.popped, "an aimed shot pops the target it aims at");
        // a straight shot with no aim pops the first one in the way
        PopShooter sp = new PopShooter();
        sp.fire(10, 90, null);
        two.clear();
        two.add(balloon(120, 90));
        two.add(balloon(60, 90));
        hit = fly(sp, two, 2f);
        k.check(hit.size() == 1 && hit.get(0).x < 100f, "a straight shot pops the first target in the way");

        // pick: enemy first, then the answer, then the nearest
        PopTargetRules rules = new PopTargetRules(1, 1);
        PopTarget wrongNear = new PopTarget(PopTarget.CLOUD, PopTargetRules.letter(rules.answer().label.charAt(0) == 'A' ? 'E' : 'A'), 100, 80);
        PopTarget right = new PopTarget(PopTarget.BALLOON, rules.answer(), 200, 80);
        PopTarget enemy = new PopTarget(PopTarget.ENEMY, null, 250, 80);
        List<PopTarget> all = new ArrayList<>();
        all.add(wrongNear);
        all.add(right);
        k.check(PopShooter.pick(all, 70, 300, rules) == right, "pick: the answer before a nearer wrong target");
        all.add(enemy);
        k.check(PopShooter.pick(all, 70, 300, rules) == enemy, "pick: an enemy drone first");
        all.clear();
        all.add(wrongNear);
        k.check(PopShooter.pick(all, 70, 300, rules) == wrongNear && PopShooter.pick(all, 120, 300, rules) == null, "pick: the nearest ahead, nothing behind");

        // enemy foam balls: slower and rarer after every restart, they hit the aircraft box
        k.check(PopShooter.enemyCooldown(1) > PopShooter.enemyCooldown(0) && PopShooter.enemyCooldown(3) > PopShooter.enemyCooldown(1), "enemies throw slower after a restart");
        PopShooter fo = new PopShooter();
        fo.throwFoam(200, 80, 70, 80);
        int hits = 0;
        for (float t = 0; t < 4f; t += DT) hits += fo.stepFoam(DT, 70, 80, 9, 6);
        k.check(hits == 1 && fo.foams.isEmpty(), "a foam ball hits the aircraft once and is gone");
        PopShooter fo2 = new PopShooter();
        fo2.throwFoam(200, 80, 70, 80);
        hits = 0;
        for (float t = 0; t < 4f; t += DT) hits += fo2.stepFoam(DT, 70, 140, 9, 6);
        k.check(hits == 0, "a foam ball misses when the aircraft moved away");
        k.check(PopShooter.FOAM_SPEED < PopShooter.SHOT_SPEED / 2f, "foam balls are slow");

        // confetti
        PopShooter cf = new PopShooter();
        cf.burst(50, 50, new Random(1), 16);
        k.check(cf.bits.size() == 16 && cf.bits.stream().anyMatch(b -> b.star), "a pop makes confetti and stars");
        cf.step(1.0f, new ArrayList<>(), (t, s) -> { });
        k.check(cf.bits.isEmpty(), "the confetti fades in under a second");
        k.finish("PopShooterTest");
    }
}
