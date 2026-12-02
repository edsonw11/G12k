package com.g12k.papai;

/** Pedro's skate ride: the pickup, the ride, ollie, grind, tags, hits that never end the run, an idle child, pranks resting. */
public class SkateRideTest {
    static final float DT = 1f / 60f;
    static int failed;

    static void check(boolean ok, String what) {
        System.out.println((ok ? "PASS " : "FAIL ") + what);
        if (!ok) failed++;
    }

    /** A walk with the trio and the boy standing on the pickup: the ride starts at once, on an empty course. */
    static Game riding() {
        Game g = GameTest.started(Game.C_TRIO, true);
        g.x = g.skate.pickupX - 10;
        for (int i = 0; i < 120 && !g.skate.active(); i++) g.update(DT);
        g.skate.items.clear();
        g.skate.invuln = 0;
        return g;
    }

    static void step(Game g, float seconds) {
        for (int i = 0; i < Math.round(seconds / DT); i++) g.update(DT);
    }

    public static void main(String[] args) {
        pickupOnce();
        rideLength();
        tapIsOllie();
        grindOnRails();
        rampLaunches();
        tagsCount();
        hitNeverEnds();
        idleChildFinishes();
        pranksPaused();
        smartBot();
        devMenu();
        if (failed > 0) {
            System.out.println("FAILED: " + failed);
            System.exit(1);
        }
        System.out.println("SkateRideTest PASSED");
    }

    static void pickupOnce() {
        Game g = GameTest.started(Game.C_TRIO, true);
        check(g.skate.pickups == 1 && g.skate.pickupOn, "the trio walk has exactly one skate pickup");
        check(g.skate.pickupX >= SkateRide.PICKUP_MIN && g.skate.pickupX <= SkateRide.PICKUP_MIN + SkateRide.PICKUP_SPAN, "the pickup waits early on the street");
        int coinsBefore = 0;
        for (Thing t : g.things) if (t.kind == Game.COIN && !t.gone && t.x > g.skate.pickupX - 100 && t.x < g.skate.pickupX) coinsBefore++;
        check(coinsBefore >= 4, "coins lead to the pickup (" + coinsBefore + ")");
        check(GameTest.started(Game.C_PAPAI, true).skate.pickups == 0, "no pickup without Pedro");
        check(GameTest.started(Game.C_PEDRO, true).skate.pickups == 1, "Pedro alone gets the pickup too");
        GameTest.Run r = GameTest.run(g, false);
        check(r.finished && g.skate.rides == 1 && g.skate.pickups == 1, "a whole walk has one pickup and one ride (" + g.skate.rides + ")");
        check(g.skate.carrying, "after the ride Pedro carries the board");
    }

    static void rideLength() {
        Game g = riding();
        check(g.skate.active(), "touching the pickup starts the ride");
        float x0 = g.x;
        float t = 0;
        while (g.skate.active() && t < 60) {
            g.update(DT);
            t += DT;
        }
        check(t > 24f && t < 26f, "the ride lasts about 25 s (" + t + ")");
        check(g.x - x0 > Game.RUN * 25f * 1.15f, "the scroll is faster than the walk (" + (g.x - x0) + " px)");
        check(g.skate.phase == SkateRide.Phase.DONE && g.skate.bannerTime > 0, "a banner closes the ride");
        step(g, 4);
        check(g.skate.finished() && !g.skate.active(), "the banner goes and the walk goes on");
    }

    static void tapIsOllie() {
        Game g = riding();
        check(g.skate.h == 0, "on the ground at first");
        g.onDown(150, 100);
        g.onUp();
        step(g, 0.2f);
        check(g.skate.h > 10f && g.skate.ollies == 1, "one tap is an ollie (height " + g.skate.h + ")");
        float top = 0;
        for (int i = 0; i < 120 && g.skate.h > 0 || i < 5; i++) {
            g.update(DT);
            top = Math.max(top, g.skate.h);
        }
        check(top > 25f && g.skate.h == 0, "it goes up and lands again (top " + top + ")");
        // jumping a hydrant really clears it
        g.skate.items.clear();
        g.skate.add(SkateRide.OBSTACLE, SkateRide.HYDRANT, g.skate.rx() + 44);
        int coins = g.coins;
        g.onDown(150, 100);
        step(g, 1.4f);
        check(g.skate.hits == 0 && g.skate.clears == 1 && g.coins > coins, "an ollie over a hydrant clears it and pays a coin");
    }

