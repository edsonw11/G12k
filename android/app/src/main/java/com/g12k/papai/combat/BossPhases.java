package com.g12k.papai.combat;

/**
 * The shark boss in three phases, in arena coordinates (x 0..arenaW to the right, y top..bottom; the boy is at the left).
 * Phase 1: the shark circles, flashes (the telegraph), then charges along the lane the boy was in. Phase 2: faster charges and
 * fish helpers. Phase 3: after a streak of harpoon hits the shark gets dizzy and the last hit lands. The boss has 3 hearts, one
 * lost per phase and the last one while dizzy. Hits only count while the shark circles (or is dizzy), never while it flashes
 * or charges. The boy losing his hearts restarts the current phase only; repeated losses make it gentler (assist), and a
 * shark that has fought too long gets tired and gives up, so nothing can stay stuck. No Android classes, no game reference.
 */
public final class BossPhases {
    public enum Phase {
        ONE(2.6f, 1.15f, 150f, 0f),
        TWO(2.0f, 0.95f, 215f, 4.2f),
        THREE(2.4f, 1.0f, 170f, 0f);

        public final float circleTime, telegraph, chargeSpeed, helperEvery;

        Phase(float circleTime, float telegraph, float chargeSpeed, float helperEvery) {
            this.circleTime = circleTime;
            this.telegraph = telegraph;
            this.chargeSpeed = chargeSpeed;
            this.helperEvery = helperEvery;
        }
    }

    public enum State { ENTER, CIRCLE, TELEGRAPH, CHARGE, HURT, DIZZY, DEFEATED }

    public enum Hit { IGNORED, BONK, NEXT_PHASE, DIZZY, DEFEATED }

    public static final float HALF_W = 20f, HALF_H = 13f, DIZZY_TIME = 5f, TIRED_AT = 110f, AWAY_TIME = 3.2f;
    public static final int STREAK_FOR_DIZZY = 2, LOSSES_FOR_HELP = 3;

    private final float arenaW, top, bottom, midY;
    private final Hearts hearts = new Hearts(3, 0f);
    private Phase phase = Phase.ONE;
    private State state = State.ENTER;
    private float x, y, stateT, angle, laneY, fightTime, helperT, helpT, spin;
    private int streak, phaseLosses, losses;
    private boolean phaseChanged, helperDue;

    public BossPhases(float arenaW, float top, float bottom) {
        this.arenaW = arenaW;
        this.top = top;
        this.bottom = bottom;
        this.midY = (top + bottom) / 2f;
        enter();
    }

    // state

    public Phase phase() {
        return phase;
    }

    public State state() {
        return state;
    }

    public float x() {
        return x;
    }

    public float y() {
        return y;
    }

    public int bossHearts() {
        return hearts.hearts();
    }

    public int bossHeartsMax() {
        return hearts.max();
    }

    public boolean defeated() {
        return state == State.DEFEATED;
    }

    /** True when the shark has swum away. */
    public boolean gone() {
        return state == State.DEFEATED && stateT >= AWAY_TIME;
    }

    /** True while the shark flashes (draw it bright). */
    public boolean flashing() {
        return state == State.TELEGRAPH && ((int) (stateT * 10f)) % 2 == 0;
    }

    public float spin() {
        return spin;
    }

    public float laneY() {
        return laneY;
    }

    public float stateTime() {
        return stateT;
    }

    public int losses() {
        return losses;
    }

    public int phaseLosses() {
        return phaseLosses;
    }

    public int streak() {
        return streak;
    }

    /** Seconds of warning before the charge: never below 0.9, longer when the child needs help. */
    public float telegraphTime() {
        return phase.telegraph + 0.25f * Math.min(2, phaseLosses);
    }

    /** 1 normally, slower after repeated losses in the same phase. */
    public float speedScale() {
        return 1f - 0.15f * Math.min(2, phaseLosses);
    }

    /** True when a harpoon hit counts right now. */
    public boolean hittable() {
        return state == State.CIRCLE || state == State.DIZZY;
    }

    /** True when the charging shark touches the boy. */
    public boolean hitsBoy(float boyX, float boyY, float boyHalfW, float boyHalfH) {
        return state == State.CHARGE && Math.abs(x - boyX) < HALF_W + boyHalfW && Math.abs(y - boyY) < HALF_H + boyHalfH;
    }

    public boolean touches(float px, float py, float halfW, float halfH) {
        return Math.abs(x - px) < HALF_W + halfW && Math.abs(y - py) < HALF_H + halfH;
    }

    /** True once after the shark moved to the next phase: the boy's hearts refill. */
    public boolean takePhaseChange() {
        boolean p = phaseChanged;
        phaseChanged = false;
        return p;
    }

    /** True once each time a fish helper should join (phase 2). */
    public boolean takeHelper() {
        boolean h = helperDue;
        helperDue = false;
        return h;
    }

    /** Where the circling shark will be after the given seconds (for aiming). */
    public float predictY(float ahead) {
        if (state != State.CIRCLE) return y;
        return midY + ry() * (float) Math.sin(angle + omega() * ahead);
    }

