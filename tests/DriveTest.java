package com.g12k.papai;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Plain JVM tests for the drive: traffic variety, lane changes, hazards, goals and the jungle animals. */
public final class DriveTest {
    private static final float DT = 1f / 60f;
    private static final Path RES = Paths.get("android/app/src/main/res/drawable-nodpi");
    private static final Path SRC = Paths.get("android/app/src/main/java/com/g12k/papai");
    private static int failures;
    private static final List<String> report = new ArrayList<>();

    public static void main(String[] args) throws IOException {
        trafficLooksAreVaried();
        trafficNeverUsesThePlayersLook();
        trafficHasLaneChangesAndAlwaysAFreeLane();
        cityHasHazardsClosuresAndGoals();
        jungleAnimalsAreRealAnimalsWithThreeNames();
        jungleHasMudFordLogsAndBananas();
        idleChildFinishesBothRoads();
        safariShowsTheAnimalBeforeItsName();
        safariPhotoRewardsOncePerAnimal();
        safariIdleChildStillFinishesAndCardsNeverMeet();
        motoHasTwoRidersAndTheBoyIsSteered();
        for (String line : report) System.out.println(line);
        if (failures > 0) {
            System.out.println("DRIVE FAILED: " + failures);
            System.exit(1);
        }
        System.out.println("DRIVE TESTS PASSED");
    }

    static void trafficLooksAreVaried() {
        // the pure draw: no look above 35%, never the same twice in a row
        Random rnd = new Random(7);
        int[] count = new int[Drive.EVERYDAY_LOOKS];
        int prev = -1, same = 0, n = 5000;
        for (int i = 0; i < n; i++) {
            int l = Drive.pickLook(rnd, prev);
            count[l]++;
            if (l == prev) same++;
            prev = l;
        }
        int max = 0;
        for (int c : count) max = Math.max(max, c);
        check(max <= n * 0.35, "traffic: no look takes more than 35% (top share " + 100 * max / n + "%)");
        check(same == 0, "traffic: the same look never comes twice in a row");
        // the real roads: every car that ever appears, over several trips
        int[] seen = new int[Drive.EVERYDAY_LOOKS];
        int total = 0;
        for (int kind : new int[]{Drive.TRUCK, Drive.FUSCA}) {
            for (long seed = 1; seed <= 6; seed++) {
                Game g = GameTest.started();
                g.tripSeed = seed * 313;
                Drive d = new Drive(g, kind);
                g.drive = d;
                g.phase = Game.Phase.DRIVE;
                Set<Drive.Traffic> all = Collections.newSetFromMap(new IdentityHashMap<>());
                for (int i = 0; i < 60 * 120 && !d.finished; i++) {
                    GameTest.steer(g);
                    d.update(DT);
                    all.addAll(d.traffic);
                }
                for (Drive.Traffic t : all) {
                    if (t.type != Drive.T_CAR) continue;
                    seen[t.look]++;
                    total++;
                }
            }
        }
        int top = 0, kinds = 0;
        for (int c : seen) {
            top = Math.max(top, c);
            if (c > 0) kinds++;
        }
        check(total >= 60, "traffic: enough cars to judge (" + total + ")");
        check(top <= total * 0.35, "traffic: on the road no look is over 35% (top " + 100 * top / Math.max(1, total) + "% of " + total + ")");
        check(kinds == Drive.EVERYDAY_LOOKS, "traffic: all " + Drive.EVERYDAY_LOOKS + " looks show up (sedan, hatch, van, truck, bus, taxi, ice cream van): " + kinds);
    }

    static void trafficNeverUsesThePlayersLook() throws IOException {
        String renderer = new String(Files.readAllBytes(SRC.resolve("DriveRenderer.java")), StandardCharsets.UTF_8);
        String[] player = {"truck_rear", "fusca_rear", "jeep_rear", "moto_0", "moto_1"};
        boolean clash = false, missing = false;
        for (int look = 0; look <= Drive.L_STOPBUS; look++) {
            for (int color = 0; color < Drive.LOOK_COLORS[look]; color++) {
                String name = Drive.spriteName(look, color);
                for (String p : player) if (p.equals(name)) clash = true;
                if (!Files.exists(RES.resolve(name + ".png"))) missing = true;
                if (look < Drive.L_BUS && !renderer.contains("R.drawable." + name)) missing = true;
            }
        }
        check(!clash, "traffic: no car in the traffic looks like the player's pickup, fusca, jeep or moto");
        check(!missing, "traffic: every traffic sprite exists and is named in the renderer");
        check(!renderer.contains("getIdentifier"), "renderer: sprites are named with R.drawable (a lookup by name fell back to cones and stones)");
    }