    static void grindOnRails() {
        Game g = riding();
        SkateRide.Item rail = g.skate.add(SkateRide.RAIL, SkateRide.FENCE, g.skate.rx() + 30);
        int coins = g.coins;
        g.onDown(150, 100);
        g.onUp();
        check(g.skate.grind == rail && g.skate.grinds == 1, "a tap near a fence start is a grind");
        step(g, 0.3f);
        check(g.skate.grind == rail && g.skate.h == rail.h, "Pedro slides on the rail surface");
        boolean sparks = false;
        for (int i = 0; i < 60 && g.skate.grind != null; i++) {
            g.update(DT);
            for (Fx.Particle p : g.fx.list) if (p.kind == Game.P_SPARKLE) sparks = true;
        }
        check(sparks, "grinding throws sparks");
        step(g, 1.0f);
        check(g.skate.grind == null && g.coins >= coins + 2 && g.skate.chain >= 1, "the grind ends at the end of the rail with coins");
        Game b = riding();
        b.skate.add(SkateRide.RAIL, SkateRide.BENCH, b.skate.rx() + 30);
        b.onDown(150, 100);
        check(b.skate.grind != null && b.skate.grind.sub == SkateRide.BENCH, "benches are grind rails too");
        // far from any rail a tap stays an ollie
        Game f = riding();
        f.skate.add(SkateRide.RAIL, SkateRide.FENCE, f.skate.rx() + 200);
        f.onDown(150, 100);
        check(f.skate.grind == null && f.skate.ollies == 1, "a tap far from a rail is an ollie");
        // falling onto a rail also grinds
        Game a = riding();
        a.skate.add(SkateRide.RAIL, SkateRide.FENCE, a.skate.rx() + 60);
        a.onDown(150, 100);
        boolean landed = false;
        for (int i = 0; i < 200; i++) {
            a.update(DT);
            if (a.skate.grind != null) landed = true;
        }
        check(landed, "an ollie that lands on a rail turns into a grind");
    }

    static void rampLaunches() {
        Game g = riding();
        SkateRide.Item ramp = g.skate.add(SkateRide.RAMP, 0, g.skate.rx() + 20);
        int coins = g.coins;
        float top = 0;
        boolean climbed = false;
        for (int i = 0; i < 120; i++) {
            g.update(DT);
            if (!ramp.done && g.skate.h > 4) climbed = true;
            top = Math.max(top, g.skate.h);
        }
        check(climbed && ramp.done && g.skate.ramps == 1 && top > 40f && g.coins >= coins + 2, "a ramp lifts Pedro up its slope and launches him high (top " + top + ")");
        check(g.skate.h == 0 && g.skate.hits == 0, "and he lands safely");
    }

