package com.g12k.papai;

/**
 * Make the bed: the boy wakes up in his messy bed (he yawns, stretches, and jumps out, throwing the pillow and the teddy bear
 * to the floor). Then the child makes the bed: drag the blanket across the bed to cover it neatly, drag the pillow to the head
 * of the bed, drag the teddy bear onto the bed. The boy cheers beside the bed.
 * Rules only, no Android classes: the drawing lives in BedBonusView.
 */
final class BedBonus extends Bonus {
    static final int GRAB_NONE = 0, GRAB_BLANKET = 1, GRAB_PILLOW = 2, GRAB_TEDDY = 3;
    // the wake up animation, in seconds
    static final float T_YAWN = 0.9f, T_SIT = 1.6f, T_JUMP = 2.0f, WAKE_TIME = 3.0f;
    static final float BED_W = 140, BED_TOP = 112; // BED_TOP: the mattress surface, where the blanket and the pillow lie
    static final float BLANKET_Y = 106;            // the top of a neat blanket
    static final float HIT = 15;                   // half size of each touch box: 30 virtual pixels
    static final float SNAP = 26;                  // the pillow and the teddy snap when they are this close to their place
    static final float BLANKET_STEP = 20;          // help() pulls the blanket this far
    static final float W_BLANKET = 0.3f, W_PILLOW = 0.2f, W_TEDDY = 0.2f, W_TOYS = 0.3f;
    static final float FLOOR_Y = 168;              // where the boy's feet stand

    final float cx, gx, bedL, bedR;                // gx: left side of the 240 pixel wide room, centered on the screen
    final float startEdge, targetEdge;             // blanket edge: where it starts, and where it covers the whole bed
    final int pajama, blanketColor;                // random colors
    float blanketX;
    boolean blanketDone;
    private float wheel;                           // blanket distance pulled since the last whoosh sound
    float pillowX, pillowY, pillowShake, pillowSpark;
    boolean pillowSnapped;
    float teddyX, teddyY, teddyShake, teddySpark;
    boolean teddySnapped;
    final float pillowFloorX, pillowFloorY, teddyFloorX, teddyFloorY; // where they land when the boy throws them
    float wake;                                    // seconds of the wake up animation
    final float[] wrinkle = new float[3];
    int grab = GRAB_NONE;
    float grabX, grabY;                            // where the finger is while it drags something
    private float offX, offY;                      // finger to object offset, so the object does not jump under the finger
    private boolean yawned, jumped, landed;
    final ToyTidy toys;
    final TapSpot cat, boy;
    /** Where the cat sits on the floor (the view draws it there). */
    float tidySpark, tidyX, tidyY;

    BedBonus(Game game, long seed) {
        super(game, seed);
        cx = viewW / 2f;
        gx = cx - 120;
        bedL = gx + 8;
        bedR = bedL + BED_W;
        startEdge = bedR - 46;
        targetEdge = bedL + 30;
        blanketX = startEdge;
        pajama = rnd.nextInt(3); // light blue, mint or lilac (BoyArt.PAJAMA)
        blanketColor = rnd.nextInt(3);
        for (int i = 0; i < wrinkle.length; i++) wrinkle[i] = 0.2f + rnd.nextFloat() * 0.6f;
        pillowFloorX = gx + 56 + rnd.nextFloat() * 36;
        pillowFloorY = 154 + rnd.nextFloat() * 8;
        teddyFloorX = gx + 112 + rnd.nextFloat() * 30;
        teddyFloorY = 152 + rnd.nextFloat() * 8;
        toys = new ToyTidy(rnd, gx, 173);
        cat = new TapSpot(gx + 224, 164, 20, 1.2f);
        boy = new TapSpot(bedL + 40, 96, 34, 0.5f);
        pillowX = pillowTargetX();
        pillowY = pillowTargetY();
        teddyX = teddyAsleepX();
        teddyY = teddyAsleepY();
    }

    @Override
    String title() {
        return Lines.get("bonus.bed.title");
    }

    /** True once the boy has jumped out of the bed: from now on the child can play. */
    boolean ready() {
        return wake >= WAKE_TIME;
    }

    /** Where the pillow goes: the head of the bed. */
    float pillowTargetX() {
        return bedL + 30;
    }