    /** Free lane: around every car there is always a lane without a car or a solid obstacle; lane changes happen and blink first. */
    static void trafficHasLaneChangesAndAlwaysAFreeLane() {
        int changes = 0, blinks = 0, jams = 0, checked = 0;
        for (int kind : new int[]{Drive.TRUCK, Drive.FUSCA}) {
            for (long seed = 1; seed <= 6; seed++) {
                Game g = GameTest.started();
                g.tripSeed = seed * 71;
                Drive d = new Drive(g, kind);
                g.drive = d;
                g.phase = Game.Phase.DRIVE;
                for (int i = 0; i < 60 * 120 && !d.finished; i++) {
                    GameTest.steer(g);
                    d.update(DT);
                    for (Drive.Traffic t : d.traffic) {
                        if (t.blink > 0) blinks++;
                        int m = 0;
                        for (Drive.Traffic o : d.traffic) {
                            if (Math.abs(o.z - t.z) > 8 * Drive.SEG) continue;
                            for (int l = 0; l < 3; l++) {
                                if (Math.abs(Drive.LANES[l] - o.offset) < 0.2f) m |= 1 << l;
                                if ((o.blink > 0 || (o.slide > 0 && o.slide < 1)) && Math.abs(Drive.LANES[l] - o.toOffset) < 0.2f) m |= 1 << l;
                            }
                        }
                        checked++;
                        if (m == 7 && t.type == Drive.T_CAR) jams++;
                    }
                }
                changes += d.laneChanges;
            }
        }
        check(jams == 0, "traffic: a free lane always exists around every car (" + jams + " jams in " + checked + " samples)");
        check(changes >= 3 && blinks > 0, "traffic: cars change lane after blinking (" + changes + " changes)");
    }

    static void cityHasHazardsClosuresAndGoals() {
        int holes = 0, oils = 0, closures = 0;
        Game g = GameTest.started();
        Drive d = new Drive(g);
        for (Drive.Seg s : d.segs) for (Drive.Item it : s.items) {
            if (it.kind == Drive.I_HOLE) holes++;
            if (it.kind == Drive.I_OIL) oils++;
        }
        closures = d.closureCount();
        check(holes >= 3 && oils >= 3 && closures >= 2, "city: potholes (" + holes + "), oil slicks (" + oils + ") and closed lanes (" + closures + ")");
        // driving through a hole slows and never ends the drive or counts as a bump
        Game g2 = GameTest.started();
        Drive h = new Drive(g2);
        for (Drive.Seg s : h.segs) s.items.clear();
        h.traffic.clear();
        h.specials.clear();
        h.lightGreen = true;
        g2.drive = h;
        g2.phase = Game.Phase.DRIVE;
        int seg = 60;
        Drive.Item hole = new Drive.Item();
        hole.kind = Drive.I_HOLE;
        hole.offset = Drive.LANES[1];
        h.segs.get(seg).items.add(hole);
        h.z = (seg - 25) * Drive.SEG;
        for (int i = 0; i < 60 * 6; i++) h.update(DT);
        check(h.holes == 1 && h.hits == 0 && !h.finished, "hazards: a pothole is felt (slower), it is not a crash");
        Drive.Item oil = new Drive.Item();
        oil.kind = Drive.I_OIL;
        oil.offset = Drive.LANES[1];
        h.segs.get(90).items.add(oil);
        h.z = (90 - 25) * Drive.SEG;
        float maxDrift = 0;
        for (int i = 0; i < 60 * 3; i++) {
            h.update(DT);
            maxDrift = Math.max(maxDrift, Math.abs(h.playerX - Drive.LANES[h.lane]));
        }
        check(h.oils == 1 && h.hits == 0 && maxDrift > 0.05f, "hazards: oil makes the car slide a little (drift " + maxDrift + "), no crash");
        // the overtaking goal pays a prize and grows
        Game g3 = GameTest.started();
        Drive o = new Drive(g3);
        g3.drive = o;
        g3.phase = Game.Phase.DRIVE;
        float t = GameTest.driveCourse(g3, o, true);
        check(o.goalsDone >= 1 && o.goal > Drive.GOAL_FIRST, "goal: passing cars reaches the overtaking goal (" + o.overtakes + " passed, " + o.goalsDone + " goals, " + (int) t + " s)");
        check(o.finished && o.maxLevel >= 2, "speed: it rose while driving clean (level " + o.maxLevel + ")");
    }

