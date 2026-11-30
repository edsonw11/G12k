package com.g12k.papai;

/**
 * The trio's harmless pranks, one at a time and never the same twice in a row. Every prank has three beats:
 * SETUP (they tiptoe up to the victim and a glowing tap icon shows), ACTION (one tap, a choice of two icons, or a short
 * tap tap tap rhythm) and PAYOFF (a big cartoon reaction, the trio giggles, a TRAVESSURA! banner, then everybody hides
 * behind a bush for a bonus). Nobody gets hurt and the victim laughs too. A prank comes at most once every GAP seconds
 * and a child who does not tap simply skips it. Only with a companion who has mischief.
 */
final class Pranks {
    enum Phase { IDLE, APPROACH, SETUP, ACTION, PAYOFF, HIDE, PASSED }

    static final float TRIKE_DIST = 650f;
    static final float TRIKE_SPEED = 135f;
    /** Seconds from the start of one prank to the start of the next one, and the delay before the first one. */
    static final float GAP = 25f, FIRST_DELAY = 10f;
    /** They stop this far before the victim and wait for the tap. */
    static final float STOP_BEFORE = 26f;
    /** Beat lengths in seconds: the wait for the tap, the rhythm limit, the reaction, the hiding window. */
    static final float SETUP_MAX = 2.4f, ACTION_ONE = 0.45f, ACTION_RHYTHM = 1.4f, PAYOFF_TIME = 1.5f, HIDE_TIME = 2.0f;
    /** A tap this long into the payoff already counts as hiding (a child taps early). */
    static final float EARLY_HIDE = 1.0f;

    private final Game g;
    int count;
    float shirtTime, neighborTime, neighborX, trikeLeft;
    boolean trikeRidden;
    /** The prank they stopped in front of, waiting for the tap (any non null value stops the run). */
    Thing target;
    /** Kept for the callers that read them: the doorbell, the balloon, the sprinkler and the pigeons pranks done. */
    int balls, hoses, bells, pigeons;
    float giggle, windowTime, windowX;

    Phase phase = Phase.IDLE;
    PrankKind kind, last;
    float sceneX, phaseTime, sinceLast = GAP - FIRST_DELAY, lastTap, bannerTime;
    int taps, combo, hidden;
    boolean choiceB, hid, fired;
    /** Seconds since the payoff (a negative value before it). */
    float fireTime = -1;
    String banner = "";
    final int[] done = new int[PrankKind.values().length];

    Pranks(Game g) {
        this.g = g;
    }

    void clear() {
        count = 0;
        shirtTime = 0;
        neighborTime = 0;
        trikeLeft = 0;
        trikeRidden = false;
        target = null;
        windowTime = 0;
        giggle = 0;
        balls = 0;
        hoses = 0;
        bells = 0;
        pigeons = 0;
        phase = Phase.IDLE;
        kind = null;
        last = null;
        sinceLast = GAP - FIRST_DELAY;
        phaseTime = 0;
        bannerTime = 0;
        combo = 0;
        fired = false;
        fireTime = -1;
        hidden = 0;
        taps = 0;
        java.util.Arrays.fill(done, 0);
    }

    // ------------------------------------------------------------------ the loop

    void update(float dt) {
        windowTime = bannerTime = Math.max(0, bannerTime - dt);
        windowX = sceneX;
        shirtTime = Math.max(0, shirtTime - dt);
        neighborX = sceneX;
        neighborTime = phase == Phase.IDLE ? 0 : 1;
        if (phase != Phase.IDLE && (g.mode != Game.Mode.PLAY || g.phase != Game.Phase.RUN)) {
            abort();
            return;
        }
        phaseTime += dt;
        sinceLast += dt;
        if (fired) fireTime += dt;
        switch (phase) {
            case IDLE:
                break;
            case PASSED:
                if (sceneX + 70 < g.camX()) phase = Phase.IDLE; // the scene is off screen now
                break;
            case SETUP:
                if (phaseTime >= SETUP_MAX) skip();
                break;
            case ACTION:
                if (kind.taps == 1 ? phaseTime >= ACTION_ONE
                        : phaseTime >= ACTION_RHYTHM || (taps >= kind.taps && phaseTime >= lastTap + 0.3f)) payoff();
                break;
            case PAYOFF:
                if (phaseTime >= PAYOFF_TIME) startHide();
                break;
            case HIDE:
                if (phaseTime >= HIDE_TIME) finish();
                break;
            default:
                break;
        }
    }

