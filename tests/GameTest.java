package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * Plain JVM tests for Game and Drive (no Android, no JUnit dependency).
 * Run with: bash scripts/test.sh
 */
public final class GameTest {
    private static final float DT = 1f / 60f;
    private static int failures;
    private static final List<String> report = new ArrayList<>();

    public static void main(String[] args) {
        titleTapStartsTheGame();
        muteDoesNotStartTheGame();
        botPlaysTheWholeJourney();
        childWhoNeverTapsStillReachesTheSchool();
        withoutEnoughFruitsTheyRunToSchool();
        tapsOnRedNeverCrossTheRoad();
        driveNeverPassesTheRedLight();
        withTicketsThePickupStopsAtTheAirport();
        withoutTicketsThePickupGoesToSchool();
        planeTakesOffFliesAndLands();
        jeepDrivesToTheSchool();
        jeepIsAJungleWithFriendlyAnimals();
        driveHasSectionsTunnelsAndSpeedSteps();
        driveIsLongerAndRicher();
        everyRoadAlwaysHasAFreeLane();
        tunnelsOfTwoKindsAndStructures();
        slowTrafficAndStructuresWork();
        motoPickupSwapsTheVehicleAndBack();
        everyCompanionReachesTheSchool();
        newRideMeansTheCatchphrase();
        policeChaseCanBeEscaped();
        policeStopsTheCarAndTheClassicCarComes();
        pedroAndTheBoyGetUpToMischief();
        theThreeCousinsMakeTwiceTheMess();
        holdingBackWalksBack();
        grandmaGetsScaredAndGrandpaHurtsHisBack();
        stompBouncesAndGivesCoins();
        springLaunchesHigh();
        thiefStealsWhenNotDodged();
        bumpScattersCoinsThatComeBack();
        replayButtonRestarts();
        layoutFitsEveryScreenWidth();
        for (String line : report) System.out.println(line);
        if (failures > 0) {
            System.out.println("FAILED: " + failures);
            System.exit(1);
        }
        System.out.println("ALL TESTS PASSED");
    }

    // ------------------------------------------------------------------ tests

    static void titleTapStartsTheGame() {
        Game g = new Game();
        check(g.mode == Game.Mode.TITLE, "starts on the title screen");
        g.onDown(100, 100);
        check(g.mode == Game.Mode.PICK && g.bonuses.history.isEmpty(), "a tap anywhere on the title opens the picker (no bonus before it)");
        float[] r = g.pickRect(3);
        g.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
        check(g.mode == Game.Mode.PICK, "the picker ignores taps in the first moment");
        for (int i = 0; i < 30; i++) g.update(DT);
        g.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
        check(g.mode == Game.Mode.MAP && g.companion == Game.C_VOVO_B && g.map != null, "a tap on a card opens the map with that companion");
    }

    static void muteDoesNotStartTheGame() {
        Game g = new Game();
        float[] m = g.muteRect();
        g.onDown(m[0] + 5, m[1] + 5);
        check(g.muted && g.mode == Game.Mode.TITLE, "the sound button mutes and does not start the game");
        g.onDown(m[0] + 5, m[1] + 5);
        check(!g.muted, "the sound button unmutes");
    }

    static void botPlaysTheWholeJourney() {
        Game g = started();
        Run r = run(g, true);
        check(r.finished, "bot: reaches the school");
        check(r.drove, "bot: unlocks the pickup and drives");
        check(r.flew && g.flew, "bot: collects " + Game.TICKETS_FOR_PLANE + " tickets and takes the plane (tickets=" + g.tickets + ")");
        check(g.cameByTruck && g.cameByJeep, "bot: lands and arrives at school by jeep");
        check(!r.crossedOnRed, "bot: never steps on the road with a red light");
        check(r.seconds > 90 && r.seconds < 240, "bot: journey lasts 1.5 to 4 minutes (" + (int) r.seconds + " s)");
        check(r.bumps == 0, "bot: timed jumps clear every obstacle on foot (bumps=" + r.bumps + ")");
        check(r.vehicleHits <= 2, "bot: lane changes avoid cones, cars, mountains, birds and rocks (hits=" + r.vehicleHits + ")");
        check(g.thiefDodged && g.stolen == 0, "bot: the raccoon does not get the coins");
        check(g.crossRewarded, "bot: gets the crossing reward");
        report.add("  bot result: coins=" + g.coins + " fruits=" + g.fruits + " tickets=" + g.tickets + " run=" + (int) r.runSeconds + "s pickup="
                + (int) r.courseSeconds[0] + "s plane=" + (int) r.courseSeconds[1] + "s jeep=" + (int) r.courseSeconds[2] + "s total=" + (int) r.seconds + "s");
    }

    static void childWhoNeverTapsStillReachesTheSchool() {
        Game g = started();
        Run r = run(g, false);
        check(r.finished, "no taps: still reaches the school (no game over)");
        check(!r.crossedOnRed, "no taps: the light opens by itself and the pair waits for green");
        check(r.bumps > 0, "no taps: obstacles bump the pair gently (bumps=" + r.bumps + ")");
        check(r.minCoins >= 0, "no taps: coins never go below zero");
        check(g.truckUnlocked, "no taps: ground and spring fruits are enough for the pickup (" + g.fruits + ")");
        check(r.seconds < 240, "no taps: still under 4 minutes (" + (int) r.seconds + " s)");
        report.add("  idle result: coins=" + g.coins + " fruits=" + g.fruits + " bumps=" + r.bumps + " stolen=" + g.stolen
                + " tickets=" + g.tickets + " flew=" + g.flew + " police stops=" + g.policeStops + " vehicle hits=" + r.vehicleHits + " total=" + (int) r.seconds + "s");
    }

    static void withoutEnoughFruitsTheyRunToSchool() {
        Game g = started();
        for (Thing t : g.things) if (t.kind == Game.FRUIT) t.gone = true;
        Run r = run(g, true);
        check(r.finished && !r.drove && !g.cameByTruck, "without 12 fruits there is no pickup: they run to school");
        check(r.seconds < 240, "the run to school also stays under 4 minutes (" + (int) r.seconds + " s)");
    }

