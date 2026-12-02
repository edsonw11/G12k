package com.g12k.papai;

import com.g12k.papai.racing.MotoTricks;
import com.g12k.papai.racing.SwipeInput;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The vehicle part of the journey, in retro pseudo 3D: a list of short segments, each one bends (curve) and climbs (y)
 * a little. Tap left or right to change lane. Three courses use the same engine:
 * TRUCK: the city road with a red light; with enough tickets it stops at the airport, otherwise it goes to school.
 * PLANE: take off, fly over a river dodging mountains, birds and balloons, then land on the runway.
 * JEEP: a dirt road with sharp curves, steep hills, rocks and jumps, to the school.
 * No Android classes here.
 */
final class Drive {
    static final int TRUCK = 0, PLANE = 1, JEEP = 2, CLASSIC_CAR = 3;
    // how a course ends
    static final int R_NONE = 0, R_SCHOOL = 1, R_AIRPORT = 2, R_LANDED = 3, R_CAUGHT = 4;
    // the police: hit things too often in the city and a police car comes after you
    static final int HITS_FOR_POLICE = 3;
    static final float POLICE_WINDOW = 14f;
    static final int P_NONE = 0, P_CHASE = 1, P_STOPPED = 2;

    static final float SEG = 200f;
    static final float ROAD_W = 1200f;
    static final float CAM_H = 1000f;
    static final float CAM_DEPTH = 0.84f;
    static final float PLAYER_Z = CAM_H * CAM_DEPTH;
    static final int DRAW = 110;
    static final float MAX_SPEED = 5200f;
    static final float BOOST_SPEED = 7600f;
    static final float ACCEL = 2600f;
    static final float[] LANES = {-0.62f, 0f, 0.62f};
    static final float PICK = 0.34f; // how close (in road widths) catches a coin, a fruit or a ticket: generous
    static final float HIT = 0.26f;  // how close bumps into an obstacle: forgiving
    static final float CRUISE = 1000f; // plane altitude
    static final float PLANE_CAM = 500f; // the camera flies this much above the plane

    // item kinds: things in the lanes, then scenery beside the road
    static final int I_COIN = 0, I_FRUIT = 1, I_CONE = 2, I_RAMP = 3, I_BOOST = 4, I_TICKET = 5, I_ROCK = 6,
            I_MOUNTAIN = 7, I_BIRD = 8, I_BALLOON = 9,
            I_TREE = 10, I_HOUSE = 11, I_BUILDING = 12, I_LAMP = 13, I_LIGHT = 14, I_SCHOOL = 15, I_AIRPORT = 16,
            I_CLOUD = 17, I_PEAK = 18, I_BUSH = 19, I_SIGN = 20, I_PUDDLE = 21,
            // the jungle (jeep only): scenery, an animal, a glowing mushroom of the cave
            I_PALM = 22, I_VINE = 23, I_FALL = 24, I_ANIMAL = 25, I_MUSH = 26,
            // the city extras: road works (a barrier), a rolling barrel, the flagman, the MOTO pickup, boats, a bus stop
            I_WORKS = 27, I_BARREL = 28, I_FLAG = 29, I_MOTO = 30, I_BOAT = 31, I_BUSSTOP = 32,
            // road hazards that only slow you down (a pothole, an oil slick), the jungle log to jump, a banana thrown by a monkey
            I_HOLE = 33, I_OIL = 34, I_LOG = 35, I_BANANA = 36;

    // structures along the road: an open gallery (tunnel with arches), things to pass under, a river bridge to cross
    static final int S_NONE = 0, S_GALLERY = 1, S_HIGHWAY = 2, S_RAIL = 3, S_FOOT = 4, S_RIVER = 5;
    /** Catalog keys of the banners, by structure type (index 0 is none). */
    static final String[] STRUCT_BANNER = {"", "stage.drive.struct_gallery", "stage.drive.struct_viaduct", "stage.drive.struct_train", "stage.drive.struct_footbridge", "stage.drive.struct_bridge"};

    // the motorbike: a glowing MOTO pickup swaps the car for a fast bike for a while
    static final float MOTO_TIME = 22f;
    static final float MOTO_SPEED = 1.42f;
    static final int MOTO_PICKUPS = 2;
    static final int MOTO_TRAIL_COINS = 6;

    // traffic kinds
    static final int T_CAR = 0, T_TRACTOR = 1, T_BUS = 2;

    // the look of a vehicle in the traffic: seven everyday ones (never the player's pickup), then the two specials
    static final int L_SEDAN = 0, L_HATCH = 1, L_VAN = 2, L_BOX = 3, L_BUS = 4, L_TAXI = 5, L_ICE = 6, L_TRACTOR = 7, L_STOPBUS = 8;
    static final int EVERYDAY_LOOKS = 7;
    static final int[] LOOK_WEIGHT = {20, 20, 15, 12, 13, 12, 8};
    static final int[] LOOK_COLORS = {3, 3, 2, 2, 1, 1, 1, 1, 1};
    static final float[] LOOK_WIDTH = {480, 440, 540, 620, 640, 480, 540, 560, 640};
    static final String[] LOOK_NAME = {"sedan", "hatch", "van", "box", "bus", "taxi", "ice", "tractor", "bus"};

    /** The sprite (drawable name) of a traffic look and color. */
    static String spriteName(int look, int color) {
        switch (look) {
            case L_BUS:
            case L_STOPBUS: return "bus_rear";
            case L_TRACTOR: return "tractor_rear";
            case L_TAXI: return "tr_taxi_0";
            case L_ICE: return "tr_ice_0";
            default: return "tr_" + LOOK_NAME[look] + "_" + (color % LOOK_COLORS[look]);
        }
    }

    /** A random everyday look, never the same as the one before it, so no look takes over the road. */
    static int pickLook(Random rnd, int previous) {
        int total = 0;
        for (int w : LOOK_WEIGHT) total += w;
        for (int tries = 0; tries < 20; tries++) {
            int r = rnd.nextInt(total), look = 0;
            while (r >= LOOK_WEIGHT[look]) r -= LOOK_WEIGHT[look++];
            if (look != previous) return look;
        }
        return (previous + 1) % EVERYDAY_LOOKS;
    }

    // the cars that may change lane are the nimble ones
    static boolean nimble(int look) {
        return look == L_SEDAN || look == L_HATCH || look == L_TAXI || look == L_VAN;
    }

    static final int JAM_SEGS = 16;                            // cars this close count when looking for a free lane
    static final float BLINK_TIME = 1.3f, CHANGE_TIME = 0.9f;  // the blinker warns, then the car slides over
    static final int CHANGE_FROM = 70, CHANGE_TO = 38;         // segments ahead of the player where a lane change may start
    static final int GOAL_FIRST = 6, GOAL_STEP = 6;            // the overtaking goal: cars to pass, and how much it grows

    // the wild animals of the jungle, with their names in English and Spanish (spoken and shown when they appear)
    static final int A_MONKEY = 0, A_TOUCAN = 1, A_ELEPHANT = 2, A_JAGUAR = 3, A_GIRAFFE = 4, A_ZEBRA = 5, A_CROC = 6, A_LION = 7;
    static final String[] ANIMAL_EN = {"MONKEY", "TOUCAN", "ELEPHANT", "JAGUAR", "GIRAFFE", "ZEBRA", "CROCODILE", "LION"};
    static final String[] ANIMAL_ES = {"MONO", "TUCÁN", "ELEFANTE", "JAGUAR", "JIRAFA", "CEBRA", "COCODRILO", "LEÓN"};
    static final String[] ANIMAL_PT = {"MACACO", "TUCANO", "ELEFANTE", "ONÇA", "GIRAFA", "ZEBRA", "CROCODILO", "LEÃO"};
    static final float CARD_TIME = 3.4f;     // the name card (Portuguese, English, Spanish) stays this long
    static final float CARD_MIN = 3f;        // and never less than this (the card is the lesson)

    // the safari: each animal is watched, named, photographed and only then the jeep goes on
    static final int SF_NONE = 0, SF_WATCH = 1, SF_CARD = 2, SF_WAVE = 3;
    static final int SAFARI_START = 32;          // segments ahead where the jeep starts to ease down (more when it is fast)
    static final int SAFARI_HOLD = 6;            // segments between the jeep and the animal when it waits
    static final int SAFARI_NEAR = 16;           // the animal is "close" from here: the crawl starts and the card may show
    static final float SAFARI_EASE = 1700f;      // speed while the animal is still far
    static final float SAFARI_CRAWL = 700f;      // speed once it is close
    static final float SAFARI_WATCH = 1.5f;      // seconds the animal is on screen before its name shows
    static final float SAFARI_PATIENCE = 7f;     // the card shows anyway after this many seconds (never stuck)
    static final float WAVE_TIME = 1.4f;         // the animal waves or makes its sound this long
    static final int PHOTO_COINS = 3;
    static final int MIN_ANIMAL_GAP = 70;        // segments between two animal stops: two cards never meet
    static final float PHOTO_R = 22f, PHOTO_HIT = 34f, PHOTO_Y = 140f; // the camera button (bottom left), tap area a bit bigger
    static final float VIEW_FACTOR = 0.72f;      // the walkers stop at this share of their start offset: beside the road, in full view

    // the motorbike has ONE rider: the boy pilots it (the companion only rides in the car and the jeep)
    static final String[] MOTO_RIDERS = {"BOY"};
    static final int MOTO_CONTROLLED = 0;
    // the two round buttons of the ride (screen units): JUMP and the wheelie boost (GAS), bottom right above the speedometer
    static final float MOTO_BTN_R = MotoButtonLayout.RADIUS, MOTO_BTN_HIT = 24f, MOTO_JUMP_Y = 112f, MOTO_GAS_Y = 120f;

    /** The sprites (drawable names) that draw an animal: real animals, never a stand in. */
    static String[] animalSprites(int type) {
        switch (type) {
            case A_MONKEY: return new String[]{"jt_monkey_0", "jt_monkey_1"};
            case A_TOUCAN: return new String[]{"jt_toucan_0", "jt_toucan_1"};
            case A_ELEPHANT: return new String[]{"jt_elephant_0", "jt_elephant_1"};
            case A_JAGUAR: return new String[]{"jt_jaguar"};
            case A_GIRAFFE: return new String[]{"jt_giraffe"};
            case A_ZEBRA: return new String[]{"jt_zebra"};
            case A_CROC: return new String[]{"jt_croc"};
            default: return new String[]{"jt_lion_0", "jt_lion_1"};
        }
    }

    /** The big walkers make the jeep wait while they cross. */
    static boolean yields(int type) {
        return type == A_ELEPHANT || type == A_GIRAFFE || type == A_LION;
    }
    static final int ANIMAL_TRIGGER = 75;   // segments ahead where an animal wakes up (the safari starts later)
    static final float BANANA_FALL = 0.5f;   // seconds a thrown banana needs to land

    // time of day and weather of a section of the road
    static final int E_MORNING = 0, E_NOON = 1, E_SUNSET = 2, E_NIGHT = 3, E_SNOW = 4, E_RAIN = 5, E_FOG = 6;
    static final int ENVS = 7;
    /** Catalog keys of the weather banners, by environment index. */
    static final String[] ENV_BANNER = {"stage.drive.env_morning", "stage.drive.env_noon", "stage.drive.env_sunset", "stage.drive.env_night", "stage.drive.env_snow", "stage.drive.env_rain", "stage.drive.env_fog"};
    /** Banner tones: 0 to 6 are the environments, the rest are fixed colors. */
    static final int T_DEFAULT = -1, T_GOOD = 7, T_WARN = 8, T_MORE = 9;
    static final int FADE_SEGS = 18;       // segments over which one section melts into the next
    static final int PROMPT_SEGS = 70;     // the light bulb button shows this far before a dark place
    static final float AUTO_LIGHTS = 2f;   // seconds before the lights turn on by themselves
    static final float BULB_Y = 46f, BULB_R = 22f, BULB_HIT = 30f; // the round button (screen units), tap area a bit bigger
    static final int MAX_LEVEL = 5;        // speed steps: +10% each, about +50% in total
    static final float STEP_TIME = 4.5f;     // seconds without bumping to climb one step

    static final class Section {
        int start, end, env;
    }

    static final class Zone { // a place where the lights are needed: a tunnel or a night section
        int start, end;
        boolean tunnel, prompted;
        boolean open; // an open gallery: it is not dark, so no lights are needed
    }

    /** Something built over or around the road: a gallery, an overpass, a rail bridge, a footbridge, the river bridge. */
    static final class Structure {
        int type, start, end;
        boolean announced, passed;
    }

    /** A slow tractor or a stopping bus that appears when the player gets near (never out of the blue: far ahead). */
    static final class Special {
        int type, seg, stopSeg, lane;
        boolean done;
    }

    static final class Item {
        int kind, variant, animal;
        boolean baby;
        float offset, height, base, phase;
        float lift;         // a coin of an arc above a ramp: how high it hangs (screen units); the bike must be up there
        float swing;        // swinging items (birds, barrels): how far they roam from the base lane, signed
        boolean gone;
    }

    static final class Seg {
        int index;
        float curve, y1, y2;
        boolean tunnel;
        int struct;         // Drive.S_* of the structure over this segment
        boolean mud, ford;  // jungle: a muddy stretch (slow) and a river ford (splashing, slow)
        final List<Item> items = new ArrayList<>();
        // filled by the renderer every frame
        float scale, sx, sy, sw, clip;
        boolean visible;
    }