    /** Called while they walk: hides the old fixed props, spawns the next prank scene and stops in front of it. */
    void lookAhead() {
        if (g.mischief()) hideOldProps();
        if (phase == Phase.IDLE) {
            if (sinceLast >= GAP && canSpawn()) spawn();
            return;
        }
        if (phase != Phase.APPROACH) return;
        float d = sceneX - (g.x + 13);
        if (d <= STOP_BEFORE) {
            if (d < -20) { // they passed it somehow: forget this one
                phase = Phase.PASSED;
                return;
            }
            beginSetup();
        }
    }

    /** The skate ride takes the street: a prank on its way is dropped and the next one waits the usual time after it. */
    void pause() {
        if (phase != Phase.IDLE) abort();
        sinceLast = GAP - FIRST_DELAY;
    }

    /** Kept for Game: all the waiting is done in update(). */
    void waitTarget(float dt) {
    }

    /** A tap without a position: the first icon. */
    void doIt() {
        doIt(-1, -1);
    }

    /** The tap, px in virtual pixels: starts the action (the right half of the screen picks the second icon), counts a rhythm tap or hides. */
    void doIt(float px, float py) {
        switch (phase) {
            case SETUP:
                choiceB = kind.choice && px >= g.viewW / 2f;
                taps = 1;
                lastTap = 0;
                phase = Phase.ACTION;
                phaseTime = 0;
                g.sounds.add(Game.S_BUTTON);
                g.fx.text(sceneX + 16, Game.GROUND - 30, kind == PrankKind.CHALK ? "RISCA!" : "TCHAN!");
                break;
            case ACTION:
                if (kind.taps > 1 && taps < kind.taps) {
                    taps++;
                    lastTap = phaseTime;
                    g.sounds.add(Game.S_BUTTON);
                    g.fx.text(sceneX + 8 + taps * 10, Game.GROUND - 24 - taps * 4, "RISCA!");
                }
                break;
            case PAYOFF:
                if (phaseTime >= EARLY_HIDE) startHide(true);
                break;
            case HIDE:
                if (!hid) hideNow();
                break;
            default:
                break;
        }
    }

    /** True while the trio is held in front of a prank (setup to the end of hiding). */
    boolean holding() {
        return target != null;
    }

    /** What the child should tap now: 0 nothing, 1 the prank icon(s), 2 a rhythm tap, 3 the bush. */
    int tapHint() {
        switch (phase) {
            case SETUP: return 1;
            case ACTION: return kind.taps > 1 && taps < kind.taps ? 2 : 0;
            case PAYOFF: return phaseTime >= EARLY_HIDE ? 3 : 0;
            case HIDE: return hid ? 0 : 3;
            default: return 0;
        }
    }

    // ------------------------------------------------------------------ beats

    private void spawn() {
        PrankKind k = pick();
        kind = k;
        sceneX = g.x + g.viewW + 24;
        neighborX = sceneX;
        phase = Phase.APPROACH;
        phaseTime = 0;
        taps = 0;
        choiceB = false;
        hid = false;
        fired = false;
        fireTime = -1;
        g.speech.clear();
        if (g.trio()) g.speech.say(2, Lines.get("prank.talk.on_tiptoes"), 1.2f);
        else g.speech.say(0, Lines.get("prank.talk.shhh_on_tiptoes"), 1.2f);
        g.reactCooldown = 2.5f;
    }

    /** The least used kind that is not the last one. */
    private PrankKind pick() {
        PrankKind[] all = PrankKind.values();
        int best = Integer.MAX_VALUE, n = 0;
        for (PrankKind k : all) if (k != last) best = Math.min(best, done[k.ordinal()]);
        PrankKind[] pool = new PrankKind[all.length];
        for (PrankKind k : all) if (k != last && done[k.ordinal()] <= best + 1) pool[n++] = k;
        return pool[g.rnd.nextInt(n)];
    }

    private boolean canSpawn() {
        if (g.mode != Game.Mode.PLAY || g.phase != Game.Phase.RUN || onTrike() || g.bumpTime > 0 || g.boostTime > 0) return false;
        if (g.skate.blocksPrank(g.x + g.viewW + 24)) return false; // the skate ride and its pickup have the street
        if (g.cross != Game.Cross.BEFORE && g.cross != Game.Cross.DONE) return false;
        float sx = g.x + g.viewW + 24;
        if (sx < 320 || sx > Game.SCHOOL_X - 230) return false;
        if (sx + 70 > Game.ROAD_START - 30 && sx - 70 < Game.ROAD_END + 30) return false;
        for (Thing t : g.things) { // nothing solid where they will stand
            if (t.gone || t.hit) continue;
            if (t.kind == Game.COIN || t.kind == Game.FRUIT || t.kind == Game.LOOSE || t.kind == Game.BOOST) continue;
            if (t.x > sx - 70 && t.x < sx + 60) return false;
        }
        return true;
    }

