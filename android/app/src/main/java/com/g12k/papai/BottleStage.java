package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * The bottle climb: the boy is hungry and only the companion can fetch his milk bottle. A giant toy room seen from the
 * side: tilted shelves zig-zag up (ground plus 4 planks), ladders join them, and at the top a naughty cat guards the
 * bottle and pushes toys down: rolling balls and oranges, hopping rubber ducks and a wind-up toy car. They roll down the
 * tilted planks, drop to the plank below at the low end (sometimes down a ladder) and leave in the toy box at the bottom.
 *
 * Controls: hold the left or right quarter to walk; a big round JUMP button sits in the bottom right corner (it turns into a
 * climb button at a ladder, where a big UP button also shows); any quick tap that is not a walk hold jumps too. Holding a direction at a ladder bottom climbs it by itself. A big round DOWN button sits in the bottom left corner
 * (a swipe down works too): the companion drops through the plank to the one below, to dodge toys or step back down.
 * Jumping over a toy gives a coin, a pillow power up bonks toys away for a few seconds. A hit costs coins (BottlePenalty),
 * the coins fly off, the companion stumbles one plank down (only for the first hits) and blinks; never back to the start
 * and never a game over. When the child is idle the companion walks and climbs alone (dodging badly).
 */
final class BottleStage extends Stage {
    // the planks
    static final int FLOORS = 5, TOP = FLOORS - 1;
    static final float[] BASE_Y = {172, 142, 112, 82, 52};
    static final float TILT = 5, GAP = 22;
    /** Roll direction of every floor: the low end of the plank. Ground rolls left into the toy box. */
    static final int[] DIR = {-1, -1, 1, -1, 1};
    static final float TOY_BOX_X = 16;

    // the companion
    static final float WALK = 34, CLIMB = 26, JUMP_V = -190, GRAVITY = 850;
    /** A short snappy hop (about 21 px, 0.45 s in the air); holding the button while rising eases gravity for a capped higher hop (about 30 px). */
    static final float HOLD_GRAVITY = 0.7f, SQUASH_TIME = 0.14f;
    /** A jump pressed this long before landing is kept, and a touch shorter than TAP_TIME is a tap. */
    static final float JUMP_BUFFER = 0.15f, TAP_TIME = 0.25f, NEAR_TOY = 46;
    static final float BODY_H = 26, BODY_HALF = 4, HIT_SLACK = 0, FEET_SLACK = 7, LADDER_REACH = 7;
    static final float BLINK = 1.5f, DIZZY = 0.5f, PILLOW = 6f, PILLOW_REACH = 18;
    static final float SWIPE = 22, DROP_HOP = -70;
    static final float IDLE_HELP = 6f, HELP_SPEED = 0.65f, HELP_JUMP_CHANCE = 0.75f, JUMP_LEAD = 0.23f;

    // toys
    static final int BALL = 0, ORANGE = 1, DUCK = 2, CAR = 3, KINDS = 4;
    static final float[] KIND_SPEED = {1f, 0.85f, 0.9f, 1.6f};
    static final float[] KIND_R = {5, 4.5f, 5, 5};
    static final String[][] WORDS = {{"BALL", "PELOTA"}, {"ORANGE", "NARANJA"}, {"DUCK", "PATO"}, {"CAR", "COCHE"}};

    // phases
    static final int PLAY = 0, GRAB = 1, RETURN = 2, GIVE = 3;

    static final class Roller {
        int kind, floor, dir;
        float x, y, vy, speed, hop;
        /** 0 rolling on a floor, 1 falling off the low end, 2 dropping down a ladder. */
        int state;
        boolean jumped, helperDecided, helperJumps, gone, ladderChecked;
        float lastLadderCheck = -1;

        float r() {
            return KIND_R[kind];
        }

        /** Center height including the duck hop. */
        float cy() {
            return y - hop;
        }
    }

    /** Floating feedback: 0 "+1" text, 1 POF! with stars, 2 hearts, 3 a lost coin flying off. */
    static final class Pop {
        int kind;
        float x, y, t, vx, vy;
        String text;
    }

