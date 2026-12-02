package com.g12k.papai;

import java.util.Random;

/**
 * A special part of the journey with its own rules and its own full screen: the flight over cities, forests and beaches,
 * the taxi driver phase, the bottle climb, the police car, the boss. Rules only, no Android classes (tested on a plain JVM);
 * the drawing lives in a StageView.
 *
 * Rules every stage follows:
 * - Coordinates are virtual pixels: viewW (240 to 420) x 180. The stage draws the whole screen, its own HUD included,
 *   but keeps the top right 30x26 pixels free (the sound button).
 * - No game over, ever: mistakes cost a few coins or a few seconds, never the stage. A child who never touches the screen
 *   still finishes (slowly), in less than MAX_IDLE seconds.
 * - It lasts 60 to 120 seconds for a child who plays. It gets harder over time, but stays fair for a 5 year old.
 * - finish() ends it; the game then goes on with the journey.
 */
abstract class Stage {
    static final float MAX_IDLE = 240f;

    final Game game;
    final int viewW;
    final Random rnd;
    float time;
    private boolean finished;
    float finishedTime;

    Stage(Game game, long seed) {
        this.game = game;
        this.viewW = game.viewW;
        this.rnd = new Random(seed);
    }

    /** Short name in Portuguese, upper case, shown when it starts (e.g. "VOANDO!"). */
    abstract String title();

    /** 0..1: how far along it is (the game shows it on the journey path). */
    abstract float progress();

    /** Per frame rules. Not called after finish(). */
    abstract void tick(float dt);

    void onDown(float x, float y) {
    }

    void onMove(float x, float y) {
    }

    void onUp(float x, float y) {
    }

    /**
     * Touch controls with their own fingers (a joystick, a button). A stage that owns the finger returns true: the game then
     * keeps that finger away from onDown / onMove / onUp and the TouchRouter. Other fingers keep the old tap controls.
     */
    boolean fingerDown(int id, float x, float y) {
        return false;
    }

    boolean fingerMove(int id, float x, float y) {
        return false;
    }

    boolean fingerUp(int id) {
        return false;
    }

    /** The system took every finger away: whatever the owned fingers held is let go. */
    void fingersCancel() {
    }

    /** True when every finger holds its own control (two thumbs): each lift and each move reaches onUp / onMove. */
    boolean fingerPerJob() {
        return false;
    }

    /** True while an engine sound should play (vehicles). */
    boolean engine() {
        return false;
    }

    /** Engine pitch, about 0.7 to 1.7. */
    float engineRate() {
        return 1f;
    }

    /** Music: 0 on foot, 1 driving, 2 flying. */
    int music() {
        return 1;
    }

    /** True while the police siren should sound. */
    boolean siren() {
        return false;
    }

    final void update(float dt) {
        time += dt;
        if (finished) {
            finishedTime += dt;
            return;
        }
        tick(dt);
    }

    final void finish() {
        if (finished) return;
        finished = true;
        sound(Game.S_HOORAY);
    }

    final boolean finished() {
        return finished;
    }

    final void sound(int s) {
        game.sounds.add(s);
    }

    /** Says a word aloud: lang "en", "es" or "pt". */
    final void say(String lang, String text) {
        game.voice.add(new String[]{lang, text});
    }

    /** A speech bubble: who 0 is the companion, 1 is the boy, 2 is Beatriz (in the trio). Shown at the top of the screen. */
    final void talk(int who, String text) {
        game.speech.say(who, text, 1.4f);
    }

    final void addCoins(int n) {
        game.coins = Math.max(0, game.coins + n);
        if (n > 0) sound(Game.S_COIN);
    }

    final void addFruit() {
        game.addFruit();
    }
}