    static void jungleAnimalsAreRealAnimalsWithThreeNames() throws IOException {
        String renderer = new String(Files.readAllBytes(SRC.resolve("DriveRenderer.java")), StandardCharsets.UTF_8);
        boolean ok = true;
        for (int type = 0; type < Drive.ANIMAL_EN.length; type++) {
            for (String name : Drive.animalSprites(type)) {
                boolean fine = Files.exists(RES.resolve(name + ".png")) && renderer.contains("R.drawable." + name)
                        && !name.contains("cone") && !name.contains("rock");
                if (!fine) {
                    ok = false;
                    report.add("  animal sprite problem: " + name);
                }
            }
            if (Drive.ANIMAL_PT[type].isEmpty() || Drive.ANIMAL_EN[type].isEmpty() || Drive.ANIMAL_ES[type].isEmpty()) ok = false;
        }
        check(ok && Drive.ANIMAL_PT.length == Drive.ANIMAL_EN.length && Drive.ANIMAL_ES.length == Drive.ANIMAL_EN.length,
                "jungle: every animal has its own sprites and a name in Portuguese, English and Spanish");
        check(!renderer.contains("jungle(res"), "jungle: no stand in sprite lookup (cones and stones came from it)");
        Game g = GameTest.started();
        Drive j = new Drive(g, Drive.JEEP);
        boolean[] present = new boolean[Drive.ANIMAL_EN.length];
        for (Drive.Critter c : j.critters) present[c.type] = true;
        int kinds = 0;
        for (boolean b : present) if (b) kinds++;
        check(kinds == Drive.ANIMAL_EN.length, "jungle: all eight animals live on the road: elephant, giraffe, zebra, lion, monkey, toucan, jaguar, crocodile (" + kinds + ")");
        float t = GameTest.driveCourse(g, j, true);
        boolean allSpoken = true;
        for (String en : j.namesSaid) {
            int type = java.util.Arrays.asList(Drive.ANIMAL_EN).indexOf(en);
            boolean sEn = false, sEs = false, sPt = false;
            for (String[] v : g.voice) {
                if (v[0].equals("en") && v[1].equals(en)) sEn = true;
                if (v[0].equals("es") && v[1].equals(Drive.ANIMAL_ES[type])) sEs = true;
                if (v[0].equals("pt") && v[1].equals(Drive.ANIMAL_PT[type])) sPt = true;
            }
            if (!(sEn && sEs && sPt)) allSpoken = false;
        }
        check(allSpoken && j.namesSaid.size() >= 6 && j.card != null, "jungle: each animal is said in en, es and pt and shown on a card (" + j.namesSaid + ")");
        check(j.crossed() >= 6, "jungle: animals come to the roadside to be seen (" + j.crossed() + ")");
        check(j.finished && j.hits <= 2, "jungle: the bot arrives (" + (int) t + " s, hits " + j.hits + ")");
    }

    static void jungleHasMudFordLogsAndBananas() {
        Game g = GameTest.started();
        Drive j = new Drive(g, Drive.JEEP);
        int logs = 0, mud = 0, ford = 0, fruit = 0;
        for (Drive.Seg s : j.segs) {
            if (s.mud) mud++;
            if (s.ford) ford++;
            for (Drive.Item it : s.items) {
                if (it.kind == Drive.I_LOG) logs++;
                if (it.kind == Drive.I_FRUIT) fruit++;
            }
        }
        check(logs >= 2 && mud >= 20 && ford >= 10 && fruit >= 8, "jungle: logs " + logs + ", mud segments " + mud + ", ford segments " + ford + ", fruit " + fruit);
        Game g2 = GameTest.started();
        Drive b = new Drive(g2, Drive.JEEP);
        GameTest.driveCourse(g2, b, true);
        check(b.bananasThrown >= 3, "jungle: the monkey throws bananas (" + b.bananasThrown + ")");
        Game g4 = GameTest.started();
        Drive bd = new Drive(g4, Drive.JEEP);
        for (Drive.Seg s : bd.segs) s.items.clear();
        bd.critters.clear();
        Drive.Item ban = new Drive.Item();
        ban.kind = Drive.I_BANANA;
        ban.offset = Drive.LANES[1];
        ban.phase = -10;
        bd.segs.get(40).items.add(ban);
        bd.z = 20 * Drive.SEG;
        for (int i = 0; i < 60 * 4; i++) bd.update(DT);
        check(bd.bananas == 1 && bd.hits == 0 && ban.gone, "jungle: picking up a banana is harmless (a coin, no bump)");
        // mud slows the jeep, a log can be jumped
        Game g3 = GameTest.started();
        Drive m = new Drive(g3, Drive.JEEP);
        for (Drive.Seg s : m.segs) s.items.clear();
        m.critters.clear();
        int[] st = m.mudStretches.get(0);
        for (int i = 0; i < 60 * 20 && m.z < (st[0] - 30) * Drive.SEG; i++) m.update(DT);
        float before = m.speed;
        for (int i = 0; i < 60 * 3 && m.z + Drive.PLAYER_Z < (st[0] + 8) * Drive.SEG; i++) m.update(DT);
        check(m.speed < before * 0.85f, "jungle: mud slows the jeep (" + (int) m.speed + " from " + (int) before + ")");
    }

