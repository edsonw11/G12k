package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * Wake up: the morning sun is not in the room yet and the alarm clock rings and bounces. Tap the clock to stop it, tap the
 * sleeping boy to wake him (a big stretch and a yawn), drag the curtains open (the sunlight floods in), then the boy jumps out
 * of bed and says "BOM DIA!". Words shown in three languages: DESPERTADOR, SOL, BOM DIA.
 * Rules only, no Android classes: the drawing lives in WakeBonusView.
 */
final class WakeBonus extends Bonus {
    static final int ST_ALARM = 0, ST_WAKE = 1, ST_CURTAINS = 2, ST_JUMP = 3;
    static final float T_STRETCH = 1.3f, T_SIT = 2.0f;                    // the wake up animation, in seconds
    static final float SUN_PAUSE = 0.8f, JUMP_TIME = 1.1f, HOLD = 1.2f;   // sun pause, the jump, the cheer after it
    static final float WORD_TIME = 2.8f;
    static final float PULL = 46;                                         // finger travel that opens the curtains
    static final float STEP = 0.4f;                                       // a tap or help() opens the curtains this much
    static final float FLOOR_Y = 168;

    static final String[] W_CLOCK = {"DESPERTADOR", "ALARM CLOCK", "DESPERTADOR"};
    static final String[] W_SUN = {"SOL", "SUN", "SOL"};
    static final String[] W_MORNING = {"BOM DIA!", "GOOD MORNING", "BUENOS DÍAS"};

    final float cx, gx, bedL, bedR;
    final int pajama, blanketColor;                // random colors
    boolean alarmOn = true, wakeStarted, woke, jumping, finished;
    float wakeT, curtain, sunT, jumpT, wordT;
    String[] words = {"", "", ""};                 // what the banner shows now: pt, en, es
    final List<String> seen = new ArrayList<>();   // every pt word shown so far
    final WakeFriends friends;
    /** The weekday of the chapter: its name, wake up line and look variation. */
    final Weekday weekday;
    /** Last tap result and where, for the view's sparkle. */
    int lastJoy = WakeFriends.NONE;
    float joyAt = 9f, joyX, joyY;
    private float ringT, moved, downX;
    private boolean grabbing;

    WakeBonus(Game game, long seed) {
        super(game, seed);
        cx = viewW / 2f;
        gx = cx - 120;
        bedL = gx + 8;
        bedR = bedL + 140;
        pajama = rnd.nextInt(3);
        blanketColor = rnd.nextInt(3);
        friends = new WakeFriends(rnd, 0, viewW);
        weekday = new Weekday(game.chapterNo);
    }

    @Override
    String title() {
        return Lines.get("bonus.wake.title");
    }

    float clockX() {
        return gx + 169;
    }

    float clockY() {
        return 104;
    }

    float windowCx() {
        return gx + 91;
    }

    float boyLandX() {
        return gx + 206;
    }

    int stage() {
        if (alarmOn) return ST_ALARM;
        if (!woke) return ST_WAKE;
        if (curtain < 1) return ST_CURTAINS;
        return ST_JUMP;
    }

    float sunX() {
        return windowCx();
    }

    float sunY() {
        return 56;
    }

    /** True once the whole cheer is over: the jump and the hold. */
    boolean cheerOver() {
        return jumping && jumpT >= JUMP_TIME + HOLD;
    }

    /** True while something plays that the child must wait for: the stretch and the yawn, the sun, the jump. */
    boolean busy() {
        return stage() == ST_JUMP || (stage() == ST_WAKE && wakeStarted);
    }

    /** Where the hint hand points, or null when the child has to wait. */
    float[] hintTarget() {
        if (busy()) return friends.enough() ? null : friends.hint();
        switch (stage()) {
            case ST_ALARM:
                return new float[]{clockX(), clockY() - 6};
            case ST_WAKE:
                return new float[]{bedL + 34, 92};
            default:
                return new float[]{windowCx(), 60};
        }
    }

    @Override
    float progress() {
        if (finished) return 1f;
        float p = (alarmOn ? 0 : 0.15f) + (wakeStarted ? 0.1f : 0) + (woke ? 0.1f : 0) + 0.4f * curtain
                + (jumping ? 0.05f : 0) + 0.05f * clamp(jumpT / (JUMP_TIME + HOLD), 0, 1) + 0.05f * friends.fraction();
        return Math.min(0.99f, p); // 1 only when the cheer is over, so float rounding cannot finish it early
    }

    boolean onBed(float x, float y) {
        return x >= bedL - 8 && x <= bedR + 8 && y >= 60 && y <= 140;
    }

    boolean onClock(float x, float y) {
        return Math.abs(x - clockX()) <= 26 && Math.abs(y - clockY()) <= 30;
    }

