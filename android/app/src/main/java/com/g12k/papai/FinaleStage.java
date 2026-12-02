package com.g12k.papai;

import com.g12k.papai.finale.CelebrationRules;
import com.g12k.papai.finale.CreditsCast;
import com.g12k.papai.finale.CreditsRoll;
import com.g12k.papai.finale.PlayAgainChoice;

/**
 * The finale of the week, after the boss: the boy walks into the school with his little friends and the teachers, a party
 * (tap for confetti and cheers, then the group photo), the end credits that scroll up, and the question JOGAR DE NOVO?.
 * Thin glue over the pure rules in the finale package. No Android classes.
 */
final class FinaleStage extends Stage {
    enum Step { ENTER, CELEBRATE, CREDITS, ASK }

    static final float ENTER_TIME = 6f;
    static final float HEIGHT = 180f;

    Step step = Step.ENTER;
    float stepTime;
    final CelebrationRules party;
    final CreditsRoll credits;
    final PlayAgainChoice ask = new PlayAgainChoice();

    FinaleStage(Game game, long seed) {
        super(game, seed);
        party = new CelebrationRules(seed, viewW, HEIGHT);
        credits = new CreditsRoll(CreditsCast.lines(), HEIGHT);
    }

    @Override
    String title() {
        return "A FESTA!";
    }

    @Override
    float progress() {
        float inStep;
        switch (step) {
            case ENTER: inStep = Math.min(1f, stepTime / ENTER_TIME); break;
            case CELEBRATE: inStep = Math.min(1f, party.taps() / (float) CelebrationRules.TAPS_FOR_PHOTO); break;
            case CREDITS: inStep = Math.min(1f, credits.scroll() / credits.distance()); break;
            default: inStep = ask.decided() ? 1f : 0f;
        }
        return Math.min(1f, (step.ordinal() + inStep) / 4f);
    }

    /** Who stands in the group photo: the boy (-1), his little friends, the teachers, and the one who brought him. */
    static int[] photoGroup(int companion) {
        int[] fixed = {Game.C_PEDRO, -1, Game.C_BIA, Game.C_MAMAE, Game.C_TIA};
        boolean extra = companion != Game.C_TRIO && companion != Game.C_PEDRO && companion != Game.C_BIA
                && companion != Game.C_MAMAE && companion != Game.C_TIA;
        if (!extra) return fixed;
        int[] out = new int[fixed.length + 1];
        System.arraycopy(fixed, 0, out, 0, fixed.length);
        out[fixed.length] = companion;
        return out;
    }

    /** Dev launch and tests: starts at a step, with that step already a little along so it shows something. */
    void jumpTo(Step s) {
        step = s;
        stepTime = 0;
        if (s == Step.CELEBRATE) for (int i = 0; i < 75; i++) party.update(1f / 30f);
        if (s == Step.CREDITS) for (int i = 0; i < 150; i++) credits.update(1f / 30f);
    }

    @Override
    void tick(float dt) {
        stepTime += dt;
        switch (step) {
            case ENTER:
                if (stepTime >= ENTER_TIME) next(Step.CELEBRATE);
                break;
            case CELEBRATE:
                party.update(dt);
                if (party.takePhotoShot()) sound(Game.S_UNLOCK);
                if (party.done()) next(Step.CREDITS);
                break;
            case CREDITS:
                credits.update(dt);
                if (credits.takeFinished()) next(Step.ASK);
                break;
            default:
                ask.update(dt);
                if (ask.decided()) {
                    game.finaleAnswer(ask.answer() == PlayAgainChoice.Answer.YES);
                    finish();
                }
        }
    }

    private void next(Step s) {
        step = s;
        stepTime = 0;
    }

    @Override
    void onDown(float x, float y) {
        switch (step) {
            case CELEBRATE:
                if (party.tap(x, y)) {
                    int n = party.takeCheers();
                    for (int i = 0; i < n; i++) sound(Game.S_HOORAY);
                }
                break;
            case CREDITS:
                credits.tap();
                break;
            case ASK:
                if (ask.tap(x, y, viewW) != PlayAgainChoice.Answer.NONE) sound(Game.S_BUTTON);
                break;
            default:
        }
    }
}