    static void tagsCount() {
        Game g = riding();
        int coins = g.coins;
        SkateRide.Item[] t = new SkateRide.Item[SkateRide.TARGETS];
        for (int i = 0; i < t.length; i++) t[i] = g.skate.add(SkateRide.TARGET, i % 4, g.skate.rx() + 30 + i * 120);
        check(g.skate.tagged == 0, "no target is tagged yet");
        g.onDown(150, 100);
        g.onUp();
        check(g.skate.tagged == 1 && t[0].done && t[0].t >= 0 && g.coins >= coins + 3, "a tap near a glowing target tags it for coins");
        g.onDown(150, 100);
        check(g.skate.tagged == 1, "the same target is not tagged twice");
        for (int i = 1; i < t.length; i++) {
            while (t[i].x - g.skate.rx() > 40) g.update(DT);
            g.onDown(150, 100);
            g.onUp();
        }
        check(g.skate.tagged == SkateRide.TARGETS, "all " + SkateRide.TARGETS + " targets can be tagged (" + g.skate.tagged + ")");
        check(SkateRide.tagOf(SkateRide.MAILBOX) == SkateRide.STICKER && SkateRide.tagOf(SkateRide.STATUE) == SkateRide.CHALK
                && SkateRide.tagOf(SkateRide.NEIGHBOR) == SkateRide.SPLASH && SkateRide.tagOf(SkateRide.PIGEONS) == SkateRide.CONFETTI,
                "each target has its own harmless tag");
        check(g.skate.chain >= 2 && g.skate.bannerTime > 0, "a chain of tricks shows a banner (" + g.skate.banner + ")");
        // riding past without a tap does not tag
        Game m = riding();
        m.skate.add(SkateRide.TARGET, SkateRide.MAILBOX, m.skate.rx() + 30);
        step(m, 1.5f);
        check(m.skate.tagged == 0, "a target ridden past without a tap is not tagged");
        // the game picks 6 targets for a real course
        Game c = GameTest.started(Game.C_TRIO, true);
        c.x = c.skate.pickupX - 10;
        for (int i = 0; i < 120 && !c.skate.active(); i++) c.update(DT);
        int targets = 0, rails = 0, obstacles = 0, ramps = 0;
        for (SkateRide.Item it : c.skate.items) {
            if (it.kind == SkateRide.TARGET) targets++;
            if (it.kind == SkateRide.RAIL) rails++;
            if (it.kind == SkateRide.OBSTACLE) obstacles++;
            if (it.kind == SkateRide.RAMP) ramps++;
        }
        check(targets == SkateRide.TARGETS && rails >= 3 && obstacles >= 4 && ramps >= 2, "the course has " + targets + " targets, " + rails + " rails, "
                + obstacles + " obstacles, " + ramps + " ramps");
    }

    static void hitNeverEnds() {
        Game g = riding();
        for (Thing th : g.things) th.gone = true; // no coin on the way to mix up the count
        g.coins = 5;
        g.skate.add(SkateRide.OBSTACLE, SkateRide.CONE, g.skate.rx() + 20);
        step(g, 0.5f);
        check(g.skate.hits == 1 && g.skate.wobble > 0 && g.skate.active(), "a hit makes Pedro wobble and the ride goes on");
        check(g.skate.speed() == Game.RUN, "Pedro is off the board for a moment (slower)");
        check(g.coins == 4 && g.mode == Game.Mode.PLAY, "a hit costs one coin at most and never ends the game");
        step(g, 1.2f);
        check(g.skate.wobble == 0 && g.skate.speed() == SkateRide.SPEED, "he hops back on");
        g.coins = 0;
        g.skate.add(SkateRide.OBSTACLE, SkateRide.DOG, g.skate.rx() + 20);
        g.skate.invuln = 0;
        step(g, 0.5f);
        check(g.coins == 0 && g.skate.hits == 2, "coins never go below zero");
        // no second hit while he recovers
        g.skate.items.clear();
        g.skate.add(SkateRide.OBSTACLE, SkateRide.TRASH, g.skate.rx() + 5);
        step(g, 0.5f);
        check(g.skate.hits == 2, "no second hit while he wobbles");
    }

    static void idleChildFinishes() {
        Game g = GameTest.started(Game.C_TRIO, true);
        GameTest.Run r = GameTest.run(g, false);
        check(r.finished && g.skate.rides == 1, "an idle child rides, wobbles, and still reaches the school in " + (int) r.seconds + " s");
        check(g.skate.tagged <= SkateRide.TARGETS && g.skate.hits >= 0 && g.skate.hits <= g.skate.items.size(), "an idle ride only wobbles (" + g.skate.hits + " hits)");
        check(r.seconds < 240f, "and in less than the idle limit");
    }