    /** A friendly animal of the jungle: it crosses the road (speed > 0) or stays beside it (speed 0). Never hurts. */
    static final class Critter {
        Item it;
        int type, seg, state;       // state: 0 sleeping far ahead, 1 awake (crossing), 2 crossed
        float dir, speed, limit;    // crossing direction, road widths per second, where it stops on the far side
        boolean leader;             // the leader of a family is the one the safari stops for
        int group;                  // the family: leader and the ones with it
        float startX, viewX;        // where it came from and where it stands to be seen (road widths from the middle)
        boolean retreat;            // after the safari it trots back where it came from
        boolean photographed, done; // the photo was taken (once per animal), the safari of this animal is over
        float wave;                 // seconds left of waving or making its sound
    }

    static final class Traffic {
        float z, offset, speed;
        int color, type, look;
        boolean nimble, changed;              // may change lane (once), and did
        float blink, slide, toOffset, fromOffset; // the blinker time left, the slide progress (0..1), the lane it goes to
        float stopZ, wait, vz; // bus: where it stops, how long it waits there, its speed now
        boolean hit, passed;
    }

    static final class Fx { // screen space effects (sparkles, flying cones, feathers)
        int kind;
        float x, y, vx, vy, life;
    }

    final Game game;
    final int kind;
    final float maxSpeed, boostSpeed;
    final List<Seg> segs = new ArrayList<>();
    final List<Traffic> traffic = new ArrayList<>();
    final List<Fx> fx = new ArrayList<>();
    final List<Item> birds = new ArrayList<>();
    final List<Section> sections = new ArrayList<>();
    final List<Zone> zones = new ArrayList<>();
    final List<Critter> critters = new ArrayList<>();
    final List<Structure> structures = new ArrayList<>();
    final List<Special> specials = new ArrayList<>();
    final List<Integer> motoSegs = new ArrayList<>();
    final List<String> namesSaid = new ArrayList<>(); // English names announced so far (jeep)
    int bridgeStart = -1, bridgeEnd = -1, fordStart = -1, fordEnd = -1, elephantSlowdowns, animalYields;
    // the safari
    Critter safari;                // the animal being watched now
    int safariPhase;               // SF_*
    float watchTime;               // seconds the animal has been on screen in this safari
    float safariFocus;             // 0..1: how much the camera favours the animal (the renderer draws it bigger)
    float flashTime;               // the camera flash
    int photos, photoTotal, safarisDone, groupCount;
    final List<int[]> mudStretches = new ArrayList<>();
    String[] card;                 // the animal name card: Portuguese, English, Spanish
    float cardTime, cardShown;      // seconds left of the card, seconds it has been showing
    int bananas, bananasThrown, holes, oils, laneChanges, goalsDone, goal = GOAL_FIRST;
    float slideTime, slideDir, mudSplash;
    private int lastLook = -1;
    private final List<Integer> closureSegs = new ArrayList<>();
    private int closuresAnnounced;
    private float lastNearTime = -99;
    private int nearStreak;
    private final List<String> pendingBanners = new ArrayList<>();
    private final List<Integer> pendingTones = new ArrayList<>();
    final Random rnd;
    int lightSeg = -1000, airportSeg = -1000, stopSeg, schoolSeg, runwayEnd = -1, landSeg = -1;

    float z, speed, playerX = 0, jumpY, jumpVy, spinTime, boostTime, time, skyOffset, hintTime = 3.5f;
    float altitude; // plane only
    int lane = 1;
    boolean lightGreen, finished, waiting, airportAnnounced;
    int result = R_NONE;
    float stoppedTime;
    int police = P_NONE;
    float policeGap, policeTime;
    int escapes;
    private final List<Float> hitTimes = new ArrayList<>();
    private int lastSeg = -1;
    int coinsHere, fruitsHere, ticketsHere, hits;
    String banner;
    int bannerTone = T_DEFAULT;
    float bannerTime;
    // time of day, weather, lights
    int envA, envB, envShown = -1;       // the section now, the next one, and the last one announced
    float envFade;                       // 0..1 from envA to envB
    float envIconTime;                   // the small icon of a new section stays a few seconds
    boolean inTunnel;
    int lights;                          // 0 off, 1 dim, 2 bright
    boolean bulb;                        // the "LIGUE OS FARÓIS!" button is showing
    float bulbTime, lightsTime;
    int litCoins;
    // the motorbike
    boolean moto;                        // the bike is the vehicle now
    float motoTime;                      // seconds of bike left
    int motoPickups, motoEnded;          // how many pickups were taken, how many times the car came back
    float wheelie;                       // 0..1, up while boosting on the bike
    final MotoRules motoRules = new MotoRules(); // hop, wheelie boost and crash rules of the ride
    final MotoPose motoPose = new MotoPose();    // how the boy moves on the bike
    final MotoTricks motoTricks = new MotoTricks(); // air tricks, their coins and the gentle landing
    final SwipeInput motoSwipe = new SwipeInput();  // the finger of the ride: drag to steer, swipe for a trick
    float staggerTime, jumpFlash;        // a gentle slowdown after a cut short trick, a flash of the JUMP button
    int motoTrickCoins, motoCourseEnd;   // coins won by tricks, the last segment of the ride course already placed
    boolean gasHeld;                     // the finger is on the boost button
    int motoHops, motoBoosts, motoCrashes; // for the tests and the banner
    float backTime;                      // the sparkle when the car comes back
    int underStruct;                     // the overhead structure (S_*) above the player, or 0
    float underDepth;                    // 0..1 how far under it the player is
    float trainShake;
    int bridgesPassed;
    // speed build up, overtaking, near misses
    int level;
    float cleanTime, speedMul = 1f;
    int overtakes, nearMisses, maxLevel;
    private float spawnTimer = 5f;
    private int lastNearSeg = -1;

    Drive(Game game) {
        this(game, TRUCK);
    }

    Drive(Game game, int kind) {
        this.game = game;
        this.kind = kind;
        this.rnd = new Random(game.tripSeed + kind * 7);
        if (kind == PLANE) {
            maxSpeed = 6000;
            boostSpeed = 6000;
            buildPlane();
            lightGreen = true;
            banner("stage.drive.takeoff");
        } else if (kind == JEEP) {
            maxSpeed = 5400;
            boostSpeed = 7600;
            buildJeep();
            lightGreen = true;
            banner("stage.drive.jeep");
        } else if (kind == CLASSIC_CAR) { // the little green car: a bit slower, same city road
            maxSpeed = MAX_SPEED * 0.9f;
            boostSpeed = BOOST_SPEED * 0.9f;
            buildTruck();
            banner("stage.drive.classic_car");
        } else {
            maxSpeed = MAX_SPEED;
            boostSpeed = BOOST_SPEED;
            buildTruck();
        }
        buildSections();
        placeItems();
    }

    float trackLength() {
        return segs.size() * SEG;
    }

    /** 0..1 along this course, to the school (or the landing). */
    float progress() {
        return Math.min(1f, (z + PLAYER_Z) / (stopSeg * SEG));
    }

    /** A car on the city road (pickup or the little green car): red light, airport, police. */
    boolean cityCar() {
        return kind == TRUCK || kind == CLASSIC_CAR;
    }

    /** Is the player heading for the airport (enough tickets)? */
    boolean toAirport() {
        return cityCar() && game.tickets >= Game.TICKETS_FOR_PLANE && z + PLAYER_Z < airportSeg * SEG + SEG;
    }

    boolean isRunway(int idx) {
        return kind == PLANE && (idx < runwayEnd || idx >= landSeg);
    }

    /** How high the camera is above the ground under the player. */
    float camHeight() {
        return kind == PLANE ? altitude + PLANE_CAM : CAM_H;
    }

    private void banner(String key) {
        bannerText(Lines.get(key), T_DEFAULT);
    }

    private void banner(String key, int tone) {
        bannerText(Lines.get(key), tone);
    }

    /** Shows a banner already resolved (called on events only, never per frame). */
    private void bannerText(String s, int tone) {
        if (bannerTime > 0 && banner != null) { // one word at a time: the next one waits
            if (pendingBanners.size() < 3 && !s.equals(banner) && !pendingBanners.contains(s)) {
                pendingBanners.add(s);
                pendingTones.add(tone);
            }
            return;
        }
        banner = s;
        bannerTone = tone;
        bannerTime = 1.6f;
    }

    /** Engine pitch factor for the sound: grows with the speed steps (Game may use it). */
    float engineRate() {
        float k = Math.min(1.3f, speed / boostSpeed);
        if (moto) return 1.25f + 0.8f * Math.min(1f, speed / (boostSpeed * MOTO_SPEED)) + 0.03f * level; // its own, higher pitch
        return kind == PLANE ? 1.0f + 0.7f * k : 0.7f + 0.9f * k + 0.03f * level;
    }

    /** Is a headlight cone showing now (dim or bright)? */
    boolean lit() {
        return lights > 0;
    }

    /** Traction: snow and rain make the steering softer. */
    float grip() {
        float snow = (envA == E_SNOW ? 1 - envFade : 0) + (envB == E_SNOW ? envFade : 0);
        float rain = (envA == E_RAIN ? 1 - envFade : 0) + (envB == E_RAIN ? envFade : 0);
        return 1f - 0.3f * snow - 0.12f * rain;
    }

    // ------------------------------------------------------------------ building the courses

    private void buildTruck() {
        addRoad(20, 30, 20, 0, 0);
        addRoad(40, 60, 40, 2.5f, 20);
        addRoad(30, 40, 30, 0, -20);
        addRoad(40, 50, 40, -4, 0);
        addRoad(25, 25, 25, 0, 30);
        addRoad(25, 25, 25, 0, -30);
        // more city before the red light
        addRoad(30, 40, 30, 3.5f, 15);
        addRoad(35, 50, 35, -3, -15);
        addRoad(20, 20, 20, 0, 25);
        addRoad(20, 20, 20, 0, -25);
        addRoad(30, 40, 30, -3.5f, 0);
        int lightStart = segs.size();
        addRoad(30, 60, 30, 0, 0);
        lightSeg = lightStart + 60;
        addRoad(40, 40, 40, 4, 10);
        addRoad(25, 35, 25, -3, -10);
        addRoad(15, 15, 15, 0, 20);
        int flat = segs.size();
        addRoad(20, 70, 20, 0, 0); // the airport is on this straight
        airportSeg = flat + 55;
        for (int i = 0; i < 3; i++) {
            addRoad(15, 15, 15, 0, 25);
            addRoad(15, 15, 15, 0, -25);
        }
        addRoad(40, 50, 40, -3, 0);
        addRoad(30, 40, 30, 2, -20);
        // the long way to school
        addRoad(40, 60, 40, -3.5f, 20);
        addRoad(30, 40, 30, 3, -20);
        addRoad(20, 20, 20, 0, 30);
        addRoad(20, 20, 20, 0, -30);
        addRoad(30, 30, 30, -3, 0);
        addRoad(25, 35, 25, 3.5f, 10);
        addRoad(15, 15, 15, 0, -15);
        addRoad(40, 90, 10, 0, 0);
        schoolSeg = segs.size() - 6;
        stopSeg = schoolSeg - 28;
    }

    private void buildPlane() {
        addRoad(10, 70, 10, 0, 0); // the runway
        runwayEnd = 75;
        addRoad(40, 60, 40, 3, 0);
        addRoad(40, 40, 40, -3.5f, 30);
        addRoad(30, 50, 30, 2, -30);
        addRoad(40, 60, 40, -2.5f, 0);
        addRoad(40, 40, 40, 4, 20);
        addRoad(40, 60, 40, -2, -20);
        addRoad(30, 40, 30, 3, 0);
        addRoad(20, 160, 10, 0, 0); // the landing runway
        int n = segs.size();
        stopSeg = n - 30;
        landSeg = stopSeg - 110;
        placePlaneItems();
    }

    private void buildJeep() {
        addRoad(15, 25, 15, 0, 0);
        addRoad(30, 30, 30, -5, 30);
        addRoad(25, 25, 25, 5, -30);
        addRoad(20, 20, 20, 0, 40);
        addRoad(20, 20, 20, 0, -40);
        addRoad(30, 40, 30, 5.5f, 0);
        addRoad(30, 30, 30, -5, 25);
        addRoad(15, 15, 15, 0, -35);
        addRoad(15, 15, 15, 0, 35);
        // a longer way through the jungle
        addRoad(30, 40, 30, 4.5f, -25);
        addRoad(20, 20, 20, 0, 35);
        addRoad(20, 20, 20, 0, -35);
        addRoad(30, 30, 30, -5, 20);
        addRoad(15, 25, 15, 3, 0);
        addRoad(25, 35, 25, 4, 15);
        addRoad(15, 20, 15, -3, -20);
        addRoad(30, 40, 30, -4, -25);
        addRoad(40, 90, 10, 0, 0);
        schoolSeg = segs.size() - 6;
        stopSeg = schoolSeg - 28;
        bridgeStart = (int) (0.56f * stopSeg);
        bridgeEnd = bridgeStart + 24;
        fordStart = (int) (0.27f * stopSeg);
        fordEnd = fordStart + 12;
    }

