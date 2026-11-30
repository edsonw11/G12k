package com.g12k.papai;

import java.util.Random;

/** The morning friends: birds, the sun and the clock, joys, cooldowns and the goal. */
public final class WakeFriendsTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        WakeFriends f = new WakeFriends(new Random(3), 0, 320);
        for (int i = 0; i < 200; i++) f.tick(0.05f);
        k.check(f.birds.live() == 0, "no bird while the friends are not active");
        f.active = true;
        for (int i = 0; i < 100; i++) f.tick(0.05f);
        k.check(f.birds.live() >= 1 && f.birds.live() <= 2, "birds fly in once active, never more than two at a time");
        float[] h = f.hint();
        k.check(h != null, "a hint points at a bird");
        int r = f.tap(h[0], h[1], false, 0, 0, false, 0, 0);
        k.check(r == WakeFriends.TAP_BIRD && f.joys == 1, "a tap on a bird is a joy");
        k.check(f.tap(300, 5, false, 0, 0, false, 0, 0) == WakeFriends.NONE, "a miss is nothing");
        k.check(f.tap(100, 100, false, 0, 0, true, 100, 100) == WakeFriends.TAP_SUN && f.joys == 2, "the sun is a joy when it is on");
        k.check(f.tap(100, 100, false, 0, 0, true, 100, 100) == WakeFriends.NONE, "the sun needs a moment before the next joy");
        for (int i = 0; i < 30; i++) f.tick(0.05f);
        f.birds.items.clear();
        k.check(f.tap(50, 50, true, 50, 50, false, 0, 0) == WakeFriends.TAP_CLOCK && f.enough(), "the clock is a joy and the goal is reached");
        k.check(f.fraction() == 1f, "fraction caps at 1");
        WakeFriends g = new WakeFriends(new Random(4), 0, 240);
        g.active = true;
        boolean inside = true;
        for (int i = 0; i < 600; i++) {
            g.tick(0.05f);
            for (TapTargets.Target t : g.birds.items) inside &= t.yNow() > 30 && t.yNow() < 115;
        }
        k.check(inside, "birds stay in the band between the title and the bed");
        g.help();
        k.check(g.joys == 1, "help gives one joy");
        k.finish("WakeFriendsTest");
    }
}