    float pillowTargetY() {
        return 106;
    }

    /** Where the teddy goes: sitting on the blanket. */
    float teddyTargetX() {
        return bedL + 98;
    }

    float teddyTargetY() {
        return 94;
    }

    /** Where the teddy sleeps next to the boy. */
    float teddyAsleepX() {
        return bedL + 76;
    }

    float teddyAsleepY() {
        return 78;
    }

    /** Where the boy stands beside the bed. */
    float boyX() {
        return gx + 190;
    }

    /** 0 when the blanket is crumpled at the foot of the bed, 1 when it covers the whole bed. */
    float stretch() {
        return (startEdge - blanketX) / (startEdge - targetEdge);
    }

    /** Where the hint hand points: the next thing to drag, or null when everything is done (or he is still waking up). */
    float[] nextTarget() {
        if (!ready()) return wake < T_JUMP - 0.3f ? new float[]{boy.x, boy.y} : null;
        if (!toys.allTidy()) return toys.next();
        if (!blanketDone) return new float[]{blanketX + 4, 108};
        if (!pillowSnapped) return new float[]{pillowX, pillowY};
        if (!teddySnapped) return new float[]{teddyX, teddyY};
        return null;
    }

    @Override
    float progress() {
        if (bedMade() && toys.allTidy()) return 1f;
        float p = W_BLANKET * stretch() + (pillowSnapped ? W_PILLOW : 0) + (teddySnapped ? W_TEDDY : 0) + W_TOYS * toys.fraction();
        return Math.min(0.99f, p); // 1 only when everything is done, so float rounding cannot finish it early
    }

    boolean bedMade() {
        return blanketDone && pillowSnapped && teddySnapped;
    }

    /** True when a point is over the bed, from the headboard to the foot. */
    boolean onBed(float x, float y) {
        return x >= bedL - 4 && x <= bedR + 4 && y >= 66 && y <= BED_TOP + 16;
    }

    /** True when a point is on the blanket (the whole blanket can be grabbed, not only its edge). */
    boolean onBlanket(float x, float y) {
        return x >= blanketX - HIT && x <= bedR && y >= 90 && y <= 134;
    }

    @Override
    void onDown(float x, float y) {
        grab = GRAB_NONE;
        if (!ready()) {
            // a tap on the sleeping boy makes him jump out of bed right now
            if (wake < T_JUMP - 0.3f && boy.tap(x, y)) {
                wake = T_JUMP - 0.3f;
                sound(Game.S_BOING);
            }
            return;
        }
        grabX = x;
        grabY = y;
        int toy = toys.tap(x, y);
        if (toy >= 0) {
            sound(Game.S_FRUIT);
            tidySpark = 0.6f;
            tidyX = x;
            tidyY = y;
            progressed();
            return;
        }
        if (!pillowSnapped && Math.abs(x - pillowX) <= HIT + 6 && Math.abs(y - pillowY) <= HIT) {
            grab = GRAB_PILLOW;
            offX = pillowX - x;
            offY = pillowY - y;
            sound(Game.S_BUTTON);
            return;
        }
        if (!teddySnapped && Math.abs(x - teddyX) <= HIT && Math.abs(y - teddyY) <= HIT + 4) {
            grab = GRAB_TEDDY;
            offX = teddyX - x;
            offY = teddyY - y;
            sound(Game.S_BUTTON);
            return;
        }
        if (cat.tap(x, y)) {
            sound(Game.S_MEOW);
            progressed();
            return;
        }
        if (!blanketDone && onBlanket(x, y)) {
            grab = GRAB_BLANKET;
            offX = blanketX - x;
            wheel = 0;
            sound(Game.S_BUTTON);
        }
    }

    @Override
    void onMove(float x, float y) {
        grabX = x;
        grabY = y;
        if (grab == GRAB_BLANKET) {
            if (stretchTo(Math.max(x + offX, targetEdge))) progressed();
        } else if (grab == GRAB_PILLOW) {
            pillowX = clamp(x + offX, 4, viewW - 4);
            pillowY = clamp(y + offY, Bonus.TOP + 4, Game.H - 4);
            if (Math.hypot(pillowX - pillowTargetX(), pillowY - pillowTargetY()) <= SNAP) {
                snapPillow();
                progressed();
            }
        } else if (grab == GRAB_TEDDY) {
            teddyX = clamp(x + offX, 4, viewW - 4);
            teddyY = clamp(y + offY, Bonus.TOP + 4, Game.H - 4);
            if (Math.hypot(teddyX - teddyTargetX(), teddyY - teddyTargetY()) <= SNAP) {
                snapTeddy();
                progressed();
            }
        }
    }

