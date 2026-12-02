package com.g12k.papai;

import com.g12k.papai.input.TouchRouter;
import com.g12k.papai.progress.LanguageChoice;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * All the rules of the side scrolling part, and the hand-over to the driving part (Drive).
 * No Android classes here, so the tests run on a plain JVM.
 * Units: virtual pixels (the screen is always 180 pixels tall) and seconds.
 */
final class Game {
    // screen
    static final int H = 180;
    static final float GROUND = 150f;
    static final float PAIR_SCREEN_X = 80f;

    // movement
    static final float RUN = 88f;
    static final float AIR_RUN = 100f;
    static final float BOOST_SPEED = 150f;
    static final float JUMP_V = 235f;
    static final float GRAVITY_HOLD = 380f;
    static final float GRAVITY = 640f;
    static final float HOLD_MAX = 0.22f;
    static final float SPRING_V = 370f;
    static final float STOMP_V = 250f;
    static final float BUMP_TIME = 0.5f;
    static final float SAFE_TIME = 1.6f;
    static final float BOOST_TIME = 1.6f;

    // the journey: house, neighborhood, park, street (crossing), garage (truck), final neighborhood, school
    static final float START_X = 70f;
    static final float HOME_DOOR_X = 26f;
    static final float PARK_X = 1900f;
    static final float STREET_X = 3500f;
    static final float CURB_X = 3760f;
    static final float ROAD_START = 3775f;
    static final float ROAD_END = 3905f;
    static final float GARAGE_X = 4060f;
    static final float FINAL_X = 4200f;
    static final float STOP_X = 7200f;
    static final float SCHOOL_X = 7230f;
    static final float SCHOOL_DOOR_X = 7280f;
    static final int FRUITS_FOR_TRUCK = 12;
    static final int TICKETS_FOR_PLANE = 6;
    static final int FRUITS_FOR_CLASSIC_CAR = 8;
    // powers won in the bonus screens
    static final int POWER_NONE = Powers.NONE, POWER_MAGNET = Powers.MAGNET, POWER_SHIELD = Powers.SHIELD;

    // who takes the boy to school (chosen on the second screen)
    static final int C_PAPAI = 0, C_MAMAE = 1, C_VOVO_A = 2, C_VOVO_B = 3, C_VOVO = 4, C_TIA = 5, C_PEDRO = 6, C_BIA = 7, C_TRIO = 8, COMPANIONS = 9;
    /** Different people on the picker (the trio card reuses Pedro and Beatriz). */
    static final int PEOPLE = 8;
    // what the companion says (Companion.line): on a spring, a stomp, a boost, a bump
    static final int E_SPRING = 0, E_STOMP = 1, E_BOOST = 2, E_BUMP = 3;
    static final float INTRO_TIME = 1.0f;
    static final float AUTO_PRESS_TIME = 5f;
    static final float GREEN_DELAY = 1.5f;
    static final float END_PANEL_AT = 3.4f;

    /** TITLE, PICK (who takes me), MAP (the nodes of the phase), PLAY (one node), END (the phase is complete), DEV (validation menu). */
    enum Mode { TITLE, PICK, MAP, PLAY, END, DEV }

    /** CLEAR: the level clear card at the end of a run or an adventure, before the passage back to the map. */
    enum Phase { BONUS, STAGE, RUN, BOARD, DRIVE, ENDING, CLEAR }

    enum Cross { BEFORE, WAIT, PRESSED, GREEN, DONE }

    // thing kinds
    static final int COIN = 0, FRUIT = 1, BOX = 2, PUDDLE = 3, HOLE = 4, DOG = 5, MONSTER = 6, ZOMBIE = 7, THIEF = 8,
            SPRING = 9, BOOST = 10, LOOSE = 11, TRASH = 12, DOORBELL = 13, TRIKE = 14, BALL = 15, HOSE = 16, PIGEONS = 17;
    // decor kinds (drawn only)
    static final int D_HOME = 0, D_HOUSE = 1, D_TREE = 2, D_BUSH = 3, D_BUILDING = 4, D_LAMP = 5, D_SCHOOL = 6;
    // thief states
    static final int T_PEEK = 0, T_RUN = 1, T_GOT_COINS = 2, T_TRIPPED = 3, T_STOMPED = 4;
    // a stomped friend (zombie, monster): puff of stars, then gone
    static final int POOFED = 9;
    // particle kinds
    static final int P_SPARKLE = 0, P_LOST_COIN = 1, P_HEART = 2, P_CONFETTI = 3, P_DUST = 4, P_TEXT = 5, P_PLANK = 6, P_POOF = 7, P_CAT = 8, P_JUNK = 9, P_BIRD = 10;
    // sounds
    static final int S_COIN = 0, S_FRUIT = 1, S_JUMP = 2, S_BUMP = 3, S_STEAL = 4, S_BUTTON = 5, S_GREEN = 6, S_HOORAY = 7,
            S_BOING = 8, S_STOMP = 9, S_DASH = 10, S_UNLOCK = 11, S_HONK = 12, S_SKID = 13, S_BREAK = 14, S_WHOOSH = 15,
            S_BEEP = 16, S_GO = 17, S_TICKET = 18, S_TWEET = 19,
            S_TALK_LO = 20, S_TALK_HI = 21, S_DOORBELL = 22, S_MEOW = 23, S_CRASH = 24, S_POLICE = 25, S_LAUGH = 26;

    static final class Car {
        float y;
        int color;
    }

    int viewW = 320;
    /** The language of the speech lines; the title chip changes it and tells languageListener (the app saves it and reloads the catalog). */
    LanguageChoice language = LanguageChoice.DEFAULT;
    java.util.function.Consumer<LanguageChoice> languageListener;
    int safeL, safeR; // screen cutout (notch) margins, in virtual pixels: the HUD stays clear of them
    Mode mode = Mode.TITLE;
    Phase phase = Phase.RUN;
    float time, titleScroll;
    boolean muted;
    /** The 32 bit look: smoother sprites drawn at twice the resolution (the 16 bit look is the original pixels). */
    boolean hd;
    /** The phase being played (1..Chapter.COUNT) and the furthest one reached; saved on the phone. */
    int chapterNo = 1, bestChapter = 1;
    Chapter chapter;
    Weather weather;
    /** A new seed every trip: the car roads curve and climb differently each time. */
    long tripSeed = 11;
    boolean varyTracks = true; // tests turn it off to get the same roads
    /** The -dev build: a MENU chip on the title opens the validation menu. */
    boolean dev;
    final DevMenu devMenu = new DevMenu();
    /** The NOTA button and its requests (-dev build only), the note files, and the list screen open over the validation menu (null: the menu itself). */
    final DevNotes devNotes = new DevNotes();
    com.g12k.papai.notes.NoteStore noteStore = new com.g12k.papai.notes.MemoryNoteStore();
    DevPanel devPanel;
    /** Something was started from the validation menu: go back to it when it ends. */
    boolean devReturn;
    /** The validation menu started the skate ride on the street: it goes back to the menu when the ride is over. */
    boolean devSkate;
    /** The map of the phase being played (its nodes, the flags, the marker): see MapState. */
    MapState map;
    /** The flags of every phase (index 1..Chapter.COUNT, bit i = node i of Chapter.nodes), saved on the phone. */
    final int[] flags = new int[Chapter.COUNT + 1];
    /** The node being played, -1 when none (title, picker, map, validation menu). */
    int nodeAt = -1;
    /** The keys won in the runs (word complete) and the secret doors of the map already played (they keep a star). */
    final SecretKeys secretKeys = new SecretKeys(Chapter.COUNT);
    final SecretDoors secretDoors = new SecretDoors(Chapter.COUNT);
    /** The secret pad being played (null: none): it announces its bonus, the node it hangs on stays as it was. */
    SecretPad secretIn;
    private SecretPad secretPress;
    /** Tests: a bonus or a stage the node being played does not announce throws (nothing starts out of nowhere). */
    boolean strict;
    /** Goes up when the flags, the phase or the coins change: the app saves then. */
    volatile int saveVersion;
    /** The run of this node reached the school stop. */
    boolean arrived;
    /** Coins for every node played to the end (a replay too). */
    static final int NODE_COINS = 3;
    /** The journey tests: the RUA node played as the old continuous run, from the house to the school. */
    private boolean wholeRun;
    /** The passage back to the map has started. */
    private boolean leaving;
    /** The letters, trails and checkpoints of a run and the numbers of the clear card (see RunGoals). */
    final RunGoals goals = new RunGoals(this);
    /** The level clear card being shown (phase CLEAR), or null. */
    ClearCard clearCard;
    /** Every finger on the screen, by pointer id (the helicopter: one thumb steers, the other fires). */
    final TouchTracker touch = new TouchTracker();
    final TouchRouter router = new TouchRouter();
    /** Where the run of this node started (the house, or the park in RUA 2). */
    private float runStartX = START_X;
    private MapLayout layout;
    /** The pad under the finger when it went down on the map (-1: none), and whether the finger leads the marker. */
    private int mapPress = -1;
    private boolean mapFollow;
    /** The passage between two screens (circle closes, caption, circle opens). */
    final Transition transition = new Transition();
    /** The exit option: a house chip while playing and a confirm; the game is frozen only while it shows. */
    final Exit exit = new Exit();
    /** Famous places far away behind the houses, different every trip; they move at LANDMARK_PARALLAX of the camera. */
    static final float LANDMARK_PARALLAX = 0.3f;
    int[] landmarks = new int[0];
    float[] landmarkAt = new float[0];
    boolean[] landmarkSaid = new boolean[0];
    int landmarkShown = -1;
    float landmarkSign;
    /** The big "FASE 2: A FAZENDA" sign when the run starts. */
    float chapterSign;
    private boolean signShown;