    static void tapsOnRedNeverCrossTheRoad() {
        Game g = started();
        while (g.cross == Game.Cross.BEFORE) g.update(DT);
        check(g.x == Game.CURB_X, "the pair stops at the curb");
        boolean moved = false;
        boolean jumped = false;
        float waited = 0;
        while (!g.lightIsGreen()) {
            g.onDown(150, 100); // the child taps again and again
            g.onUp();
            g.update(DT);
            waited += DT;
            if (g.x > Game.CURB_X) moved = true;
            if (!g.grounded) jumped = true;
        }
        check(!moved, "tapping on red never moves the pair onto the road");
        check(!jumped, "tapping at the curb presses the button instead of jumping");
        check(waited >= Game.GREEN_DELAY, "the light waits a moment before turning green (" + String.format("%.1f", waited) + " s)");
    }

    static void driveNeverPassesTheRedLight() {
        Game g = started();
        g.drive = new Drive(g);
        g.phase = Game.Phase.DRIVE;
        Drive d = g.drive;
        boolean passedOnRed = false;
        float waited = 0;
        for (int i = 0; i < 60 * 120 && !d.lightGreen; i++) {
            g.update(DT);
            if (d.z + Drive.PLAYER_Z > d.lightSeg * Drive.SEG) passedOnRed = true;
            if (d.waiting) waited += DT;
        }
        check(d.lightGreen, "drive: the light turns green after the pickup stops");
        check(!passedOnRed, "drive: the pickup never passes the red light");
        check(waited > 1.0f, "drive: it waits stopped before green (" + String.format("%.1f", waited) + " s)");
        int lane = d.lane;
        g.onDown(10, 100);
        check(d.lane == Math.max(0, lane - 1), "drive: a tap on the left moves one lane left");
        g.onDown(g.viewW - 40, 100);
        check(d.lane == lane, "drive: a tap on the right moves one lane right");
    }

    /** Drives one course with the smart bot until it finishes; returns the seconds it took. */
    static float driveCourse(Game g, Drive d, boolean smart) {
        g.drive = d;
        g.phase = Game.Phase.DRIVE;
        float t = 0;
        for (int i = 0; i < 60 * 180 && !d.finished; i++) {
            if (smart) steer(g);
            d.update(DT);
            t += DT;
        }
        return t;
    }

    /** Sections of time of day and weather, tunnels with the light bulb, speed steps, overtaking. */
    static void driveHasSectionsTunnelsAndSpeedSteps() {
        Game g = started();
        Drive d = new Drive(g);
        boolean night = false, snowRainFog = false, tunnel = false, sortedOk = true;
        int prevEnd = 0;
        for (Drive.Section s : d.sections) {
            if (s.env == Drive.E_NIGHT) night = true;
            if (s.env == Drive.E_SNOW || s.env == Drive.E_RAIN || s.env == Drive.E_FOG) snowRainFog = true;
            if (s.start != prevEnd || s.end <= s.start) sortedOk = false;
            prevEnd = s.end;
        }
        for (Drive.Zone z : d.zones) if (z.tunnel) tunnel = true;
        check(night && snowRainFog && sortedOk && prevEnd == d.segs.size(), "drive: the city road has morning to night, snow, rain or fog sections (" + d.sections.size() + ")");
        check(tunnel, "drive: the city road has tunnels (" + d.zones.size() + " dark places)");
        // the light bulb shows before a tunnel, the lights come on by themselves (dim) after 2 s, never a game over
        Drive.Zone z0 = d.zones.get(0);
        g.drive = d;
        g.phase = Game.Phase.DRIVE;
        d.z = (z0.start - Drive.PROMPT_SEGS + 2) * Drive.SEG - Drive.PLAYER_Z;
        d.update(DT);
        check(d.bulb && d.lights == 0, "tunnel: the light bulb button shows before the dark place");
        check(!d.tapAt(5, 150) && d.bulb, "tunnel: a tap outside the button does not take it (it steers)");
        float t = 0;
        while (d.bulb && t < 3f) {
            d.update(DT);
            t += DT;
        }
        check(!d.bulb && d.lights == 1 && t > 1.8f && t < 2.3f && !d.finished, "tunnel: without a tap the lights turn on dim after 2 s (" + t + ")");
        // a tap on the bulb gives bright lights and coins in the light
        Game g2 = started();
        Drive e = new Drive(g2);
        g2.drive = e;
        g2.phase = Game.Phase.DRIVE;
        Drive.Zone z1 = e.zones.get(0);
        e.z = (z1.start - Drive.PROMPT_SEGS + 2) * Drive.SEG - Drive.PLAYER_Z;
        e.update(DT);
        boolean tapped = e.tapAt(g2.viewW / 2f, Drive.BULB_Y);
        check(tapped && e.lights == 2 && e.litCoins > 0, "tunnel: tapping the bulb turns the bright lights on and coins appear (" + e.litCoins + ")");
        // the lights go off after the dark place
        e.z = (z1.end + 20) * Drive.SEG - Drive.PLAYER_Z;
        e.update(DT);
        check(e.lights == 0, "tunnel: the lights go off after it");
        // driving without bumping raises the speed step by step, up to about +50%, and a bump costs steps
        Game g3 = started();
        Drive f = new Drive(g3);
        for (Drive.Seg s : f.segs) s.items.clear();
        f.lightGreen = true;
        g3.drive = f;
        g3.phase = Game.Phase.DRIVE;
        for (int i = 0; i < 60 * 60 && f.level < Drive.MAX_LEVEL; i++) {
            f.traffic.clear();
            f.update(DT);
        }
        check(f.level == Drive.MAX_LEVEL && Math.abs(f.speedMul - 1.5f) < 0.01f, "speed: clean driving climbs to +50% (level " + f.level + ")");
        for (int i = 0; i < 120; i++) f.update(DT);
        check(!f.finished && f.speed > f.maxSpeed * 1.3f && f.engineRate() > 1.3f, "speed: the car really goes faster (" + (int) f.speed + ", engine " + f.engineRate() + ")");
        f.hit();
        check(f.level == Drive.MAX_LEVEL - 2, "speed: a bump costs two steps, not all of them");
        // overtaking counts
        Drive h = new Drive(started());
        h.game.drive = h;
        Drive.Traffic car = new Drive.Traffic();
        car.z = h.z + Drive.PLAYER_Z + 400;
        car.offset = Drive.LANES[0];
        car.speed = 1000;
        h.traffic.add(car);
        h.speed = 4000;
        for (int i = 0; i < 60 && h.overtakes == 0; i++) h.update(DT);
        check(h.overtakes == 1, "overtaking: passing a car counts it");
        // the same trip for the plane and the jeep also has sections; the jeep has a tunnel
        Drive j = new Drive(started(), Drive.JEEP);
        boolean jt = false;
        for (Drive.Zone z : j.zones) if (z.tunnel) jt = true;
        check(j.sections.size() >= 3 && jt, "jeep: sections and a tunnel too");
        check(new Drive(started(), Drive.PLANE).sections.size() >= 3, "plane: morning to sunset");
    }