    @Override
    void onUp(float x, float y) {
        // a small child lets go anywhere on the bed: that counts, the toy then slides to its neat place
        if (grab == GRAB_PILLOW && !pillowSnapped && onBed(pillowX, pillowY)) {
            snapPillow();
            progressed();
        } else if (grab == GRAB_TEDDY && !teddySnapped && onBed(teddyX, teddyY)) {
            snapTeddy();
            progressed();
        } else if (grab == GRAB_PILLOW && !pillowSnapped) {
            pillowShake = 0.4f;
            sound(Game.S_BOING);
        } else if (grab == GRAB_TEDDY && !teddySnapped) {
            teddyShake = 0.4f;
            sound(Game.S_BOING);
        }
        grab = GRAB_NONE;
    }

    /** One step, only when autoHelp is on (the tests): in the game the child must make the bed, help() only waits for the hint. */
    @Override
    void help() {
        if (!autoHelp || !ready()) return;
        if (!toys.allTidy()) {
            toys.help();
            return;
        }
        if (!blanketDone) {
            stretchTo(Math.max(targetEdge, blanketX - BLANKET_STEP));
            return;
        }
        if (!pillowSnapped) {
            snapPillow();
            return;
        }
        if (!teddySnapped) snapTeddy();
    }

    @Override
    void tick(float dt) {
        pillowShake = Math.max(0, pillowShake - dt);
        pillowSpark = Math.max(0, pillowSpark - dt);
        teddyShake = Math.max(0, teddyShake - dt);
        teddySpark = Math.max(0, teddySpark - dt);
        tidySpark = Math.max(0, tidySpark - dt);
        toys.tick(dt);
        cat.tick(dt);
        boy.tick(dt);
        if (!ready()) {
            progressed(); // the hint and the help wait until he is out of the bed
            wake += dt;
            wakeEvents();
            if (ready()) {
                pillowX = pillowFloorX;
                pillowY = pillowFloorY;
                teddyX = teddyFloorX;
                teddyY = teddyFloorY;
            }
        }
    }

    private void wakeEvents() {
        if (!yawned && wake >= T_YAWN) {
            yawned = true;
            sound(Game.S_TALK_LO);
        }
        if (!jumped && wake >= T_JUMP) {
            jumped = true;
            sound(Game.S_JUMP);
            say("pt", Lines.get("bonus.bed.good_morning"));
        }
        if (!landed && wake >= T_JUMP + 0.8f) {
            landed = true;
            sound(Game.S_BUMP);
        }
    }

    /** 0..1 along the jump of the boy (and of the things he throws). */
    float jumpT() {
        return clamp((wake - T_JUMP) / (WAKE_TIME - T_JUMP), 0, 1);
    }

    /** Pulls the blanket edge left to newX. Only ever to the left, so the progress never goes back. Returns true if it moved. */
    private boolean stretchTo(float newX) {
        if (newX >= blanketX) return false;
        wheel += blanketX - newX;
        blanketX = newX;
        if (wheel >= 10) {
            wheel = 0;
            sound(Game.S_WHOOSH);
        }
        if (!blanketDone && blanketX <= targetEdge) {
            blanketDone = true;
            blanketX = targetEdge;
            sound(Game.S_UNLOCK);
        }
        return true;
    }

    private void snapPillow() {
        pillowSnapped = true;
        pillowX = pillowTargetX();
        pillowY = pillowTargetY();
        grab = GRAB_NONE;
        pillowSpark = 0.6f;
        sound(Game.S_TWEET);
    }

    private void snapTeddy() {
        teddySnapped = true;
        teddyX = teddyTargetX();
        teddyY = teddyTargetY();
        grab = GRAB_NONE;
        teddySpark = 0.6f;
        sound(Game.S_COIN);
    }

    static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