    final float[] x0 = new float[FLOORS], x1 = new float[FLOORS];
    final float[] ladderX = new float[TOP];
    final float catX, bottleX, goalX, boyX, startX;
    final List<Roller> things = new ArrayList<>();
    final List<Pop> pops = new ArrayList<>();
    /** Pillows lying on planks: {x, floor}. */
    final List<float[]> pillows = new ArrayList<>();
    final boolean[] named = new boolean[KINDS];

    // companion state
    int floor;
    float x, feet, vy;
    boolean air, climbing;
    int face = -1;
    float blink, dizzy, pillowTime, swing;
    int hits, jumpsOver, bonks;

    // input and help
    int hold;
    boolean touching;
    float idle, touchTime, jumpBuffer, squashTime;
    boolean fromButton, swiped;
    float downStartY;
    boolean spawnOn = true;

    // pusher
    float spawnTimer = 2.5f, catPush;
    int lastKind = -1;

    // flow
    int phase = PLAY;
    float phaseTime, best, ufaCooldown, cheerTimer = 9, pillowRespawn = -1;
    boolean bottleHeld, boyHasBottle, cheered;
    int talkStep;
    int retStep;

    BottleStage(Game game, long seed) {
        super(game, seed);
        float w = viewW;
        for (int k = 0; k < FLOORS; k++) {
            if (k == 0) {
                x0[k] = 0;
                x1[k] = w;
            } else if (DIR[k] < 0) {
                x0[k] = GAP;
                x1[k] = w;
            } else {
                x0[k] = 0;
                x1[k] = w - GAP;
            }
        }
        float[] at = {0.62f, 0.2f, 0.8f, 0.5f};
        for (int k = 0; k < TOP; k++) ladderX[k] = Math.round(w * (at[k] + (rnd.nextFloat() - 0.5f) * 0.06f));
        ladderX[1] = Math.max(ladderX[1], GAP + 20);
        catX = Math.max(40, Math.round(w * 0.16f));
        bottleX = catX - 18;
        goalX = catX + 12;
        boyX = w - 46;
        startX = w - 72;
        x = startX;
        feet = floorY(0, x);
        // two pillows on random middle planks, away from the ladders
        int a = 1 + rnd.nextInt(3), b = 1 + rnd.nextInt(3);
        if (b == a) b = a % 3 + 1;
        addPillow(a);
        addPillow(b);
    }

    @Override
    String title() {
        return "A MAMADEIRA!";
    }

    @Override
    int music() {
        return 0;
    }

    // geometry

    /** Height of the top of plank k at x (larger is lower on the screen). */
    float floorY(int k, float x) {
        if (k == 0) return BASE_Y[0];
        float t = (x - x0[k]) / (x1[k] - x0[k]);
        t = Math.max(0, Math.min(1, t));
        if (DIR[k] < 0) t = 1 - t;
        return BASE_Y[k] - TILT / 2 + TILT * t;
    }

    float ladderBottom(int k) {
        return floorY(k, ladderX[k]);
    }

    float ladderTop(int k) {
        return floorY(k + 1, ladderX[k]);
    }

    /** True when the companion stands at the bottom of the ladder of its floor. */
    boolean atLadder() {
        return phase == PLAY && !air && !climbing && floor < TOP && Math.abs(x - ladderX[floor]) < LADDER_REACH;
    }

    /** Center and size of the big UP button shown at a ladder bottom. */
    float[] upButton() {
        float lx = floor < TOP ? ladderX[floor] : x;
        return new float[]{lx, feet - 44, 13};
    }

    /** Center and radius of the big round JUMP button in the bottom right corner. */
    float[] jumpButton() {
        return new float[]{viewW - 20, 150, 17};
    }

    /** Center and radius of the big round DOWN button in the bottom left corner. */
    float[] downButton() {
        return new float[]{20, 150, 17};
    }

    boolean onDownButton(float tx, float ty) {
        float[] b = downButton();
        return Math.hypot(tx - b[0], ty - b[1]) < b[2] + 4;
    }