    /** Cuts the course into sections of time of day / weather, and finds the tunnels, the structures and the dark places. */
    private void buildSections() {
        Random er = new Random(game.tripSeed * 31L + kind * 13L + 5);
        int[] order;
        float[] cut;
        if (kind == PLANE) {
            order = new int[]{E_MORNING, E_NOON, E_SUNSET};
            cut = new float[]{0.3f, 0.62f, 1f};
        } else if (kind == JEEP) {
            order = new int[]{E_MORNING, E_NOON, E_RAIN, E_NOON, E_FOG, E_SUNSET};
            cut = new float[]{0.16f, 0.32f, 0.48f, 0.62f, 0.78f, 1f};
        } else { // the city: a day that goes by with three kinds of weather in any order, then a second round with new combos
            int[] w = {E_SNOW, E_RAIN, E_FOG};
            for (int i = 2; i > 0; i--) {
                int j = er.nextInt(i + 1);
                int t = w[i];
                w[i] = w[j];
                w[j] = t;
            }
            order = new int[]{E_MORNING, E_NOON, E_SUNSET, E_NIGHT, w[0], w[1], w[2],
                    E_NOON, w[2], E_SUNSET, w[0], E_NIGHT, w[1], E_MORNING};
            cut = new float[]{0.07f, 0.15f, 0.23f, 0.31f, 0.38f, 0.45f, 0.52f,
                    0.58f, 0.65f, 0.72f, 0.79f, 0.86f, 0.93f, 1f};
        }
        int from = 0;
        for (int i = 0; i < order.length; i++) {
            Section s = new Section();
            s.env = order[i];
            s.start = from;
            s.end = i == order.length - 1 ? segs.size() : (int) (cut[i] * stopSeg);
            from = s.end;
            sections.add(s);
            if (s.env == E_NIGHT) {
                Zone z = new Zone();
                z.start = s.start;
                z.end = s.end;
                zones.add(z);
            }
        }
        if (kind == JEEP) {
            tunnel(0.36f, 36, false);
            placeJungleLife();
        } else if (cityCar()) {
            tunnel(0.13f, 40, false);
            tunnel(0.62f, 36, false);
            tunnel(0.86f, 40, false);
            tunnel(0.27f, 44, true); // open galleries: arches and stripes of light, no headlights needed
            tunnel(0.74f, 44, true);
            structure(S_RIVER, 0.47f, 34);
            structure(S_HIGHWAY, 0.21f, 5);
            structure(S_HIGHWAY, 0.80f, 5);
            structure(S_RAIL, 0.34f, 4);
            structure(S_RAIL, 0.68f, 4);
            structure(S_FOOT, 0.17f, 3);
            structure(S_FOOT, 0.57f, 3);
            structure(S_FOOT, 0.90f, 3);
        }
        envA = envB = envShown = sections.get(0).env;
    }

    /** Puts a tunnel (closed and dark, or an open gallery) near the wanted place, away from the red light and the airport. */
    private void tunnel(float frac, int len, boolean open) {
        int want = (int) (frac * stopSeg);
        for (int k = 0; k < 40; k++) {
            int a = want + ((k + 1) / 2) * 5 * (k % 2 == 0 ? 1 : -1);
            int b = a + len;
            if (!(open ? structFree(a, b) : zoneFree(a, b))) continue;
            Zone z = new Zone();
            z.start = a;
            z.end = b;
            z.tunnel = !open;
            z.open = open;
            zones.add(z);
            if (open) mark(S_GALLERY, a, b);
            else for (int i = a; i <= b; i++) segs.get(i).tunnel = true;
            return;
        }
    }

    /** An overpass, a rail bridge, a footbridge or the river bridge near the wanted place. */
    private void structure(int type, float frac, int len) {
        int want = (int) (frac * stopSeg);
        for (int k = 0; k < 60; k++) {
            int a = want + ((k + 1) / 2) * 5 * (k % 2 == 0 ? 1 : -1);
            int b = a + len;
            if (!structFree(a, b)) continue;
            mark(type, a, b);
            return;
        }
    }

    private void mark(int type, int a, int b) {
        Structure st = new Structure();
        st.type = type;
        st.start = a;
        st.end = b;
        structures.add(st);
        for (int i = a; i <= b; i++) segs.get(i).struct = type;
    }

    private boolean zoneFree(int a, int b) {
        int lo = a - PROMPT_SEGS, hi = b + 5;
        if (lo < 12 || b > stopSeg - 60) return false;
        if (cityCar()) {
            if (hi > lightSeg - 50 && lo < lightSeg + 10) return false;
            if (hi > airportSeg - 100 && lo < airportSeg + 10) return false;
        }
        for (Zone z : zones) if (hi > z.start - PROMPT_SEGS && lo < z.end + 5) return false;
        for (Structure st : structures) if (b + 25 > st.start && a - 25 < st.end) return false;
        return true;
    }

    /** Room for a structure or an open gallery: away from the light, the airport, the school and every other zone. */
    private boolean structFree(int a, int b) {
        int lo = a - 15, hi = b + 15;
        if (lo < 12 || b > stopSeg - 60) return false;
        if (cityCar()) {
            if (hi > lightSeg - 50 && lo < lightSeg + 10) return false;
            if (hi > airportSeg - 100 && lo < airportSeg + 10) return false;
        }
        for (Zone z : zones) if ((z.tunnel || z.open) && hi > z.start - 10 && lo < z.end + 10) return false;
        for (Structure st : structures) if (hi > st.start && lo < st.end) return false;
        return true;
    }

    private float lastY() {
        return segs.isEmpty() ? 0 : segs.get(segs.size() - 1).y2;
    }

    private void addSegment(float curve, float y) {
        Seg s = new Seg();
        s.index = segs.size();
        s.curve = curve;
        s.y1 = lastY();
        s.y2 = y;
        segs.add(s);
    }

    private void addRoad(int enter, int hold, int leave, float curve, float height) {
        // every trip bends and climbs differently; the straights (traffic light, airport, runway, school) stay straight
        if (game.varyTracks && curve != 0) curve *= (rnd.nextBoolean() ? -1 : 1) * (0.7f + rnd.nextFloat() * 0.6f);
        if (game.varyTracks && height != 0) height *= (rnd.nextBoolean() ? -1 : 1) * (0.5f + rnd.nextFloat() * 0.9f);
        float startY = lastY();
        float endY = startY + height * SEG;
        int total = enter + hold + leave;
        for (int n = 0; n < enter; n++) addSegment(easeIn(0, curve, (float) n / enter), easeInOut(startY, endY, (float) n / total));
        for (int n = 0; n < hold; n++) addSegment(curve, easeInOut(startY, endY, (float) (enter + n) / total));
        for (int n = 0; n < leave; n++) addSegment(easeInOut(curve, 0, (float) n / leave), easeInOut(startY, endY, (float) (enter + hold + n) / total));
    }

    private static float easeIn(float a, float b, float p) {
        return a + (b - a) * p * p;
    }

    private static float easeInOut(float a, float b, float p) {
        return a + (b - a) * (float) ((-Math.cos(p * Math.PI) / 2) + 0.5);
    }

    /** A coin that does not touch the random sequence (the road of a seed must not change when this trail is added). */
    private void fixedCoin(int seg, float offset) {
        Item it = new Item();
        it.kind = I_COIN;
        it.offset = offset;
        it.base = offset;
        segs.get(seg).items.add(it);
    }

    private Item item(int seg, int kind, float offset) {
        Item it = new Item();
        it.kind = kind;
        it.offset = offset;
        it.base = offset;
        it.variant = rnd.nextInt(2);
        segs.get(seg).items.add(it);
        return it;
    }

    private float side(int i) {
        return (i / 5) % 2 == 0 ? -1.5f - rnd.nextFloat() * 0.4f : 1.5f + rnd.nextFloat() * 0.4f;
    }

    private void placeItems() {
        if (cityCar()) {
            placeCityItems();
            placeTraffic(80, 220, Math.round(4 * game.chapter.difficulty));
        } else if (kind == JEEP) {
            placeJeepItems();
        }
        if (kind != PLANE) placeMotos();
    }

    private boolean nearStruct(int a, int b) {
        for (int i = Math.max(0, a); i <= Math.min(segs.size() - 1, b); i++) if (segs.get(i).struct != S_NONE) return true;
        return false;
    }

    private void placeCityItems() {
        int n = segs.size();
        for (int i = 6; i < n - 8; i += 5) {
            if (Math.abs(i - airportSeg) < 8 || segs.get(i).struct != S_NONE) continue;
            boolean city = i > lightSeg - 120 && i < lightSeg + 160;
            int k = city ? (i % 3 == 0 ? I_LAMP : I_BUILDING) : (i % 4 == 0 ? I_HOUSE : I_TREE);
            item(i, k, side(i));
            if (i % 10 == 0) item(i, I_TREE, -2.3f);
            if (i % 15 == 0) item(i, city ? I_BUILDING : I_TREE, 2.3f);
        }
        item(lightSeg, I_LIGHT, 1.15f);
        item(lightSeg, I_LIGHT, -1.15f);
        item(airportSeg, I_AIRPORT, -2.1f);
        item(airportSeg - 40, I_SIGN, 1.3f);
        item(airportSeg - 40, I_SIGN, -1.3f);
        item(schoolSeg, I_SCHOOL, 0);
        for (Structure st : structures) if (st.type == S_RIVER) { // boats on the water, both sides of the bridge
            for (int i = st.start + 2; i < st.end - 1; i += 5) {
                Item b = item(i, I_BOAT, (rnd.nextBoolean() ? -1 : 1) * (1.9f + rnd.nextFloat() * 1.6f));
                b.phase = rnd.nextFloat() * 6;
            }
        }
        cityEvents();
    }

    /**
     * Obstacles and rewards of the city road, one event every 22 segments. Every event leaves one lane (the corridor
     * lane c) completely free, and the corridor moves at most one lane between events, so there is always a way through.
     */
    private void cityEvents() {
        final int coins = 0, cones = 1, line = 2, works = 3, barrel = 4, ramp = 5, boost = 6, puddle = 7, tractor = 8, bus = 9,
                pothole = 10, oil = 11, closure = 12;
        final int[] deck = {coins, cones, line, works, barrel, ramp, cones, pothole, works, boost, puddle, tractor, oil, barrel, closure, line, bus, works, coins, closure, pothole, oil};
        int[] order = deck.clone();
        for (int i = order.length - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            int t = order[i];
            order[i] = order[j];
            order[j] = t;
        }
        int c = 1, count = 0, ev = 0;
        boolean hold = false;
        for (int i = 30; i < stopSeg - 40; i += 22) {
            if (Math.abs(i - lightSeg) < 30 || Math.abs(i - airportSeg) < 24 || nearStruct(i - 8, i + 8)) continue;
            int t = order[ev++ % order.length];
            if (hold) hold = false;
            else c = Math.max(0, Math.min(2, c + rnd.nextInt(3) - 1));
            if (t == bus && c == 2) c = 1; // the bus stops in the right lane: the corridor moves to the middle
            int o1 = (c + 1) % 3, o2 = (c + 2) % 3;
            int pick = rnd.nextBoolean() ? o1 : o2;
            switch (t) {
                case coins:
                    for (int k = 0; k < 5; k++) item(i + k * 2, I_COIN, LANES[c]);
                    item(i + 12, I_FRUIT, LANES[c]);
                    break;
                case cones:
                    item(i, I_CONE, LANES[pick]);
                    if (rnd.nextBoolean()) item(i, I_CONE, LANES[pick == o1 ? o2 : o1]);
                    item(i + 3, I_COIN, LANES[c]);
                    item(i + 5, I_COIN, LANES[c]);
                    break;
                case line:
                    for (int k = -6; k <= 3; k += 3) item(i + k, I_CONE, LANES[pick]); // a row of cones closing a lane
                    for (int k = 0; k < 3; k++) item(i + k * 2, I_COIN, LANES[c]);
                    break;
                case works: {
                    boolean both = rnd.nextBoolean();
                    for (int l : new int[]{o1, o2}) {
                        if (!both && l != pick) continue;
                        item(i, I_WORKS, LANES[l]);
                        item(i - 4, I_CONE, LANES[l]);
                        item(i - 2, I_CONE, LANES[l]);
                    }
                    float sideX = both ? (rnd.nextBoolean() ? -1.25f : 1.25f) : (pick == 0 ? -1.25f : pick == 2 ? 1.25f : (rnd.nextBoolean() ? -1.25f : 1.25f));
                    item(i - 3, I_FLAG, sideX);
                    for (int k = 1; k < 5; k++) item(i + k * 2, I_COIN, LANES[c]);
                    break;
                }
                case barrel: {
                    Item b;
                    if (c == 1) { // rolls beside the middle lane: only its own lane is blocked
                        int l = rnd.nextBoolean() ? 0 : 2;
                        b = item(i, I_BARREL, LANES[l]);
                        b.swing = l == 0 ? -0.3f : 0.3f;
                    } else { // rolls across the two lanes away from the free one
                        int far = c == 0 ? 2 : 0;
                        b = item(i, I_BARREL, LANES[far]);
                        b.swing = c == 0 ? -LANES[2] : LANES[2];
                    }
                    b.base = b.offset;
                    b.phase = rnd.nextFloat() * 6;
                    birds.add(b);
                    for (int k = 0; k < 4; k++) item(i + 2 + k * 2, I_COIN, LANES[c]);
                    break;
                }
                case ramp:
                    item(i, I_RAMP, LANES[c]);
                    for (int k = 2; k < 7; k++) item(i + k * 2, I_COIN, LANES[c]);
                    break;
                case boost:
                    item(i, I_BOOST, LANES[c]);
                    item(i + 6, I_FRUIT, LANES[c]);
                    item(i + 8, I_PUDDLE, LANES[o1]);
                    break;
                case puddle:
                    item(i, I_PUDDLE, LANES[pick]);
                    item(i + 3, I_PUDDLE, LANES[c]);
                    for (int k = 0; k < 4; k++) item(i + 6 + k * 2, I_COIN, LANES[c]);
                    break;
                case pothole: // harmless holes: they slow you down, the free lane has the coins
                    item(i, I_HOLE, LANES[pick]);
                    item(i + 3, I_HOLE, LANES[c]);
                    item(i + 6, I_HOLE, LANES[pick == o1 ? o2 : o1]);
                    for (int k = 0; k < 4; k++) item(i + 8 + k * 2, I_COIN, LANES[c]);
                    break;
                case oil: // an oil slick (a slide) with a fruit in the middle of it: risk and reward
                    item(i, I_OIL, LANES[pick]);
                    item(i + 2, I_OIL, LANES[pick]);
                    item(i + 1, I_FRUIT, LANES[pick]);
                    for (int k = 0; k < 4; k++) item(i + 4 + k * 2, I_COIN, LANES[c]);
                    break;
                case closure: { // one lane closed by works: choose the safe lane with coins, or the one with a slick and a fruit
                    int other = pick == o1 ? o2 : o1;
                    for (int k = 2; k <= 8; k += 2) item(i - k, I_CONE, LANES[pick]);
                    item(i, I_WORKS, LANES[pick]);
                    item(i - 3, I_FLAG, pick == 0 ? -1.25f : pick == 2 ? 1.25f : 1.25f);
                    item(i - 2, I_OIL, LANES[other]);
                    item(i + 1, I_FRUIT, LANES[other]);
                    for (int k = 0; k < 5; k++) item(i - 6 + k * 3, I_COIN, LANES[c]);
                    closureSegs.add(i);
                    break;
                }
                case tractor: { // a slow tractor: appears far ahead when the player gets near
                    Special sp = new Special();
                    sp.type = T_TRACTOR;
                    sp.seg = i - 17;
                    sp.lane = pick;
                    specials.add(sp);
                    hold = true;
                    for (int k = 0; k < 4; k++) item(i + 4 + k * 2, I_COIN, LANES[c]);
                    break;
                }
                default: { // a bus that stops at the bus stop on the right
                    Special sp = new Special();
                    sp.type = T_BUS;
                    sp.seg = i - 25;
                    sp.stopSeg = i;
                    sp.lane = 2;
                    specials.add(sp);
                    item(i, I_BUSSTOP, 1.3f);
                    hold = true;
                    for (int k = 0; k < 3; k++) item(i + 6 + k * 2, I_COIN, LANES[c]);
                    break;
                }
            }
            if (count++ % 3 == 0 && i + 12 < airportSeg - 30 && Math.abs(i + 12 - lightSeg) > 12 && t != tractor && t != bus) {
                item(i + 12, I_TICKET, LANES[c]); // golden tickets, all before the airport
            }
        }
    }