    // the pair: x is the dad's left edge, the boy runs just behind holding his hand
    float x, feetY, vy, holdTime, walkAnim, bumpTime, safeTime, boostTime;
    boolean grounded, holding;
    int bumpKind = -1, combo;
    float kidOffset;
    float shake, squash, flash, coinPop, meterPop;

    int coins, fruits, stolen, stomps;
    int tickets;
    float ticketPop;
    float courseStart, courseSpan; // where the current vehicle course sits on the HUD path (0..1)
    boolean thiefDodged, crossRewarded, truckUnlocked, cameByTruck, cameByJeep, flew;
    float introTime, endTime, endPanelTime, boardTime, truckX, truckV;
    Cross cross;
    float crossTime, carTimer;
    Drive drive;

    int companion = C_PAPAI;
    float pickTime, reactCooldown, fearTime, backTime;
    /** Holding the back arrow: the pair walks back. */
    boolean backHeld, walkingBack;
    boolean truckLost, classicCarUnlocked, classicCarUsed, boardingClassicCar, cameByClassicCar;
    int classicCarFruits, policeStops;

    final List<Thing> things = new ArrayList<>();
    private final List<Thing> pending = new ArrayList<>();
    final List<Decor> decor = new ArrayList<>();
    final List<Car> cars = new ArrayList<>();
    final List<Integer> sounds = new ArrayList<>();
    /** Words to say aloud: {lang, text}, lang is "en", "es" or "pt". The view drains it like the sounds. */
    final List<String[]> voice = new ArrayList<>();
    final Random rnd = new Random(3);

    final Fx fx = new Fx(rnd);
    final Speech speech = new Speech(sounds);
    final Pranks pranks = new Pranks(this);
    /** Pedro's skateboard ride on the street. */
    final SkateRide skate = new SkateRide(this);
    final Powers powers = new Powers();
    final BonusFlow bonuses = new BonusFlow(this);
    private final Level level = new Level(this);

    /** The special stage being played (flight, taxi, bottle climb, police car, boss), and what comes after it. */
    Stage stage;
    private Runnable afterStage;
    static final float STAGE_CELEBRATION = 1.4f;
    /** The park, where the RUA node ends and RUA 2 starts (the first special stage was here before the map); TAXI_X is kept clear of obstacles too. */
    static final float BOTTLE_X = 2620f, TAXI_X = 4700f;
    boolean stagesOn = true; // the journey tests turn them off

    Game() {
        reset();
        mode = Mode.TITLE;
    }

    // ------------------------------------------------------------------ setup

    void reset() {
        x = START_X;
        feetY = GROUND;
        vy = 0;
        grounded = true;
        holding = false;
        walkAnim = 0;
        bumpTime = 0;
        safeTime = 0;
        boostTime = 0;
        bumpKind = -1;
        combo = 0;
        kidOffset = 0;
        shake = 0;
        squash = 0;
        flash = 0;
        fruits = 0;
        stolen = 0;
        stomps = 0;
        thiefDodged = false;
        crossRewarded = false;
        truckUnlocked = false;
        cameByTruck = false;
        cameByJeep = false;
        flew = false;
        tickets = 0;
        ticketPop = 0;
        reactCooldown = 0;
        fearTime = 0;
        backTime = 0;
        pranks.clear();
        backHeld = false;
        walkingBack = false;
        truckLost = false;
        classicCarUnlocked = false;
        classicCarUsed = false;
        boardingClassicCar = false;
        cameByClassicCar = false;
        classicCarFruits = 0;
        policeStops = 0;
        speech.clear();
        introTime = 0;
        endTime = -1;
        endPanelTime = 0;
        boardTime = 0;
        truckX = GARAGE_X;
        truckV = 0;
        phase = Phase.RUN;
        cross = Cross.BEFORE;
        crossTime = 0;
        carTimer = 0;
        drive = null;
        fx.clear();
        cars.clear();
        pending.clear();
        bonuses.clear();
        powers.clear();
        arrived = false;
        leaving = false;
        runStartX = START_X;
        chapterSign = 0;
        signShown = false;
        chapter = Chapter.of(chapterNo);
        landmarks = chapter.landmarks;
        landmarkAt = new float[landmarks.length];
        landmarkSaid = new boolean[landmarks.length];
        for (int i = 0; i < landmarks.length; i++) landmarkAt[i] = 330 + i * 540;
        landmarkShown = -1;
        landmarkSign = 0;
        weather = new Weather(stagesOn ? chapter.weather : Weather.DAY, bonuses.rnd.nextLong());
        tripSeed = varyTracks ? bonuses.rnd.nextLong() : 11;
        level.build();
        skate.plan();
        devSkate = false;
        devPanel = null;
    }

    void start() {
        start(companion);
    }

    /** The MENU chip on the title screen of the -dev build. */
    float[] devRect() {
        return new float[]{safeL + 4, 48, 56, 18};
    }

    private static final String[] WEEKDAY_TAGS = {"MON", "TUE", "WED", "THU", "FRI"};

    /** The id of the screen shown, written in every note. */
    String devScreenTag() {
        String detail = "";
        if (devPanel != null) detail = devPanel.title();
        else if (inStage()) detail = stage.getClass().getSimpleName();
        else if (mode == Mode.PLAY && phase == Phase.BONUS && bonuses.current != null) {
            detail = bonuses.current.getClass().getSimpleName();
            if (!bonuses.history.isEmpty()) detail += "#" + bonuses.history.get(bonuses.history.size() - 1);
        }
        return com.g12k.papai.notes.ScreenTag.of(mode.name(), mode == Mode.PLAY ? phase.name() : "", detail, chapterNo,
                WEEKDAY_TAGS[new Weekday(chapterNo).index()]);
    }

    /** The line or sound picked on the open list screen, "" when none. */
    String devSubject() {
        return devPanel == null ? "" : devPanel.selectedSubject();
    }

    void devOpenPanel(DevPanel panel) {
        devPanel = panel;
        sounds.add(S_BUTTON);
    }

    void devClosePanel() {
        devPanel = null;
        sounds.add(S_BUTTON);
    }

    /** The voice says a line in the current language. */
    void devSpeak(String text) {
        voice.add(new String[]{Lines.catalog().language(), text});
    }

    /** Validation menu: one bonus screen, then back to the menu. */
    void devPlayBonus(int kind) {
        startFromMenu();
        bonuses.show(new int[]{kind}, Phase.RUN);
    }

    /** Validation menu: the wake up screen of one weekday (1 Monday to 5 Friday). */
    void devPlayWakeDay(int day) {
        chapterNo = Math.max(1, Math.min(Chapter.COUNT, day));
        devPlayBonus(Bonuses.WAKE);
    }

    /** Validation menu: one special stage, then back to the menu. */
    void devPlayStage(int kind) {
        startFromMenu();
        stage(kind, "", () -> phase = Phase.RUN);
    }

    /** Validation menu: the dive, already at the shark arena (the check of the boss screen). */
    void devPlayDiveBoss() {
        startFromMenu();
        stageTweak = st -> ((DiveStage) st).combat.jumpToBoss();
        stage(Stages.DIVE, "", () -> phase = Phase.RUN);
    }

    private java.util.function.Consumer<Stage> stageTweak;

    /** Validation menu: one car drive (Drive.TRUCK, CLASSIC_CAR or JEEP) with its weather and tunnels, then back to the menu. */
    void devPlayDrive(int kind) {
        devPlayDrive(kind, false);
    }

    /** The same drive, optionally already on the motorbike (the check of the moto screen). */
    void devPlayDrive(int kind, boolean onMoto) {
        startFromMenu();
        transition.start(Lines.get(kind == Drive.JEEP ? "game.banner.ride_jeep" : "game.banner.ride_car"), () -> {
            courseStart = 0.55f;
            courseSpan = 0.45f;
            drive = new Drive(this, kind);
            phase = Phase.DRIVE;
            if (onMoto) drive.startMoto();
        });
    }

    /** Validation menu: a walk with Pedro where the skate pickup waits right ahead, back to the menu when the ride ends. */
    void devPlaySkate() {
        companion = C_TRIO;
        startFromMenu();
        skate.placeAhead(x + 90);
        devSkate = true;
    }

    /** Validation menu: a whole phase from the start: its map with no flag yet. */
    void devPlayChapter(int n) {
        chapterNo = Math.max(1, Math.min(Chapter.COUNT, n));
        flags[chapterNo] = 0;
        map = null;
        openMap();
    }

    /** Validation menu (MAPA) and the automated screen checks: the map of phase n with its flags. */
    void devOpenMap(int n) {
        chapterNo = Math.max(1, Math.min(Chapter.COUNT, n));
        bestChapter = Math.max(bestChapter, chapterNo);
        map = null;
        openMap();
    }

    /**
     * Validation menu and the automated screen checks: the map of phase n with every node before ESCOLA played and the keys
     * of its runs won, so its secret doors show (not yet played).
     */
    void devOpenSecretMap(int n) {
        int ch = Math.max(1, Math.min(Chapter.COUNT, n));
        Chapter c = Chapter.of(ch);
        flags[ch] = (1 << c.indexOf(NodeKind.SCHOOL)) - 1;
        for (int i = 0; i < c.nodes.size(); i++) if (c.nodes.get(i).isRun()) secretKeys.setWordComplete(ch, i);
        devOpenMap(ch);
    }

    /** Validation menu and the screen checks: the finale at a step (0 school entrance, 1 party, 2 credits, 3 question). */
    void devPlayFinale(int step) {
        startFromMenu();
        FinaleStage s = new FinaleStage(this, bonuses.rnd.nextLong());
        s.jumpTo(FinaleStage.Step.values()[Math.max(0, Math.min(3, step))]);
        startStage(s, () -> phase = Phase.RUN);
    }