    boolean onCurtains(float x, float y) {
        return x >= gx + 48 && x <= gx + 136 && y >= Bonus.TOP && y <= 96;
    }

    @Override
    void onDown(float x, float y) {
        grabbing = false;
        boolean needed = (stage() == ST_WAKE && !wakeStarted && onBed(x, y)) || (stage() == ST_CURTAINS && onCurtains(x, y));
        int joy = needed ? WakeFriends.NONE : friends.tap(x, y, !alarmOn, clockX(), clockY(), curtain >= 1, sunX(), sunY());
        if (joy != WakeFriends.NONE) {
            sound(joy == WakeFriends.TAP_BIRD ? Game.S_TWEET : joy == WakeFriends.TAP_SUN ? Game.S_FRUIT : Game.S_BOING);
            lastJoy = joy;
            joyAt = 0f;
            joyX = x;
            joyY = y;
            progressed();
            return;
        }
        switch (stage()) {
            case ST_ALARM:
                if (onClock(x, y)) {
                    stopAlarm();
                    progressed();
                }
                break;
            case ST_WAKE:
                if (!wakeStarted && onBed(x, y)) {
                    startWaking();
                    progressed();
                }
                break;
            case ST_CURTAINS:
                if (onCurtains(x, y)) {
                    grabbing = true;
                    downX = x;
                    moved = 0;
                    sound(Game.S_BUTTON);
                }
                break;
            default:
                break;
        }
    }

    @Override
    void onMove(float x, float y) {
        if (!grabbing) return;
        moved = Math.max(moved, Math.abs(x - downX));
        if (openTo(moved / PULL)) progressed();
    }

    @Override
    void onUp(float x, float y) {
        // a small child often only taps the curtains: that opens them a bit too
        if (grabbing && moved < 5 && stage() == ST_CURTAINS) {
            openTo(curtain + STEP);
            progressed();
        }
        grabbing = false;
    }

    /** One step, only when autoHelp is on (the tests): in the game the child must do it, the screen only shows the hint. */
    @Override
    void help() {
        if (!autoHelp) return;
        if (busy()) {
            if (cheerOver() && !friends.enough()) friends.help();
            return;
        }
        switch (stage()) {
            case ST_ALARM:
                stopAlarm();
                break;
            case ST_WAKE:
                startWaking();
                break;
            case ST_CURTAINS:
                openTo(curtain + STEP);
                break;
            default:
                break;
        }
    }

    @Override
    void tick(float dt) {
        wordT = Math.max(0, wordT - dt);
        joyAt += dt;
        friends.active = !alarmOn;
        friends.tick(dt);
        if (alarmOn) {
            ringT -= dt;
            if (ringT <= 0) {
                ringT = 0.9f;
                sound(Game.S_BEEP);
            }
        }
        if (wakeStarted && !woke) {
            float before = wakeT;
            wakeT += dt;
            if (before < 0.5f && wakeT >= 0.5f) sound(Game.S_TALK_LO); // the yawn
            if (wakeT >= T_SIT) {
                woke = true;
                sound(Game.S_COIN);
            }
        }
        if (curtain >= 1) {
            sunT += dt;
            if (!jumping && sunT >= SUN_PAUSE) {
                jumping = true;
                jumpT = 0;
                sound(Game.S_JUMP);
                showWord(W_MORNING);
            }
        }
        if (jumping) {
            float before = jumpT;
            jumpT += dt;
            if (before < JUMP_TIME && jumpT >= JUMP_TIME) sound(Game.S_BUMP);
            if (cheerOver() && friends.enough()) finished = true;
        }
    }

    /** 0..1 along the jump out of bed. */
    float jumpFraction() {
        return clamp(jumpT / JUMP_TIME, 0, 1);
    }

    private void stopAlarm() {
        if (!alarmOn) return;
        alarmOn = false;
        sound(Game.S_BUTTON);
        sound(Game.S_FRUIT);
        showWord(W_CLOCK);
    }

    private void startWaking() {
        if (wakeStarted) return;
        wakeStarted = true;
        wakeT = 0;
        sound(Game.S_BOING);
    }

    /** Opens the curtains up to v (never closes them). Returns true if they opened more. */
    private boolean openTo(float v) {
        v = Math.min(1, v);
        if (v <= curtain) return false;
        boolean whoosh = (int) (v * 5) > (int) (curtain * 5);
        curtain = v;
        if (whoosh) sound(Game.S_WHOOSH);
        if (curtain >= 1) {
            curtain = 1;
            sunT = 0;
            sound(Game.S_UNLOCK);
            showWord(W_SUN);
        }
        return true;
    }

    private void showWord(String[] w) {
        words = w;
        wordT = WORD_TIME;
        seen.add(w[0]);
        say("en", w[1]);
        say("es", w[2]);
        say("pt", w[0]);
    }

    static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
