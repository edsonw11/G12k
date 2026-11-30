package com.g12k.papai;

/** The drifting tap targets: motion, forgiving hit test, pop timer, leaving the screen. */
public final class TapTargetsTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        TapTargets g = new TapTargets(0, 300);
        TapTargets.Target a = g.add(0, 100, 60, 20, 0, 10, 0, 1, 0);
        TapTargets.Target b = g.add(1, 120, 60, 0, 0, 10, 0, 1, 0);
        k.check(g.live() == 2 && g.live(1) == 1, "two live targets, one of kind 1");
        g.tick(1f);
        k.check(Math.abs(a.x - 120) < 0.01f && b.x == 120, "targets drift with their speed");
        k.check(g.tap(10, 10, 20) == null && g.popCount == 0, "a tap far away misses");
        TapTargets.Target hit = g.tap(121, 62, 20);
        k.check(hit != null && hit.popped && g.popCount == 1 && g.live() == 1, "a tap near pops one target");
        k.check(g.tap(121, 62, 20) != null && g.live() == 0, "the second tap pops the other one, not the popped one");
        k.check(g.tap(121, 62, 20) == null, "a popped target cannot be popped again");
        for (int i = 0; i < 60; i++) g.tick(0.02f);
        k.check(g.items.isEmpty(), "popped targets disappear after the pop animation");
        TapTargets h = new TapTargets(0, 100);
        h.add(0, 90, 50, 30, 0, 99, 0, 1, 0);
        for (int i = 0; i < 200; i++) h.tick(0.02f);
        k.check(h.items.isEmpty(), "a target that leaves the area is removed");
        TapTargets l = new TapTargets(0, 100);
        l.add(0, 50, 50, 0, 0, 1f, 0, 1, 0);
        for (int i = 0; i < 70; i++) l.tick(0.02f);
        k.check(l.items.isEmpty(), "a target leaves when its life is over");
        TapTargets n = new TapTargets(0, 100);
        TapTargets.Target far = n.add(0, 10, 50, 0, 0, 9, 0, 1, 0);
        TapTargets.Target near = n.add(0, 50, 50, 0, 0, 9, 0, 1, 0);
        k.check(n.tap(45, 50, 100) == near && !far.popped, "the nearest target is the one that pops");
        TapTargets o = new TapTargets(0, 100);
        TapTargets.Target bob = o.add(0, 50, 50, 0, 0, 9, 5, 2, 0);
        o.tick(0.8f);
        k.check(Math.abs(bob.yNow() - 50) > 1f, "bobbing moves the hit point too");
        k.check(o.popOne() == bob && o.live() == 0 && o.popOne() == null, "popOne pops the first live target");
        k.finish("TapTargetsTest");
    }
}