    private void startFromMenu() {
        reset();
        stage = null;
        mode = Mode.PLAY;
        devReturn = true;
        introTime = INTRO_TIME;
    }

    /** The end button: the map of the next phase, or after the last one a new game from the first map (every flag goes). */
    void nextChapter() {
        boolean next = hasNextChapter();
        if (!next) java.util.Arrays.fill(flags, 0);
        chapterNo = next ? chapterNo + 1 : 1;
        map = null;
        saveVersion++;
        openMap();
    }

    boolean hasNextChapter() {
        return chapterNo < Chapter.COUNT;
    }

    /** Called when a phase is won: the next one is unlocked. */
    private void chapterWon() {
        bestChapter = Math.max(bestChapter, Math.min(Chapter.COUNT, chapterNo + 1));
    }

    /** The picker chose who takes the boy: the map of the phase (where the child was). */
    void start(int who) {
        companion = who;
        openMap();
    }

    /** A tap on the title: the picker (the story of every day starts on the map, at ACORDAR). */
    private void openStory() {
        pickTime = 0;
        reset();
        stage = null;
        mode = Mode.PICK;
    }

    // ------------------------------------------------------------------ the map and its nodes

    /** The map of the phase being played; the marker stands on the last node played. */
    void openMap() {
        clearCard = null;
        goals.clear();
        reset();
        stage = null;
        afterStage = null;
        drive = null;
        nodeAt = -1;
        wholeRun = false;
        devReturn = false;
        secretIn = null;
        secretPress = null;
        if (map == null || map.chapter != chapterNo) {
            map = new MapState(chapterNo, chapter.nodes, flags[chapterNo], bonuses.rnd.nextLong(), chapter.weather == Weather.NIGHT,
                    secretKeys, secretDoors);
        } else {
            map.syncSecrets(secretKeys, secretDoors);
        }
        map.setOpenAll(dev);
        if (dev) bestChapter = Chapter.COUNT; // the validation build: every phase is open
        mode = Mode.MAP;
    }

    MapLayout mapLayout() {
        if (layout == null || map == null || !layout.fits(map.size(), viewW, safeL, safeR)) {
            layout = new MapLayout(map == null ? 1 : map.size(), viewW, safeL, safeR);
        }
        return layout;
    }

    /** The node being played, or null. */
    Node node() {
        return map == null || nodeAt < 0 || nodeAt >= map.size() ? null : map.node(nodeAt);
    }

    /**
     * Every bonus screen and stage passes here before it starts. In the tests (strict) one that the node being played does
     * not announce throws: nothing may start by itself in the middle of a node. The validation menu is free.
     */
    void guardScreen(boolean isStage, int kind) {
        if (!strict || devReturn) return;
        if (secretIn != null && secretIn.announces(isStage, kind)) return; // a secret door opens only its own bonus
        Node n = node();
        if (n == null || !n.announces(isStage, kind)) {
            throw new IllegalStateException((isStage ? "stage " : "bonus ") + kind + " started outside its node ("
                    + (n == null ? "no node, mode " + mode : n.label) + ")");
        }
    }

    /** ENTRAR: plays a node of the map. Everything the child plays starts here. */
    void enterNode(int i) {
        if (map == null || !map.unlocked(i) || transition.active()) return;
        Node n = map.node(i);
        resetNode(n.kind);
        nodeAt = i;
        goals.beginNode();
        sounds.add(S_BUTTON);
        switch (n.kind) {
            case WAKE: bonusNode(bonuses.wake(chapterNo, this::endNode)); break;
            case MORNING: bonusNode(bonuses.morning(chapterNo, this::endNode)); break;
            case CLASS: bonusNode(bonuses.lesson(this::endNode)); break;
            case LUNCH: bonusNode(bonuses.lunch(this::endNode)); break;
            case NIGHT: bonusNode(bonuses.night(!hasNextChapter(), this::endNode)); break;
            case ADVENTURE:
                if (stagesOn) stage(n.stage, "", this::endNode);
                else endNode();
                break;
            case SCHOOL: schoolNode(n); break;
            default: runNode(n.kind); break;
        }
    }

    /** A tap on a secret pad the marker stands next to: one random bonus of the secret pool, then a star and extra coins. */
    void enterSecret(SecretPad p) {
        if (map == null || transition.active() || !map.secretReady(p)) return;
        resetNode(NodeKind.CLASS);
        nodeAt = p.anchor;
        secretIn = p;
        sounds.add(S_BUTTON);
        bonusNode(bonuses.secret(this::endNode));
    }

    /** The secret bonus is over (behind the closed passage): the star the first time, the extra coins, a cheer, and the save. */
    private void secretDone(SecretPad door) {
        boolean fresh = map.secretDone(door);
        if (fresh) secretDoors.markOpened(chapterNo, door.anchor);
        coins += SecretPad.COINS;
        saveVersion++;
        sounds.add(fresh ? S_UNLOCK : S_COIN);
        sounds.add(S_HOORAY);
    }

    /** The journey tests: the RUA node played as one continuous run from the house to the school (the old journey), the nodes before it flagged. */
    void playWholeRun() {
        int run = Chapter.of(chapterNo).indexOf(NodeKind.RUN);
        flags[chapterNo] |= (1 << run) - 1; // the nodes before it count as played
        map = null;
        openMap();
        enterNode(run);
        wholeRun = true;
        transition.finishNow();
    }

    private void bonusNode(boolean started) {
        if (!started) endNode(); // the bonuses are off (tests): the node is done at once
    }

    /** A new node starts from a fresh street; the coins, the powers and the fruits of the trip (not in RUA) stay. */
    private void resetNode(NodeKind kind) {
        int keepFruits = fruits;
        float magnet = powers.magnetTime;
        int shield = powers.shieldHits;
        boolean byTruck = cameByTruck, byJeep = cameByJeep, byClassicCar = cameByClassicCar;
        reset();
        stage = null;
        afterStage = null;
        powers.magnetTime = magnet;
        powers.shieldHits = shield;
        if (kind != NodeKind.RUN) fruits = keepFruits;
        truckUnlocked = fruits >= FRUITS_FOR_TRUCK;
        if (kind == NodeKind.SCHOOL) {
            cameByTruck = byTruck;
            cameByJeep = byJeep;
            cameByClassicCar = byClassicCar;
        }
    }

    /** RUA: from the house to the park. RUA 2: from the park to the school stop (crossing, cars, airport, fine). */
    private void runNode(NodeKind kind) {
        boolean second = kind == NodeKind.RUN2;
        transition.start(Lines.get(second ? "game.banner.to_school_again" : "game.banner.to_school"), () -> {
            mode = Mode.PLAY;
            phase = Phase.RUN;
            if (second) {
                x = BOTTLE_X;
                runStartX = BOTTLE_X;
                signShown = true; // the big phase sign shows in RUA only
                if (Chapter.CROSSING != Node.NONE) cross = Cross.DONE; // the crossing is the traffic light stage of ESCOLA
            }
            float from = goals.beginRun(second);
            x = from;
            if (from > (second ? BOTTLE_X : START_X)) signShown = true; // back from a checkpoint flag: no big phase sign again
            go();
        });
    }

    /** ESCOLA: the crossing stage (when there is one), the boss at the gate in the last phase, then the walk to the door. */
    private void schoolNode(Node n) {
        boolean boss = chapter.boss && stagesOn;
        Runnable arrive = boss ? this::finale : this::schoolArrival; // after the boss the week ends with the finale, not at the gate
        Runnable gate = boss ? () -> stage(Stages.BOSS, Lines.get("game.banner.gate_open"), arrive) : arrive;
        if (n.stage != Node.NONE && stagesOn) stage(n.stage, "", gate);
        else if (boss) gate.run();
        else transition.start(Lines.get("game.banner.arrived"), arrive);
    }

    /** The finale of the week: into the school, the party, the credits, the question. Its answer decides what comes next. */
    private void finale() {
        finaleReplay = false;
        stage(Stages.FINALE, "", this::finaleOver);
    }

    /** The question of the finale was answered (FinaleStage calls this): yes plays the week again, no goes to the title. */
    void finaleAnswer(boolean again) {
        finaleReplay = again;
    }

    /** The week is over: its flags and checkpoints go (the album, the words and the language are kept), then the map or the title. */
    private void finaleOver() {
        restartWeek();
        if (finaleReplay) openMap();
        else toTitle();
    }

    /** A new week from the first phase: no flag, no checkpoint. The coins, the album, the words and the language stay. */
    void restartWeek() {
        java.util.Arrays.fill(flags, 0);
        goals.forgetCheckpoints();
        chapterNo = 1;
        map = null;
        saveVersion++;
    }

    /** The school door scene: the boy runs to the door, confetti, then the node ends. */
    private void schoolArrival() {
        mode = Mode.PLAY;
        stage = null;
        x = STOP_X;
        truckX = STOP_X - 92;
        truckV = 0;
        cross = Cross.DONE;
        feetY = GROUND;
        vy = 0;
        grounded = true;
        phase = Phase.ENDING;
        endTime = 0;
        kidOffset = 0;
    }

    /** The node is over: a passage back to the map, where its flag goes up. */
    private void endNode() {
        if (leaving) return;
        leaving = true;
        if (!wholeRun && RunGoals.hasCard(node())) { // a run or an adventure ends with the level clear card
            transition.start("", this::openClearCard);
            return;
        }
        transition.start("", this::nodeDone);
    }