    /** The glowing MOTO pickups: a clear stretch of road, two or three coins leading to it, and the pickup itself. */
    private void placeMotos() {
        int made = 0;
        for (int m = 0; m < MOTO_PICKUPS; m++) {
            float frac = MOTO_PICKUPS == 1 ? 0.5f : 0.28f + 0.4f * m;
            int want = (int) (frac * stopSeg);
            for (int k = 0; k < 80; k++) {
                int a = want + ((k + 1) / 2) * 5 * (k % 2 == 0 ? 1 : -1);
                if (a < 40 || a > stopSeg - 60 || nearStruct(a - 14, a + 14)) continue;
                if (cityCar() && (Math.abs(a - lightSeg) < 40 || Math.abs(a - airportSeg) < 50)) continue;
                if (kind == JEEP && a >= bridgeStart - 20 && a <= bridgeEnd + 10) continue;
                boolean tunnelHere = false;
                for (Zone z : zones) if ((z.tunnel || z.open) && a > z.start - 14 && a < z.end + 14) tunnelHere = true;
                if (tunnelHere) continue;
                for (int i = a - 10; i <= a + 10; i++) { // a clear stretch: no obstacles, ramps or works around the pickup
                    segs.get(i).items.removeIf(it -> Drive.solid(it.kind) || it.kind == I_RAMP || it.kind == I_FLAG || it.kind == I_PUDDLE);
                }
                int l = rnd.nextInt(3);
                for (int q = 1; q <= 3; q++) item(a - 2 - q * 2, I_COIN, LANES[l]);
                for (int q = 1; q <= MOTO_TRAIL_COINS; q++) fixedCoin(a + 2 + q * 2, LANES[(l + (q / 3) % 2 + 1) % 3]); // a trail to chase on the bike
                item(a, I_MOTO, LANES[l]).phase = rnd.nextFloat() * 6;
                motoSegs.add(a);
                made++;
                break;
            }
        }
    }

    /** One of six obstacle and reward patterns at segment i; returns the main lane it used. */
    private int pattern(int i, int roll) {
        int l = rnd.nextInt(3);
        int obstacle = kind == JEEP ? (rnd.nextInt(3) == 0 ? I_LOG : I_ROCK) : I_CONE; // a log is jumped, a rock is dodged
        if (roll == 0 || roll == 3) {
            for (int k = 0; k < 5; k++) item(i + k * 2, I_COIN, LANES[l]);
        } else if (roll == 1) {
            item(i, obstacle, LANES[l]);
            item(i + 4, I_FRUIT, LANES[(l + 1) % 3]);
        } else if (roll == 2) {
            item(i, I_RAMP, LANES[l]);
            for (int k = 2; k < 7; k++) item(i + k * 2, I_COIN, LANES[l]);
        } else if (roll == 4) {
            item(i, I_BOOST, LANES[l]);
            item(i + 6, I_FRUIT, LANES[l]);
            item(i + 9, obstacle, LANES[(l + 2) % 3]);
        } else {
            item(i, obstacle, LANES[l]);
            item(i, obstacle, LANES[(l + 1) % 3]);
            item(i + 3, I_COIN, LANES[(l + 2) % 3]);
        }
        return l;
    }

    private void placePlaneItems() {
        int n = segs.size();
        // far mountains, fields and clouds
        for (int i = 4; i < n - 4; i += 6) {
            if (i < runwayEnd + 10 || i > landSeg - 10) {
                item(i, I_TREE, side(i) * 1.2f);
            } else {
                item(i, I_PEAK, (i / 6) % 2 == 0 ? -3.4f - rnd.nextFloat() : 3.4f + rnd.nextFloat());
                if (i % 12 == 0) item(i, I_TREE, side(i) * 1.1f);
            }
            if (i % 18 == 0) item(i, I_CLOUD, rnd.nextFloat() * 6 - 3).height = 1700 + rnd.nextFloat() * 700;
        }
        item(stopSeg + 6, I_AIRPORT, -2.1f);
        item(8, I_AIRPORT, 2.1f);
        // the flight: obstacles in one or two lanes, coins in a free one. Calm before landing.
        int roll = 0;
        for (int i = runwayEnd + 40; i < landSeg - 110; i += 22) {
            int l = rnd.nextInt(3);
            int free = (l + 1 + rnd.nextInt(2)) % 3;
            switch (roll++ % 5) {
                case 0:
                    item(i, I_MOUNTAIN, LANES[l]);
                    break;
                case 1: { // a bird flies across between two lanes
                    Item b = item(i, I_BIRD, LANES[l]);
                    b.base = LANES[l];
                    b.phase = rnd.nextFloat() * 6;
                    b.height = CRUISE;
                    b.swing = (LANES[l] > 0 ? -1 : 1) * LANES[2];
                    birds.add(b);
                    free = l == 0 ? 2 : 0; // the lanes the bird does not visit
                    break;
                }
                case 2:
                    item(i, I_BALLOON, LANES[l]).height = CRUISE;
                    break;
                case 3:
                    item(i, I_MOUNTAIN, LANES[l]);
                    item(i, I_MOUNTAIN, LANES[(l + 1) % 3]);
                    free = (l + 2) % 3;
                    break;
                default:
                    item(i, I_BALLOON, LANES[l]).height = CRUISE;
                    item(i + 8, I_MOUNTAIN, LANES[(l + 2) % 3]);
                    free = (l + 1) % 3;
                    break;
            }
            for (int k = 0; k < 4; k++) item(i + 8 + k * 2, I_COIN, LANES[free]).height = CRUISE;
        }
    }

    boolean isBridge(int idx) {
        return kind == JEEP && idx >= bridgeStart && idx <= bridgeEnd;
    }

    private void placeJeepItems() {
        int n = segs.size();
        for (int i = 5; i < n - 8; i += 4) {
            if (i >= bridgeStart - 1 && i <= bridgeEnd + 1) continue; // the river: no trees on the water
            int k = i % 3 == 0 ? I_BUSH : (i % 5 == 1 ? I_PALM : I_TREE);
            item(i, k, side(i));
            if (i % 8 == 0) item(i, I_TREE, rnd.nextBoolean() ? -2.4f : 2.4f);
            if (i % 12 == 2) item(i, I_BUSH, rnd.nextBoolean() ? -1.3f : 1.3f);
            if (i % 16 == 0) item(i, I_VINE, rnd.nextBoolean() ? -0.5f : 0.5f); // vines hang over the road
            if (i % 52 == 0) item(i, I_FALL, (i / 52) % 2 == 0 ? -3f : 3f);
        }
        item(schoolSeg, I_SCHOOL, 0);
        // more jumps and boosts than the city: ramps, boost pads and rocks, with mud puddles on the way
        final int[] rolls = {2, 1, 5, 2, 0, 4, 2, 3};
        for (int i = 24; i < stopSeg - 40; i += 22) pattern(i, rolls[(i / 22) % rolls.length]);
        for (int i = 40; i < stopSeg - 30; i += 17) item(i + rnd.nextInt(6), I_PUDDLE, LANES[rnd.nextInt(3)]);
        for (int i = bridgeStart - 2; i <= bridgeEnd + 2; i++) { // the bridge is clear: no rocks, jumps or mud
            segs.get(i).items.removeIf(it -> it.kind == I_ROCK || it.kind == I_LOG || it.kind == I_RAMP || it.kind == I_PUDDLE);
        }
        placeJungleTerrain();
    }

    private boolean tunnelNear(int a, int b) {
        for (Zone z : zones) if ((z.tunnel || z.open) && b > z.start - 12 && a < z.end + 12) return true;
        return false;
    }

    private boolean laneFree(int seg, int lane) {
        for (int i = Math.max(0, seg - 3); i <= Math.min(segs.size() - 1, seg + 3); i++) {
            for (Item it : segs.get(i).items) if (!it.gone && solid(it.kind) && Math.abs(it.offset - LANES[lane]) < 0.3f) return false;
        }
        return true;
    }

    /** Mud stretches, the river ford, fruit to catch: the extra things to do on the jungle road (all harmless). */
    private void placeJungleTerrain() {
        // the ford: shallow water across the whole road, with a crocodile watching and a trail of coins
        for (int i = fordStart; i <= fordEnd; i++) {
            Seg sg = segs.get(i);
            sg.ford = true;
            sg.items.removeIf(it -> solid(it.kind) || it.kind == I_RAMP || it.kind == I_PUDDLE || it.kind == I_VINE);
        }
        int fl = rnd.nextInt(3);
        for (int k = 0; k < 5; k++) item(fordStart + 1 + k * 2, I_COIN, LANES[fl]);
        // mud: a slow stretch with coins to pay for the wait
        final float[] where = {0.13f, 0.44f, 0.66f, 0.84f};
        for (float f : where) {
            int a = (int) (f * stopSeg), b = a + 14;
            for (int k = 0; k < 12 && (tunnelNear(a, b) || (a < bridgeEnd + 8 && b > bridgeStart - 10) || (a < fordEnd + 8 && b > fordStart - 10)); k++) {
                a += 7;
                b += 7;
            }
            if (b >= stopSeg - 50 || tunnelNear(a, b)) continue;
            for (int i = a; i <= b; i++) {
                Seg sg = segs.get(i);
                sg.mud = true;
                sg.items.removeIf(it -> solid(it.kind) || it.kind == I_RAMP);
            }
            mudStretches.add(new int[]{a, b});
            int ml = rnd.nextInt(3);
            for (int k = 0; k < 5; k++) item(a + 2 + k * 2, I_COIN, LANES[ml]);
        }
        // fruit hanging in a free lane along the road
        for (int i = 60; i < stopSeg - 40; i += 38) {
            if (isBridge(i) || (i >= fordStart - 2 && i <= fordEnd + 2) || tunnelNear(i - 4, i + 4) || segs.get(i).tunnel) continue;
            int l = rnd.nextInt(3);
            for (int k = 0; k < 3 && !laneFree(i, l); k++) l = (l + 1) % 3;
            if (laneFree(i, l)) item(i, I_FRUIT, LANES[l]);
        }
    }

    private Critter critter(int seg, int type, float offset, float dir, float speed, boolean leader) {
        Item it = item(seg, I_ANIMAL, offset);
        it.animal = type;
        it.phase = rnd.nextFloat() * 6;
        Critter c = new Critter();
        c.it = it;
        c.type = type;
        c.seg = seg;
        c.dir = dir;
        c.speed = speed;
        c.limit = Math.abs(offset) + 0.2f;
        c.leader = leader;
        if (leader) groupCount++;
        c.group = groupCount;
        c.startX = offset;
        c.viewX = speed > 0 ? offset * VIEW_FACTOR : offset;
        critters.add(c);
        return c;
    }

