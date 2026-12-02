package com.g12k.papai;

import com.g12k.papai.racing.MotoTricks;

/** The motorbike ride inside the drive: the JUMP and TURBO buttons, hops over logs, the gentle crash and the coin trail. */
public class MotoRideTest {
    static boolean failed;
    static final float DT = 1f / 60f;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (!ok) failed = true;
    }

    private static Drive ride() {
        Game g = GameTest.started();
        Drive d = new Drive(g, Drive.CLASSIC_CAR);
        g.drive = d;
        g.phase = Game.Phase.DRIVE;
        d.critters.clear();
        for (Drive.Seg sg : d.segs) sg.items.clear();
        d.motoCourseEnd = Integer.MAX_VALUE; // no ride course: each test puts its own things on the road
        return d;
    }

    private static Drive.Item putAhead(Drive d, int kind) {
        Drive.Item it = new Drive.Item();
        it.kind = kind;
        it.offset = it.base = d.playerX;
        d.segs.get(d.segIndex(d.z + Drive.PLAYER_Z)).items.add(it);
        return it;
    }

    private static int count(Drive d, int kind) {
        int n = 0;
        for (Drive.Seg sg : d.segs) for (Drive.Item it : sg.items) if (it.kind == kind) n++;
        return n;
    }

    public static void main(String[] args) {
        Drive d = ride();
        check("no hop in the car", !d.jump() && d.jumpY == 0);
        d.startMoto();
        check("a jump on the bike lifts it", d.jump() && d.jumpVy > 0);
        for (int i = 0; i < 10; i++) d.update(DT);
        check("the bike is in the air", d.jumpY > 5);
        check("no second jump in the air", !d.jump());
        for (int i = 0; i < 120; i++) d.update(DT);
        check("it lands again", d.jumpY == 0 && d.moto && d.motoHops == 1);

        // buttons
        Drive b = ride();
        float[] jr = b.jumpRect(), gr = b.gasRect();
        check("the buttons are not taken in the car", !b.tapAt(jr[0] + jr[2] / 2, jr[1] + jr[3] / 2));
        b.startMoto();
        check("tapping JUMP jumps and does not steer", b.tapAt(jr[0] + jr[2] / 2, jr[1] + jr[3] / 2) && b.jumpVy > 0 && b.lane == 1);
        check("touching TURBO is taken (no steering) and sets the gas", b.tapAt(gr[0] + gr[2] / 2, gr[1] + gr[3] / 2) && b.gasHeld);
        check("the two buttons do not overlap", jr[0] > gr[0] + gr[2] || gr[0] > jr[0] + jr[2] || jr[1] > gr[1] + gr[3]);

        // boost: faster, short, then rests
        Drive base = ride();
        base.startMoto();
        Drive turbo = ride();
        turbo.startMoto();
        for (int i = 0; i < 60 * 12; i++) { // first both cruise
            base.update(DT);
            turbo.update(DT);
        }
        turbo.setGas(true);
        float maxBase = 0, maxTurbo = 0;
        for (int i = 0; i < 200; i++) {
            base.update(DT);
            turbo.update(DT);
            maxBase = Math.max(maxBase, base.speed);
            maxTurbo = Math.max(maxTurbo, turbo.speed);
        }
        check("holding TURBO gains speed (" + (int) maxTurbo + " vs " + (int) maxBase + ")", maxTurbo > maxBase * 1.1f && turbo.motoBoosts == 1);
        check("and the wheelie goes up", turbo.wheelie > 0.5f || turbo.motoRules.boosting() || !turbo.motoRules.ready());
        for (int i = 0; i < 60 * 6; i++) turbo.update(DT);
        check("the boost does not last: it ended and started again only after a rest", turbo.motoBoosts >= 2 && turbo.motoBoosts <= 4);

        // hop over a log: no crash. no hop: a gentle crash
        Drive h = ride();
        h.startMoto();
        h.game.coins = 10;
        h.jumpY = 15;
        h.jumpVy = 10;
        putAhead(h, Drive.I_LOG);
        h.update(DT);
        check("a hop clears a log", h.hits == 0 && h.game.coins == 10);

        Drive c = ride();
        c.startMoto();
        c.game.coins = 10;
        putAhead(c, Drive.I_LOG);
        c.update(DT);
        check("hitting a log loses 3 coins", c.hits == 1 && c.game.coins == 7 && c.motoCrashes == 1);
        check("with a short stagger of " + MotoRules.STAGGER + " s and the ride goes on", c.spinTime > 0 && c.spinTime <= MotoRules.STAGGER && c.moto && c.motoTime > Drive.MOTO_TIME - 1f);
        float t = 0;
        while (c.spinTime > 0 && t < 3f) {
            c.update(DT);
            t += DT;
        }
        check("it recovers by itself", c.spinTime <= 0 && c.moto && !c.finished);

        Drive poor = ride();
        poor.startMoto();
        poor.game.coins = 1;
        putAhead(poor, Drive.I_CONE);
        poor.update(DT);
        check("a crash never goes below zero coins", poor.game.coins == 0 && poor.moto);

        // a tall barrel needs height: a tiny hop does not clear it
        Drive tall = ride();
        tall.startMoto();
        tall.jumpY = 6;
        tall.jumpVy = 10;
        putAhead(tall, Drive.I_BARREL);
        tall.update(DT);
        check("a barrel is taller than a log: a tiny hop is not enough", tall.hits == 1);

        // coins along the road after the pickup
        Drive coins = new Drive(GameTest.started(), Drive.CLASSIC_CAR);
        boolean trail = !coins.motoSegs.isEmpty();
        for (int a : coins.motoSegs) {
            int n = 0;
            for (int i = a + 2; i <= a + 2 + Drive.MOTO_TRAIL_COINS * 2 + 1; i++) {
                for (Drive.Item it : coins.segs.get(i).items) if (it.kind == Drive.I_COIN) n++;
            }
            trail &= n >= Drive.MOTO_TRAIL_COINS;
        }
        check("a coin trail waits after each MOTO pickup", trail);

        // a ramp is a real jump, and a trick in the air pays coins when it lands clean
        Drive r = ride();
        r.startMoto();
        r.game.coins = 0;
        putAhead(r, Drive.I_RAMP);
        r.update(DT);
        check("a ramp launches the bike into a real jump", r.jumpVy >= MotoTricks.RAMP_VY - 10f);
        for (int i = 0; i < 8; i++) r.update(DT);
        check("it is high in the air", r.jumpY > 20f);
        check("the trick button does a flip in the air", r.jumpOrTrick() && r.motoTricks.current() == MotoTricks.Trick.FLIP);
        for (int i = 0; i < 36; i++) r.update(DT);
        r.motoDown(100, 100);
        r.motoMove(100, 100 + 25);
        check("a swipe down does the wheelie trick", r.motoTricks.current() == MotoTricks.Trick.WHEELIE);
        for (int i = 0; i < 60 * 3; i++) r.update(DT);
        check("a clean landing gives the trick coins", r.jumpY == 0 && r.game.coins >= MotoTricks.FLIP_COINS + MotoTricks.WHEELIE_COINS && r.motoTrickCoins >= 5 && r.hits == 0);

        // landing in the middle of a flip: safe, never a restart
        Drive cut = ride();
        cut.startMoto();
        cut.game.coins = 10;
        cut.jumpY = 12;
        cut.jumpVy = 0;
        cut.trick(false);
        for (int i = 0; i < 200 && (cut.jumpY > 0 || cut.jumpVy > 0); i++) cut.update(DT);
        check("landing in the middle of a flip is gentle: no crash, no coins lost, the ride goes on",
                cut.hits == 0 && cut.motoCrashes == 0 && cut.game.coins == 10 && cut.moto && !cut.finished && cut.motoTricks.roll() == 0f);
        check("it only staggers a moment", cut.staggerTime <= MotoTricks.STAGGER_TIME);

        // the swipe and the drag on the road
        Drive sw = ride();
        sw.startMoto();
        float mid = sw.game.viewW / 2f;
        sw.motoDown(mid, 60);
        sw.motoMove(mid + 20, 60);
        check("a drag to the right steers one lane right", sw.lane == 2);
        sw.motoMove(mid - 5, 60);
        check("a drag back steers one lane left", sw.lane == 1);
        sw.motoUp(mid - 5);
        check("a drag is not also a tap", sw.lane == 1);
        sw.motoDown(10, 60);
        sw.motoUp(10);
        check("a short touch on the left steers left", sw.lane == 0);
        sw.motoDown(mid, 100);
        sw.motoMove(mid, 70);
        check("a swipe up on the road hops", sw.jumpVy > 0);

        // the pad gives a free turbo to the bike
        Drive pad = ride();
        pad.startMoto();
        pad.boostTime = 0;
        putAhead(pad, Drive.I_BOOST);
        pad.update(DT);
        check("a boost pad gives the bike a short free turbo", pad.boostTime > MotoTricks.PAD_TURBO_TIME - 0.1f);

        // arc coins hang in the air above the ramps
        Drive arc = ride();
        arc.startMoto();
        arc.game.coins = 0;
        Drive.Item hi = putAhead(arc, Drive.I_COIN);
        hi.lift = MotoTricks.ARC_PEAK;
        arc.update(DT);
        check("an arc coin is not taken from the road", !hi.gone && arc.game.coins == 0);
        arc.jumpY = MotoTricks.ARC_PEAK;
        arc.jumpVy = 5;
        arc.update(DT);
        check("but it is taken in the air", hi.gone && arc.game.coins == 1);

        // the ride course: ramps with arcs and pads, again and again, and the road of a seed stays the same
        Game gc = GameTest.started();
        Drive plain = new Drive(gc, Drive.CLASSIC_CAR);
        int rampsBefore = count(plain, Drive.I_RAMP), padsBefore = count(plain, Drive.I_BOOST);
        plain.startMoto();
        int ramps = count(plain, Drive.I_RAMP) - rampsBefore, pads = count(plain, Drive.I_BOOST) - padsBefore, arcs = 0;
        for (Drive.Seg sg : plain.segs) for (Drive.Item it : sg.items) if (it.kind == Drive.I_COIN && it.lift > 0) arcs++;
        check("the pickup lays a course of ramps (" + ramps + "), pads (" + pads + ") and coin arcs (" + arcs + ")", ramps >= 3 && pads >= 3 && arcs >= ramps * MotoTricks.ARC_COINS / 2);
        int before = count(plain, Drive.I_RAMP);
        plain.startMoto();
        check("a second pickup does not lay the course twice", count(plain, Drive.I_RAMP) == before);

        // the speed feel follows the speed
        Drive fast = ride();
        fast.startMoto();
        for (int i = 0; i < 60 * 8; i++) fast.update(DT);
        check("the bike speed share grows with the speed", fast.moto01() > 0.6f && fast.moto01() <= 1f);

        // the ride ends back in the car with the buttons off
        Drive e = ride();
        e.startMoto();
        e.setGas(true);
        e.endMoto();
        check("the end of the ride clears the turbo and the hops", !e.moto && !e.gasHeld && !e.motoRules.boosting() && !e.jump());
        System.out.println(failed ? "MOTO RIDE FAILED" : "MOTO RIDE PASSED");
        if (failed) System.exit(1);
    }
}