    /** Behind the closed passage: the clear card of the node (stars, coins, letters) shows on its own screen. */
    private void openClearCard() {
        stage = null;
        afterStage = null;
        drive = null;
        speech.clear();
        clearCard = new ClearCard(goals.result());
        phase = Phase.CLEAR;
        mode = Mode.PLAY;
        flash = 0.4f;
        sounds.add(S_UNLOCK);
    }

    private void updateClear(float dt) {
        int before = clearCard.starsShown();
        boolean shown = clearCard.allShown();
        clearCard.update(dt);
        if (clearCard.starsShown() > before) sounds.add(S_FRUIT);
        if (!shown && clearCard.allShown()) {
            sounds.add(S_HOORAY);
            fx.confetti(0, viewW, clearCard.result.stars() * 12);
        }
        if (clearCard.done()) transition.start("", this::nodeDone);
    }

    /** Back on the map (behind the closed passage): the flag of the node, its coins, a cheer, and the save. */
    private void nodeDone() {
        int i = nodeAt;
        leaving = false;
        clearCard = null;
        goals.clear();
        goals.nodeFinished(chapterNo, i);
        nodeAt = -1;
        wholeRun = false;
        stage = null;
        afterStage = null;
        drive = null;
        bonuses.current = null;
        phase = Phase.RUN;
        mode = Mode.MAP;
        SecretPad door = secretIn;
        secretIn = null;
        if (map == null || i < 0) return;
        if (door != null) { // a secret door was played: no flag, a star and coins
            secretDone(door);
            return;
        }
        map.complete(i);
        flags[chapterNo] = map.flags();
        if (map.syncSecrets(secretKeys, secretDoors)) sounds.add(S_UNLOCK); // the word of this run opened a secret door
        coins += NODE_COINS;
        saveVersion++;
        sounds.add(S_HOORAY);
    }

    /** SAIR inside a node: back to the map, no flag. */
    private void leaveNode() {
        exit.close();
        transition.cancel();
        clearCard = null;
        goals.clear();
        int at = nodeAt;
        stage = null;
        afterStage = null;
        drive = null;
        bonuses.clear();
        nodeAt = -1;
        secretIn = null;
        wholeRun = false;
        leaving = false;
        phase = Phase.RUN;
        mode = Mode.MAP;
        if (map != null && at >= 0) map.walker.place(at);
    }

    private void mapDown(float px, float py) {
        if (map.celebrating() || transition.active()) return;
        MapLayout l = mapLayout();
        MapWalker wk = map.walker;
        int enter = map.enterable();
        mapPress = -1;
        mapFollow = false;
        secretPress = null;
        if (enter >= 0 && inside(l.enterRect(), px, py)) {
            enterNode(enter);
        } else if (inside(l.backRect(), px, py)) {
            wk.press(0);
        } else if (inside(l.forwardRect(), px, py)) {
            wk.press(map.frontier());
        } else if ((secretPress = secretAt(l, px, py)) != null) { // a secret pad: a tap goes in when the marker is next to it
            return;
        } else { // a finger on the map leads the marker along the path while it stays down; a short tap on a pad is a hint
            mapPress = l.padAt(px, py);
            mapFollow = true;
            wk.press(l.nearest(px, py));
        }
    }

    /** The visible secret pad under a finger, or null. */
    private SecretPad secretAt(MapLayout l, float px, float py) {
        for (SecretPad p : map.secrets) if (p.reveal > 0f && l.secretAt(p.anchor, px, py)) return p;
        return null;
    }

    private void mapUp() {
        if (secretPress != null) {
            SecretPad p = secretPress;
            secretPress = null;
            if (map.secretReady(p)) {
                enterSecret(p);
            } else if (!map.celebrating()) {
                map.secretHint(p); // never walks by itself: the hand shows which arrow to hold
                sounds.add(S_BUTTON);
            }
            return;
        }
        MapWalker wk = map.walker;
        if (!wk.pressed) return;
        boolean tap = wk.pressTime < MapWalker.HOLD_DELAY;
        wk.release();
        mapFollow = false;
        int pad = mapPress;
        mapPress = -1;
        if (!tap || pad < 0) return;
        if (pad == wk.pad() && map.unlocked(pad)) { // a tap on the pad the marker stands on: in
            enterNode(pad);
            return;
        }
        map.hint(pad); // never walks by itself: the hand shows what to hold
        sounds.add(map.unlocked(pad) ? S_BUTTON : S_BOING);
    }

    private void updateMap(float dt) {
        float before = map.flagTime;
        boolean was = map.celebrating();
        map.update(dt);
        if (map.flagNode >= 0 && before < 0.6f && map.flagTime >= 0.6f) sounds.add(map.flagFresh ? S_UNLOCK : S_COIN); // the flag is up
        if (map.flagNode >= 0 && before < 0.9f && map.flagTime >= 0.9f) sounds.add(S_COIN);
        if (was && !map.celebrating() && map.justCompleted) { // every node has its flag: the big card, the next map opens
            map.justCompleted = false;
            chapterWon();
            mode = Mode.END;
            endPanelTime = 0;
            saveVersion++;
            sounds.add(S_HOORAY);
        }
    }

    /** "VAI!": the run starts (at once in phase 1, after the night and the morning screens in the next ones). */
    void go() {
        if (!signShown) {
            signShown = true;
            chapterSign = 3f;
        }
        sounds.add(S_GO);
        fx.text(x + 8, GROUND - 60, "VAI!");
    }

    // ------------------------------------------------------------------ bonus screens

    /** Plays a special stage on the whole screen; `then` goes on with the journey when it is finished. */
    void startStage(Stage s, Runnable then) {
        mode = Mode.PLAY;
        drive = null; // the car stays on screen while the passage closes, it goes away only here
        stage = s;
        afterStage = then;
        phase = Phase.STAGE;
        flash = 0.5f;
        sounds.add(S_UNLOCK);
    }

    private void stage(int kind, Runnable then) {
        stage(kind, Lines.get("game.banner.to_school_again"), then);
    }

    /** A special stage behind a passage with its name; `back` is the caption when it ends. */
    private void stage(int kind, String back, Runnable then) {
        guardScreen(true, kind);
        Stage s = Stages.create(kind, this, bonuses.rnd.nextLong());
        if (s != null && stageTweak != null) {
            stageTweak.accept(s);
            stageTweak = null;
        }
        if (s == null) {
            then.run();
            return;
        }
        afterCaption = back;
        transition.start(s.title(), () -> startStage(s, then));
    }

    private String afterCaption = "";
    /** The answer of the finale: true plays the week again. */
    boolean finaleReplay;

    private void updateStage(float dt) {
        stage.update(dt);
        if (stage.finished() && stage.finishedTime >= STAGE_CELEBRATION) {
            Runnable then = afterStage;
            transition.start(afterCaption, () -> {
                stage = null;
                afterStage = null;
                then.run();
            });
        }
    }

    /**
     * Pixels per game pixel: 1 in the 16 bit look, 2 in the 32 bit look, 4 on the close up screens of the 32 bit look
     * (title, picker, end panel and every bonus screen, transition included) where the sprites are blown up and shown big.
     */
    int detail() {
        if (!hd) return 1;
        boolean closeUp = mode == Mode.TITLE || mode == Mode.PICK || mode == Mode.END || (mode == Mode.PLAY && phase == Phase.BONUS);
        return closeUp ? 4 : 2;
    }

    boolean inStage() {
        return mode == Mode.PLAY && phase == Phase.STAGE && stage != null;
    }

    /** For the tests: finish the bonus screens of this stop at once. */
    void skipBonus() {
        bonuses.skip();
    }

    boolean magnetOn() {
        return powers.magnetOn();
    }

    Companion who() {
        return Companions.get(companion);
    }

    /** The cousins get up to mischief on the way. */
    boolean mischief() {
        return who().mischief;
    }

    /** Pedro is the companion (alone or with Beatriz in the trio). */
    boolean withPedro() {
        return companion == C_PEDRO || companion == C_TRIO;
    }

    /** Beatriz and Pedro both come along: the trio. */
    boolean trio() {
        return who().trio;
    }

    /** Height of the companion sprite, for speech bubbles and the hand. */
    float companionHeight() {
        return who().height;
    }

    // ------------------------------------------------------------------ talking

    /** The companion asks, the boy answers (game.ride.thats_it_right_call and the next): every time they get a new ride. */
    void vehicleTalk() {
        speech.clear();
        speech.say(0, Lines.get("game.ride.thats_it_right_call", "call", who().call), 1.7f);
        speech.say(1, Lines.get("game.ride.riiight_name", "name", who().name), 1.5f);
        if (trio()) speech.say(2, Lines.get("game.ride.lets_make_some_mess"), 1.4f);
        reactCooldown = 3.6f;
    }

    /** The companion reacts to what the boy does; the grandmas get scared, grandpa gets a sore back. */
    void react(int event) {
        if (reactCooldown > 0 || mode != Mode.PLAY) return;
        reactCooldown = 3f;
        speech.clear();
        speech.say(0, who().line(event), 1.3f);
        if (who().scaredByThrills && event != E_STOMP) fearTime = 1.3f;
        if (who().soreBack && event == E_BUMP) backTime = 1.5f;
    }

    private void updateTalk(float dt) {
        reactCooldown -= dt;
        fearTime = Math.max(0, fearTime - dt);
        backTime = Math.max(0, backTime - dt);
        pranks.update(dt);
        speech.update(dt);
    }

    Speech.Line currentLine() {
        return speech.current();
    }

    // ------------------------------------------------------------------ the picker

    float[] pickRect(int i) {
        float cw = Math.min(40, (viewW - 8) / (float) COMPANIONS);
        float x0 = (viewW - cw * COMPANIONS) / 2f;
        return new float[]{x0 + i * cw + 1, 40, cw - 2, 112};
    }