    /** The old fixed props (doorbell post, ball, hose, trash can) are replaced by the new scenes. */
    private void hideOldProps() {
        for (Thing t : g.things) {
            if (t.gone) continue;
            if ((t.kind == Game.DOORBELL || t.kind == Game.BALL || t.kind == Game.HOSE || t.kind == Game.TRASH) && t.x < g.x + g.viewW + 80) {
                t.gone = true;
            }
        }
    }

    private void beginSetup() {
        phase = Phase.SETUP;
        phaseTime = 0;
        sinceLast = 0;
        Thing t = new Thing();
        t.kind = -1;
        t.x = sceneX;
        t.w = 40;
        t.h = 30;
        target = t;
        g.speech.clear();
        g.speech.say(0, Lines.get(kind.planPedro), 1.1f);
        g.speech.say(1, Lines.get(kind.planBoy), 1.0f);
        g.reactCooldown = 3f;
        g.sounds.add(Game.S_TALK_HI);
    }

    /** The child did not tap: they shrug and walk on, nothing is lost. */
    private void skip() {
        target = null;
        phase = Phase.PASSED;
        combo = 0;
        fired = false;
        fireTime = -1;
        sinceLast = GAP - 12;
        g.speech.clear();
        g.speech.say(0, Lines.get("prank.talk.we_will_come_back_later"), 1.0f);
        g.reactCooldown = 2f;
    }

    private void abort() {
        target = null;
        phase = Phase.IDLE;
        neighborTime = 0;
    }

    private void payoff() {
        phase = Phase.PAYOFF;
        phaseTime = 0;
        PrankKind k = kind;
        fired = true;
        fireTime = 0;
        done[k.ordinal()]++;
        count++;
        switch (k) {
            case DOORBELL: bells++; break;
            case BALLOON: balls++; break;
            case SPRINKLER: hoses++; break;
            case CHALK: pigeons++; break;
            default: break;
        }
        float vx = sceneX + 22;
        g.sounds.add(k.sound);
        g.sounds.add(Game.S_LAUGH);
        g.shake = 0.1f;
        g.fx.text(vx, Game.GROUND - 56, k.payoff);
        for (int i = 0; i < 8; i++) g.fx.sparkle(vx, Game.GROUND - 24, 110);
        int reward = 2 + Math.min(combo, 2) + (k.taps > 1 && taps >= k.taps ? 1 : 0);
        combo++;
        g.coins += reward;
        g.coinPop = 0.3f;
        g.sounds.add(Game.S_COIN);
        g.fx.text(vx + 12, Game.GROUND - 70, "+" + reward);
        banner = combo >= 2 ? "TRAVESSURA X" + combo + "!" : "TRAVESSURA!";
        bannerTime = 2.2f;
        g.speech.clear();
        g.speech.say(0, Lines.get("prank.talk.hahaha"), 0.8f);
        g.speech.say(1, Lines.get("prank.talk.hehehe"), 0.8f);
        if (g.trio()) g.speech.say(2, Lines.get("prank.talk.hohoho"), 0.7f);
        g.reactCooldown = 3f;
    }

    private void startHide() {
        startHide(false);
    }

    private void startHide(boolean early) {
        phase = Phase.HIDE;
        phaseTime = 0;
        hid = false;
        g.speech.clear();
        if (g.trio()) g.speech.say(2, Lines.get("prank.talk.whee_whee_hide"), 1.1f);
        else g.speech.say(0, Lines.get("prank.talk.psst_hide"), 1.1f);
        g.sounds.add(Game.S_TWEET);
        if (early) hideNow();
    }

    private void hideNow() {
        hid = true;
        hidden++;
        g.coins += 2;
        g.coinPop = 0.3f;
        g.sounds.add(Game.S_HOORAY);
        g.fx.text(g.x + 4, Game.GROUND - 50, "ESCONDEU! +2");
        for (int i = 0; i < 6; i++) g.fx.sparkle(g.x + 6, Game.GROUND - 18, 90);
    }