    static void withTicketsThePickupStopsAtTheAirport() {
        Game g = started();
        g.tickets = Game.TICKETS_FOR_PLANE;
        Drive d = new Drive(g);
        float t = driveCourse(g, d, true);
        check(d.finished && d.result == Drive.R_AIRPORT, "pickup: with " + Game.TICKETS_FOR_PLANE + " tickets it stops at the airport (" + (int) t + " s)");
        float pz = d.z + Drive.PLAYER_Z;
        check(Math.abs(pz - d.airportSeg * Drive.SEG) < 2 * Drive.SEG, "pickup: it stops right at the airport door");
        g.drive = d;
        g.update(DT);
        check(g.phase == Game.Phase.DRIVE && g.drive.kind == Drive.PLANE && g.musicTrack() == 2, "airport: the plane starts, with the flight music");
    }

    static void withoutTicketsThePickupGoesToSchool() {
        Game g = started();
        Drive d = new Drive(g);
        for (Drive.Seg s : d.segs) for (Drive.Item it : s.items) if (it.kind == Drive.I_TICKET) it.gone = true;
        float t = driveCourse(g, d, true);
        check(d.finished && d.result == Drive.R_SCHOOL && g.tickets == 0, "pickup: without tickets it drives past the airport to the school (" + (int) t + " s)");
        int placed = 0;
        for (Drive.Seg s : new Drive(g).segs) for (Drive.Item it : s.items) if (it.kind == Drive.I_TICKET) placed++;
        check(placed >= Game.TICKETS_FOR_PLANE + 4, "pickup: the road has more tickets than needed (" + placed + ")");
    }

    static void planeTakesOffFliesAndLands() {
        Game g = started();
        Drive d = new Drive(g, Drive.PLANE);
        g.drive = d;
        g.phase = Game.Phase.DRIVE;
        boolean onGroundAtStart = d.altitude == 0, cruised = false, obstacleOnRunway = false;
        float t = 0, minAirSpeed = Float.MAX_VALUE;
        for (Drive.Seg s : d.segs) {
            if (!d.isRunway(s.index)) continue;
            for (Drive.Item it : s.items) if (it.kind < Drive.I_TREE && it.kind != Drive.I_COIN) obstacleOnRunway = true;
        }
        for (int i = 0; i < 60 * 180 && !d.finished; i++) {
            steer(g);
            d.update(DT);
            t += DT;
            if (d.altitude >= Drive.CRUISE) cruised = true;
            if (d.altitude > 0) minAirSpeed = Math.min(minAirSpeed, d.speed);
        }
        check(onGroundAtStart && cruised, "plane: starts on the runway and climbs to cruise height");
        check(!obstacleOnRunway, "plane: nothing to hit on the runways");
        check(d.finished && d.result == Drive.R_LANDED && d.altitude == 0, "plane: lands on the runway and stops (" + (int) t + " s)");
        check(minAirSpeed > 1500, "plane: never too slow while in the air (" + (int) minAirSpeed + ")");
        check(t > 25 && t < 70, "plane: the flight lasts 25 to 70 s (" + (int) t + " s)");
        check(d.hits <= 1, "plane: the bot dodges mountains, birds and balloons (hits=" + d.hits + ")");
        // the same flight without any tap: bumps are gentle and it still lands
        Game idle = started();
        Drive di = new Drive(idle, Drive.PLANE);
        driveCourse(idle, di, false);
        check(di.finished && di.result == Drive.R_LANDED, "plane: without taps it still lands (hits=" + di.hits + ")");
        g.update(DT);
        check(g.drive.kind == Drive.JEEP, "landing: the jeep starts");
    }

    static void jeepDrivesToTheSchool() {
        Game g = started();
        Drive d = new Drive(g, Drive.JEEP);
        float t = driveCourse(g, d, true);
        check(d.finished && d.result == Drive.R_SCHOOL, "jeep: reaches the school (" + (int) t + " s)");
        check(d.hits <= 1, "jeep: the bot dodges the rocks (hits=" + d.hits + ")");
        g.update(DT);
        check(g.arrived && g.cameByJeep && g.cameByTruck, "jeep: they arrive at the school stop by jeep (the ESCOLA node shows it)");
        Game idle = started();
        Drive di = new Drive(idle, Drive.JEEP);
        driveCourse(idle, di, false);
        check(di.finished, "jeep: without taps it still reaches the school (hits=" + di.hits + ")");
    }

    static void jeepIsAJungleWithFriendlyAnimals() {
        Game g = started();
        Drive d = new Drive(g, Drive.JEEP);
        int crossers = 0, props = 0, mush = 0, trees = 0;
        boolean elephants = false;
        for (Drive.Critter c : d.critters) {
            if (c.speed > 0) crossers++; else props++;
            if (c.type == Drive.A_ELEPHANT) elephants = true;
        }
        for (Drive.Seg s : d.segs) for (Drive.Item it : s.items) {
            if (it.kind == Drive.I_MUSH) mush++;
            if (it.kind == Drive.I_TREE || it.kind == Drive.I_PALM) trees++;
        }
        check(crossers >= 5 && props >= 3 && elephants, "jungle: animals cross (" + crossers + ") and rest (" + props + ") along the jeep road");
        check(mush > 10 && trees > 20 && d.bridgeStart > 0, "jungle: cave mushrooms, trees and a river bridge");
        Game g2 = started();
        Drive j = new Drive(g2, Drive.JEEP);
        float t = driveCourse(g2, j, true);
        boolean en = false, es = false;
        for (String[] v : g2.voice) {
            if (v[0].equals("en") && v[1].equals("MONKEY")) en = true;
            if (v[0].equals("es") && v[1].equals("MONO")) es = true;
        }
        check(en && es && j.namesSaid.size() >= 5, "jungle: animals say their names in English and Spanish (" + j.namesSaid + ")");
        check(j.crossed() >= 4, "jungle: animals walked across the road (" + j.crossed() + ")");
        check(j.elephantSlowdowns >= 1 && j.finished && j.hits <= 1, "jungle: the jeep slows for the elephants and still arrives (" + (int) t + " s)");
    }

    // ------------------------------------------------------------------ the longer, richer drives