    private float kidBaseX() {
        return x - 13f;
    }

    float kidX() {
        return kidBaseX() + kidOffset;
    }

    /** Adds a thing to the path (Level uses it to build, the game for coins that pop out). */
    Thing add(int kind, float x) {
        return level.add(kind, x);
    }

    // ------------------------------------------------------------------ input

    float[] muteRect() {
        return new float[]{viewW - safeR - 26, 3, 23, 20};
    }

    /** The back arrow, bottom left on the sidewalk: hold it to walk back. */
    float[] backRect() {
        return new float[]{safeL + 4, GROUND + 3, 30, 25};
    }

    boolean backAllowed() {
        return mode == Mode.PLAY && phase == Phase.RUN && introTime >= INTRO_TIME && (cross == Cross.BEFORE || cross == Cross.DONE)
                && bumpTime <= 0 && !pranks.onTrike() && pranks.target == null && !skate.active();
    }

    /** How far back they may walk: never onto the road after crossing it, never behind the house (or the park in RUA 2). */
    float backLimit() {
        if (cross == Cross.DONE && x >= ROAD_END) return ROAD_END + 4;
        return runStartX - 40;
    }

    /** The 16 BITS / 32 BITS switch on the title screen, top left. */
    float[] hdRect() {
        return new float[]{safeL + 4, 4, 56, 18};
    }

    /** The phase chooser on the title screen, under the switch. */
    float[] chapterRect() {
        return new float[]{safeL + 4, 26, 56, 18};
    }

    /** The EN / ES / PT chip on the title screen, top right next to the sound button. */
    float[] languageRect() {
        return LanguageChipLayout.rect(viewW, safeR);
    }

    float[] buttonRect() {
        if (mode == Mode.TITLE && hd) return new float[]{viewW / 2f - 46, 70, 92, 22}; // over the big cartoon family heads
        if (mode == Mode.TITLE) return new float[]{viewW / 2f - 50, 80, 100, 28}; // above the house roofs: never covers dad and son
        float w = Math.min(200, viewW - 20);
        return new float[]{(viewW - w) / 2f, 153, w, 24};
    }

    static boolean inside(float[] r, float px, float py) {
        return px >= r[0] && px <= r[0] + r[2] && py >= r[1] && py <= r[1] + r[3];
    }

    /** The Android back button. Returns true when the app must close (back on the title). */
    boolean onBack() {
        if (dev && mode == Mode.DEV && devPanel != null) { // a list screen of the validation menu: back goes one step up
            devPanel.back(this);
            return false;
        }
        switch (exit.onBack(mode)) {
            case OPEN: openExit(); return false;
            case CONTINUE: exit.resume(); return false;
            case EXIT_APP: return true;
            case TO_TITLE: toTitle(); return false;
            default: return false;
        }
    }

    private void openExit() {
        onUp(-99, -99); // the finger is let go: no jump or drag stays on while the confirm shows
        exit.show();
        sounds.add(S_BUTTON);
    }

    /** SAIR: from a node back to its map (no flag), from the map (or the validation menu runs) to the title. */
    private void leave() {
        if (mode == Mode.PLAY && nodeAt >= 0 && map != null) leaveNode();
        else toTitle();
    }

    /** Back to the title screen. */
    private void toTitle() {
        exit.close();
        transition.cancel();
        clearCard = null;
        goals.clear();
        bonuses.clear();
        reset();
        stage = null;
        afterStage = null;
        drive = null;
        devReturn = false;
        nodeAt = -1;
        wholeRun = false;
        mode = Mode.TITLE;
    }

    void onDown(float px, float py) {
        if (exit.freezing()) {
            Exit.Action a = exit.tap(px, py, viewW);
            if (a == Exit.Action.CONTINUE) exit.resume();
            else if (a == Exit.Action.LEAVE) leave();
            if (a != Exit.Action.NONE) sounds.add(S_BUTTON);
            return;
        }
        if (Exit.chipVisible(mode) && inside(Exit.chipRect(viewW, safeR), px, py)) {
            openExit();
            return;
        }
        if (inside(muteRect(), px, py)) {
            muted = !muted;
            return;
        }
        switch (mode) {
            case TITLE:
                if (inside(languageRect(), px, py)) {
                    language = language.next();
                    if (languageListener != null) languageListener.accept(language);
                    sounds.add(S_BUTTON);
                    return;
                }
                if (inside(hdRect(), px, py)) {
                    hd = !hd;
                    sounds.add(S_BUTTON);
                    return;
                }
                if (dev && inside(devRect(), px, py)) {
                    mode = Mode.DEV;
                    sounds.add(S_BUTTON);
                    return;
                }
                if (inside(chapterRect(), px, py)) { // the phase chooser: goes round the unlocked phases
                    chapterNo = chapterNo % bestChapter + 1;
                    sounds.add(S_BUTTON);
                    return;
                }
                sounds.add(S_BUTTON); // a tap anywhere: the child does not need to find the button
                openStory();
                break;
            case MAP:
                if (map != null) mapDown(px, py);
                break;
            case PICK:
                if (pickTime < 0.3f) return;
                for (int i = 0; i < COMPANIONS; i++) {
                    if (inside(pickRect(i), px, py)) {
                        start(i);
                        return;
                    }
                }
                break;
            case PLAY:
                if (phase == Phase.CLEAR) {
                    if (clearCard != null) clearCard.tap();
                    return;
                }
                if (phase == Phase.BONUS) {
                    bonuses.onDown(px, py);
                    return;
                }
                if (phase == Phase.STAGE) {
                    if (stage != null) stage.onDown(px, py);
                    return;
                }
                if (phase == Phase.DRIVE) {
                    if (drive == null || transition.active()) return;
                    if (drive.tapAt(px, py)) return; // the headlight bulb
                    if (drive.moto) { // the bike: a drag steers, a swipe is a trick, a short touch steers like a tap
                        drive.motoDown(px, py);
                        return;
                    }
                    drive.tap(px < viewW / 2f ? -1 : 1);
                    return;
                }
                if (phase != Phase.RUN || introTime < INTRO_TIME) return;
                if (skate.active()) { // riding: the tap is an ollie, a grind or a tag
                    skate.tap();
                    return;
                }
                if (pranks.target != null) { // stopped in front of a prank: any tap does it
                    pranks.doIt(px, py);
                    return;
                }
                if (backAllowed() && inside(backRect(), px, py)) {
                    backHeld = true;
                    return;
                }
                if (cross == Cross.WAIT) {
                    if (crossTime > 0.3f) press();
                    return;
                }
                if (cross == Cross.PRESSED) return;
                if (grounded && bumpTime <= 0) {
                    vy = -JUMP_V;
                    grounded = false;
                    holding = true;
                    holdTime = 0;
                    sounds.add(S_JUMP);
                    fx.dust(x + 6, GROUND, 3);
                }
                break;
            case DEV:
                if (devPanel != null) {
                    devPanel.down(this, px, py);
                    return;
                }
                if (devMenu.onDown(this, px, py)) return;
                sounds.add(S_BUTTON);
                break;
            case END:
                if (endPanelTime > 1.0f && inside(buttonRect(), px, py)) nextChapter();
                break;
        }
    }

    /** A finger went down: tracked by its pointer id; the screens still get the position as before. */
    void touchDown(int id, float px, float py) {
        if (devNotes.down(this, id, px, py)) return; // the NOTA button keeps its finger: the game never hears it
        touch.down(id, px, py);
        if (inStage() && !exit.freezing() && stage.fingerDown(id, px, py)) return;
        router.down(id, inStage() || backHeldAt(px, py), inStage() && stage.fingerPerJob());
        onDown(px, py);
    }

    /** True when a finger at this place would hold the walk back arrow of the run. */
    private boolean backHeldAt(float px, float py) {
        return mode == Mode.PLAY && phase == Phase.RUN && backAllowed() && inside(backRect(), px, py);
    }

    /**
     * A finger moved. A stage hears the moves of the fingers that belong to it (by pointer id); the other screens
     * follow the first finger still down.
     */
    void touchMove(int id, float px, float py) {
        if (devNotes.owns(id)) return;
        if (!touch.move(id, px, py)) return;
        if (inStage() && stage.fingerMove(id, px, py)) return;
        if (inStage() ? router.move(id) : id == touch.primary()) onMove(px, py);
    }

    /**
     * A finger went up. While another finger is still down the stage only hears the lift of a finger that owns a hold
     * (or when no hold is left), so a tap finger never cuts the gas of the other one; the last finger up is a normal
     * release.
     */
    void touchUp(int id, float px, float py) {
        if (devNotes.owns(id)) {
            devNotes.up(this, id, px, py);
            return;
        }
        if (!touch.up(id)) return;
        if (inStage() && stage.fingerUp(id)) {
            if (!touch.any()) onUp();
            return;
        }
        boolean reachStage = router.up(id);
        if (!touch.any()) {
            onUp(px, py);
            return;
        }
        if (exit.freezing()) return;
        bonuses.onUp(px, py);
        if (mode == Mode.PLAY && phase == Phase.DRIVE && drive != null && drive.moto && !inside(drive.gasRect(), px, py)) drive.motoUp(px); // not the TURBO finger
        if (inStage() && reachStage) stage.onUp(px, py);
        if (backHeld && touch.countIn(backRect()) == 0) backHeld = false;
    }

    /** The system took the touch away: no finger is down any more. */
    void touchCancel() {
        devNotes.cancel();
        touch.clear();
        router.clear();
        if (inStage()) stage.fingersCancel();
        onUp();
    }

    void onUp() {
        holding = false;
        backHeld = false;
        if (mode == Mode.MAP && map != null) mapUp();
    }