    private static boolean nearAny(int a, int[] spots, int gap) {
        for (int sp : spots) if (Math.abs(a - sp) < gap) return true;
        return false;
    }

    private boolean jungleFree(int a) {
        if (a >= bridgeStart - 14 && a <= bridgeEnd + 6) return false;
        if (a >= fordStart - 16 && a <= fordEnd + 8) return false;
        for (Zone z : zones) if (z.tunnel && a >= z.start - 12 && a <= z.end + 8) return false;
        return true;
    }

    /** Wild animals that cross or rest beside the road, a crocodile under the bridge, the glowing mushrooms of the cave. */
    private void placeJungleLife() {
        Integer[] order = {A_ELEPHANT, A_TOUCAN, A_JAGUAR, A_ZEBRA, A_LION, A_GIRAFFE}; // each species once: the safari stops for every one
        for (int i = order.length - 1; i > 0; i--) { // the order changes every trip
            int j = rnd.nextInt(i + 1);
            Integer t = order[i];
            order[i] = order[j];
            order[j] = t;
        }
        int n = order.length + 1;
        int[] crocs = {bridgeStart + 6, fordStart + 3};
        int prev = -MIN_ANIMAL_GAP;
        for (int k = 0; k < n; k++) {
            int type = k == 0 ? A_MONKEY : order[k - 1];
            int a = Math.max((int) ((0.07f + 0.85f * k / n) * stopSeg), prev + MIN_ANIMAL_GAP);
            while ((!jungleFree(a) || nearAny(a, crocs, MIN_ANIMAL_GAP)) && a < stopSeg - 50) a += 4;
            if (a >= stopSeg - 50) continue;
            prev = a;
            float dir = rnd.nextBoolean() ? 1 : -1;
            float x0 = -dir * 2.1f;
            switch (type) {
                case A_MONKEY: critter(a, A_MONKEY, x0, dir, 1.5f, true); break;
                case A_TOUCAN: critter(a, A_TOUCAN, x0 * 1.3f, dir, 2.1f, true); break;
                case A_ELEPHANT: { // a family: mother, baby and father walk across slowly, the jeep waits
                    critter(a, A_ELEPHANT, x0, dir, 0.9f, true);
                    Critter baby = critter(a, A_ELEPHANT, x0 * 1.35f, dir, 0.9f, false);
                    baby.it.baby = true;
                    critter(a, A_ELEPHANT, x0 * 1.7f, dir, 0.9f, false);
                    break;
                }
                case A_JAGUAR: critter(a, A_JAGUAR, dir * 1.7f, 0, 0, true); break;
                case A_LION: { // a lion and her cub stroll across
                    critter(a, A_LION, x0, dir, 1.0f, true);
                    critter(a, A_LION, x0 * 1.45f, dir, 1.0f, false).it.baby = true;
                    break;
                }
                case A_GIRAFFE: // a tall giraffe walks across, slowly
                    critter(a, A_GIRAFFE, x0 * 1.5f, dir, 0.8f, true);
                    critter(a + 2, A_GIRAFFE, x0 * 1.9f, dir, 0.8f, false).it.baby = true;
                    break;
                default: { // a herd of zebras runs across (two friends)
                    critter(a, A_ZEBRA, x0, dir, 1.7f, true);
                    critter(a + 1, A_ZEBRA, x0 * 1.3f, dir, 1.7f, false);
                    critter(a + 2, A_ZEBRA, x0 * 1.6f, dir, 1.7f, false).it.baby = true;
                    break;
                }
            }
        }
        critter(bridgeStart + 6, A_CROC, rnd.nextBoolean() ? -1.9f : 1.9f, 0, 0, true); // in the river, under the bridge
        critter(fordStart + 3, A_CROC, rnd.nextBoolean() ? -1.8f : 1.8f, 0, 0, true).leader = false; // and another one at the ford (scenery: no stop)
        for (Critter k : critters) if (k.leader) photoTotal++;
        for (Zone z : zones) { // the cave: glowing mushrooms along both walls
            if (!z.tunnel) continue;
            for (int i = z.start + 1; i < z.end; i += 2) {
                item(i, I_MUSH, (i / 2) % 2 == 0 ? -1.25f : 1.25f).variant = (i / 4) % 2;
            }
        }
    }

    private void placeTraffic(int from, int to, int count) {
        for (int i = 0; i < count; i++) {
            float tz = (from + (to - from) * i / (float) count) * SEG;
            int l = rnd.nextInt(3);
            for (int k = 0; k < 3 && !laneSafe(tz, (l + k) % 3, null); k++) l = (l + 1) % 3;
            if (laneSafe(tz, l, null)) traffic.add(newCar(tz, l));
        }
    }

    /** A car with its own look, color and speed (a taxi is quick, a box truck and the ice cream van are slow). */
    private Traffic newCar(float tz, int lane) {
        Traffic t = new Traffic();
        t.z = tz;
        t.offset = LANES[lane];
        t.look = pickLook(rnd, lastLook);
        lastLook = t.look;
        t.color = rnd.nextInt(LOOK_COLORS[t.look]);
        switch (t.look) {
            case L_TAXI: t.speed = 2800 + rnd.nextFloat() * 500; break;
            case L_BOX: t.speed = 1900 + rnd.nextFloat() * 400; break;
            case L_BUS: t.speed = 1900 + rnd.nextFloat() * 400; break;
            case L_ICE: t.speed = 1700 + rnd.nextFloat() * 300; break;
            default: t.speed = 2300 + rnd.nextFloat() * 700; break;
        }
        t.nimble = nimble(t.look) && rnd.nextInt(100) < 40;
        return t;
    }

    /** Lanes used by the traffic around a place (a car that is changing lane uses both), counted with solid obstacles. */
    private int busyMask(float tz, Traffic ignore) {
        int m = carMask(tz, ignore);
        int sg = segIndex(tz);
        for (int i = Math.max(0, sg - 8); i <= Math.min(segs.size() - 1, sg + 8); i++) m |= blockedMask(i);
        return m;
    }

    /** Lanes taken by the other cars around a place (a car that is changing lane takes both). */
    private int carMask(float tz, Traffic ignore) {
        int m = 0;
        for (Traffic o : traffic) {
            if (o == ignore || Math.abs(o.z - tz) > JAM_SEGS * SEG) continue;
            for (int l = 0; l < 3; l++) {
                if (Math.abs(LANES[l] - o.offset) < 0.2f) m |= 1 << l;
                if ((o.blink > 0 || (o.slide > 0 && o.slide < 1)) && Math.abs(LANES[l] - o.toOffset) < 0.2f) m |= 1 << l;
            }
        }
        return m;
    }

    /** Would a car in this lane still leave a free lane for the player? */
    boolean laneSafe(float tz, int lane, Traffic ignore) {
        return (busyMask(tz, ignore) | (1 << lane)) != 7;
    }

    // ------------------------------------------------------------------ playing

    void tap(int dir) {
        if (finished) return;
        int next = Math.max(0, Math.min(2, lane + dir));
        if (next != lane) {
            lane = next;
            game.sounds.add(Game.S_WHOOSH);
        }
    }

    int segIndex(float zz) {
        return Math.max(0, Math.min(segs.size() - 1, (int) (zz / SEG)));
    }

    float playerY() {
        Seg s = segs.get(segIndex(z + PLAYER_Z));
        float p = ((z + PLAYER_Z) % SEG) / SEG;
        return s.y1 + (s.y2 - s.y1) * p;
    }

    /** Where the vehicle must stop next (world z), or -1. */
    private float stopAt(float pz) {
        if (cityCar()) {
            if (!lightGreen && pz < lightSeg * SEG) return (lightSeg - 5) * SEG;
            if (toAirport() && pz > (airportSeg - 90) * SEG) return airportSeg * SEG;
        }
        if (pz > (stopSeg - 90) * SEG) return stopSeg * SEG;
        return -1;
    }

    void update(float dt) {
        time += dt;
        hintTime -= dt;
        spinTime -= dt;
        staggerTime -= dt;
        jumpFlash -= dt;
        boostTime -= dt;
        bannerTime -= dt;
        cardTime -= dt;
        flashTime -= dt;
        if (bannerTime <= 0 && !pendingBanners.isEmpty()) {
            banner = pendingBanners.remove(0);
            bannerTone = pendingTones.remove(0);
            bannerTime = 1.6f;
        }
        float pz = z + PLAYER_Z;

        float stopAt = stopAt(pz);
        speedMul = 1f + 0.1f * level;
        float target = boostTime > 0 ? boostSpeed * (1f + 0.5f * (speedMul - 1f)) : maxSpeed * speedMul;
        if (moto) {
            boolean wasBoosting = motoRules.boosting();
            motoRules.update(dt, gasHeld, jumpY <= 0);
            motoTricks.update(dt);
            if (motoRules.boosting() && !wasBoosting) {
                motoBoosts++;
                game.sounds.add(Game.S_DASH);
            }
            target *= MOTO_SPEED * motoRules.speedFactor();
            motoTime -= dt;
            if (motoTime <= 0) endMoto();
        }
        backTime -= dt;
        float wheelieTarget = moto && (boostTime > 0 || motoRules.boosting()) ? 1f : 0f;
        if (moto) wheelieTarget = Math.max(wheelieTarget, motoTricks.nose());
        wheelie += (wheelieTarget - wheelie) * Math.min(1f, dt * 8f);
        if (moto) motoPose.update(dt, motoLean(), jumpY, wheelie, time, spinTime > 0);
        if (spinTime > 0) target *= kind == PLANE ? 0.7f : (moto ? MotoRules.STAGGER_SPEED : 0.45f);
        else if (moto && staggerTime > 0) target *= MotoTricks.STAGGER_SPEED;
        if (police == P_STOPPED) target = 0;
        if (stopAt >= 0) {
            float dist = stopAt - pz;
            float brake = dist <= 0 ? 0 : (float) Math.sqrt(2 * 4200 * dist);
            target = Math.min(target, brake);
        }
        float safariLimit = kind == JEEP ? safariLimit(pz) : Float.MAX_VALUE;
        target = Math.min(target, safariLimit);
        Seg ground = segs.get(segIndex(pz));
        if (kind == JEEP && jumpY <= 0 && (ground.mud || ground.ford)) { // mud and the ford: slower, and the wheels throw it up
            target *= ground.mud ? 0.68f : 0.78f;
            mudSplash -= dt;
            if (mudSplash <= 0 && speed > 800) {
                mudSplash = 0.18f;
                splash(ground.ford ? 4 : 3);
            }
        }
        if (speed < target) speed = Math.min(target, speed + ACCEL * (moto ? 1.7f : 1f) * dt);
        else speed = Math.max(target, speed - (safariLimit < Float.MAX_VALUE ? safariDecel(pz) : 9000) * dt);
        z += speed * dt;
        if (stopAt >= 0 && z + PLAYER_Z > stopAt) z = stopAt - PLAYER_Z;
        pz = z + PLAYER_Z;

        updateEnv(dt, pz);
        updateLights(dt, pz);
        updateLevel(dt);
        if (cityCar()) updateLight(dt, stopAt, pz);
        updatePolice(dt, pz);
        if (kind == PLANE) updateAltitude(dt, pz);
        boolean atEnd = stopAt >= 0 && speed < 40 && pz >= stopAt - 60;
        if (police == P_CHASE && stopAt >= 0 && speed < 40) { // stopped by the rules (red light, airport, school): the police leaves
            police = P_NONE;
            escapes++;
            hitTimes.clear();
            banner("stage.drive.phew");
        }
        if (police != P_NONE) atEnd = false;
        if (!finished && atEnd && stopAt == stopSeg * SEG) {
            finished = true;
            result = kind == PLANE ? R_LANDED : R_SCHOOL;
        } else if (!finished && atEnd && stopAt == airportSeg * SEG) {
            finished = true;
            result = R_AIRPORT;
        }

        // lane change and jumps
        float tx = LANES[lane];
        float step = 4.5f * dt * grip() * (slideTime > 0 ? 0.2f : 1f); // on oil the steering hardly bites
        playerX += Math.max(-step, Math.min(step, tx - playerX));
        if (slideTime > 0) { // an oil slick: the car drifts sideways for a moment, then the steering takes it back
            slideTime -= dt;
            playerX = Math.max(-0.8f, Math.min(0.8f, playerX + slideDir * 1.3f * dt * Math.min(1f, slideTime * 3f)));
            if (rnd.nextInt(6) == 0) splash(1);
        }
        announceClosures(pz / SEG);
        if (jumpY > 0 || jumpVy > 0) {
            jumpVy -= 320 * dt;
            jumpY += jumpVy * dt;
            if (jumpY <= 0) {
                jumpY = 0;
                jumpVy = 0;
                game.shake = kind == JEEP ? 0.18f : 0.1f;
                if (moto) landTricks();
                if (kind == JEEP || envA == E_RAIN) splash(kind == JEEP ? 9 : 5);
            }
        }
        Seg here = segs.get(segIndex(pz));
        skyOffset += here.curve * speed / maxSpeed * dt * 0.02f;

        for (Item b : birds) { // birds and barrels swing between their lane and another place
            b.offset = b.base + b.swing * (0.5f - 0.5f * (float) Math.cos(time * (b.kind == I_BARREL ? 2.2f : 1.3f) + b.phase));
        }
        updateSpecials(pz);
        if (kind == JEEP) updateCritters(dt, pz);
        collide(here);
        nearObstacles(pz);
        spawnTraffic(dt, pz);
        updateTraffic(dt);
        updateFx(dt);
    }