    static void driveIsLongerAndRicher() {
        Game g = started();
        Drive city = new Drive(g), jeep = new Drive(g, Drive.JEEP);
        check(city.stopSeg >= 1546 * 1.6f, "drive: the city road is at least 60% longer than before (" + city.stopSeg + " segments)");
        check(jeep.stopSeg >= 826 * 1.4f, "drive: the jungle road is at least 40% longer than before (" + jeep.stopSeg + " segments)");
        int envs = 0, rain = 0, nights = 0;
        for (Drive.Section s : city.sections) {
            envs++;
            if (s.env == Drive.E_NIGHT) nights++;
            if (s.env == Drive.E_RAIN) rain++;
        }
        check(envs >= 14 && nights == 2 && rain == 2, "drive: a second round of the weather cycle (" + envs + " sections, " + nights + " nights)");
        boolean works = false, barrel = false, puddle = false, flag = false, cones = false;
        int solids = 0;
        for (Drive.Seg s : city.segs) for (Drive.Item it : s.items) {
            if (Drive.solid(it.kind)) solids++;
            works |= it.kind == Drive.I_WORKS;
            barrel |= it.kind == Drive.I_BARREL;
            flag |= it.kind == Drive.I_FLAG;
            puddle |= it.kind == Drive.I_PUDDLE;
            cones |= it.kind == Drive.I_CONE;
        }
        check(works && barrel && flag && puddle && cones && solids > 100, "drive: cones, road works with a flagman, barrels and puddles (" + solids + " obstacles)");
        boolean tractor = false, bus = false;
        for (Drive.Special sp : city.specials) {
            tractor |= sp.type == Drive.T_TRACTOR;
            bus |= sp.type == Drive.T_BUS;
        }
        check(tractor && bus, "drive: a slow tractor and a bus that stops are on the road");
        Game g2 = started();
        Drive d = new Drive(g2);
        float t = driveCourse(g2, d, true);
        check(d.finished && t > 40, "drive: the long city road still ends (" + (int) t + " s, hits " + d.hits + ")");
        Game g3 = started();
        Drive idle = new Drive(g3);
        float ti = driveCourse(g3, idle, false);
        check(idle.finished && ti < Stage.MAX_IDLE, "drive: the idle child still finishes the long road (" + (int) ti + " s, hits " + idle.hits + ")");
        Game g4 = started();
        Drive classicCar = new Drive(g4, Drive.CLASSIC_CAR);
        float tf = driveCourse(g4, classicCar, true);
        check(classicCar.finished && classicCar.stopSeg == city.stopSeg, "drive: the little green car drives the same long road (" + (int) tf + " s)");
    }

    /** Every segment (and every window of 4) leaves at least one lane free of solid obstacles, on every road, several seeds. */
    static void everyRoadAlwaysHasAFreeLane() {
        int worst = 0;
        boolean ok = true, okWindow = true;
        String bad = "";
        for (int kind : new int[]{Drive.TRUCK, Drive.CLASSIC_CAR, Drive.JEEP, Drive.PLANE}) {
            for (long seed = 1; seed <= 6; seed++) {
                Game g = started();
                g.tripSeed = seed * 977;
                Drive d = new Drive(g, kind);
                for (int i = 0; i < d.segs.size(); i++) {
                    int m = d.blockedMask(i);
                    if (m == 7) {
                        ok = false;
                        bad = "kind " + kind + " seed " + seed + " seg " + i;
                    }
                    if (kind != Drive.JEEP && kind != Drive.PLANE) { // the corridor: a lane stays free over a window of 4 segments
                        int u = 0;
                        for (int k = i; k < Math.min(d.segs.size(), i + 4); k++) u |= d.blockedMask(k);
                        if (u == 7) {
                            okWindow = false;
                            bad = "kind " + kind + " seed " + seed + " window " + i;
                        }
                    }
                    worst = Math.max(worst, Integer.bitCount(m));
                }
            }
        }
        check(ok, "obstacles: always one free lane in every segment (" + bad + ")");
        check(okWindow, "obstacles: the city road keeps a free lane over every 4 segments (" + bad + ")");
        check(worst <= 2, "obstacles: never all three lanes blocked (most blocked at once: " + worst + ")");
    }

    static void tunnelsOfTwoKindsAndStructures() {
        for (int kind : new int[]{Drive.TRUCK, Drive.CLASSIC_CAR}) {
            for (long seed = 1; seed <= 4; seed++) {
                Game g = started();
                g.tripSeed = seed * 31;
                Drive d = new Drive(g, kind);
                int closed = 0, open = 0, gallerySegs = 0, darkSegs = 0;
                for (Drive.Zone z : d.zones) {
                    if (z.tunnel) closed++;
                    if (z.open) open++;
                }
                for (Drive.Seg s : d.segs) {
                    if (s.struct == Drive.S_GALLERY) gallerySegs++;
                    if (s.tunnel) darkSegs++;
                }
                check(closed >= 2 && open >= 1 && closed + open >= 3 && closed + open <= 5, "tunnels: " + closed + " closed and " + open + " open (kind " + kind + " seed " + seed + ")");
                check(gallerySegs > 0 && darkSegs > 0 && gallerySegs != darkSegs, "tunnels: open galleries are not dark and closed ones are");
            }
        }
        Game g = started();
        Drive d = new Drive(g);
        int[] count = new int[6];
        for (Drive.Structure st : d.structures) count[st.type]++;
        check(count[Drive.S_HIGHWAY] >= 1 && count[Drive.S_RAIL] >= 1 && count[Drive.S_FOOT] >= 1 && count[Drive.S_RIVER] == 1,
                "structures: an overpass (" + count[Drive.S_HIGHWAY] + "), a railway bridge (" + count[Drive.S_RAIL] + "), a footbridge (" + count[Drive.S_FOOT] + ") and the river bridge");
        boolean boats = false;
        for (Drive.Seg s : d.segs) for (Drive.Item it : s.items) boats |= it.kind == Drive.I_BOAT;
        check(boats, "structures: boats float under the river bridge");
        // the player goes under an overpass: it is reported, and the road there has no obstacles to hide behind
        for (Drive.Structure st : d.structures) {
            if (st.type == Drive.S_RIVER) continue;
            g.drive = d;
            d.z = (st.start + (st.end - st.start) / 2f) * Drive.SEG - Drive.PLAYER_Z;
            d.update(DT);
            check(d.underStruct == st.type && d.underDepth >= 0, "structures: the player is under a " + Drive.STRUCT_BANNER[st.type] + " (type " + st.type + ")");
        }
    }