    /** True when going down is possible now: on a plank above the ground, standing, walking or in a jump (not climbing, not dizzy). */
    boolean canDrop() {
        return phase == PLAY && floor > 0 && !climbing && dizzy <= 0;
    }

    boolean onButton(float tx, float ty) {
        float[] b = jumpButton();
        return Math.hypot(tx - b[0], ty - b[1]) < b[2] + 4;
    }

    /** True when a toy on the companion's plank is rolling closer: the PULE! hint flashes over the button. */
    boolean toyClose() {
        if (phase != PLAY || climbing || air) return false;
        for (Roller r : things) {
            if (r.state != 0 || r.floor != floor) continue;
            float dx = r.x - x;
            if (Math.abs(dx) < NEAR_TOY && Math.signum(dx) != r.dir) return true;
        }
        return false;
    }

    float difficulty() {
        return Math.min(1, time / 80f);
    }

    boolean showHint() {
        return phase == PLAY && (time < 6 || idle > 3);
    }

    boolean helping() {
        return phase == PLAY && !touching && idle > IDLE_HELP;
    }

    // input

    @Override
    void onDown(float tx, float ty) {
        touching = true;
        idle = 0;
        touchTime = 0;
        fromButton = false;
        swiped = false;
        downStartY = ty;
        if (phase != PLAY) return;
        if (onDownButton(tx, ty)) {
            fromButton = true;
            hold = 0;
            drop();
            return;
        }
        if (onButton(tx, ty)) {
            fromButton = true;
            hold = 0;
            if (atLadder()) startClimb();
            else jump();
            return;
        }
        float[] b = upButton();
        if (atLadder() && Math.abs(tx - b[0]) < b[2] + 6 && Math.abs(ty - b[1]) < b[2] + 6) {
            startClimb();
            return;
        }
        hold = zone(tx);
        if (hold == 0) {
            if (atLadder()) startClimb();
            else jump();
        }
    }

    @Override
    void onMove(float tx, float ty) {
        if (!touching) return;
        idle = 0;
        hold = zone(tx);
        if (!swiped && phase == PLAY && ty - downStartY > SWIPE) {
            swiped = true;
            fromButton = true;
            hold = 0;
            drop();
        }
    }

    @Override
    void onUp(float tx, float ty) {
        boolean tap = touching && !fromButton && touchTime < TAP_TIME && zone(tx) != 0;
        touching = false;
        hold = 0;
        // a quick tap on a walk side is a jump too
        if (tap && phase == PLAY && !atLadder()) jump();
    }

    int zone(float tx) {
        if (tx < viewW / 4f) return -1;
        if (tx > viewW * 3 / 4f) return 1;
        return 0;
    }

    void jump() {
        if (climbing || dizzy > 0 || phase != PLAY) return;
        if (air) {
            jumpBuffer = JUMP_BUFFER;
            return;
        }
        jumpBuffer = 0;
        air = true;
        vy = JUMP_V;
        sound(Game.S_JUMP);
    }

    /** DOWN: falls through the plank to the one below at the same spot (a ladder can be skipped), landing with a squash. */
    void drop() {
        if (!canDrop()) return;
        floor--;
        x = Math.max(x0[floor] + 6, Math.min(x1[floor] - 6, x));
        if (floor == 0) x = Math.min(x, boyX - 10);
        air = true;
        vy = Math.max(0, vy);
        jumpBuffer = 0;
        sound(Game.S_WHOOSH);
    }

    void startClimb() {
        if (!atLadder() || dizzy > 0) return;
        climbing = true;
        x = ladderX[floor];
        sound(Game.S_BUTTON);
    }

    // rules

