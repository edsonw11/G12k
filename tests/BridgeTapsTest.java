package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/** Tapping the fish and the gulls of the bridge: the hit areas, one coin per creature, the nearest wins. */
public final class BridgeTapsTest {
    static BridgeStage.Fish fish(float x0, float t) {
        BridgeStage.Fish f = new BridgeStage.Fish();
        f.x0 = x0;
        f.t = t;
        f.dir = 1;
        f.vx = 22;
        f.vy = 160;
        return f;
    }

    static BridgeStage.Gull gull(float x, float y) {
        BridgeStage.Gull g = new BridgeStage.Gull();
        g.x = x;
        g.y = y;
        return g;
    }

    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        BridgeTaps taps = new BridgeTaps();
        List<BridgeStage.Fish> fishes = new ArrayList<>();
        List<BridgeStage.Gull> gulls = new ArrayList<>();
        BridgeStage.Fish f = fish(300, 0.6f);
        fishes.add(f);
        float fx = BridgeTaps.fishX(f), fy = BridgeTaps.fishY(f);
        k.check(fy < BridgeStage.WATER_Y - 4 && BridgeTaps.fishTappable(f), "a fish in the air can be tapped");
        k.check(taps.tap(fishes, gulls, fx + 60, fy) == BridgeTaps.NONE, "a tap far from the fish misses");
        k.check(taps.tap(fishes, gulls, fx + 12, fy + 6) == BridgeTaps.FISH && f.tapped && taps.fishTapped == 1, "a tap near the fish counts");
        k.check(taps.tap(fishes, gulls, fx, fy) == BridgeTaps.NONE, "a fish gives its coin only once");
        BridgeStage.Fish low = fish(300, 0f);
        k.check(!BridgeTaps.fishTappable(low), "a fish still in the water cannot be tapped");
        BridgeStage.Fish landing = fish(300, 1.69f);
        k.check(!BridgeTaps.fishTappable(landing), "a fish that dives back cannot be tapped");
        BridgeStage.Gull g = gull(250, 30);
        gulls.add(g);
        k.check(taps.tap(fishes, gulls, 262, 38) == BridgeTaps.GULL && g.tapped && taps.gullTapped == 1, "a tap near the gull counts");
        k.check(taps.tap(fishes, gulls, 262, 38) == BridgeTaps.NONE, "a gull gives its coin only once");
        // the nearest wins when two overlap
        List<BridgeStage.Fish> two = new ArrayList<>();
        BridgeStage.Fish a = fish(300, 0.6f), b = fish(310, 0.6f);
        two.add(a);
        two.add(b);
        BridgeTaps t2 = new BridgeTaps();
        t2.tap(two, new ArrayList<>(), BridgeTaps.fishX(b) + 1, BridgeTaps.fishY(b));
        k.check(b.tapped && !a.tapped, "the nearest creature is the one that counts");
        k.check(t2.hitX == BridgeTaps.fishX(b), "the hit point is remembered for the pop");
        k.finish("BridgeTapsTest");
    }
}