    static void slowTrafficAndStructuresWork() {
        Game g = started();
        Drive d = new Drive(g);
        g.drive = d;
        Drive.Special bus = null, tractor = null;
        for (Drive.Special sp : d.specials) {
            if (sp.type == Drive.T_BUS && bus == null) bus = sp;
            if (sp.type == Drive.T_TRACTOR && tractor == null) tractor = sp;
        }
        d.police = Drive.P_STOPPED; // the player waits where it is
        d.policeTime = -9999;
        d.z = (bus.seg - 95) * Drive.SEG - Drive.PLAYER_Z;
        float maxVz = 0, stoppedAtStop = 0;
        for (int i = 0; i < 60 * 25; i++) {
            d.update(DT);
            for (Drive.Traffic t : d.traffic) {
                if (t.type != Drive.T_BUS) continue;
                maxVz = Math.max(maxVz, t.vz);
                if (t.vz < 20 && Math.abs(t.z - bus.stopSeg * Drive.SEG) < 90) stoppedAtStop += DT;
            }
        }
        check(maxVz > 1000 && stoppedAtStop > 3f && stoppedAtStop < 8f, "traffic: the bus drives, stops at its stop (" + String.format("%.1f", stoppedAtStop) + " s) and leaves");
        Game g2 = started();
        Drive e = new Drive(g2);
        g2.drive = e;
        e.police = Drive.P_STOPPED;
        e.policeTime = -9999;
        e.z = (tractor.seg - 95) * Drive.SEG - Drive.PLAYER_Z;
        e.update(DT);
        boolean slow = false;
        for (int i = 0; i < 600; i++) e.update(DT);
        for (Drive.Traffic t : e.traffic) if (t.type == Drive.T_TRACTOR && t.speed < 1200) slow = true;
        check(slow, "traffic: a slow tractor appears ahead");
    }

    static void motoPickupSwapsTheVehicleAndBack() {
        for (int kind : new int[]{Drive.TRUCK, Drive.JEEP}) {
            Game g = started();
            Drive d = new Drive(g, kind);
            g.drive = d;
            g.phase = Game.Phase.DRIVE;
            int pickups = 0;
            Drive.Item pad = null;
            int padSeg = -1;
            for (int i = 0; i < d.segs.size(); i++) for (Drive.Item it : d.segs.get(i).items) if (it.kind == Drive.I_MOTO) {
                pickups++;
                if (pad == null) {
                    pad = it;
                    padSeg = i;
                }
            }
            check(pickups == Drive.MOTO_PICKUPS, "moto: the road has " + pickups + " glowing MOTO pickups (kind " + kind + ")");
            for (Drive.Seg s : d.segs) s.items.removeIf(it -> it.kind != Drive.I_MOTO);
            d.traffic.clear();
            d.specials.clear();
            d.critters.clear();
            d.lightGreen = true;
            check(!d.moto, "moto: it starts as the car");
            // drive a bit as the car to know its normal top speed
            d.motoCourseEnd = Integer.MAX_VALUE; // this test is about speed and hits: the ride course (ramps, pads, arcs) has its own tests
            d.z = (padSeg - 40) * Drive.SEG;
            d.lane = laneOf(pad.offset);
            d.playerX = Drive.LANES[d.lane];
            float carTop = 0;
            for (int i = 0; i < 60 * 3; i++) {
                d.update(DT);
                carTop = Math.max(carTop, d.speed);
            }
            check(d.moto || d.z + Drive.PLAYER_Z > padSeg * Drive.SEG, "moto: driving through the pickup...");
            for (int i = 0; i < 60 * 3 && !d.moto; i++) d.update(DT);
            check(d.moto && d.motoPickups == 1 && d.motoTime > Drive.MOTO_TIME - 4, "moto: driving through it swaps the vehicle for the motorbike (kind " + kind + ")");
            check(Drive.MOTO_TIME >= 20f && Drive.MOTO_TIME <= 25f, "moto: it lasts 20 to 25 seconds");
            float top = 0;
            for (int i = 0; i < 60 * 6; i++) {
                d.update(DT);
                top = Math.max(top, d.speed);
            }
            check(d.moto && top > carTop * 1.25f, "moto: it is much faster than the car (" + (int) top + " against " + (int) carTop + ")");
            check(d.engineRate() > 1.2f, "moto: its own engine pitch (" + d.engineRate() + ")");
            float before = d.speed;
            d.hit();
            check(d.moto && d.spinTime > 0 && !d.finished, "moto: a hit wobbles, it does not end the ride or the drive");
            for (int i = 0; i < 30; i++) d.update(DT);
            check(d.speed < before * 0.8f, "moto: a hit slows it down (" + (int) d.speed + " from " + (int) before + ")");
            for (int i = 0; i < 60 * 30 && d.moto; i++) d.update(DT);
            check(!d.moto && d.motoEnded == 1 && d.backTime > 0, "moto: after the time it is the car again, with a sparkle (kind " + kind + ")");
        }
        Game g = started();
        Drive b = new Drive(g);
        float t = driveCourse(g, b, true);
        check(b.finished && b.motoPickups >= 1, "moto: the bot takes a pickup on the way and still arrives (" + b.motoPickups + " pickups, " + (int) t + " s)");
        Game gi = started();
        Drive idle = new Drive(gi, Drive.JEEP);
        driveCourse(gi, idle, false);
        check(idle.finished, "moto: the idle child still finishes the jungle road (pickups " + idle.motoPickups + ")");
    }

    static int laneOf(float offset) {
        int best = 0;
        for (int l = 1; l < 3; l++) if (Math.abs(Drive.LANES[l] - offset) < Math.abs(Drive.LANES[best] - offset)) best = l;
        return best;
    }

    static void everyCompanionReachesTheSchool() {
        for (int who = 0; who < Game.COMPANIONS; who++) {
            Game g = started(who);
            Run r = run(g, true);
            check(r.finished && g.companion == who && r.seconds < 240,
                    "with " + Companions.get(who).name + " the bot reaches the school (" + (int) r.seconds + " s)");
        }
    }