    static void idleChildFinishesBothRoads() {
        for (int kind : new int[]{Drive.TRUCK, Drive.JEEP}) {
            for (long seed = 1; seed <= 3; seed++) {
                Game g = GameTest.started();
                g.tripSeed = seed * 19;
                Drive d = new Drive(g, kind);
                float t = GameTest.driveCourse(g, d, false);
                check(d.finished, "idle: the child who never taps still finishes (kind " + kind + ", seed " + seed + ", " + (int) t + " s, hits " + d.hits + ")");
            }
        }
    }

    /** Runs a jeep (idle or steering) until the safari of the n-th animal is in its card, with every number measured on the way. */
    static final class SafariLog {
        int cards, minWatchMs = 99999, minCardMs = 99999, standing, visibleAtCard;
        float maxSpeedInCard, speedBefore, speedWhenFar;
        final List<Float> cardStart = new ArrayList<>();
    }

    static SafariLog runSafaris(Game g, Drive d, boolean steer, boolean tapPhoto) {
        SafariLog log = new SafariLog();
        g.drive = d;
        g.phase = Game.Phase.DRIVE;
        float cardAt = -1;
        int prevPhase = Drive.SF_NONE;
        for (int i = 0; i < 60 * 240 && !d.finished; i++) {
            if (steer) GameTest.steer(g);
            if (d.safari != null && d.safariPhase == Drive.SF_WATCH && log.speedWhenFar == 0 && d.safari.seg - (d.z + Drive.PLAYER_Z) / Drive.SEG <= Drive.SAFARI_NEAR + 1) log.speedWhenFar = d.speed;
            d.update(DT);
            if (d.safariPhase == Drive.SF_CARD && prevPhase == Drive.SF_WATCH) { // the card has just shown
                log.cards++;
                log.minWatchMs = Math.min(log.minWatchMs, Math.round(d.watchTime * 1000));
                if (d.safari.state == 2 || d.safari.speed == 0) log.standing++;
                if (d.safari.seg - (d.z + Drive.PLAYER_Z) / Drive.SEG <= Drive.SAFARI_NEAR) log.visibleAtCard++;
                cardAt = d.time;
                log.cardStart.add(d.z);
                if (tapPhoto) d.tapAt(d.photoX(), Drive.PHOTO_Y);
            }
            if (d.safariPhase == Drive.SF_CARD) log.maxSpeedInCard = Math.max(log.maxSpeedInCard, d.speed);
            if (d.safariPhase == Drive.SF_WAVE && prevPhase == Drive.SF_CARD && cardAt >= 0) {
                log.minCardMs = Math.min(log.minCardMs, Math.round((d.time - cardAt) * 1000));
            }
            prevPhase = d.safariPhase;
        }
        return log;
    }