    private void finish() {
        target = null;
        phase = Phase.PASSED;
        last = kind;
        g.boostTime = Game.BOOST_TIME; // and they run off giggling
        if (g.withPedro()) shirtTime = Game.BOOST_TIME + 0.8f;
        g.speech.clear();
        g.speech.say(0, hid ?  Lines.get("prank.talk.nobody_saw_us")  :  Lines.get("prank.talk.he_saw_us_haha"), 1.0f);
        g.speech.say(1, Lines.get("prank.talk.run"), 0.9f);
        g.reactCooldown = 2.5f;
    }

    // ------------------------------------------------------------------ the other mischief

    /** Running through the pigeons: the whole flock flies up. */
    void scarePigeons(Thing t) {
        t.hit = true;
        count++;
        pigeons++;
        g.sounds.add(Game.S_TWEET);
        g.fx.text(t.x + 10, Game.GROUND - 40, "PRU PRU!");
        for (int i = 0; i < 6; i++) g.fx.particle(Game.P_BIRD, t.x + 4 + i * 4, Game.GROUND - 4, 30 + g.rnd.nextFloat() * 60, -70 - g.rnd.nextFloat() * 50, 1.4f, 0);
        g.speech.clear();
        g.speech.say(1, Lines.get("prank.talk.shoo_shoo"), 0.9f);
        g.reactCooldown = 1.5f;
    }

    boolean onTrike() {
        return trikeLeft > 0;
    }

    void knockTrash(Thing t) {
        t.hit = true;
        t.state = 1;
        count++;
        g.sounds.add(Game.S_CRASH);
        g.shake = 0.12f;
        for (int i = 0; i < 7; i++) {
            g.fx.particle(Game.P_JUNK, t.x + 6, t.y + 4, g.rnd.nextFloat() * 140 - 50, -90 - g.rnd.nextFloat() * 90, 0.9f, g.rnd.nextInt(3));
        }
        if (count % 2 == 1) { // a cat jumps out and runs away
            g.fx.particle(Game.P_CAT, t.x + 6, Game.GROUND, 150, 0, 2.2f, 0);
            g.sounds.add(Game.S_MEOW);
            g.fx.text(t.x + 6, Game.GROUND - 40, "MIAU!");
        } else {
            g.fx.text(t.x + 6, Game.GROUND - 40, "CABRUM!");
        }
        g.burst(t.x + 4, t.y - 4, 2);
        laugh(Lines.get("prank.talk.hahaha"), Lines.get("prank.talk.hehehe"), 2.2f);
    }

    /** The trio jumps into a puddle on purpose: a big splash instead of a slip. */
    void splash(Thing t) {
        t.hit = true;
        count++;
        g.sounds.add(Game.S_BOING);
        g.fx.text(t.x + 10, Game.GROUND - 40, "TCHIBUM!");
        for (int i = 0; i < 10; i++) {
            g.fx.particle(Game.P_DUST, t.x + 12, Game.GROUND - 2, g.rnd.nextFloat() * 120 - 60, -60 - g.rnd.nextFloat() * 80, 0.6f, 1);
        }
        laugh(Lines.get("prank.talk.hahaha"), Lines.get("prank.laugh.boy_giggle"), 2.0f);
        g.speech.say(2, Lines.get("prank.talk.it_got_everything_wet"), 0.9f);
    }

    /** On a speed boost the shirts spin like helicopters. */
    void boost() {
        shirtTime = Game.BOOST_TIME + 0.8f;
    }

    void startTrike(Thing t) {
        t.hit = true;
        t.gone = true;
        trikeLeft = TRIKE_DIST;
        trikeRidden = true;
        g.sounds.add(Game.S_UNLOCK);
        g.vehicleTalk();
        for (int i = 0; i < 8; i++) g.fx.sparkle(g.x + 6, Game.GROUND - 16, 70);
    }

    /** Pedal: returns true when the tricycle ride just ended. */
    boolean ride(float distance) {
        if (trikeLeft <= 0) return false;
        trikeLeft -= distance;
        if (trikeLeft > 0) return false;
        endTrike();
        return true;
    }

    void endTrike() {
        trikeLeft = 0;
        g.fx.particle(Game.P_POOF, g.x + 4, Game.GROUND - 8, 0, 0, 0.4f, 0);
        g.fx.dust(g.x + 4, Game.GROUND, 6);
        g.fx.text(g.x + 6, g.feetY - 44, "UPS!");
        g.sounds.add(Game.S_CRASH);
    }

    private void laugh(String companion, String boy, float cooldown) {
        g.speech.clear();
        g.speech.say(0, companion, 0.9f);
        g.speech.say(1, boy, 0.9f);
        g.reactCooldown = cooldown;
    }
}