    void onUp(float px, float py) {
        if (exit.freezing()) return;
        if (mode == Mode.DEV && devPanel != null) {
            devPanel.up(this, px, py);
            return;
        }
        if (mode == Mode.DEV) {
            devMenu.onUp(this, px, py);
            return;
        }
        bonuses.onUp(px, py);
        if (inStage()) stage.onUp(px, py);
        if (mode == Mode.PLAY && phase == Phase.DRIVE && drive != null) drive.motoUp(px);
        onUp();
    }

    void onMove(float px, float py) {
        if (exit.freezing()) return;
        if (mode == Mode.DEV && devPanel != null) {
            devPanel.move(py);
            return;
        }
        if (mode == Mode.DEV) {
            devMenu.onMove(py);
            return;
        }
        if (mode == Mode.MAP && map != null && mapFollow) map.walker.retarget(mapLayout().nearest(px, py));
        bonuses.onMove(px, py);
        if (inStage()) stage.onMove(px, py);
        if (mode == Mode.PLAY && phase == Phase.DRIVE && drive != null) drive.motoMove(px, py);
    }

    private void press() {
        cross = Cross.PRESSED;
        crossTime = 0;
        sounds.add(S_BUTTON);
    }

    // ------------------------------------------------------------------ update

    void update(float dt) {
        exit.tick(dt);
        if (exit.freezing()) return; // the exit confirm (and its short grace) stops the whole game
        time += dt;
        if (transition.active()) { // the game waits while the screen changes
            transition.update(dt);
            return;
        }
        shake = Math.max(0, shake - dt);
        squash = Math.max(0, squash - dt);
        flash = Math.max(0, flash - dt);
        coinPop = Math.max(0, coinPop - dt);
        meterPop = Math.max(0, meterPop - dt);
        ticketPop = Math.max(0, ticketPop - dt);
        fx.update(dt);
        updateCars(dt);
        updateTalk(dt);
        if (mode == Mode.TITLE || mode == Mode.PICK) {
            titleScroll += RUN * dt;
            walkAnim += dt;
            pickTime += dt;
        } else if (mode == Mode.MAP) {
            if (map != null) updateMap(dt);
        } else if (mode == Mode.PLAY && devReturn && phase == Phase.RUN && stage == null && (!devSkate || skate.finished())) { // back to the validation menu
            devReturn = false;
            reset();
            mode = Mode.DEV;
        } else if (mode == Mode.PLAY) {
            weather.update(dt);
            if (nodeAt >= 0) goals.observe();
            chapterSign = Math.max(0, chapterSign - dt);
            landmarkSign = Math.max(0, landmarkSign - dt);
            switch (phase) {
                case BONUS: bonuses.update(dt); break;
                case STAGE: updateStage(dt); break;
                case RUN: updateRun(dt); break;
                case BOARD: updateBoard(dt); break;
                case DRIVE:
                    if (drive.moto) drive.setGas(touch.countIn(drive.gasRect()) > 0); // the wheelie button is a held finger
                    drive.update(dt);
                    if (drive != null && drive.finished) nextCourse();
                    break;
                case ENDING: updateEnding(dt); break;
                case CLEAR: if (clearCard != null) updateClear(dt); break;
            }
        } else {
            endPanelTime += dt;
            if (rnd.nextFloat() < dt * 14) fx.confetti(camX(), viewW, 1);
        }
    }

    boolean lightIsGreen() {
        return cross == Cross.GREEN || cross == Cross.DONE;
    }

    boolean sirenOn() {
        if (inStage()) return stage.siren();
        return mode == Mode.PLAY && phase == Phase.DRIVE && drive != null && drive.police > 0;
    }

    boolean engineOn() {
        if (inStage()) return stage.engine();
        return mode == Mode.PLAY && (phase == Phase.DRIVE || (phase == Phase.BOARD && boardTime > 1.1f));
    }

    float engineRate() {
        if (inStage()) return stage.engineRate();
        if (phase == Phase.DRIVE && drive != null) return drive.engineRate(); // the motorbike has its own higher pitch
        return 0.8f + Math.min(1f, truckV / 300f) * 0.6f;
    }

    int musicTrack() {
        if (inStage()) return stage.music();
        if (mode != Mode.PLAY || phase != Phase.DRIVE || drive == null) return 0;
        return drive.kind == Drive.PLANE ? 2 : 1;
    }

    /** A famous place comes into view: its name shows and the voice says it in English and Spanish. */
    private void spotLandmarks() {
        float far = camX() * LANDMARK_PARALLAX;
        for (int i = 0; i < landmarks.length; i++) {
            float sx = landmarkAt[i] - far;
            if (landmarkSaid[i] || sx > viewW * 0.55f || sx + Landmarks.width(landmarks[i]) < 0) continue;
            landmarkSaid[i] = true;
            landmarkShown = landmarks[i];
            landmarkSign = 4f;
            voice.add(new String[]{"en", Landmarks.en(landmarks[i])});
            voice.add(new String[]{"es", Landmarks.es(landmarks[i])});
        }
    }

    private void updateRun(float dt) {
        if (introTime < INTRO_TIME) {
            introTime += dt;
            return;
        }
        safeTime -= dt;
        boostTime -= dt;
        skate.update(dt);
        float speed;
        if (bumpTime > 0) {
            bumpTime -= dt;
            speed = -20; // a small knock back
        } else if (cross == Cross.WAIT || cross == Cross.PRESSED) {
            speed = 0;
        } else if (cross == Cross.GREEN && crossTime < 0.4f) {
            speed = 0;
        } else if (skate.active()) {
            speed = skate.speed();
        } else if (boostTime > 0) {
            speed = BOOST_SPEED;
        } else if (pranks.giggle > 0) {
            speed = 0; // hiding and giggling while the door opens
        } else if (pranks.target != null && grounded) {
            speed = 0; // waiting in front of the prank
        } else if (backHeld && backAllowed() && grounded) {
            speed = x > backLimit() ? -RUN * 0.75f : 0;
        } else if (pranks.onTrike()) {
            speed = Pranks.TRIKE_SPEED;
        } else {
            speed = grounded ? RUN : AIR_RUN;
        }
        x += speed * dt;
        if (speed < 0 && bumpTime <= 0) x = Math.max(x, backLimit());
        walkingBack = speed < 0 && bumpTime <= 0;
        if (mischief() && bumpTime <= 0 && !skate.active()) pranks.lookAhead();
        if (speed > 0) pranks.ride(speed * dt);
        if (speed != 0) {
            walkAnim += dt * Math.abs(speed) / RUN;
            if (grounded && rnd.nextFloat() < dt * (boostTime > 0 ? 30 : 4)) fx.dust(x + 2, GROUND, 1);
        }

        float prevFeet = feetY;
        if (!grounded) {
            float g = (holding && holdTime < HOLD_MAX && vy < 0) ? GRAVITY_HOLD : GRAVITY;
            if (holding) holdTime += dt;
            vy += g * dt;
            feetY += vy * dt;
            if (feetY >= GROUND) {
                if (vy > 200) {
                    squash = 0.12f;
                    fx.dust(x + 6, GROUND, 4);
                }
                feetY = GROUND;
                vy = 0;
                grounded = true;
                combo = 0;
            }
        }

        updateCrossing(dt);
        spotLandmarks();
        updateThings(dt, prevFeet);
        powers.update(dt);
        goals.update(dt);
        if (skate.active()) return; // the node waits until the ride is over
        Node n = node();
        if (n != null && n.kind == NodeKind.RUN && !wholeRun && x >= BOTTLE_X && grounded && bumpTime <= 0) { // RUA ends at the park
            endNode();
            return;
        }

        boolean truckWaits = truckUnlocked && !truckLost && cross == Cross.DONE && x >= GARAGE_X - 30;
        boolean classicCarWaits = classicCarUnlocked && !classicCarUsed && x >= truckX - 30;
        if (truckWaits || classicCarWaits) {
            x = truckWaits ? GARAGE_X - 30 : truckX - 30;
            boardingClassicCar = classicCarWaits;
            phase = Phase.BOARD;
            boardTime = 0;
            pranks.trikeLeft = 0;
            sounds.add(S_UNLOCK);
            for (int i = 0; i < 12; i++) fx.sparkle(truckX + 40, GROUND - 20, 90);
            vehicleTalk();
        } else if (x >= STOP_X) {
            x = STOP_X;
            arriveAtSchool(false);
        }
    }

    /** Current running speed (the test bot uses it to time its jumps). */
    float runSpeed() {
        if (skate.active()) return skate.speed();
        if (boostTime > 0) return BOOST_SPEED;
        if (pranks.onTrike()) return Pranks.TRIKE_SPEED;
        return grounded ? RUN : AIR_RUN;
    }

    private void updateCrossing(float dt) {
        crossTime += dt;
        switch (cross) {
            case BEFORE:
                if (x >= CURB_X) {
                    x = CURB_X; // the pair never steps on the road while the light is red
                    cross = Cross.WAIT;
                    crossTime = 0;
                }
                break;
            case WAIT:
                if (crossTime > AUTO_PRESS_TIME) press(); // the game helps if nobody taps
                break;
            case PRESSED:
                if (crossTime > GREEN_DELAY && cars.isEmpty()) {
                    cross = Cross.GREEN;
                    crossTime = 0;
                    sounds.add(S_GREEN);
                }
                break;
            case GREEN:
                if (x >= ROAD_END) {
                    cross = Cross.DONE;
                    crossRewarded = true;
                    coins += 3;
                    coinPop = 0.3f;
                    sounds.add(S_FRUIT);
                    fx.text(x + 6, feetY - 40, "+3");
                    for (int i = 0; i < 8; i++) fx.sparkle(x + 6, feetY - 20, 80);
                }
                break;
            default:
                break;
        }
    }