    @Override
    float progress() {
        if (phase == PLAY) {
            float total = 0, done = 0, entry = startX;
            for (int k = 0; k < FLOORS; k++) {
                float target = k < TOP ? ladderX[k] : goalX;
                float seg = Math.abs(entry - target);
                float climb = k < TOP ? ladderBottom(k) - ladderTop(k) : 0;
                total += seg + climb;
                if (k < floor) done += seg + climb;
                else if (k == floor) {
                    done += Math.max(0, Math.min(seg, seg - Math.abs(target - x)));
                    if (climbing) done += Math.max(0, ladderBottom(k) - feet);
                }
                entry = target;
            }
            best = Math.max(best, 0.9f * done / total);
            return Math.min(0.9f, best);
        }
        float f = phase == GRAB ? 0.2f : phase == RETURN ? 0.4f + 0.4f * retStep / (2f * TOP + 1) : 0.9f;
        return Math.min(0.99f, 0.9f + 0.1f * f);
    }

    @Override
    void tick(float dt) {
        phaseTime += dt;
        if (!touching) idle += dt;
        else touchTime += dt;
        jumpBuffer = Math.max(0, jumpBuffer - dt);
        squashTime = Math.max(0, squashTime - dt);
        ufaCooldown -= dt;
        intro();
        updatePops(dt);
        if (phase == PLAY) {
            play(dt);
        } else if (phase == GRAB) {
            catPush = Math.max(0, catPush - dt);
            if (phaseTime > 1.3f) setPhase(RETURN);
        } else if (phase == RETURN) {
            goHome(dt);
        } else {
            give(dt);
        }
    }

    private void intro() {
        if (talkStep == 0 && time > 0.2f) {
            talk(1, Lines.get("stage.bottle.i_am_hungry"));
            talkStep = 1;
        } else if (talkStep == 1 && time > 1.2f) {
            talk(0, Lines.get("stage.bottle.i_am_coming_call", "call", game.who().call));
            talkStep = 2;
        } else if (talkStep == 2 && time > 2.4f) {
            if (game.companion == Game.C_TRIO) talk(2, Lines.get("stage.bottle.go_pedro"));
            talkStep = 3;
        }
    }

    private void setPhase(int p) {
        phase = p;
        phaseTime = 0;
    }

    private void play(float dt) {
        blink = Math.max(0, blink - dt);
        dizzy = Math.max(0, dizzy - dt);
        swing += dt;
        if (pillowTime > 0) pillowTime = Math.max(0, pillowTime - dt);
        pusher(dt);
        moveCompanion(dt);
        for (Roller r : things) roll(r, dt);
        collide();
        things.removeIf(r -> r.gone);
        pillowsTick(dt);
        if (game.companion == Game.C_TRIO) {
            cheerTimer -= dt;
            if (cheerTimer <= 0) {
                cheerTimer = 14 + rnd.nextFloat() * 6;
                if (game.speech.isEmpty()) talk(2, rnd.nextBoolean() ?  Lines.get("stage.bottle.go_pedro")  :  Lines.get("stage.bottle.come_on_pedro"));
            }
        }
        if (floor == TOP && !climbing && x <= goalX) grab();
    }

    private void moveCompanion(float dt) {
        int dir = hold;
        float speed = WALK;
        if (helping()) {
            dir = helperDir();
            speed = WALK * HELP_SPEED;
        }
        if (dizzy > 0) dir = 0;
        if (climbing) {
            feet -= CLIMB * dt;
            float top = ladderTop(floor);
            if (feet <= top) {
                floor++;
                climbing = false;
                feet = floorY(floor, x);
                sound(Game.S_BOING);
            }
            return;
        }
        if (dir != 0 && !air && floor < TOP && Math.abs(x - ladderX[floor]) < LADDER_REACH) {
            startClimb();
            if (climbing) return;
        }
        if (dir != 0) {
            face = dir;
            x += dir * speed * dt;
        }
        x = Math.max(Math.max(6, x0[floor] + 6), Math.min(Math.min(viewW - 6, x1[floor] - 6), x));
        if (floor == 0) x = Math.min(x, boyX - 10);
        float ground = floorY(floor, x);
        if (air) {
            vy += GRAVITY * (touching && vy < 0 ? HOLD_GRAVITY : 1) * dt;
            feet += vy * dt;
            if (feet >= ground) {
                feet = ground;
                air = false;
                vy = 0;
                squashTime = SQUASH_TIME;
                if (jumpBuffer > 0) jump();
            }
        } else {
            feet = ground;
        }
        if (helping() && !air && dizzy <= 0) helperDodge();
    }