    static void newRideMeansTheCatchphrase() {
        Game g = started(Game.C_PAPAI);
        boolean asked = false, answered = false;
        for (int i = 0; i < 60 * 200 && g.phase != Game.Phase.DRIVE; i++) {
            if (shouldJump(g)) g.onDown(150, 100);
            else g.onUp();
            g.update(DT);
            Speech.Line l = g.currentLine();
            if (l != null && l.text.equals("É ISSO AÍ, NÉ FILHO?")) asked = true;
            if (l != null && l.text.equals("NÉÉÉ, PAPAI!")) answered = true;
        }
        check(asked && answered, "new ride: dad says É ISSO AÍ, NÉ FILHO? and the boy answers NÉÉÉ, PAPAI!");
        Game v = started(Game.C_VOVO);
        v.vehicleTalk();
        check(v.speech.get(0).text.equals("É ISSO AÍ, NÉ NETINHO?") && v.speech.get(1).text.equals("NÉÉÉ, VOVÔ!"),
                "new ride: grandpa calls him NETINHO and the boy answers NÉÉÉ, VOVÔ!");
    }

    static Drive cityDrive(Game g) {
        g.drive = new Drive(g);
        g.phase = Game.Phase.DRIVE;
        return g.drive;
    }

    static void bumpThreeTimes(Drive d) {
        for (int k = 0; k < Drive.HITS_FOR_POLICE; k++) {
            d.hit();
            for (int i = 0; i < 60; i++) d.update(DT); // a second between the bumps
        }
    }

    static void policeChaseCanBeEscaped() {
        Game g = started();
        Drive d = cityDrive(g);
        for (int i = 0; i < 60 * 3; i++) d.update(DT);
        bumpThreeTimes(d);
        check(d.police == Drive.P_CHASE && g.sirenOn(), "police: three bumps in a short time and the police comes, siren on");
        float t = 0;
        for (int i = 0; i < 60 * 40 && d.police == Drive.P_CHASE; i++) {
            steer(g);
            d.update(DT);
            t += DT;
        }
        check(d.police == Drive.P_NONE && d.escapes == 1 && !g.sirenOn(), "police: driving well gets away and the siren stops (" + (int) t + " s)");
        check(!d.finished, "police: after getting away the drive goes on");
    }

    static void policeStopsTheCarAndTheClassicCarComes() {
        Game g = started();
        g.truckUnlocked = true;
        Drive d = cityDrive(g);
        for (int i = 0; i < 60 * 3; i++) d.update(DT);
        bumpThreeTimes(d);
        int coins = g.coins = 15;
        for (int k = 0; k < 3 && d.police == Drive.P_CHASE; k++) {
            d.hit();
            for (int i = 0; i < 60; i++) d.update(DT);
        }
        check(d.police == Drive.P_STOPPED && g.coins <= coins - 10, "police: bumping again while chased means a ticket (10 coins)");
        for (int i = 0; i < 60 * 6 && g.phase == Game.Phase.DRIVE; i++) g.update(DT);
        check(g.phase == Game.Phase.RUN && g.truckLost && g.x > Game.GARAGE_X, "police: the pickup is taken away, they go on foot");
        Run r = run(g, true);
        check(g.classicCarUsed && r.drove, "police: with " + Game.FRUITS_FOR_CLASSIC_CAR + " more fruits the little green car comes and they drive again");
        check(r.finished, "police: still reaches the school (" + (int) r.seconds + " s more)");
    }

    static void pedroAndTheBoyGetUpToMischief() {
        Game g = started(Game.C_PEDRO);
        boolean shirts = false, neighbor = false;
        int frames = 0;
        for (int i = 0; i < 60 * 600 && g.mode == Game.Mode.PLAY; i++) {
            if (g.phase == Game.Phase.DRIVE) steer(g);
            else if (shouldJump(g)) g.onDown(150, 100);
            else g.onUp();
            g.update(DT);
            frames++;
            if (g.pranks.shirtTime > 0) shirts = true;
            if (g.pranks.neighborTime > 0) neighbor = true;
        }
        check(g.arrived, "Pedro: the cousins reach the school (" + frames / 60 + " s)");
        check(g.pranks.count >= 2 && g.pranks.count <= 12,
                "Pedro: a few staged pranks and the pigeons (pranks=" + g.pranks.count + " car=" + g.cameByTruck + ")");
        check(neighbor, "Pedro: a prank scene appears (PranksTest has the details)");
        check(shirts, "Pedro: the shirt helicopter happens");
        check(g.pranks.trikeRidden, "Pedro: they ride the tricycle together");
        Game w = started(Game.C_PEDRO);
        for (int i = 0; i < 60 * 30 && w.pranks.target == null; i++) w.update(DT);
        check(w.pranks.target != null && w.runSpeed() >= 0, "Pedro: they stop in front of a prank and wait");
        float wx = w.x;
        for (int i = 0; i < 60; i++) w.update(DT);
        check(w.x == wx && w.pranks.target != null, "Pedro: they wait for the tap");
        int before = w.pranks.count;
        w.onDown(150, 100);
        check(w.pranks.count == before && w.pranks.phase != Pranks.Phase.SETUP, "Pedro: a tap starts the prank");
    }

    static void theThreeCousinsMakeTwiceTheMess() {
        int[] mess = new int[2];
        boolean biaTalks = false;
        int puddleBumps = 0;
        for (int k = 0; k < 2; k++) {
            Game g = started(k == 0 ? Game.C_PEDRO : Game.C_TRIO);
            for (int i = 0; i < 60 * 600 && g.mode == Game.Mode.PLAY; i++) { // a child who never taps walks into every puddle
                int before = g.bumpKind;
                g.update(DT);
                Speech.Line l = g.currentLine();
                if (k == 1 && l != null && l.who == 2) biaTalks = true;
                if (k == 1 && g.bumpTime > 0 && g.bumpKind == Game.PUDDLE && before != Game.PUDDLE) puddleBumps++;
            }
            check(g.arrived, (k == 0 ? "Pedro" : "the trio") + ": an idle child still reaches the school");
            mess[k] = g.pranks.count;
        }
        check(mess[1] >= 1 && mess[0] >= 1, "idle children still see staged pranks, skipped or not (" + mess[1] + " vs " + mess[0] + ")");
        check(puddleBumps == 0, "the trio jumps into the puddles on purpose instead of slipping");
        check(biaTalks, "Beatriz has her own speech bubble in the trio");
        check(Companions.get(Game.C_TRIO).label.equals("OS 3") && Companions.get(Game.C_BIA).name.equals("BIA"), "the picker has BIA and OS 3");
    }