    static void pranksPaused() {
        Game g = GameTest.started(Game.C_TRIO, true);
        g.pranks.sinceLast = Pranks.GAP;
        g.x = g.skate.pickupX - 10;
        int count0 = g.pranks.count;
        for (int i = 0; i < 120 && !g.skate.active(); i++) g.update(DT);
        boolean quiet = g.skate.active();
        float t = 0;
        while (g.skate.active() && t < 60) {
            g.pranks.sinceLast = Pranks.GAP; // the usual wait is over, but the ride has the street
            g.update(DT);
            t += DT;
            quiet &= g.pranks.phase == Pranks.Phase.IDLE && g.pranks.target == null && g.pranks.count == count0;
        }
        check(quiet && t > 20f, "no prank starts or runs during the ride (" + (int) t + " s)");
        // a prank on its way is dropped when the ride starts
        Game p = GameTest.started(Game.C_TRIO, true);
        p.pranks.sinceLast = Pranks.GAP;
        for (int i = 0; i < 60 * 30 && p.pranks.phase != Pranks.Phase.APPROACH; i++) p.update(DT);
        boolean approach = p.pranks.phase == Pranks.Phase.APPROACH;
        p.skate.pickupX = p.x + 6;
        p.skate.pickupOn = true;
        p.update(DT);
        check(!approach || (p.skate.active() && p.pranks.phase == Pranks.Phase.IDLE), "a prank on its way gives way to the ride");
        // and they come back after it
        Game q = riding();
        step(q, 27);
        q.pranks.sinceLast = Pranks.GAP;
        boolean back = false;
        for (int i = 0; i < 60 * 40 && !back; i++) {
            q.update(DT);
            back = q.pranks.phase != Pranks.Phase.IDLE;
        }
        check(back || q.x > 3300, "pranks come back after the ride");
    }

    static void smartBot() {
        Game g = GameTest.started(Game.C_TRIO, true);
        g.x = g.skate.pickupX - 10;
        for (int i = 0; i < 120 && !g.skate.active(); i++) g.update(DT);
        boolean tapped = false;
        for (int i = 0; i < 60 * 40 && (g.skate.active() || i < 10); i++) {
            float rx = g.skate.rx();
            boolean tap = false;
            for (SkateRide.Item it : g.skate.items) {
                if (it.done) continue;
                float d = it.x - rx;
                if (it.kind == SkateRide.OBSTACLE && d > 36 && d < 44 && g.skate.h == 0) tap = true;
                if (it.kind == SkateRide.RAIL && d > 20 && d < 30) tap = true;
                if (it.kind == SkateRide.TARGET && d > 20 && d < 30) tap = true;
            }
            if (tap && !tapped) g.onDown(150, 100);
            tapped = tap;
            g.update(DT);
        }
        check(g.skate.tagged >= 5, "a child who taps well tags the targets (" + g.skate.tagged + " of " + SkateRide.TARGETS + ")");
        check(g.skate.hits <= 1, "and jumps almost everything (" + g.skate.hits + " hits)");
        check(g.skate.grinds >= 2, "and grinds the rails (" + g.skate.grinds + ")");
    }

    static void devMenu() {
        Game g = GameTest.started(Game.C_PAPAI, true);
        DevMenu menu = new DevMenu();
        menu.page = DevMenu.TABS.length - 1;
        java.util.List<DevMenu.Item> items = menu.items(g);
        boolean found = false;
        for (DevMenu.Item it : items) if (it.type == DevMenu.SKATE && it.text.equals("SKATE DO PEDRO")) found = true;
        check(found, "the TELAS page has the SKATE DO PEDRO item");
        float[] last = menu.itemRect(items.size() - 1, 320, items.size());
        check(last[3] >= 12 && DevMenu.STEP >= 16, "the menu rows stay comfortable to touch, a long page scrolls (" + items.size() + " items)");
        g.devPlaySkate();
        check(g.mode == Game.Mode.PLAY && g.skate.pickupOn && g.skate.pickupX - g.x < 120 && g.withPedro(), "it starts a walk with the pickup right ahead");
        for (int i = 0; i < 60 * 12 && !g.skate.active(); i++) g.update(DT);
        check(g.skate.active(), "walking into it starts the ride");
        for (int i = 0; i < 60 * 40 && g.mode == Game.Mode.PLAY; i++) g.update(DT);
        check(g.mode == Game.Mode.DEV, "when the ride ends it goes back to the menu");
    }
}