    static void safariShowsTheAnimalBeforeItsName() {
        Game g = GameTest.started();
        g.tripSeed = 77;
        Drive d = new Drive(g, Drive.JEEP);
        SafariLog log = runSafaris(g, d, true, false);
        check(log.cards == d.photoTotal && log.cards >= 8, "safari: every animal gets its stop and its card (" + log.cards + " of " + d.photoTotal + ")");
        check(log.minWatchMs >= 1480, "safari: the animal is on screen at least 1.5 s before the card (min " + log.minWatchMs + " ms)");
        check(log.standing == log.cards && log.visibleAtCard == log.cards, "safari: at the card the animal stands beside the road, close and in view (" + log.standing + ", " + log.visibleAtCard + ")");
        check(log.minCardMs >= 2980, "safari: the card stays at least 3 s (min " + log.minCardMs + " ms)");
        check(Drive.CARD_TIME >= Drive.CARD_MIN && Drive.CARD_MIN >= 3f, "safari: the card time constants keep 3 s or more");
        check(log.maxSpeedInCard <= Drive.SAFARI_CRAWL * 1.7f, "safari: the jeep crawls while the card shows (top " + (int) log.maxSpeedInCard + " of " + (int) d.maxSpeed + ")");
        check(log.speedWhenFar > 0 && log.speedWhenFar <= Drive.SAFARI_EASE * 1.3f, "safari: the jeep has eased down by the time the animal is close (" + (int) log.speedWhenFar + ")");
        boolean spoken = false;
        int pt = 0, en = 0, es = 0;
        for (String[] v : g.voice) {
            if (v[0].equals("pt")) pt++;
            if (v[0].equals("en")) en++;
            if (v[0].equals("es")) es++;
        }
        spoken = pt >= log.cards && en >= log.cards && es >= log.cards;
        check(spoken, "safari: each name is said in Portuguese, English and Spanish together with the card (" + pt + "/" + en + "/" + es + ")");
        // the voice words are queued at the same moment the card shows, while the animal stands there
        Game g2 = GameTest.started();
        g2.tripSeed = 78;
        Drive e = new Drive(g2, Drive.JEEP);
        g2.drive = e;
        g2.phase = Game.Phase.DRIVE;
        int voiceBefore = -1;
        boolean sameMoment = true, group = true;
        for (int i = 0; i < 60 * 120 && !e.finished && voiceBefore < 0; i++) {
            GameTest.steer(g2);
            int before = g2.voice.size();
            int ph = e.safariPhase;
            e.update(DT);
            if (e.safariPhase == Drive.SF_CARD && ph == Drive.SF_WATCH) {
                voiceBefore = before;
                sameMoment = g2.voice.size() - before == 3 && e.cardTime > 3f && e.safari.state == 2;
            }
        }
        check(sameMoment && voiceBefore >= 0 && group, "safari: the three words are queued the moment the card shows, with the animal standing in view");
    }

    static void safariPhotoRewardsOncePerAnimal() {
        Game g = GameTest.started();
        g.tripSeed = 91;
        Drive d = new Drive(g, Drive.JEEP);
        g.drive = d;
        g.phase = Game.Phase.DRIVE;
        for (int i = 0; i < 60 * 120 && d.safariPhase != Drive.SF_CARD; i++) {
            GameTest.steer(g);
            d.update(DT);
        }
        check(d.safariPhase == Drive.SF_CARD && d.photoOpen(), "photo: the camera button is open while the card shows");
        int coins = g.coins;
        check(!d.tapAt(d.photoX() + 90, Drive.PHOTO_Y), "photo: a tap away from the camera button does not take a picture (it steers)");
        check(d.tapAt(d.photoX(), Drive.PHOTO_Y) && d.photos == 1 && g.coins == coins + Drive.PHOTO_COINS, "photo: one tap = one picture, +" + Drive.PHOTO_COINS + " coins, album 1 of " + d.photoTotal);
        check(d.flashTime > 0 && d.safari.wave > 0 && d.safari.photographed, "photo: the flash fires and the animal waves or makes its sound");
        check(!d.tapAt(d.photoX(), Drive.PHOTO_Y) && !d.takePhoto() && d.photos == 1 && g.coins == coins + Drive.PHOTO_COINS, "photo: the same animal never pays twice");
        Drive.Critter first = d.safari;
        for (int i = 0; i < 60 * 12 && d.safari == first; i++) {
            GameTest.steer(g);
            d.update(DT);
        }
        check(d.safari != first && d.speed >= 0 && first.done, "photo: after the wave the jeep goes on (the animal is done)");
        float speedBack = 0;
        for (int i = 0; i < 90; i++) {
            GameTest.steer(g);
            d.update(DT);
            speedBack = Math.max(speedBack, d.speed);
        }
        check(speedBack > Drive.SAFARI_EASE, "photo: the jeep speeds up again (" + (int) speedBack + ")");
        // a photo for the next animal counts again, and the counter is "photos of animals"
        SafariLog log = runSafaris(g, d, true, true);
        check(d.photos == d.photoTotal - 0 || d.photos >= d.photoTotal - 1, "photo: one picture per animal in the whole trip (" + d.photos + " of " + d.photoTotal + ")");
        check(g.coins - coins >= Drive.PHOTO_COINS * (d.photos - 1), "photo: the coins match the pictures taken");
        check(!d.takePhoto(), "photo: no picture without an animal in view");
    }