    static void holdingBackWalksBack() {
        Game g = started(Game.C_PAPAI);
        for (int i = 0; i < 60 * 6; i++) g.update(DT);
        float x0 = g.x;
        float[] b = g.backRect();
        g.onDown(b[0] + b[2] / 2, b[1] + b[3] / 2);
        for (int i = 0; i < 60; i++) g.update(DT);
        check(g.x < x0 - 30 && g.walkingBack, "holding the back arrow walks back (" + (int) (x0 - g.x) + " px)");
        check(g.grounded, "pressing the back arrow does not jump");
        for (int i = 0; i < 60 * 20; i++) g.update(DT);
        check(g.x >= g.backLimit() - 0.01f, "they never walk back behind the house");
        g.onUp();
        float x1 = g.x;
        for (int i = 0; i < 60; i++) g.update(DT);
        check(g.x > x1 + 40 && !g.walkingBack, "letting go, they run forward again");
        check(b[0] >= 0 && b[1] + b[3] <= Game.H, "the back arrow fits the screen");
    }

    static void grandmaGetsScaredAndGrandpaHurtsHisBack() {
        Game g = started(Game.C_VOVO_A);
        boolean scared = false;
        for (int i = 0; i < 60 * 60 && !scared; i++) {
            if (shouldJump(g)) g.onDown(150, 100);
            else g.onUp();
            g.update(DT);
            if (g.fearTime > 0) scared = true;
        }
        check(scared, "grandma: a spring or a boost scares her");
        Game v = started(Game.C_VOVO);
        boolean back = false;
        for (int i = 0; i < 60 * 60 && !back; i++) { // no taps: a bump comes
            v.update(DT);
            if (v.backTime > 0) back = true;
        }
        check(back, "grandpa: a bump hurts his back (AI, MINHAS COSTAS!)");
    }

    static void stompBouncesAndGivesCoins() {
        Game g = started();
        Thing z = null;
        for (Thing t : g.things) if (t.kind == Game.ZOMBIE && z == null) z = t;
        g.introTime = Game.INTRO_TIME;
        z.active = true;
        z.vx = 0;
        g.x = z.x - 2;
        g.feetY = Game.GROUND - 40;
        g.grounded = false;
        g.vy = 150;
        int before = g.coins;
        for (int i = 0; i < 30 && z.state != Game.POOFED; i++) g.update(DT);
        check(z.state == Game.POOFED, "landing on the zombie makes it puff into stars");
        check(g.vy < 0 && g.coins > before, "the stomp bounces the pair up and gives coins (" + (g.coins - before) + ")");
        check(g.bumpTime <= 0, "a stomp is not a bump");
    }

    static void springLaunchesHigh() {
        Game g = started();
        Thing s = null;
        for (Thing t : g.things) if (t.kind == Game.SPRING && s == null) s = t;
        g.introTime = Game.INTRO_TIME;
        g.x = s.x - 30;
        float top = Game.GROUND;
        for (int i = 0; i < 120; i++) {
            g.update(DT);
            top = Math.min(top, g.feetY);
        }
        check(Game.GROUND - top > 90, "the spring launches the pair high (" + (int) (Game.GROUND - top) + " px)");
    }

    static void thiefStealsWhenNotDodged() {
        Game g = started();
        Thing thief = null;
        for (Thing t : g.things) if (t.kind == Game.THIEF) thief = t;
        for (Thing t : g.things) if (t != thief && t.kind != Game.COIN) t.gone = true;
        g.x = thief.x - 300;
        g.introTime = Game.INTRO_TIME;
        g.coins = 9;
        for (int i = 0; i < 60 * 10 && thief.state != Game.T_GOT_COINS; i++) g.update(DT);
        check(thief.state == Game.T_GOT_COINS, "the raccoon grabs coins when the pair does not jump");
        check(g.stolen == 5, "it takes only 5 coins");
        float before = thief.x;
        for (int i = 0; i < 30; i++) g.update(DT);
        check(thief.x < before, "then it runs away");
    }

    static void bumpScattersCoinsThatComeBack() {
        Game g = started();
        Thing box = null;
        for (Thing t : g.things) if (t.kind == Game.BOX && box == null) box = t;
        for (Thing t : g.things) if (t.kind == Game.COIN) t.gone = true;
        g.introTime = Game.INTRO_TIME;
        g.x = box.x - 30;
        g.coins = 10;
        for (int i = 0; i < 60 && g.bumpTime <= 0; i++) g.update(DT);
        check(g.bumpTime > 0, "walking into a crate bumps the pair");
        check(g.coins == 7, "a bump costs at most 3 coins (" + g.coins + ")");
        for (int i = 0; i < 60 * 3; i++) g.update(DT);
        check(g.coins > 7, "the scattered coins can be caught again (" + g.coins + ")");
        check(g.x > box.x + box.w, "after a short pause the run goes on past the crate");
    }

    static void replayButtonRestarts() {
        Game g = started();
        run(g, true);
        int run = g.chapter.indexOf(NodeKind.RUN);
        check(g.mode == Game.Mode.MAP && g.map.flagged(run) && g.map.flagNode == run, "after the school the map shows, the flag goes up on the run");
        int coins = g.coins;
        check(MapBot.enter(g, run) && g.mode == Game.Mode.MAP, "a finished run can be played again from the map");
        for (int i = 0; i < 60 && g.mode != Game.Mode.PLAY; i++) g.update(DT);
        check(g.mode == Game.Mode.PLAY && g.phase == Game.Phase.RUN && g.fruits == 0 && g.x == Game.START_X && !g.truckUnlocked
                && g.coins == coins, "the replay starts from the house, the coins stay");
        g.mode = Game.Mode.END;
        float[] b = g.buttonRect();
        g.endPanelTime = 0;
        g.onDown(b[0] + b[2] / 2, b[1] + b[3] / 2);
        check(g.mode == Game.Mode.END, "the phase complete button ignores taps in the first second (celebration)");
        g.endPanelTime = 2;
        g.onDown(10, 10);
        check(g.mode == Game.Mode.END, "a tap outside the button does nothing");
        g.onDown(b[0] + b[2] / 2, b[1] + b[3] / 2);
        check(g.mode == Game.Mode.MAP && g.chapterNo == 2 && g.map.chapter == 2 && g.map.next() == 0, "PRÓXIMA FASE opens the next map");
    }

    static void layoutFitsEveryScreenWidth() {
        for (int w : new int[]{240, 270, 320, 360, 400, 420}) {
            Game g = new Game();
            g.viewW = w;
            float[] m = g.muteRect();
            float[] tb = g.buttonRect();
            g.mode = Game.Mode.END;
            float[] eb = g.buttonRect();
            boolean ok = m[0] >= 0 && m[0] + m[2] <= w && tb[0] >= 0 && tb[0] + tb[2] <= w && eb[0] >= 0 && eb[0] + eb[2] <= w
                    && eb[1] + eb[3] <= Game.H && tb[1] + tb[3] <= Game.H;
            check(ok, "buttons fit a " + w + "x180 screen");
        }
    }