    /** Where the circling shark will be horizontally after the given seconds. */
    public float predictX(float ahead) {
        if (state != State.CIRCLE) return x;
        return circleX() + rx() * (float) Math.cos(angle + omega() * ahead);
    }

    /** The depth to shoot at so a shot fired from shotX at the given speed meets the circling shark. */
    public float aimY(float shotX, float speed) {
        float t = Math.max(0f, (x - shotX) / speed);
        for (int i = 0; i < 3; i++) t = Math.max(0f, (predictX(t) - shotX) / speed);
        return predictY(t);
    }

    // rules

    public void update(float dt, float boyY) {
        stateT += dt;
        if (state != State.DEFEATED) fightTime += dt;
        if (fightTime > TIRED_AT && state != State.DEFEATED) giveUp();
        if (phase.helperEvery > 0f && (state == State.CIRCLE || state == State.TELEGRAPH || state == State.CHARGE)) {
            helperT += dt;
            if (helperT >= phase.helperEvery) {
                helperT = 0f;
                helperDue = true;
            }
        }
        switch (state) {
            case ENTER:
                float k = Math.min(1f, stateT / 1.2f);
                x = lerp(arenaW + 50f, circleX() + rx(), k);
                y = midY;
                if (k >= 1f) to(State.CIRCLE);
                break;
            case CIRCLE:
                angle += omega() * dt;
                x = circleX() + rx() * (float) Math.cos(angle);
                y = midY + ry() * (float) Math.sin(angle);
                if (phaseLosses >= LOSSES_FOR_HELP) helpT += dt;
                if (stateT >= phase.circleTime / speedScale()) {
                    laneY = Math.max(top, Math.min(bottom, boyY));
                    to(State.TELEGRAPH);
                }
                break;
            case TELEGRAPH:
                float e = Math.min(1f, stateT / 0.35f);
                x += (arenaW - 30f - x) * e * Math.min(1f, 10f * dt);
                y += (laneY - y) * e * Math.min(1f, 10f * dt);
                if (stateT >= telegraphTime()) to(State.CHARGE);
                break;
            case CHARGE:
                x -= phase.chargeSpeed * speedScale() * dt;
                if (x < -HALF_W - 25f) to(State.ENTER);
                break;
            case HURT:
                spin += 14f * dt;
                if (stateT >= 1.3f) to(State.ENTER);
                break;
            case DIZZY:
                spin = 0f;
                y += (float) Math.sin(stateT * 3f) * 6f * dt;
                if (stateT >= DIZZY_TIME) {
                    streak = 0;
                    to(State.ENTER);
                }
                break;
            default:
                x += 38f * dt;
                y += (float) Math.sin(stateT * 4f) * 10f * dt;
                break;
        }
    }

    /** A harpoon hit on the shark. Only circling or dizzy sharks can be hurt. */
    public Hit onHarpoonHit() {
        if (!hittable()) return Hit.IGNORED;
        if (state == State.DIZZY) return defeat();
        if (phase != Phase.THREE) {
            hearts.hit();
            phase = phase == Phase.ONE ? Phase.TWO : Phase.THREE;
            phaseChanged = true;
            phaseLosses = 0;
            helperT = 0f;
            helpT = 0f;
            streak = 0;
            to(State.HURT);
            return Hit.NEXT_PHASE;
        }
        streak++;
        helpT = 0f;
        if (streak >= STREAK_FOR_DIZZY) {
            to(State.DIZZY);
            return Hit.DIZZY;
        }
        to(State.HURT);
        return Hit.BONK;
    }

    /** True once when a companion shot should land for the boy (after repeated losses in this phase). */
    public boolean takeCompanionShot() {
        if (phaseLosses >= LOSSES_FOR_HELP && hittable() && helpT >= 4f) {
            helpT = 0f;
            return true;
        }
        return false;
    }

    /** The boy lost all his hearts: this phase starts again. The boss hearts and the earlier phases stay as they are. */
    public void restartPhase() {
        if (state == State.DEFEATED) return;
        losses++;
        phaseLosses++;
        streak = 0;
        helperT = 0f;
        helpT = 0f;
        to(State.ENTER);
    }

    /** A shark that has fought too long gets tired and gives up (never an endless fight). */
    public void giveUp() {
        while (!hearts.empty()) hearts.hit();
        defeat();
    }

    private Hit defeat() {
        while (!hearts.empty()) hearts.hit();
        to(State.DEFEATED);
        return Hit.DEFEATED;
    }

    private void enter() {
        x = arenaW + 50f;
        y = midY;
        stateT = 0f;
        state = State.ENTER;
    }

    private void to(State s) {
        state = s;
        stateT = 0f;
        if (s == State.ENTER) {
            x = arenaW + 50f;
            y = midY;
        }
        if (s == State.CIRCLE) angle = 0f;
    }

    private float circleX() {
        return arenaW * 0.72f;
    }

    private float rx() {
        return arenaW * 0.12f;
    }

    private float ry() {
        return (bottom - top) * 0.3f;
    }

    private float omega() {
        return 1.7f * speedScale();
    }

    private static float lerp(float a, float b, float k) {
        return a + (b - a) * k;
    }
}