    private void updateCars(float dt) {
        boolean near = mode == Mode.PLAY && phase == Phase.RUN && x > CURB_X - 260 && (cross == Cross.BEFORE || cross == Cross.WAIT);
        if (near) {
            carTimer -= dt;
            if (carTimer <= 0) {
                Car c = new Car();
                c.y = 100;
                c.color = rnd.nextInt(3);
                cars.add(c);
                carTimer = 1.3f;
            }
        }
        for (int i = cars.size() - 1; i >= 0; i--) {
            Car c = cars.get(i);
            c.y += 95f * dt;
            if (c.y > H + 30) cars.remove(i);
        }
    }

    private void updateThings(float dt, float prevFeet) {
        float pl = x - 10, pr = x + 13, pt = feetY - 26, pb = feetY;
        float ql = x - 18, qr = x + 21, qt = feetY - 44, qb = feetY + 2; // generous pick-up box
        for (Thing t : things) {
            if (t.gone) continue;
            float dx = t.x - x;
            if (!t.active) {
                float wake = t.kind == THIEF ? 250 : 380;
                if (dx > wake) continue;
                t.active = true;
                if (t.kind == DOG) t.vx = -60;
                if (t.kind == MONSTER) t.vx = -16;
                if (t.kind == ZOMBIE) t.vx = -14;
            }
            t.t += dt;
            switch (t.kind) {
                case COIN:
                case FRUIT:
                    if (t.kind == COIN && powers.magnetOn() && dx < 90 && dx > -30) { // the magnet pulls the coins in
                        t.x += (x - t.x) * Math.min(1f, dt * 6);
                        t.y += (feetY - 20 - t.y) * Math.min(1f, dt * 6);
                    }
                    if (overlap(ql, qr, qt, qb, t.x, t.x + t.w, t.y, t.y + t.h)) collect(t);
                    continue;
                case LOOSE:
                    updateLoose(t, dt);
                    if (t.t > 0.35f && overlap(ql, qr, qt, qb, t.x, t.x + t.w, t.y, t.y + t.h)) collect(t);
                    continue;
                case SPRING:
                    if (t.x + 13 > pl && t.x + 1 < pr && feetY >= GROUND - 8 && vy >= 0) {
                        react(E_SPRING);
                        vy = -SPRING_V;
                        grounded = false;
                        holding = false;
                        t.t = 0;
                        t.state = 1;
                        combo = 0;
                        sounds.add(S_BOING);
                    }
                    continue;
                case BOOST:
                    if (!t.hit && grounded && t.x + t.w > pl && t.x < pr) {
                        t.hit = true;
                        boostTime = BOOST_TIME;
                        sounds.add(S_DASH);
                        if (mischief()) pranks.boost(); // shirt helicopter!
                        react(E_BOOST);
                    }
                    continue;
                case TRASH:
                    if (!t.hit && !mischief() && t.x < pr && t.x + t.w > pl && feetY > GROUND - 18) pranks.knockTrash(t);
                    continue;
                case DOORBELL:
                case BALL:
                case HOSE:
                    continue; // the cousins stop in front of them (Pranks.lookAhead)
                case PIGEONS:
                    if (!t.hit && t.x < pr + 10) pranks.scarePigeons(t);
                    continue;
                case TRIKE:
                    if (!t.hit && t.x < pr && t.x + t.w > pl) pranks.startTrike(t);
                    continue;
                case MONSTER:
                    if (t.state == 0) t.y = GROUND - t.h - (float) Math.abs(Math.sin(t.t * 4)) * 6;
                    break;
                case THIEF:
                    if (t.state == T_PEEK && t.t > 1.0f) {
                        t.state = T_RUN;
                        t.vx = -80;
                    } else if (t.state == T_GOT_COINS) {
                        t.vx = -150;
                    } else if (t.state == T_TRIPPED || t.state == T_STOMPED) {
                        t.vx = 0;
                    }
                    break;
                default:
                    break;
            }
            if (t.state == POOFED) {
                if (t.t > 0.35f) t.gone = true;
                continue;
            }
            t.x += t.vx * dt;
            if (t.x < x - 420) {
                t.gone = true;
                continue;
            }
            if (t.hit) continue;
            if (t.kind == THIEF && t.state != T_RUN && t.state != T_PEEK) continue;
            float[] hb = hitbox(t);
            boolean stompable = t.kind == ZOMBIE || t.kind == MONSTER || t.kind == BOX || t.kind == THIEF;
            boolean flat = t.kind == PUDDLE || t.kind == HOLE;
            if (stompable && vy > 0 && prevFeet <= hb[2] + 6 && feetY >= hb[2] - 2 && pr > hb[0] - 3 && pl < hb[1] + 3) {
                stomp(t, hb);
                continue;
            }
            if (flat && feetY < GROUND - 1) continue; // jumped over
            if (overlap(pl, pr, pt, pb, hb[0], hb[1], hb[2], hb[3]) && safeTime <= 0 && bumpTime <= 0) {
                t.hit = true;
                if (t.kind == THIEF) steal(t);
                else if (t.kind == PUDDLE && trio()) pranks.splash(t); // the three cousins jump into the puddles
                else bump(t.kind);
            } else if (t.kind == THIEF && t.state == T_RUN && hb[1] < pl) {
                t.state = T_TRIPPED;
                t.t = 0;
                thiefDodged = true;
                sounds.add(S_FRUIT);
                fx.text(x + 4, feetY - 40, Lines.get("stage.city.wow"));
                for (int i = 0; i < 6; i++) fx.sparkle(x + 4, feetY - 24, 60);
            } else if (t.kind == DOG && hb[1] < pl && t.state == 0) {
                t.state = 1;
                fx.text(t.x + 6, GROUND - 26, "AU!");
            }
        }
        if (!pending.isEmpty()) {
            things.addAll(pending);
            pending.clear();
        }
    }

    private void updateLoose(Thing t, float dt) {
        t.vy += 520 * dt;
        t.x += t.vx * dt;
        t.y += t.vy * dt;
        if (t.y + t.h >= GROUND) {
            t.y = GROUND - t.h;
            t.vy = -Math.abs(t.vy) * 0.55f;
            t.vx *= 0.8f;
        }
        if (t.t > 3f) t.gone = true;
    }

    private void stomp(Thing t, float[] hb) {
        combo++;
        stomps++;
        vy = -STOMP_V;
        grounded = false;
        holding = false;
        feetY = Math.min(feetY, hb[2]);
        t.hit = true;
        sounds.add(S_STOMP);
        shake = 0.08f;
        react(E_STOMP);
        if (t.kind == BOX) {
            t.gone = true;
            sounds.add(S_BREAK);
            for (int i = 0; i < 4; i++) fx.particle(P_PLANK, t.x + 6, t.y + 6, rnd.nextFloat() * 120 - 60, -80 - rnd.nextFloat() * 80, 0.8f, 0);
            burst(t.x + 2, t.y - 4, 4);
            return;
        }
        if (t.kind == THIEF) {
            t.state = T_STOMPED;
            t.t = 0;
            thiefDodged = true;
            fx.text(t.x + 8, GROUND - 40, Lines.get("stage.city.wow"));
            burst(t.x + 4, GROUND - 24, 6);
            return;
        }
        // funny friends: a puff of stars and they are gone (nobody gets hurt)
        t.state = POOFED;
        t.t = 0;
        int reward = Math.min(3, combo + 1);
        coins += reward;
        coinPop = 0.3f;
        fx.text(t.x + 7, t.y - 8, combo > 1 ? "x" + combo + "!" : "+" + reward);
        fx.particle(P_POOF, t.x + t.w / 2, t.y + t.h / 2, 0, 0, 0.4f, 0);
        for (int i = 0; i < 6; i++) fx.sparkle(t.x + t.w / 2, t.y + t.h / 2, 90);
    }

    /** Coins that pop out and bounce around: they can be picked up again. */
    void burst(float bx, float by, int n) {
        for (int i = 0; i < n; i++) {
            Thing c = new Thing();
            c.kind = LOOSE;
            c.w = 8;
            c.h = 8;
            c.x = bx;
            c.y = by;
            c.vx = 20 + rnd.nextFloat() * 90;
            c.vy = -150 - rnd.nextFloat() * 100;
            c.active = true;
            pending.add(c);
        }
    }

    static float[] hitbox(Thing t) {
        switch (t.kind) {
            case BOX: return new float[]{t.x + 2, t.x + 10, GROUND - 11, GROUND};
            case PUDDLE: return new float[]{t.x + 6, t.x + 18, GROUND - 3, GROUND};
            case HOLE: return new float[]{t.x + 6, t.x + 14, GROUND - 3, GROUND};
            case DOG: return new float[]{t.x + 3, t.x + 15, GROUND - 9, GROUND};
            case MONSTER: return new float[]{t.x + 3, t.x + 11, t.y + 3, t.y + 12};
            case ZOMBIE: return new float[]{t.x + 4, t.x + 10, GROUND - 19, GROUND};
            case THIEF: return new float[]{t.x + 3, t.x + 12, GROUND - 16, GROUND};
            default: return new float[]{t.x, t.x + t.w, t.y, t.y + t.h};
        }
    }

    static boolean overlap(float l1, float r1, float t1, float b1, float l2, float r2, float t2, float b2) {
        return l1 < r2 && r1 > l2 && t1 < b2 && b1 > t2;
    }

    void collect(Thing t) {
        t.gone = true;
        if (t.kind == FRUIT) {
            addFruit();
        } else {
            coins++;
            coinPop = 0.2f;
            sounds.add(S_COIN);
        }
        for (int i = 0; i < 4; i++) fx.sparkle(t.x + t.w / 2, t.y + t.h / 2, 50);
    }