    /** Landing squash 0..1 (1 right at touchdown): the sprite is drawn a little wide and short. */
    float squash() {
        return squashTime / SQUASH_TIME;
    }

    /** The idle helper walks toward the next ladder, then to the bottle. */
    int helperDir() {
        float target = floor < TOP ? ladderX[floor] : goalX - 2;
        if (Math.abs(target - x) < 1.5f && floor < TOP) return target >= x ? 1 : -1;
        return target > x ? 1 : -1;
    }

    /** It jumps over most of the toys, a bit late sometimes: the idle helper dodges only fairly. */
    private void helperDodge() {
        for (Roller r : things) {
            if (r.state != 0 || r.floor != floor) continue;
            float dx = r.x - x;
            if (Math.abs(dx) > 40 || Math.signum(dx) == r.dir) continue;
            if (!r.helperDecided) {
                r.helperDecided = true;
                r.helperJumps = rnd.nextFloat() < HELP_JUMP_CHANCE;
            }
            // jump so that the toy passes under the middle of the flight
            float closing = r.speed + (helperDir() == (dx > 0 ? 1 : -1) ? WALK * HELP_SPEED : 0);
            if (r.helperJumps && Math.abs(dx) < closing * JUMP_LEAD) {
                jump();
                return;
            }
        }
    }

    private void pusher(float dt) {
        catPush = Math.max(0, catPush - dt);
        if (!spawnOn) return;
        spawnTimer -= dt;
        if (spawnTimer > 0) return;
        float sx = catX + 8;
        for (Roller r : things) {
            if (r.floor == TOP && r.state == 0 && Math.abs(r.x - sx) < 46) {
                spawnTimer = 0.3f;
                return;
            }
        }
        float d = difficulty();
        int kind = rnd.nextFloat() < 0.12f + 0.08f * d ? CAR : rnd.nextInt(3);
        spawn(kind);
        spawnTimer = 3.4f - 1.6f * d + (rnd.nextFloat() - 0.5f) * 1.2f;
    }

    /** The cat pushes a toy off its corner of the top plank. */
    Roller spawn(int kind) {
        Roller r = new Roller();
        r.kind = kind;
        r.floor = TOP;
        r.dir = DIR[TOP];
        r.x = catX + 8;
        r.y = floorY(TOP, r.x) - r.r();
        r.speed = (34 + 12 * difficulty()) * KIND_SPEED[kind];
        things.add(r);
        catPush = 0.4f;
        sound(kind == CAR ? Game.S_HONK : kind == DUCK ? Game.S_BOING : Game.S_WHOOSH);
        if (!named[kind]) {
            named[kind] = true;
            say("en", WORDS[kind][0]);
            say("es", WORDS[kind][1]);
        }
        return r;
    }

    void roll(Roller r, float dt) {
        if (r.kind == DUCK) r.hop = r.state == 0 ? Math.abs((float) Math.sin(time * 7 + r.x * 0.05f)) * 5 : 0;
        if (r.state == 0) {
            r.x += r.dir * r.speed * dt;
            // sometimes down a ladder, never the one the companion is on
            if (r.floor > 0 && r.kind != CAR) {
                int k = r.floor - 1;
                if (Math.abs(r.x - ladderX[k]) < 2 && r.lastLadderCheck != k) {
                    r.lastLadderCheck = k;
                    boolean busy = climbing && floor == k;
                    if (!busy && rnd.nextFloat() < 0.15f + 0.15f * difficulty()) {
                        r.state = 2;
                        r.x = ladderX[k];
                        r.vy = 30;
                        return;
                    }
                }
            }
            boolean off = r.dir > 0 ? r.x > x1[r.floor] : r.x < x0[r.floor];
            if (r.floor == 0 && r.x < TOY_BOX_X) {
                r.gone = true;
                return;
            }
            if (off && r.floor > 0) {
                r.state = 1;
                r.vy = 0;
                return;
            }
            r.y = floorY(r.floor, r.x) - r.r();
        } else {
            if (r.state == 1) r.x += r.dir * r.speed * 0.5f * dt;
            r.vy = r.state == 2 ? 55 : r.vy + GRAVITY * 0.6f * dt;
            r.y += r.vy * dt;
            int below = r.floor - 1;
            float land = floorY(below, r.x) - r.r();
            if (r.y >= land) {
                r.floor = below;
                r.state = 0;
                r.dir = DIR[below];
                r.y = land;
                r.lastLadderCheck = -1;
                r.helperDecided = false;
                r.jumped = false;
                if (r.kind == DUCK) sound(Game.S_BOING);
            }
        }
        r.x = Math.max(-10, Math.min(viewW + 10, r.x));
    }