    /** How many closed lanes (a choice: the safe lane or the slick with a fruit) the road has. */
    int closureCount() {
        return closureSegs.size();
    }

    /** The lane closed banner when a closed lane is near: the player chooses a lane in time. */
    private void announceClosures(float pseg) {
        if (closuresAnnounced < closureSegs.size() && pseg >= closureSegs.get(closuresAnnounced) - 34) {
            if (pseg < closureSegs.get(closuresAnnounced)) banner("stage.drive.lane_closed", T_WARN);
            closuresAnnounced++;
        }
    }

    // ------------------------------------------------------------------ the safari

    /** The speed the jeep may have for the animal being watched: it eases down, crawls, and waits at the hold spot. */
    private float safariLimit(float pz) {
        if (safari == null || safariPhase == SF_WAVE) return Float.MAX_VALUE;
        float dist = safari.seg * SEG - pz;
        float room = dist - SAFARI_HOLD * SEG;
        float cap = dist > SAFARI_NEAR * SEG ? SAFARI_EASE : SAFARI_CRAWL;
        float brake = room <= 0 ? 0 : (float) Math.sqrt(2 * 2600 * room);
        return Math.min(cap, brake);
    }

    /** How hard the jeep brakes for the animal: gently, but enough to be at the hold spot even when it was fast (the moto). */
    private float safariDecel(float pz) {
        float room = safari.seg * SEG - pz - SAFARI_HOLD * SEG;
        float need = room <= 1 ? 40000 : speed * speed / (2 * room) * 1.15f;
        return Math.max(3600, Math.min(40000, need));
    }

    /** Wakes the animals ahead, walks them to their viewing spot beside the road, and runs the safari of the nearest one. */
    private void updateCritters(float dt, float pz) {
        float pseg = pz / SEG;
        for (Critter c : critters) {
            if (c.state == 0 && pseg >= c.seg - ANIMAL_TRIGGER && pseg < c.seg + 4) {
                c.state = c.speed > 0 ? 1 : 2;
                if (c.type == A_MONKEY && c.leader) throwBananas(pseg);
            }
            c.wave -= dt;
            if (c.state != 1) continue;
            float target = c.retreat ? c.startX * 1.25f : c.viewX;
            float step = c.speed * (c.retreat ? 1.4f : 1f) * dt, gap = target - c.it.offset;
            if (Math.abs(gap) <= step) { // it stands there (or is gone back into the bush)
                c.it.offset = target;
                c.state = 2;
            } else {
                c.it.offset += Math.signum(gap) * step;
            }
        }
        updateSafari(dt, pz);
    }

    private void updateSafari(float dt, float pz) {
        float pseg = pz / SEG;
        safariFocus += ((safari != null && safariPhase != SF_WAVE ? 1f : 0f) - safariFocus) * Math.min(1f, dt * 4f);
        if (safari == null) {
            float start = SAFARI_START + speed * 0.45f / SEG; // a fast jeep (the moto) starts to ease down earlier
            for (Critter c : critters) {
                if (!c.leader || c.done || c.state == 0) continue;
                float dist = c.seg - pseg;
                if (dist <= SAFARI_HOLD) { // passed by (never happens on a normal drive)
                    c.done = true;
                } else if (dist <= start) {
                    safari = c;
                    safariPhase = SF_WATCH;
                    watchTime = 0;
                    if (c.type == A_ELEPHANT) elephantSlowdowns++;
                    animalYields++;
                    break;
                }
            }
            return;
        }
        float dist = safari.seg - pseg;
        if (safariPhase == SF_WATCH) {
            watchTime += dt;
            boolean close = dist <= SAFARI_NEAR && speed <= SAFARI_CRAWL * 1.6f;
            if (watchTime >= SAFARI_WATCH && (close || watchTime >= SAFARI_PATIENCE)) {
                announce(safari.type);
                safariPhase = SF_CARD;
            }
        } else if (safariPhase == SF_CARD) {
            cardShown += dt;
            if (cardTime <= 0 && cardShown >= CARD_MIN) { // the lesson is over: the animal waves, the jeep goes on
                safariPhase = SF_WAVE;
                setGroup(safari, g -> {
                    g.wave = Math.max(g.wave, WAVE_TIME);
                    g.retreat = true;
                    if (g.speed > 0) g.state = 1;
                });
                if (!safari.photographed) animalSound(safari.type);
            }
        } else {
            if (safari.wave <= 0) {
                safari.done = true;
                safarisDone++;
                safari = null;
                safariPhase = SF_NONE;
            }
        }
    }

    private void setGroup(Critter lead, java.util.function.Consumer<Critter> what) {
        for (Critter k : critters) if (k.group == lead.group) what.accept(k);
    }

    private void animalSound(int type) {
        switch (type) {
            case A_MONKEY: game.sounds.add(Game.S_LAUGH); break;
            case A_ELEPHANT: game.sounds.add(Game.S_HONK); break;
            case A_JAGUAR: case A_LION: game.sounds.add(Game.S_MEOW); break;
            default: game.sounds.add(Game.S_BOING); break;
        }
    }

    /** True while the camera button shows: the animal is on screen and its photo was not taken yet. */
    boolean photoOpen() {
        if (safari == null || safari.photographed || finished) return false;
        return safariPhase == SF_CARD || (safariPhase == SF_WATCH && safari.seg - (z + PLAYER_Z) / SEG <= SAFARI_NEAR);
    }

    /** The photo of the animal being watched: a flash, coins, one more picture in the album. Once per animal. */
    boolean takePhoto() {
        if (!photoOpen()) return false;
        setGroup(safari, g -> {
            g.photographed = true;
            g.wave = Math.max(g.wave, WAVE_TIME);
        });
        photos++;
        flashTime = 0.45f;
        game.coins += PHOTO_COINS;
        coinsHere += PHOTO_COINS;
        game.sounds.add(Game.S_UNLOCK);
        animalSound(safari.type);
        banner("stage.drive.photo");
        sparkles(8);
        return true;
    }

    /** Where the camera button is (screen units). */
    float photoX() {
        return 30 + game.safeL;
    }

    /** The monkey throws three bananas that land on the road a little ahead: harmless, only funny (and a coin). */
    private void throwBananas(float pseg) {
        for (int k = 0; k < 3; k++) {
            int sg = (int) pseg + 18 + k * 7;
            if (sg >= stopSeg - 20 || sg >= segs.size() - 5 || isBridge(sg)) continue;
            bananasThrown++;
            Item b = item(sg, I_BANANA, LANES[rnd.nextInt(3)]);
            b.phase = time + k * 0.15f;
        }
    }

    /** The name in Portuguese, English and Spanish: a banner and the phone voice (the same queue the stages use). */
    private void announce(int type) {
        namesSaid.add(ANIMAL_EN[type]);
        game.voice.add(new String[]{"pt", ANIMAL_PT[type]});
        game.voice.add(new String[]{"en", ANIMAL_EN[type]});
        game.voice.add(new String[]{"es", ANIMAL_ES[type]});
        card = new String[]{ANIMAL_PT[type], ANIMAL_EN[type], ANIMAL_ES[type]};
        cardTime = CARD_TIME;
        cardShown = 0;
        sparkles(3);
    }

    /** How many walking or flying animals came to the roadside to be seen already. */
    int crossed() {
        int c = 0;
        for (Critter k : critters) if (k.speed > 0 && k.state == 2) c++;
        return c;
    }

    private void updateLight(float dt, float stopAt, float pz) {
        waiting = stopAt >= 0 && speed < 40 && !lightGreen && pz < lightSeg * SEG;
        if (waiting) {
            stoppedTime += dt;
            if (stoppedTime > 1.6f) {
                lightGreen = true;
                game.sounds.add(Game.S_GREEN);
                placeTraffic(lightSeg + 40, lightSeg + 260, Math.round(5 * game.chapter.difficulty));
            }
        }
        if (!airportAnnounced && toAirport() && pz > (airportSeg - 95) * SEG) {
            airportAnnounced = true;
            banner("stage.drive.airport");
        }
    }

    /** Take off once fast on the runway, fly at cruise height, glide down to the landing runway. */
    private void updateAltitude(float dt, float pz) {
        float seg = pz / SEG;
        float want;
        if (seg >= landSeg - 80) want = CRUISE * Math.max(0f, Math.min(1f, (landSeg + 4 - seg) / 80f));
        else want = speed > 3600 ? CRUISE : 0;
        float rate = seg >= landSeg - 80 ? 4000 : 520;
        float before = altitude;
        altitude += Math.max(-rate * dt, Math.min(rate * dt, want - altitude));
        if (before <= 0 && altitude > 0) game.sounds.add(Game.S_WHOOSH);
        if (before > 0 && altitude <= 0) {
            game.shake = 0.25f;
            game.sounds.add(Game.S_SKID);
            banner("stage.drive.landing");
        }
    }

    /** Height of the vehicle above the ground, for things floating in the air. */
    float bodyHeight() {
        return kind == PLANE ? altitude : jumpY;
    }

    private void collide(Seg s) {
        for (Item it : s.items) {
            if (it.kind == I_PUDDLE) {
                if (it.phase == 0 && jumpY < 4 && Math.abs(it.offset - playerX) < 0.4f) {
                    it.phase = 1;
                    splash(8);
                    game.shake = Math.max(game.shake, 0.08f);
                    game.sounds.add(Game.S_WHOOSH);
                }
                continue;
            }
            if (it.kind == I_HOLE || it.kind == I_OIL) { // harmless: it only slows you or makes you slide, a jump goes over it
                if (it.phase == 0 && jumpY < 4 && Math.abs(it.offset - playerX) < 0.34f) {
                    it.phase = 1;
                    if (it.kind == I_HOLE) {
                        holes++;
                        speed *= 0.6f;
                        game.shake = Math.max(game.shake, 0.22f);
                        game.sounds.add(Game.S_BOING);
                        banner("stage.drive.pothole", T_WARN);
                        splash(5);
                    } else {
                        oils++;
                        slideTime = 0.9f;
                        slideDir = it.offset < playerX || (it.offset == playerX && rnd.nextBoolean()) ? 1 : -1;
                        game.sounds.add(Game.S_SKID);
                        banner("stage.drive.oil", T_WARN);
                    }
                }
                continue;
            }
            if (it.kind == I_BANANA) { // thrown by a monkey: it lands with a splat, picking it up is only a laugh and a coin
                if (!it.gone && time - it.phase > BANANA_FALL && Math.abs(it.offset - playerX) < PICK) {
                    it.gone = true;
                    bananas++;
                    game.coins++;
                    game.coinPop = 0.2f;
                    game.sounds.add(Game.S_BOING);
                    sparkles(5);
                }
                continue;
            }
            if (it.kind == I_MOTO) {
                if (!it.gone && Math.abs(it.offset - playerX) < PICK + 0.1f) {
                    it.gone = true;
                    startMoto();
                }
                continue;
            }
            if (it.gone || (it.kind >= I_TREE && it.kind != I_WORKS && it.kind != I_BARREL && it.kind != I_LOG)) continue;
            float d = Math.abs(it.offset - playerX);
            boolean obstacle = solid(it.kind);
            float reach = obstacle ? HIT : (it.kind == I_COIN && game.magnetOn() ? 0.9f : PICK); // the magnet reaches the next lanes
            if (d > reach) continue;
            switch (it.kind) {
                case I_COIN:
                    if (!MotoTricks.reaches(jumpY, it.lift)) break; // an arc coin hangs in the air: jump to take it
                    it.gone = true;
                    game.coins++;
                    game.coinPop = 0.2f;
                    coinsHere++;
                    game.sounds.add(Game.S_COIN);
                    sparkles(4);
                    break;
                case I_FRUIT:
                    it.gone = true;
                    fruitsHere++;
                    game.addFruit();
                    sparkles(6);
                    break;
                case I_TICKET:
                    it.gone = true;
                    ticketsHere++;
                    game.tickets++;
                    game.ticketPop = 0.3f;
                    game.sounds.add(Game.S_TICKET);
                    sparkles(8);
                    if (game.tickets == Game.TICKETS_FOR_PLANE) {
                        game.sounds.add(Game.S_UNLOCK);
                        game.ticketPop = 1.2f;
                        banner("stage.drive.plane");
                    }
                    break;
                case I_CONE:
                case I_ROCK:
                case I_WORKS:
                case I_BARREL:
                case I_LOG:
                    if (moto ? MotoRules.clears(it.kind, jumpY) : jumpY > 4) break;
                    it.gone = true;
                    hit();
                    Fx f = fx(it.kind == I_ROCK || it.kind == I_LOG ? 3 : it.kind == I_WORKS ? 7 : it.kind == I_BARREL ? 8 : 1);
                    f.vx = (it.offset < playerX ? -1 : 1) * 160;
                    f.vy = -160;
                    break;
                case I_MOUNTAIN:
                case I_BALLOON:
                    if (kind == PLANE && altitude < CRUISE * 0.5f) break;
                    it.gone = it.kind == I_BALLOON; // the balloon floats away, the mountain stays
                    hit();
                    break;
                case I_BIRD:
                    if (altitude < CRUISE * 0.5f) break;
                    it.gone = true;
                    hit();
                    game.sounds.add(Game.S_TWEET);
                    for (int k = 0; k < 6; k++) {
                        Fx fe = fx(2);
                        fe.y = 110;
                        fe.vx = rnd.nextFloat() * 160 - 80;
                        fe.vy = -80 - rnd.nextFloat() * 60;
                    }
                    break;
                case I_RAMP:
                    if (jumpY > 0) break;
                    it.gone = true;
                    jumpVy = moto ? MotoTricks.RAMP_VY : kind == JEEP ? 215 : 165; // on the bike a ramp is a real jump
                    jumpY = 0.1f;
                    game.sounds.add(Game.S_BOING);
                    break;
                case I_BOOST:
                    it.gone = true;
                    boostTime = moto ? MotoTricks.padTurbo(boostTime) : 1.6f; // the pad gives the bike a short free turbo
                    game.sounds.add(Game.S_DASH);
                    break;
                default:
                    break;
            }
        }
    }