    void addFruit() {
        fruits++;
        sounds.add(S_FRUIT);
        meterPop = 0.3f;
        if (truckLost && !classicCarUnlocked && !classicCarUsed && phase == Phase.RUN) {
            classicCarFruits++;
            if (classicCarFruits >= FRUITS_FOR_CLASSIC_CAR && x + 260 < STOP_X - 120) {
                classicCarUnlocked = true;
                truckX = x + 260;
                truckV = 0;
                sounds.add(S_UNLOCK);
                fx.text(x + 6, feetY - 50, Lines.get("stage.city.wow"));
                meterPop = 1.2f;
            }
        }
        if (!truckUnlocked && fruits >= FRUITS_FOR_TRUCK) {
            truckUnlocked = true;
            sounds.add(S_UNLOCK);
            fx.text(x + 6, feetY - 50, Lines.get("stage.city.wow"));
            meterPop = 1.2f;
        }
    }

    /** The shield power takes the bump instead of the pair. Returns true when it did. */
    boolean shieldTakes() {
        if (!powers.useShield()) return false;
        sounds.add(S_BOING);
        fx.text(x + 6, feetY - 44, "ESCUDO!");
        for (int i = 0; i < 8; i++) fx.sparkle(x + 4, feetY - 18, 80);
        return true;
    }

    private void bump(int kind) {
        if (shieldTakes()) {
            safeTime = SAFE_TIME;
            return;
        }
        goals.tally.hit();
        bumpKind = kind;
        bumpTime = BUMP_TIME;
        safeTime = BUMP_TIME + SAFE_TIME;
        holding = false;
        shake = 0.25f;
        int lose = Math.min(3, coins);
        coins -= lose;
        burst(x, feetY - 24, lose); // they can be caught again
        for (Thing t : pending) t.vx = 40 - t.vx * 0.3f;
        sounds.add(S_BUMP);
        react(E_BUMP);
        if (pranks.onTrike()) pranks.endTrike();
        if (kind == PUDDLE) for (int i = 0; i < 6; i++) fx.particle(P_DUST, x + 6, GROUND, rnd.nextFloat() * 60 - 30, -60, 0.4f, 1);
    }

    private void steal(Thing t) {
        goals.tally.hit();
        int lose = Math.min(5, coins);
        coins -= lose;
        stolen = lose;
        t.state = T_GOT_COINS;
        t.t = 0;
        for (int i = 0; i < lose; i++) fx.particle(P_LOST_COIN, x, feetY - 20, -30 - i * 8, -50 - i * 6, 0.7f, 0);
        bumpKind = THIEF;
        bumpTime = 0.4f;
        safeTime = 0.4f + SAFE_TIME;
        shake = 0.2f;
        sounds.add(S_STEAL);
    }

    // ------------------------------------------------------------------ truck and drive

    private void updateBoard(float dt) {
        float before = boardTime;
        boardTime += dt;
        if (before < 1.1f && boardTime >= 1.1f) {
            shake = 0.3f;
            fx.dust(truckX + 4, GROUND, 6);
        }
        if (boardTime > 1.6f) {
            truckV += 420 * dt;
            truckX += truckV * dt;
            if (rnd.nextFloat() < dt * 30) fx.dust(truckX + 2, GROUND, 1);
        }
        if (before < 2.5f && boardTime >= 2.5f) flash = 0.5f;
        if (boardTime >= 2.8f) {
            phase = Phase.DRIVE;
            if (boardingClassicCar) {
                classicCarUsed = true;
                courseStart = runProgress();
                courseSpan = 1 - courseStart;
                drive = new Drive(this, Drive.CLASSIC_CAR);
            } else {
                drive = new Drive(this);
                courseStart = 0.55f;
                courseSpan = 0.45f;
            }
            flash = 0.5f;
        }
    }

    /** How far the pair is on the jump into the truck (0..1), or -1 once inside. */
    float boardProgress() {
        if (phase != Phase.BOARD || boardTime < 0.5f) return 0;
        if (boardTime > 1.1f) return -1;
        return (boardTime - 0.5f) / 0.6f;
    }

    /** The pickup reached the airport (take the plane), the plane landed (take the jeep), or the school. */
    private void nextCourse() {
        if (drive.result == Drive.R_AIRPORT && stagesOn) { // the side view flight: up and down over cities, forests, beaches
            courseStart += courseSpan * drive.progress();
            courseSpan = (1 - courseStart) * 0.6f;
            flew = true;
            vehicleTalk();
            stage(bonuses.rnd.nextInt(10) < 4 ? Stages.HELICOPTER : Stages.FLIGHT, () -> {
                courseStart += courseSpan;
                courseSpan = 1 - courseStart;
                drive = new Drive(this, Drive.JEEP);
                phase = Phase.DRIVE;
                sounds.add(S_GO);
                vehicleTalk();
            });
        } else if (drive.result == Drive.R_AIRPORT) {
            courseStart += courseSpan * drive.progress();
            courseSpan = (1 - courseStart) * 0.6f;
            drive = new Drive(this, Drive.PLANE);
            flew = true;
            flash = 0.6f;
            sounds.add(S_UNLOCK);
            vehicleTalk();
        } else if (drive.result == Drive.R_LANDED) {
            courseStart += courseSpan;
            courseSpan = 1 - courseStart;
            drive = new Drive(this, Drive.JEEP);
            flash = 0.6f;
            sounds.add(S_GO);
            vehicleTalk();
        } else if (drive.result == Drive.R_CAUGHT) {
            loseRide();
        } else {
            finishDrive(drive.kind == Drive.JEEP);
        }
    }

    /** The police stopped the car: no more car, they go on foot (and with 8 more fruits there is the little green car). */
    private void loseRide() {
        boolean wasClassicCar = drive.kind == Drive.CLASSIC_CAR;
        policeStops++;
        if (stagesOn) { // the fine as a scene: everybody gets out, the tow truck takes the car away
            stage(wasClassicCar ? Stages.FINE_CLASSIC_CAR : Stages.FINE, Lines.get("game.banner.on_foot"), () -> onFoot(wasClassicCar));
            return;
        }
        drive = null;
        onFoot(wasClassicCar);
    }

    /** After the fine: no more car, on foot from here. */
    private void onFoot(boolean wasClassicCar) {
        phase = Phase.RUN;
        if (wasClassicCar) classicCarUsed = true;
        else truckLost = true;
        boardingClassicCar = false;
        cross = Cross.DONE;
        x = wasClassicCar ? Math.min(STOP_X - 500, x + 300) : GARAGE_X + 90;
        feetY = GROUND;
        vy = 0;
        grounded = true;
        boostTime = 0;
        bumpTime = 0;
        safeTime = 1f;
        classicCarFruits = 0;
        introTime = INTRO_TIME - 0.8f;
        flash = 0.5f;
        speech.clear();
        speech.say(0, Lines.get("game.ride.lets_walk_call", "call", who().call), 1.6f);
        if (!wasClassicCar) speech.say(1, Lines.get("game.ride.grab_some_fruit"), 1.3f);
        reactCooldown = 3.2f;
    }

    /** 0..1 of the way on foot, for the HUD path. */
    float runProgress() {
        float run = Math.max(0, x - START_X);
        if (truckUnlocked && !truckLost) return Math.min(1f, run / (GARAGE_X - START_X)) * 0.55f;
        return Math.min(1f, run / (STOP_X - START_X));
    }

    private void finishDrive(boolean byJeep) {
        x = STOP_X;
        truckX = STOP_X - 92;
        truckV = 0;
        feetY = GROUND;
        vy = 0;
        grounded = true;
        cameByJeep = byJeep;
        cameByClassicCar = drive.kind == Drive.CLASSIC_CAR;
        flash = 0.5f;
        arriveAtSchool(true);
    }

    /**
     * The run reached the school stop: the node ends there (the arrival itself is the ESCOLA node). Outside a node (the
     * validation menu drives) the door scene plays and it goes back to the menu.
     */
    private void arriveAtSchool(boolean byTruck) {
        arrived = true;
        cameByTruck = byTruck;
        if (nodeAt >= 0) {
            endNode();
            return;
        }
        phase = Phase.ENDING;
        endTime = 0;
        kidOffset = 0;
    }

    private void updateEnding(float dt) {
        float before = endTime;
        endTime += dt;
        float doorOffset = SCHOOL_DOOR_X - kidBaseX();
        if (endTime > 0.6f && kidOffset < doorOffset) {
            kidOffset = Math.min(doorOffset, kidOffset + 70f * dt);
            walkAnim += dt;
        }
        if (before < 2.0f && endTime >= 2.0f) {
            sounds.add(S_HOORAY);
            fx.confetti(camX(), viewW, 50);
            fx.particle(P_HEART, kidX() + 4, GROUND - 34, 0, -16, 1.6f, 0);
            fx.particle(P_HEART, x + 4, GROUND - 46, 0, -16, 1.6f, 0);
        }
        if (before < END_PANEL_AT && endTime >= END_PANEL_AT) {
            if (nodeAt >= 0) endNode(); // ESCOLA is done: back to the map
            else phase = Phase.RUN; // the validation menu: back to it
        }
    }

    // ------------------------------------------------------------------ camera and particles

    float camX() {
        if (mode == Mode.TITLE) return titleScroll;
        float follow = x - PAIR_SCREEN_X;
        if (phase != Phase.ENDING) return follow;
        // at the school the camera slides so the school is in the middle of the screen
        float target = SCHOOL_X + 75 - viewW / 2f;
        float k = Math.min(1f, endTime / 1.2f);
        return follow + (target - follow) * k;
    }

}