    private void collide() {
        float top = feet - BODY_H;
        for (Roller r : things) {
            if (r.gone) continue;
            float dx = Math.abs(r.x - x), cy = r.cy(), rr = r.r();
            boolean near = dx < rr + HIT_SLACK;
            if (pillowTime > 0 && dx < PILLOW_REACH && cy + rr > top - 8 && cy - rr < feet + 4) {
                bonk(r);
                continue;
            }
            if (!near) continue;
            boolean overlaps = cy + rr > top && cy - rr < feet - FEET_SLACK;
            if (overlaps) {
                if (blink <= 0) hit();
            } else if (air && !r.jumped && r.floor == floor && r.state == 0 && cy < feet + 75 && cy > feet - 40) {
                r.jumped = true;
                jumpsOver++;
                addCoins(1);
                pop(0, r.x, cy - 10, "+1");
                pop(1, r.x, cy - 4, null);
                sound(Game.S_COIN);
                if (ufaCooldown <= 0 && game.speech.isEmpty()) {
                    talk(0, Lines.get("stage.bottle.phew"));
                    ufaCooldown = 8;
                }
            }
        }
    }

    void hit() {
        hits++;
        sound(Game.S_BUMP);
        int lost = BottlePenalty.coinsLost(game.coins);
        addCoins(-lost);
        for (int i = 0; i < lost; i++) flyOff(i, lost);
        if (lost > 0) pop(0, x, feet - BODY_H - 12, "-" + lost);
        blink = BLINK;
        dizzy = DIZZY;
        jumpBuffer = 0;
        air = false;
        vy = 0;
        if (climbing) {
            // knocked off the ladder: back to its bottom, one stair lost
            climbing = false;
            feet = floorY(floor, x);
        } else if (BottlePenalty.fallsBack(floor, hits)) {
            drop0();
            vy = DROP_HOP;
        } else {
            feet = floorY(floor, x);
        }
        pop(1, x, feet - BODY_H - 4, null);
    }

    /** Stumble down one plank without the DOWN rules (a hit works while dizzy). */
    private void drop0() {
        floor--;
        x = Math.max(x0[floor] + 6, Math.min(x1[floor] - 6, x));
        if (floor == 0) x = Math.min(x, boyX - 10);
        air = true;
    }

    /** One lost coin flies off in its own direction. */
    private void flyOff(int i, int n) {
        Pop p = new Pop();
        p.kind = 3;
        p.x = x;
        p.y = feet - BODY_H;
        p.vx = (i - (n - 1) / 2f) * 40 + (i == 0 && n == 1 ? 25 : 0);
        p.vy = -70 - 15 * i;
        pops.add(p);
    }

    void bonk(Roller r) {
        r.gone = true;
        bonks++;
        addCoins(1);
        sound(Game.S_STOMP);
        pop(1, r.x, r.cy(), "POF!");
    }

    private void pillowsTick(float dt) {
        for (int i = pillows.size() - 1; i >= 0; i--) {
            float[] p = pillows.get(i);
            if ((int) p[1] == floor && !climbing && Math.abs(p[0] - x) < 9) {
                pillows.remove(i);
                pillowTime = PILLOW;
                sound(Game.S_UNLOCK);
                pop(0, x, feet - BODY_H - 8, "TRAVESSEIRO!");
                if (pillowRespawn < 0) pillowRespawn = 18;
            }
        }
        if (pillowRespawn > 0) {
            pillowRespawn -= dt;
            if (pillowRespawn <= 0) {
                int k = Math.min(TOP - 1, floor + 1);
                if (floor < TOP && k >= 1) addPillow(k);
                pillowRespawn = -1;
            }
        }
    }