    /** The police car keeps closer while you bump into things; dodge and drive well to get away. */
    private void updatePolice(float dt, float pz) {
        if (police == P_CHASE) {
            policeTime += dt;
            if (speed > 2000) policeGap += 0.035f * dt;
            int seg = segIndex(pz);
            if (seg != lastSeg) { // an obstacle passed without touching it: a little further away
                lastSeg = seg;
                for (Item it : segs.get(seg).items) {
                    if (!it.gone && (it.kind == I_CONE || it.kind == I_ROCK || it.kind == I_WORKS) && Math.abs(it.offset - playerX) > HIT) policeGap += 0.035f;
                }
            }
            if (policeGap >= 1) {
                police = P_NONE;
                escapes++;
                hitTimes.clear();
                banner("stage.drive.phew");
                game.sounds.add(Game.S_GREEN);
            }
        } else if (police == P_STOPPED) {
            policeTime += dt;
            if (speed < 40 && policeTime > 2.8f) {
                finished = true;
                result = R_CAUGHT;
            }
        }
    }

    void hit() {
        if (spinTime > 0) return;
        if (game.powers.useShield()) { // the shield power takes the bump
            spinTime = 0.4f;
            game.sounds.add(Game.S_BOING);
            banner("stage.drive.shield");
            return;
        }
        if (cityCar() && police == P_NONE) {
            hitTimes.add(time);
            while (!hitTimes.isEmpty() && time - hitTimes.get(0) > POLICE_WINDOW) hitTimes.remove(0);
            if (hitTimes.size() >= HITS_FOR_POLICE) {
                police = P_CHASE;
                policeGap = 0.45f;
                policeTime = 0;
                banner("stage.drive.police");
            }
        } else if (police == P_CHASE) {
            policeGap -= 0.32f;
            if (policeGap <= 0) {
                police = P_STOPPED;
                policeTime = 0;
                banner("stage.drive.fine");
                game.sounds.add(Game.S_POLICE);
                game.coins -= Math.min(10, game.coins);
            }
        }
        hits++;
        cleanTime = 0;
        level = Math.max(0, level - 2); // a bump costs two steps, not all of them
        spinTime = moto ? MotoRules.STAGGER : 0.9f;
        game.shake = 0.3f;
        if (moto) { // gentle: a few coins and a short wobble, the ride goes on
            motoRules.crash();
            motoCrashes++;
            game.coins -= MotoRules.coinLoss(game.coins);
        } else {
            game.coins -= Math.min(3, game.coins);
        }
        game.sounds.add(Game.S_SKID);
        game.sounds.add(Game.S_BUMP);
    }

    private void updateTraffic(float dt) {
        float pz = z + PLAYER_Z;
        // before the light turns green no car goes past it; near the airport and the school the road is free
        float limit = lightGreen ? (stopSeg - 60) * SEG : (lightSeg - 8) * SEG;
        if (toAirport()) limit = Math.min(limit, (airportSeg - 30) * SEG);
        for (int i = traffic.size() - 1; i >= 0; i--) {
            Traffic t = traffic.get(i);
            float before = t.z;
            if (t.type == T_BUS) moveBus(t, dt);
            else t.z += t.speed * dt;
            if (t.type == T_CAR && t.z > before && (carMask(t.z, t) | (1 << laneOf(t.offset))) == 7) t.z = before; // it waits: it would close the last free lane
            if (t.nimble) laneChange(t, dt, pz);
            if (t.z < z - 2 * SEG || t.z >= limit) { // left behind, or turned into a side street
                traffic.remove(i);
                continue;
            }
            float dz = t.z - pz;
            if (!t.passed && t.z < pz) { // the car is behind now
                t.passed = true;
                if (!t.hit) {
                    overtakes++;
                    float dx = Math.abs(t.offset - playerX);
                    if (dx > HIT + 0.05f && dx < 0.52f && jumpY < 6 && speed > 1500) nearMiss();
                    if (overtakes % 10 == 0) bannerText(Lines.get("stage.drive.overtook", "n", String.valueOf(overtakes)), T_GOOD);
                    if (overtakes >= goal) goalReached();
                }
            }
            if (!t.hit && jumpY < 6 && dz > -80 && dz < 120 && Math.abs(t.offset - playerX) < HIT + 0.05f) {
                t.hit = true;
                hit();
                game.sounds.add(Game.S_HONK);
            }
        }
    }

    /** A nimble car ahead blinks, then slides to the next lane if that leaves a free lane; it never does it close to the player. */
    private void laneChange(Traffic t, float dt, float pz) {
        if (t.changed) return;
        float dz = t.z - pz;
        if (t.slide > 0) { // sliding over
            t.slide = Math.min(1f, t.slide + dt / CHANGE_TIME);
            float k = t.slide * t.slide * (3 - 2 * t.slide);
            t.offset = t.fromOffset + (t.toOffset - t.fromOffset) * k;
            if (t.slide >= 1f) {
                t.changed = true;
                t.offset = t.toOffset;
                laneChanges++;
            }
            return;
        }
        if (t.blink > 0) {
            t.blink -= dt;
            if (t.blink <= 0) {
                t.blink = 0;
                t.slide = 0.001f;
            }
            return;
        }
        if (dz > CHANGE_FROM * SEG || dz < 0) return;
        if (dz < CHANGE_TO * SEG) { // too close now: it stays where it is
            t.changed = true;
            return;
        }
        int cur = laneOf(t.offset), to = cur == 0 ? 1 : cur == 2 ? 1 : (rnd.nextBoolean() ? 0 : 2);
        if ((busyMask(t.z, t) | (1 << to) | (1 << cur)) == 7) return; // it would use two lanes and leave none free: maybe later
        t.fromOffset = t.offset;
        t.toOffset = LANES[to];
        t.blink = BLINK_TIME;
    }

    static int laneOf(float offset) {
        int best = 0;
        for (int l = 1; l < 3; l++) if (Math.abs(LANES[l] - offset) < Math.abs(LANES[best] - offset)) best = l;
        return best;
    }

    /** The overtaking goal: enough cars passed gives a little prize and a bigger goal. */
    private void goalReached() {
        goalsDone++;
        goal = overtakes + GOAL_STEP + 2 * goalsDone;
        game.coins += 5;
        game.coinPop = 0.4f;
        game.addFruit();
        fruitsHere++;
        game.sounds.add(Game.S_TICKET);
        banner("stage.drive.goal", T_GOOD);
        sparkles(16);
    }

    private void updateEnv(float dt, float pz) {
        float pseg = pz / SEG;
        int a = 0;
        for (int i = 0; i < sections.size(); i++) if (pseg >= sections.get(i).start) a = i;
        Section s = sections.get(a);
        envA = s.env;
        if (a + 1 < sections.size() && pseg > s.end - FADE_SEGS) {
            float p = Math.max(0f, Math.min(1f, (pseg - (s.end - FADE_SEGS)) / FADE_SEGS));
            envFade = p * p * (3 - 2 * p);
            envB = sections.get(a + 1).env;
        } else {
            envFade = 0;
            envB = envA;
        }
        int upcoming = envFade > 0.4f ? envB : envA;
        if (upcoming != envShown) {
            envShown = upcoming;
            boolean jungleRain = kind == JEEP && upcoming == E_RAIN;
            banner(jungleRain ? "stage.drive.rain_jungle" : ENV_BANNER[upcoming], upcoming);
            envIconTime = 3f;
        }
        envIconTime -= dt;
        inTunnel = segs.get(segIndex(pz)).tunnel;
        updateStructures(pseg);
    }

    /** Announces the structures ahead and tells which one is over (or under) the player now. */
    private void updateStructures(float pseg) {
        underStruct = S_NONE;
        underDepth = 0;
        for (Structure st : structures) {
            if (!st.announced && pseg >= st.start - 30 && pseg < st.start) {
                st.announced = true;
                banner(STRUCT_BANNER[st.type]);
                if (st.type == S_RAIL) say("TRAIN", "TREN");
                else if (st.type == S_RIVER) say("BRIDGE", "PUENTE");
                else if (st.type == S_GALLERY) say("TUNNEL", "TÚNEL");
            }
            if (!st.passed && pseg > st.end + 1) {
                st.passed = true;
                if (st.type != S_GALLERY) bridgesPassed++;
            }
            if (pseg >= st.start && pseg <= st.end + 1) {
                underStruct = st.type;
                underDepth = Math.min(1f, (pseg - st.start) / (st.end + 1 - st.start));
                if (st.type == S_RAIL && Math.abs(trainX(st, pseg)) < 2.6f) {
                    game.shake = Math.max(game.shake, 0.12f); // the train rumbles over the head
                    trainShake = 0.3f;
                }
            }
        }
    }

    private void say(String en, String es) {
        game.voice.add(new String[]{"en", en});
        game.voice.add(new String[]{"es", es});
    }

    /** Where the train is (road widths from the middle of the road) when the player is at pseg: it crosses as you get there. */
    static float trainX(Structure st, float pseg) {
        return (pseg - (st.start + st.end) / 2f) * 0.25f;
    }

    /** The bus drives to its stop, waits with the doors open, then leaves. */
    private void moveBus(Traffic t, float dt) {
        float dist = t.stopZ - t.z;
        float target;
        if (t.wait > 0 && dist < 60) {
            target = 0;
            t.wait -= dt;
        } else if (t.wait > 0) {
            target = Math.min(t.speed, (float) Math.sqrt(2 * 700 * Math.max(0, dist)) + 30);
        } else {
            target = t.speed;
        }
        t.vz = target > t.vz ? Math.min(target, t.vz + 500 * dt) : target;
        t.z += t.vz * dt;
    }

    /** A tractor or a bus appears far ahead when the player is 100 segments from its starting place. */
    private void updateSpecials(float pz) {
        for (Special sp : specials) {
            if (sp.done || pz < (sp.seg - 100) * SEG) continue;
            if (!laneSafe(sp.seg * SEG, sp.lane, null) && pz < (sp.seg - 40) * SEG) continue; // not now: it would close the last free lane
            sp.done = true;
            if (pz > sp.seg * SEG) continue; // already past: it never shows
            Traffic t = new Traffic();
            t.z = sp.seg * SEG;
            t.offset = LANES[sp.lane];
            t.type = sp.type;
            t.look = sp.type == T_TRACTOR ? L_TRACTOR : L_STOPBUS;
            if (sp.type == T_TRACTOR) {
                t.speed = 900;
            } else {
                t.speed = 1500;
                t.vz = 1500;
                t.stopZ = sp.stopSeg * SEG;
                t.wait = 6f;
            }
            traffic.add(t);
        }
    }

    // ------------------------------------------------------------------ the motorbike

    /** The glowing MOTO pickup: the vehicle becomes a fast motorbike for a while (picking another one refills the time). */
    void startMoto() {
        motoPickups++;
        motoTime = MOTO_TIME;
        if (!moto) {
            motoRules.reset();
            motoPose.reset();
            motoTricks.reset();
            placeMotoCourse();
        }
        boostTime = Math.max(boostTime, 1.4f);
        if (!moto) {
            moto = true;
            say("MOTORBIKE", "MOTO");
        }
        banner("stage.drive.moto");
        game.sounds.add(Game.S_DASH);
        game.sounds.add(Game.S_HONK);
        game.shake = Math.max(game.shake, 0.15f);
        sparkles(14);
    }

    /** Back to the car, with a sparkle. */
    void endMoto() {
        moto = false;
        motoTime = 0;
        wheelie = 0;
        gasHeld = false;
        motoRules.reset();
        motoTricks.reset();
        motoSwipe.cancel();
        staggerTime = 0;
        motoEnded++;
        backTime = 1.2f;
        banner(kind == JEEP ? "stage.drive.back_jeep" : "stage.drive.back_car");
        game.sounds.add(Game.S_GREEN);
        sparkles(18);
    }

    /** Things that block a lane: the player must go around them (or jump over them). */
    static boolean solid(int kind) {
        return kind == I_CONE || kind == I_ROCK || kind == I_LOG || kind == I_MOUNTAIN || kind == I_BIRD || kind == I_BALLOON || kind == I_WORKS || kind == I_BARREL;
    }

    /** Lanes (bit 0 left, bit 2 right) blocked by solid items in this segment, counting how far swinging ones roam. */
    int blockedMask(int idx) {
        int m = 0;
        for (Item it : segs.get(idx).items) {
            if (it.gone || !solid(it.kind)) continue;
            boolean swings = it.kind == I_BIRD || it.kind == I_BARREL;
            float lo = swings ? Math.min(it.base, it.base + it.swing) : it.offset, hi = swings ? Math.max(it.base, it.base + it.swing) : it.offset;
            for (int l = 0; l < 3; l++) if (LANES[l] >= lo - 0.28f && LANES[l] <= hi + 0.28f) m |= 1 << l;
        }
        return m;
    }

