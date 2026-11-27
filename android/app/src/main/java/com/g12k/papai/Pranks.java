package com.g12k.papai;

/**
 * The cousins' mischief on the way: knock over trash cans (sometimes a cat jumps out), ring doorbells and run,
 * spin the shirts like helicopters, ride a tricycle together. Only with a companion who has mischief.
 */
final class Pranks {
    static final float TRIKE_DIST = 650f;
    static final float TRIKE_SPEED = 135f;
    /** They stop this far before a prank and wait for a tap; after AUTO seconds they do it by themselves. */
    static final float STOP_BEFORE = 12f, AUTO = 4f;
    static final float LADY_TIME = 4.2f, GIGGLE = 1.0f;

    // the cousins plan the next prank out loud (companion line, then the boy)
    private static final String[][] PLAN_BELL = {{"OLHA UMA CAMPAINHA!", "VAMOS TOCAR?"}, {"PSIU... CAMPAINHA!", "TOCA E CORRE!"}, {"QUEM MORA AQUI?", "VAMOS VER!"}};
    private static final String[][] PLAN_TRASH = {{"UMA LIXEIRA!", "DERRUBA!"}, {"AQUI TEM GATO?", "VAMOS VER!"}, {"BORA FAZER BARULHO?", "BORAAA!"}};
    private static final String[][] PLAN_BALL = {{"UMA BOLA!", "CHUTA FORTE!"}, {"OLHA A JANELA...", "GOOOL!"}};
    private static final String[][] PLAN_HOSE = {{"UMA MANGUEIRA!", "MOLHA OS ZUMBIS!"}, {"QUE CALOR, NÉ?", "ÁGUA NELES!"}};

