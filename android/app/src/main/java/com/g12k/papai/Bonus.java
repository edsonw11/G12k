package com.g12k.papai;

import java.util.Random;

/**
 * A bonus screen between the parts of the journey: daily routine (brush the teeth, make the bed...), English and Spanish,
 * memory, puzzles. Rules only, no Android classes, so it is tested on a plain JVM. The drawing lives in a BonusView.
 *
 * Rules every bonus follows:
 * - Coordinates are virtual pixels: viewW (240 to 420) x 180. The top 24 pixels belong to the title and the progress bar.
 * - A 4 year old must finish it with taps and drags only, without reading. It lasts about 20 to 40 seconds.
 * - It can never be failed for good. After HINT_AFTER seconds without progress, showHint() is true (the view draws a
 *   pointing hand). The child must do the task to go on (the parents asked for it): the screen never finishes by itself
 *   in the game. Only when autoHelp is on (the tests) help() is called after HELP_AFTER seconds every HELP_EVERY
 *   seconds, which proves every screen can be finished.
 */
abstract class Bonus {
    static final float HINT_AFTER = 4f;
    static final float HELP_AFTER = 18f;
    static final float HELP_EVERY = 1.5f;
    static final float TOP = 24f; // the play area starts here
    /** Off in the game: only hints. The tests turn it on to check that help() can always finish the screen. */
    static boolean autoHelp;

    final Game game;
    final int viewW;
    final Random rnd;
    float time, idle, sinceHelp;
    private boolean done;
    float doneTime;

    Bonus(Game game, long seed) {
        this.game = game;
        this.viewW = game.viewW;
        this.rnd = new Random(seed);
    }

    /** Title at the top in Portuguese, upper case (the pixel font has A-Z, 0-9, ! ? : x + - . , and Portuguese accents). */
    abstract String title();

    /** 0..1: how much is done. */
    abstract float progress();

    /** Called when the child is stuck: do one small step of the task for them. */
    abstract void help();

    void onDown(float x, float y) {
    }

    void onMove(float x, float y) {
    }

    void onUp(float x, float y) {
    }

    /** Per frame work of the subclass. */
    void tick(float dt) {
    }

    /** Power given when it is done: Game.POWER_NONE, Game.POWER_MAGNET or Game.POWER_SHIELD. */
    int reward() {
        return Game.POWER_NONE;
    }

    final void update(float dt) {
        time += dt;
        if (done) {
            doneTime += dt;
            return;
        }
        idle += dt;
        tick(dt);
        if (autoHelp && idle > HELP_AFTER) {
            sinceHelp += dt;
            if (sinceHelp >= HELP_EVERY) {
                sinceHelp = 0;
                help();
            }
        }
        if (progress() >= 1f) {
            done = true;
            sound(Game.S_HOORAY);
        }
    }

    /** Call this whenever the child makes progress: it resets the hint and help timers. */
    final void progressed() {
        idle = 0;
        sinceHelp = 0;
    }

    final boolean showHint() {
        return !done && idle > HINT_AFTER && ((int) (time * 2)) % 2 == 0;
    }

    final boolean done() {
        return done;
    }

    final void sound(int s) {
        game.sounds.add(s);
    }

    /** Says a word or a short phrase aloud. lang is "en" (English), "es" (Spanish) or "pt" (Portuguese). */
    final void say(String lang, String text) {
        game.voice.add(new String[]{lang, text});
    }

    /** Height of the play area. */
    final float playH() {
        return Game.H - TOP;
    }
}