    /** The light bulb button before a tunnel or the night; it turns the lights on by itself (dim) after a moment. */
    private void updateLights(float dt, float pz) {
        float pseg = pz / SEG;
        boolean wanted = false;
        for (Zone z : zones) {
            if (z.open) continue; // an open gallery is not dark
            if (!z.prompted && pseg >= z.start - PROMPT_SEGS && pseg < z.start) {
                z.prompted = true;
                if (lights < 2) {
                    bulb = true;
                    bulbTime = 0;
                }
            }
            if (pseg >= z.start - PROMPT_SEGS && pseg <= z.end + 4) wanted = true;
        }
        lightsTime += dt;
        if (bulb) {
            bulbTime += dt;
            if (bulbTime >= AUTO_LIGHTS) {
                bulb = false;
                if (lights < 1) setLights(1);
            }
        }
        if (!wanted) {
            bulb = false;
            lights = 0;
        }
    }

    /** A tap on the round button (screen units). Returns true when the button took the tap; otherwise steer as usual. */
    boolean tapAt(float px, float py) {
        if (finished) return false;
        if (photoOpen() && Math.hypot(px - photoX(), py - PHOTO_Y) <= PHOTO_HIT) return takePhoto();
        if (moto && Game.inside(jumpRect(), px, py)) {
            jumpOrTrick();
            return true;
        }
        if (moto && Game.inside(gasRect(), px, py)) {
            gasHeld = true;
            return true;
        }
        if (!bulb) return false;
        if (Math.abs(px - game.viewW / 2f) > BULB_HIT || Math.abs(py - BULB_Y) > BULB_HIT) return false;
        bulb = false;
        setLights(2);
        return true;
    }

    // ------------------------------------------------------------------ the motorbike controls

    /** The JUMP button {x, y, w, h}: a tap hops over low logs and cones. */
    float[] jumpRect() {
        float cx = MotoButtonLayout.jumpX(game.viewW, game.safeR);
        return new float[]{cx - MOTO_BTN_HIT, MOTO_JUMP_Y - MOTO_BTN_HIT, 2 * MOTO_BTN_HIT, 2 * MOTO_BTN_HIT};
    }

    /** The speed of the bike as a share of its top speed, 0..1 (the lines and the low camera use it). */
    float moto01() {
        return MotoTricks.speed01(speed, maxSpeed * MOTO_SPEED * 1.3f);
    }

    /** The JUMP button: a hop on the road, a trick (a flip, then a wheelie) in the air. */
    boolean jumpOrTrick() {
        jumpFlash = 0.18f;
        if (!moto || finished) return false;
        if (jumpY > 0 || jumpVy > 0) return trick(false);
        return jump();
    }

    /** A trick in the air: the flip (or the next trick when wheelie is true: the wheelie). Returns true when it started. */
    boolean trick(boolean wheelie) {
        if (!moto || finished) return false;
        boolean started = wheelie ? motoTricks.start(MotoTricks.Trick.WHEELIE, jumpY) : motoTricks.startNext(jumpY);
        if (started) game.sounds.add(Game.S_WHOOSH);
        return started;
    }

    /** A finger went down on the road of the ride (not on a button): a drag steers and a swipe is a trick. */
    void motoDown(float px, float py) {
        motoSwipe.down(px, py);
    }

    void motoMove(float px, float py) {
        if (!moto || finished) return;
        act(motoSwipe.move(px, py), px);
    }

    void motoUp(float px) {
        if (!moto || finished) return;
        act(motoSwipe.up(), px);
    }

    private void act(SwipeInput.Gesture g, float px) {
        switch (g) {
            case LEFT: tap(-1); break;
            case RIGHT: tap(1); break;
            case UP: if (jumpY > 0 || jumpVy > 0) trick(false); else jump(); break;
            case DOWN: trick(true); break;
            case TAP: tap(px < game.viewW / 2f ? -1 : 1); break;
            default: break;
        }
    }

    /** What a landing gives: coins for the clean tricks and a gentle stagger for a trick cut short (never a crash). */
    private void landTricks() {
        MotoTricks.Landing l = motoTricks.land();
        if (l.coins > 0) {
            game.coins += l.coins;
            motoTrickCoins += l.coins;
            game.coinPop = 0.4f;
            game.sounds.add(Game.S_COIN);
            sparkles(10);
        }
        if (l.stagger > 0) staggerTime = l.stagger;
    }

    /**
     * The ride course: along the road of the ride, a ramp with an arc of coins above it and a boost pad after the landing, again
     * and again, on every lane in turn. It uses no random numbers (the road of a seed does not change).
     */
    private void placeMotoCourse() {
        int from = Math.max(segIndex(z + PLAYER_Z) + 24, motoCourseEnd), to = Math.min(segs.size() - 14, stopSeg - 40);
        from = Math.min(from, to);
        to = Math.min(to, from + (int) (MOTO_TIME * maxSpeed * MOTO_SPEED * 1.3f / SEG));
        int cycle = 0;
        for (int a = from; a + MotoTricks.PAD_AT + 6 < to; a += MotoTricks.COURSE_CYCLE, cycle++) {
            int end = a + MotoTricks.PAD_AT + 6;
            if (courseBlocked(a - 6, end + 6)) continue;
            int lane = MotoTricks.courseLane(cycle);
            clearSolids(a - 4, a + 3);
            clearSolids(a + MotoTricks.PAD_AT - 3, a + MotoTricks.PAD_AT + 3);
            plainItem(a + MotoTricks.RAMP_AT, I_RAMP, LANES[lane], 0);
            for (int k = 0; k < MotoTricks.ARC_COINS; k++) {
                plainItem(a + MotoTricks.ARC_FROM + k * MotoTricks.ARC_STEP, I_COIN, LANES[lane], MotoTricks.arcLift(k, MotoTricks.ARC_COINS));
            }
            plainItem(a + MotoTricks.PAD_AT, I_BOOST, LANES[(lane + 1) % 3], 0);
            motoCourseEnd = end;
        }
    }

    private boolean courseBlocked(int a, int b) {
        if (nearStruct(a, b)) return true;
        if (cityCar() && (b > lightSeg - 20 && a < lightSeg + 10 || b > airportSeg - 40 && a < airportSeg + 10)) return true;
        if (kind == JEEP && b >= bridgeStart - 20 && a <= bridgeEnd + 10) return true;
        for (Zone zn : zones) if ((zn.tunnel || zn.open) && b > zn.start - 14 && a < zn.end + 14) return true;
        return false;
    }

    private void clearSolids(int a, int b) {
        for (int i = Math.max(0, a); i <= Math.min(segs.size() - 1, b); i++) {
            segs.get(i).items.removeIf(it -> solid(it.kind) || it.kind == I_PUDDLE || it.kind == I_FLAG);
        }
    }

    /** An item that does not touch the random sequence. */
    private void plainItem(int seg, int itemKind, float offset, float lift) {
        Item it = new Item();
        it.kind = itemKind;
        it.offset = offset;
        it.base = offset;
        it.lift = lift;
        segs.get(seg).items.add(it);
    }

    /** The wheelie boost button {x, y, w, h}: hold it. */
    float[] gasRect() {
        float cx = MotoButtonLayout.gasX(game.viewW, game.safeR);
        return new float[]{cx - MOTO_BTN_HIT, MOTO_GAS_Y - MOTO_BTN_HIT, 2 * MOTO_BTN_HIT, 2 * MOTO_BTN_HIT};
    }

    /** A hop on the bike (only while riding it, only from the road). Returns true when the bike left the ground. */
    boolean jump() {
        if (!moto || finished || !motoRules.hop(jumpY, jumpVy)) return false;
        jumpVy = MotoRules.HOP_VY;
        jumpY = 0.1f;
        motoHops++;
        game.sounds.add(Game.S_WHOOSH);
        return true;
    }

    /** The finger is on the wheelie button (true) or left it (false). */
    void setGas(boolean held) {
        gasHeld = held;
    }

    /** The bike lean in degrees (positive to the right): the lane change and the curve. */
    float motoLean() {
        Seg here = segs.get(segIndex(z + PLAYER_Z));
        float lean = Math.max(-24f, Math.min(24f, (LANES[lane] - playerX) * 38 + here.curve * 2.4f));
        if (spinTime > 0) lean += (float) Math.sin(time * 28) * 16; // a hit: it wobbles
        return lean;
    }

    private void setLights(int l) {
        lights = l;
        lightsTime = 0;
        if (l < 2) return;
        game.sounds.add(Game.S_GREEN);
        sparkles(12);
        banner("stage.drive.headlights");
        // coins appear in the bright light
        int from = segIndex(z + PLAYER_Z) + 12, lane0 = rnd.nextInt(3);
        for (int k = 0; k < 9; k++) {
            int sg = from + k * 3;
            if (sg >= stopSeg - 30 || sg >= segs.size() - 10) break;
            item(sg, I_COIN, LANES[(lane0 + k / 3) % 3]);
            litCoins++;
        }
    }

    private void updateLevel(float dt) {
        if (kind == PLANE || spinTime > 0 || speed < 1500 || police == P_STOPPED) return;
        cleanTime += dt;
        if (cleanTime >= STEP_TIME && level < MAX_LEVEL) {
            cleanTime = 0;
            level++;
            maxLevel = Math.max(maxLevel, level);
            speedMul = 1f + 0.1f * level;
            banner("stage.drive.faster", T_MORE);
            game.sounds.add(Game.S_DASH);
        }
    }

    /** More and more cars on the city road as it goes on. */
    private void spawnTraffic(float dt, float pz) {
        if (!cityCar() || !lightGreen || police == P_STOPPED || finished) return;
        float p = progress();
        if (p < 0.25f) return;
        spawnTimer -= dt;
        if (spawnTimer > 0) return;
        spawnTimer = 4.5f - 2.5f * Math.min(1f, (p - 0.25f) / 0.6f) + rnd.nextFloat();
        float limit = (stopSeg - 60) * SEG;
        if (toAirport()) limit = Math.min(limit, (airportSeg - 30) * SEG);
        float tz = pz + 100 * SEG;
        if (tz > limit - 8 * SEG) return;
        int l = rnd.nextInt(3);
        for (Traffic o : traffic) if (Math.abs(o.z - tz) < 14 * SEG && Math.abs(o.offset - LANES[l]) < 0.1f) return;
        if (!laneSafe(tz, l, null)) return;
        traffic.add(newCar(tz, l));
    }

    /** A cone or a rock passing close beside the vehicle (not touching it) is a near miss. */
    private void nearObstacles(float pz) {
        int sg = segIndex(pz);
        if (sg == lastNearSeg) return;
        lastNearSeg = sg;
        if (speed < 1500 || jumpY > 4) return;
        for (Item it : segs.get(sg).items) {
            if (it.gone || (it.kind != I_CONE && it.kind != I_ROCK && it.kind != I_WORKS && it.kind != I_LOG)) continue;
            float dx = Math.abs(it.offset - playerX);
            if (dx > HIT + 0.05f && dx < 0.5f) nearMiss();
        }
    }

    private void nearMiss() {
        nearMisses++;
        nearStreak = time - lastNearTime < 5f ? nearStreak + 1 : 0; // close passes one after another pay a little more
        lastNearTime = time;
        int prize = 1 + Math.min(2, nearStreak);
        game.coins += prize - 1;
        banner(nearStreak >= 1 ? "stage.drive.almost_again" : "stage.drive.almost");
        game.coins++;
        game.coinPop = 0.2f;
        game.sounds.add(Game.S_COIN);
        sparkles(5);
        Fx f = fx(6);
        f.x = game.viewW / 2f + (playerX < 0 ? 34 : -34);
        f.y = Game.H - 56;
        f.vx = 0;
        f.vy = -38;
        f.life = 0.8f;
    }

    /** Mud (or water in the rain) thrown up by the wheels. */
    private void splash(int n) {
        for (int i = 0; i < n; i++) {
            Fx f = fx(4);
            f.x += rnd.nextFloat() * 80 - 40;
            f.y = Game.H - 14;
            f.vx = rnd.nextFloat() * 120 - 60;
            f.vy = -90 - rnd.nextFloat() * 110;
            f.life = 0.6f;
        }
    }

    private Fx fx(int kind) {
        Fx f = new Fx();
        f.kind = kind;
        f.x = game.viewW / 2f;
        f.y = Game.H - 30;
        f.life = 0.7f;
        fx.add(f);
        return f;
    }

    private void sparkles(int n) {
        for (int i = 0; i < n; i++) {
            Fx f = fx(0);
            if (kind == PLANE) f.y = 118;
            f.vx = rnd.nextFloat() * 160 - 80;
            f.vy = -60 - rnd.nextFloat() * 120;
            f.life = 0.5f;
        }
    }

    private void updateFx(float dt) {
        for (int i = fx.size() - 1; i >= 0; i--) {
            Fx f = fx.get(i);
            f.life -= dt;
            if (f.life <= 0) {
                fx.remove(i);
                continue;
            }
            f.x += f.vx * dt;
            f.y += f.vy * dt;
            f.vy += (f.kind == 2 ? 120 : f.kind == 6 ? 0 : 400) * dt;
        }
    }
}