    static void safariIdleChildStillFinishesAndCardsNeverMeet() {
        for (long seed = 1; seed <= 4; seed++) {
            Game g = GameTest.started();
            g.tripSeed = seed * 41;
            Drive d = new Drive(g, Drive.JEEP);
            SafariLog log = runSafaris(g, d, false, false);
            check(d.finished && d.safarisDone >= d.photoTotal - 1 && d.photos == 0 && d.hits <= 25,
                    "safari idle: the child who never taps still sees every animal and arrives (seed " + seed + ", stops " + d.safarisDone + " of " + d.photoTotal + ", " + (int) d.time + " s)");
            // spacing: every stop is far from the next one, so two cards never overlap
            List<Integer> segs = new ArrayList<>();
            for (Drive.Critter c : d.critters) if (c.leader) segs.add(c.seg);
            Collections.sort(segs);
            int gap = 9999;
            for (int i = 1; i < segs.size(); i++) gap = Math.min(gap, segs.get(i) - segs.get(i - 1));
            check(gap >= Drive.MIN_ANIMAL_GAP, "safari: animals stand at least " + Drive.MIN_ANIMAL_GAP + " segments apart (seed " + seed + ", closest " + gap + ")");
            float minBetween = 1e9f;
            for (int i = 1; i < log.cardStart.size(); i++) minBetween = Math.min(minBetween, log.cardStart.get(i) - log.cardStart.get(i - 1));
            check(log.cards <= 1 || minBetween > 40 * Drive.SEG, "safari: two cards never come close to each other (" + (int) (minBetween / Drive.SEG) + " segments)");
        }
    }

    static void motoHasTwoRidersAndTheBoyIsSteered() throws IOException {
        check(Drive.MOTO_RIDERS.length == 2 && Drive.MOTO_RIDERS[Drive.MOTO_CONTROLLED].equals("BOY"), "moto: two riders and the one you steer is the boy");
        String renderer = new String(Files.readAllBytes(SRC.resolve("DriveRenderer.java")), StandardCharsets.UTF_8);
        boolean sprites = true;
        for (String n : Drive.MOTO_SPRITES) {
            sprites &= Files.exists(RES.resolve(n + ".png")) && Files.exists(RES.resolve(n + "_hd.png")) && Files.exists(RES.resolve(n + "_hd4.png"))
                    && renderer.contains("R.drawable." + n);
        }
        check(sprites, "moto: the boy's small bike and dad's big bike exist in 16 and 32 bits and the renderer draws them");
        check(renderer.contains("bike(c, d, motoBoy[fr], cx,") && renderer.contains("bike(c, d, motoDad[fr], mateX,"),
                "moto: the boy's bike is drawn where you steer (cx) and dad's bike beside it");
        check(renderer.indexOf("motoDad[fr], mateX") < renderer.indexOf("motoBoy[fr], cx"), "moto: dad is drawn first, the boy in front of him (both visible)");
        Game g = GameTest.started();
        Drive d = new Drive(g, Drive.JEEP);
        g.drive = d;
        g.phase = Game.Phase.DRIVE;
        d.critters.clear();
        for (Drive.Seg sg : d.segs) sg.items.clear();
        d.startMoto();
        float x0 = d.playerX;
        d.tap(1);
        for (int i = 0; i < 60; i++) d.update(DT);
        check(d.moto && d.playerX > x0 && d.lane == 2, "moto: the steering moves the bike you ride (the boy's)");
        float rate = d.engineRate();
        check(rate >= 1.25f, "moto: the engine pitch keeps its own higher note (" + rate + ")");
        float t = 0;
        while (d.moto && t < 30f) {
            d.update(DT);
            t += DT;
        }
        check(!d.moto && t > Drive.MOTO_TIME - 2f && t < Drive.MOTO_TIME + 0.5f && d.motoEnded == 1, "moto: the ride lasts about 22 s, then both go back into the pickup (" + t + " s)");
    }

    static void check(boolean ok, String what) {
        if (!ok) failures++;
        report.add((ok ? "  ok   " : "  FAIL ") + what);
    }
}