    // ------------------------------------------------------------------ helpers

    static final class Run {
        boolean finished, crossedOnRed, drove, flew;
        int bumps, vehicleHits, minCoins = Integer.MAX_VALUE;
        float seconds, runSeconds, driveSeconds;
        final float[] courseSeconds = new float[4];
    }

    static Game started() {
        return started(Game.C_PAPAI);
    }

    /** A walk without the skate pickup: the other tests count their own pranks and props (SkateRideTest has the ride). */
    static Game started(int who) {
        return started(who, false);
    }

    /** The picker, the map, then the run node played as one continuous run from the house to the school. */
    static Game started(int who, boolean skate) {
        Game g = new Game();
        g.bonuses.on = false; // the journey tests skip the bonus screens (they have their own tests)
        g.strict = true; // and nothing may start out of nowhere
        g.onDown(100, 100);
        for (int i = 0; i < 30; i++) g.update(DT);
        float[] r = g.pickRect(who);
        g.stagesOn = false; // and the special stages (StageJourneyTest plays them)
        g.varyTracks = false; // the same roads every time
        g.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
        g.playWholeRun();
        if (!skate) g.skate.clear(); // no pickup
        return g;
    }

    /** Plays until the end screen. smart=true plays like a child who got it. */
    static Run run(Game g, boolean smart) {
        Run r = new Run();
        boolean wasBumped = false;
        Drive last = null;
        for (int i = 0; i < 60 * 600 && g.mode == Game.Mode.PLAY; i++) {
            if (g.phase == Game.Phase.DRIVE) {
                if (g.drive != last) {
                    if (last != null) r.vehicleHits += last.hits;
                    last = g.drive;
                }
                r.drove = true;
                if (g.drive.kind == Drive.PLANE) r.flew = true;
                r.driveSeconds += DT;
                r.courseSeconds[g.drive.kind] += DT;
                if (smart) steer(g);
            } else {
                if (g.phase == Game.Phase.RUN) r.runSeconds += DT;
                if (smart && shouldJump(g)) g.onDown(150, 100);
                else g.onUp();
            }
            g.update(DT);
            r.seconds += DT;
            if (g.phase == Game.Phase.RUN && g.x > Game.CURB_X && g.x < Game.ROAD_END && !g.lightIsGreen()) r.crossedOnRed = true;
            boolean bumped = g.bumpTime > 0;
            if (bumped && !wasBumped) r.bumps++;
            wasBumped = bumped;
            r.minCoins = Math.min(r.minCoins, g.coins);
        }
        if (last != null) r.vehicleHits += last.hits;
        r.finished = g.arrived;
        return r;
    }

    static boolean shouldJump(Game g) {
        if (!g.grounded || g.introTime < Game.INTRO_TIME || g.cross == Game.Cross.WAIT || g.cross == Game.Cross.PRESSED) return false;
        float right = g.x + 13;
        for (Thing t : g.things) {
            if (t.gone || t.hit || !t.active) continue;
            if (t.kind == Game.COIN || t.kind == Game.FRUIT || t.kind == Game.LOOSE || t.kind == Game.SPRING || t.kind == Game.BOOST) continue;
            if (t.state == Game.POOFED) continue;
            if (t.kind == Game.THIEF && t.state != Game.T_RUN && t.state != Game.T_PEEK) continue;
            float gap = Game.hitbox(t)[0] - right;
            if (t.kind == Game.TRASH || t.kind == Game.DOORBELL || t.kind == Game.TRIKE) continue;
            float closing = Math.max(g.runSpeed(), Game.AIR_RUN) - t.vx;
            if (gap > 0 && gap / closing < 0.2f) return true;
        }
        return false;
    }

    static boolean isObstacle(int kind) {
        return Drive.solid(kind);
    }

    /** Looks a few segments ahead and moves to a lane without an obstacle; with a free road, goes for the tickets. */
    static void steer(Game g) {
        Drive d = g.drive;
        if (d == null) return; // the caption between the drive and a stage
        if (Math.abs(d.playerX - Drive.LANES[d.lane]) > 0.05f) return;
        int here = d.segIndex(d.z + Drive.PLAYER_Z);
        boolean[] blocked = new boolean[3];
        int ticketLane = -1;
        for (int s = here; s < Math.min(d.segs.size(), here + 22); s++) {
            for (Drive.Item it : d.segs.get(s).items) {
                if (it.gone) continue;
                if ((it.kind == Drive.I_TICKET || it.kind == Drive.I_MOTO) && ticketLane < 0 && s < here + 16) {
                    for (int l = 0; l < 3; l++) if (Math.abs(Drive.LANES[l] - it.offset) < 0.1f) ticketLane = l;
                }
                if (!isObstacle(it.kind)) continue;
                if (it.kind == Drive.I_BIRD || it.kind == Drive.I_BARREL) { // it swings over its lane and beyond
                    float lo = Math.min(it.base, it.base + it.swing), hi = Math.max(it.base, it.base + it.swing);
                    for (int l = 0; l < 3; l++) if (Drive.LANES[l] > lo - 0.28f && Drive.LANES[l] < hi + 0.28f) blocked[l] = true;
                    continue;
                }
                for (int l = 0; l < 3; l++) if (Math.abs(Drive.LANES[l] - it.offset) < 0.1f) blocked[l] = true;
            }
        }
        for (Drive.Traffic t : d.traffic) {
            float dz = t.z - (d.z + Drive.PLAYER_Z);
            if (dz > -150 && dz < 22 * Drive.SEG) for (int l = 0; l < 3; l++) if (Math.abs(Drive.LANES[l] - t.offset) < 0.1f) blocked[l] = true;
        }
        if (!blocked[d.lane]) {
            if (ticketLane >= 0 && ticketLane != d.lane) {
                int dir = ticketLane > d.lane ? 1 : -1;
                if (!blocked[d.lane + dir]) d.tap(dir);
            }
            return;
        }
        for (int dist = 1; dist <= 2; dist++) {
            for (int dir : new int[]{-1, 1}) {
                int l = d.lane + dir * dist;
                if (l >= 0 && l < 3 && !blocked[l]) {
                    d.tap(dir);
                    return;
                }
            }
        }
    }

    static void check(boolean ok, String what) {
        report.add((ok ? "PASS " : "FAIL ") + what);
        if (!ok) failures++;
    }
}