    private final Game g;
    int count;
    float shirtTime, neighborTime, neighborX, trikeLeft;
    boolean trikeRidden;
    /** The prank they stopped in front of, waiting for the tap. */
    Thing target;
    float targetWait;
    /** The grumpy old lady who comes out after the doorbell: where her door is and where she is now. */
    float ladyX;
    /** Right after the doorbell: they hide and giggle while the door opens, then run. */
    float giggle;
    /** Who shouts from the window after the ball. */
    float windowTime, windowX;
    int balls, hoses, bells, pigeons;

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
        targetWait = 0;
        windowTime = 0;
        balls = 0;
        hoses = 0;
        bells = 0;
        pigeons = 0;
    }

    void update(float dt) {
        if (neighborTime > 0 && neighborTime < LADY_TIME - GIGGLE) ladyX += 92 * dt; // she chases them, shaking her cane
        giggle = Math.max(0, giggle - dt);
        windowTime = Math.max(0, windowTime - dt);
        neighborTime = Math.max(0, neighborTime - dt);
        shirtTime = Math.max(0, shirtTime - dt);
    }

    /** Looks for the next prank a few pixels ahead; when found they stop and plan it. */
    void lookAhead() {
        if (target != null) return;
        for (Thing t : g.things) {
            if (t.hit || t.gone) continue;
            if (t.kind != Game.DOORBELL && t.kind != Game.BALL && t.kind != Game.HOSE && t.kind != Game.TRASH) continue;
            float d = t.x - (g.x + 13);
            if (d < -36 || d > STOP_BEFORE) continue; // also when they jumped over it
            target = t;
            targetWait = 0;
            String[][] plan = t.kind == Game.DOORBELL ? PLAN_BELL : t.kind == Game.TRASH ? PLAN_TRASH : t.kind == Game.BALL ? PLAN_BALL : PLAN_HOSE;
            String[] line = plan[g.rnd.nextInt(plan.length)];
            g.speech.clear();
            g.speech.say(0, line[0], 1.2f);
            g.speech.say(1, line[1], 1.1f);
            g.reactCooldown = 2.5f;
            return;
        }
    }

    void waitTarget(float dt) {
        if (target == null) return;
        targetWait += dt;
        if (targetWait >= AUTO) doIt(); // nobody tapped: they do it anyway
    }

    /** The tap: do the prank they stopped for. */
    void doIt() {
        Thing t = target;
        target = null;
        if (t == null || t.hit) return;
        switch (t.kind) {
            case Game.DOORBELL: ringDoorbell(t); break;
            case Game.TRASH: knockTrash(t); break;
            case Game.BALL: kickBall(t); break;
            case Game.HOSE: spray(t); break;
            default: break;
        }
    }

    /** The ball flies into a window: CRASH! The owner shouts and they run. */
    void kickBall(Thing t) {
        t.hit = true;
        count++;
        balls++;
        t.state = 1;
        t.vx = 160;
        t.vy = -150;
        g.sounds.add(Game.S_BOING);
        g.sounds.add(Game.S_CRASH);
        g.shake = 0.15f;
        g.fx.text(t.x + 30, Game.GROUND - 70, "CRASH!");
        for (int i = 0; i < 8; i++) g.fx.particle(Game.P_JUNK, t.x + 40, Game.GROUND - 60, g.rnd.nextFloat() * 80 - 40, -40 - g.rnd.nextFloat() * 60, 0.8f, 2);
        windowX = t.x + 40;
        windowTime = 2.4f;
        g.boostTime = Game.BOOST_TIME;
        if (g.withPedro()) shirtTime = Game.BOOST_TIME + 0.8f;
        laugh("GOOOL!", "CORRE, CORRE!", 2.6f);
    }

    /** The garden hose: the zombies and monsters ahead get soaked and puff into stars, the cousins get coins. */
    void spray(Thing t) {
        t.hit = true;
        count++;
        hoses++;
        g.sounds.add(Game.S_WHOOSH);
        for (int i = 0; i < 16; i++) {
            g.fx.particle(Game.P_DUST, t.x + 8, Game.GROUND - 10, 120 + g.rnd.nextFloat() * 120, -80 - g.rnd.nextFloat() * 60, 0.7f, 1);
        }
        g.fx.text(t.x + 30, Game.GROUND - 46, "SPLASH!");
        int soaked = 0;
        for (Thing z : g.things) {
            if (z.gone || z.hit || (z.kind != Game.ZOMBIE && z.kind != Game.MONSTER)) continue;
            if (z.x < t.x || z.x > t.x + 260) continue;
            z.hit = true;
            z.state = Game.POOFED;
            z.t = 0;
            soaked++;
            g.fx.particle(Game.P_POOF, z.x + z.w / 2, z.y + z.h / 2, 0, 0, 0.4f, 0);
            for (int i = 0; i < 5; i++) g.fx.sparkle(z.x + z.w / 2, z.y + z.h / 2, 80);
        }
        if (soaked > 0) {
            g.coins += 2 * soaked;
            g.coinPop = 0.3f;
            g.sounds.add(Game.S_COIN);
        }
        laugh(soaked > 0 ? "MOLHOU O ZUMBI!" : "QUE ÁGUA GELADA!", "HAHAHA!", 2.2f);
    }

    /** Running through the pigeons: the whole flock flies up. */
    void scarePigeons(Thing t) {
        t.hit = true;
        count++;
        pigeons++;
        g.sounds.add(Game.S_TWEET);
        g.fx.text(t.x + 10, Game.GROUND - 40, "PRU PRU!");
        for (int i = 0; i < 6; i++) g.fx.particle(Game.P_BIRD, t.x + 4 + i * 4, Game.GROUND - 4, 30 + g.rnd.nextFloat() * 60, -70 - g.rnd.nextFloat() * 50, 1.4f, 0);
        g.speech.clear();
        g.speech.say(1, "XÔ, XÔ!", 0.9f);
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
        laugh("HAHAHA!", "HIHIHI!", 2.2f);
    }

    /** Ding dong, run! The neighbor opens the door and nobody is there. */
    void ringDoorbell(Thing t) {
        t.hit = true;
        count++;
        g.sounds.add(Game.S_DOORBELL);
        g.fx.text(t.x, Game.GROUND - 46, "DIM DOM!");
        bells++;
        neighborX = t.x;
        ladyX = t.x;
        neighborTime = LADY_TIME;
        giggle = GIGGLE;
        g.boostTime = Game.BOOST_TIME + GIGGLE + 1.0f;
        if (g.withPedro()) shirtTime = Game.BOOST_TIME + 0.8f;
        laugh("CORRE!", "HIHIHI!", 3.0f);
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
        laugh("HAHAHA!", "IUPII!", 2.0f);
        g.speech.say(2, "MOLHOU TUDO!", 0.9f);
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