    void addPillow(int k) {
        for (int tries = 0; tries < 20; tries++) {
            float px = x0[k] + 20 + rnd.nextFloat() * (x1[k] - x0[k] - 40);
            boolean nearLadder = Math.abs(px - ladderX[k]) < 22 || (k > 0 && Math.abs(px - ladderX[k - 1]) < 22);
            if (!nearLadder) {
                pillows.add(new float[]{px, k});
                return;
            }
        }
    }

    void pop(int kind, float px, float py, String text) {
        Pop p = new Pop();
        p.kind = kind;
        p.x = px;
        p.y = py;
        p.text = text;
        pops.add(p);
    }

    private void updatePops(float dt) {
        for (Pop p : pops) {
            p.t += dt;
            if (p.kind == 3) {
                p.vy += 260 * dt;
                p.x += p.vx * dt;
                p.y += p.vy * dt;
            } else {
                p.y -= (p.kind == 2 ? 18 : 10) * dt;
            }
        }
        pops.removeIf(p -> p.t > 1f);
    }

    // the ending

    void grab() {
        setPhase(GRAB);
        bottleHeld = true;
        air = false;
        hold = 0;
        x = goalX;
        feet = floorY(TOP, x);
        sound(Game.S_UNLOCK);
        sound(Game.S_MEOW);
        addCoins(3);
        say("en", "MILK");
        say("es", "LECHE");
        talk(0, Lines.get("stage.bottle.got_it"));
        for (Roller r : things) pop(1, r.x, r.cy(), null);
        things.clear();
        pillows.clear();
        pillowTime = 0;
        blink = 0;
        dizzy = 0;
        retStep = 0;
    }

    /** Runs home fast and slides down every ladder. Steps: walk to ladder TOP-1, slide, walk to ladder TOP-2, ... walk to the boy. */
    private void goHome(float dt) {
        if (retStep % 2 == 0) {
            int k = floor - 1;
            float target = k >= 0 ? ladderX[k] : boyX - 16;
            float d = target - x;
            face = d >= 0 ? 1 : -1;
            float step = 120 * dt;
            if (Math.abs(d) <= step) {
                x = target;
                feet = floorY(floor, x);
                if (k < 0) {
                    setPhase(GIVE);
                    return;
                }
                retStep++;
                climbing = true;
                sound(Game.S_WHOOSH);
            } else {
                x += Math.signum(d) * step;
                feet = floorY(floor, x);
            }
        } else {
            int k = floor - 1;
            feet += 130 * dt;
            float bottom = ladderBottom(k);
            if (feet >= bottom) {
                feet = bottom;
                floor = k;
                climbing = false;
                retStep++;
            }
        }
    }

    private void give(float dt) {
        float t = phaseTime;
        if (!boyHasBottle && t > 0.4f) {
            boyHasBottle = true;
            bottleHeld = false;
            sound(Game.S_FRUIT);
            talk(1, Lines.get("stage.bottle.glub_glub"));
        }
        if (boyHasBottle && t < 3f && ((int) (t * 6)) != ((int) ((t - dt) * 6))) {
            pop(2, boyX + (rnd.nextFloat() - 0.5f) * 16, BASE_Y[0] - 26, null);
        }
        if (!cheered && t > 2f) {
            cheered = true;
            talk(1, Lines.get("stage.bottle.thank_you_name", "name", game.who().name));
            if (game.companion == Game.C_TRIO) talk(2, Lines.get("stage.bottle.whooo"));
        }
        if (t > 3.8f) finish();
    }

    /** The happy hop at the end (both play together). */
    float endHop() {
        if (phase != GIVE || phaseTime < 2f) return 0;
        return Math.abs((float) Math.sin(phaseTime * 9)) * 6;
    }
}
