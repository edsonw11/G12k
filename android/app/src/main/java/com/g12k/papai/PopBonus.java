package com.g12k.papai;

/**
 * ESTOURA A LETRA / ESTOURA A PALAVRA: balloons, cloud monsters and robots carrying letters or words float up from the
 * bottom (PopField). The prompt names one ("ESTOURE A LETRA A", "ESTOURE A PALAVRA APPLE"); a tap fires the confetti cannon
 * (PopShooter) at the nearest target (it homes in a little). A right pop bursts into confetti and the voice says it; a wrong
 * one only wobbles (the wrong pop message) and the same prompt stays. 3 right pops make a round (PopTargetRules), 2 rounds make the
 * screen. The letters or words follow the chapter (letters in 1 and 2, English in 3, Spanish in 4, both in 5).
 * Never failed for good: an idle child gets a hint hand on the answer, a glowing answer, slower targets and the prompt
 * repeated aloud (the screen still waits for the child, like every bonus; the tests turn on help()).
 * Rules only, no Android classes. The drawing lives in PopBonusView.
 */
final class PopBonus extends Bonus {
    /** The wrong pop message, resolved once when the bonus starts. */
    final String tryOtherText = Lines.get("stage.flight.try_other");
    static final int ROUNDS = 2;
    static final float WRONG_TIME = 1.4f, CANNON_Y = 168f, FIRST_SAY = 0.7f, SAY_DELAY = 1.1f, REPEAT_EVERY = 9f, CALM_AFTER = 6f;
    /** After this many wrong pops in a row the answer glows, as if the child had waited. */
    static final int GLOW_AFTER_WRONG = 2;

    final PopTargetRules rules;
    final PopField field;
    final PopShooter gun = new PopShooter();
    /** Seconds left of the wrong pop message, and the round flash after a round. */
    float wrongTime, roundFlash;
    int wrongPops, wrongStreak, rightPops;
    /** Where the cannon points (the last tapped target), for the view. */
    float aimX;
    private float sayAt = FIRST_SAY, lastRepeat;
    private boolean saidPrompt;

    PopBonus(Game game, long seed) {
        super(game, seed);
        rules = new PopTargetRules(seed, game.chapterNo);
        field = new PopField(viewW, rnd);
        field.prime(rules);
        aimX = viewW / 2f;
    }

    @Override
    String title() {
        return rules.mode() == PopTargetRules.LETTER ? Lines.get("bonus.pop.letter_title") : Lines.get("bonus.pop.word_title");
    }

    @Override
    float progress() {
        if (rules.completed() >= ROUNDS) return 1f;
        return (rules.completed() * PopTargetRules.HITS + rules.hits()) / (float) (ROUNDS * PopTargetRules.HITS);
    }

    /** What the banner says: upper case, only characters of the pixel font. */
    String prompt() {
        PopTargetRules.Item a = rules.answer();
        return rules.mode() == PopTargetRules.LETTER ? Lines.get("bonus.pop.letter_prompt", "label", a.label) : Lines.get("bonus.pop.word_prompt", "word", PopTargetRules.key(a));
    }

    /** The round the child is in, 0 based (the last one when it is done). */
    int round() {
        return Math.min(ROUNDS - 1, rules.completed());
    }

    /** True when the answer should stand out: the child waited a while, or got it wrong a couple of times. */
    boolean glow() {
        return !done() && (idle > HINT_AFTER || wrongStreak >= GLOW_AFTER_WRONG);
    }

    /** The target to touch now (for the hint hand), or null. */
    PopTarget answerTarget() {
        return field.answerTarget(rules);
    }

    @Override
    void onDown(float x, float y) {
        if (done() || y < TOP) return;
        PopTarget aim = field.nearest(x, y);
        if (aim == null) return;
        PopShooter.Shot s = gun.fire(viewW / 2f, CANNON_Y, aim);
        if (s != null) {
            s.lock = aim; // the arc shot too only pops what the child pointed at, whatever floats in between
            aimX = aim.x;
            sound(Game.S_WHOOSH);
        }
    }

    @Override
    void tick(float dt) {
        float calm = idle > CALM_AFTER || wrongStreak >= GLOW_AFTER_WRONG ? 0.6f : 1f;
        field.update(dt, calm, rules);
        gun.step(dt, field.targets, this::hit);
        wrongTime = Math.max(0f, wrongTime - dt);
        roundFlash = Math.max(0f, roundFlash - dt);
        if (time >= sayAt) {
            sayPrompt();
            sayAt = Float.MAX_VALUE;
        }
        if (saidPrompt && idle > HINT_AFTER && time - lastRepeat > REPEAT_EVERY) { // an idle child hears the prompt again
            lastRepeat = time;
            sayPrompt();
        }
    }

    /** A shot reached a target (or help() did): judges it. */
    void hit(PopTarget t, PopShooter.Shot s) {
        if (t.item == null || t.popped || done()) return;
        PopTargetRules.Item picked = t.item;
        PopTargetRules.Verdict v = rules.judge(picked);
        if (v == PopTargetRules.Verdict.WRONG) {
            t.wobble();
            wrongTime = WRONG_TIME;
            wrongPops++;
            wrongStreak++;
            sound(Game.S_BOING);
            say(picked.lang, picked.speak);
            return;
        }
        t.popped = true;
        rightPops++;
        wrongStreak = 0;
        gun.burst(t.x, t.y, rnd, 16);
        progressed();
        sound(v == PopTargetRules.Verdict.ROUND_COMPLETE ? Game.S_COIN : Game.S_FRUIT);
        say(picked.lang, picked.speak);
        if (v == PopTargetRules.Verdict.ROUND_COMPLETE) roundFlash = 1.2f;
        if (progress() < 1f) sayAt = time + SAY_DELAY; // the next prompt, after the word
    }

    private void sayPrompt() {
        PopTargetRules.Item a = rules.answer();
        saidPrompt = true;
        lastRepeat = time;
        if (rules.mode() == PopTargetRules.LETTER) {
            say(Lines.catalog().language(), Lines.get("bonus.pop.letter_prompt", "label", a.label));
        } else {
            say(Lines.catalog().language(), Lines.get("bonus.pop.word_title"));
            say(a.lang, a.speak);
        }
    }

    @Override
    void help() {
        PopTarget t = answerTarget();
        if (t != null) hit(t, null);
    }
}
