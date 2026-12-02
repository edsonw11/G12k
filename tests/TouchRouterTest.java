package com.g12k.papai;

import com.g12k.papai.input.TouchRouter;

/** Who owns each finger: a tap finger never cuts the hold of another finger, and moves follow the finger that owns them. */
public final class TouchRouterTest {
    /** A stage that only records what it hears. */
    static final class Recorder extends Stage {
        int downs, moves, ups;
        float lastMoveX = -1;
        final boolean perJob;

        Recorder(Game g, boolean perJob) {
            super(g, 1);
            this.perJob = perJob;
        }

        @Override String title() { return "T"; }
        @Override float progress() { return 0; }
        @Override void tick(float dt) { }
        @Override void onDown(float x, float y) { downs++; }
        @Override void onMove(float x, float y) { moves++; lastMoveX = x; }
        @Override void onUp(float x, float y) { ups++; }
        @Override boolean fingerPerJob() { return perJob; }
    }

    private static Game stageGame(Stage s) {
        Game g = new Game();
        g.mode = Game.Mode.PLAY;
        g.phase = Game.Phase.STAGE;
        g.stage = s;
        return g;
    }

    public static void main(String[] args) {
        BonusKit k = new BonusKit();

        // router alone
        TouchRouter r = new TouchRouter();
        r.down(0, true, false);
        r.down(1, true, false);
        k.check(r.ownerOf(0) == TouchRouter.Owner.HOLD && r.ownerOf(1) == TouchRouter.Owner.TAP, "router: the first holder owns the hold, the next finger is a tap finger");
        k.check(r.ownerOf(7) == null, "router: an unknown finger has no owner");
        k.check(r.move(0) && !r.move(1) && !r.move(7), "router: moves belong to the hold finger, not to the tap finger or a stranger");
        k.check(!r.up(1), "router: a tap finger lifting while the hold finger stays is not told to the stage");
        r.down(2, false, false);
        k.check(r.ownerOf(2) == TouchRouter.Owner.TAP, "router: a finger that wants no hold is a tap finger");
        k.check(r.up(0), "router: the hold finger lifting is told to the stage");
        k.check(r.move(2), "router: with no hold finger left the other fingers move freely");
        r.clear();

        r.down(0, true, false);
        r.down(1, true, false);
        k.check(r.up(0) && !r.up(5), "router: lift order A then B: the owner is heard, an unknown id is not");
        k.check(r.up(1), "router: the last finger (a tap finger) is heard when no hold is left");

        r.down(3, false, false);
        r.down(4, true, false);
        k.check(!r.up(3) && r.up(4), "router: lift order tap finger first, then the hold finger");
        r.clear();

        r.down(0, true, true);
        r.down(1, true, true);
        k.check(r.ownerOf(0) == TouchRouter.Owner.HOLD && r.ownerOf(1) == TouchRouter.Owner.HOLD && r.move(0) && r.move(1), "router: when every finger holds its own control both own their moves");
        k.check(r.up(1) && r.up(0), "router: every holder's lift is heard");

        // bug 1: a finger lift cut the hold of another finger (Taxi, Farm, City, Bottle, Boss, Space)
        Recorder taxi = new Recorder(StageKit.game(320), false);
        Game g = stageGame(taxi);
        g.touchDown(0, 250, 90);
        g.touchDown(1, 40, 90);
        g.touchUp(1, 40, 90);
        k.check(taxi.ups == 0, "bug 1: a second finger lifting does not reach the stage while the first finger holds");
        g.touchUp(0, 250, 90);
        k.check(taxi.ups == 1, "bug 1: the finger that holds lifts: the stage hears it once");

        TaxiStage real = new TaxiStage(StageKit.game(320), 1);
        Game gt = stageGame(real);
        gt.viewW = 320;
        gt.touchDown(0, 250, 90);
        gt.touchDown(1, 40, 90);
        gt.touchUp(1, 40, 90);
        k.check(real.hold, "bug 1: the taxi keeps its gas when the honking finger lifts");
        gt.touchUp(0, 250, 90);
        k.check(!real.hold, "bug 1: the taxi stops the gas when the gas finger lifts");

        // the holder lifts first, the other finger stays
        Recorder rec = new Recorder(StageKit.game(320), false);
        Game g2 = stageGame(rec);
        g2.touchDown(0, 250, 90);
        g2.touchDown(1, 40, 90);
        g2.touchUp(0, 250, 90);
        k.check(rec.ups == 1, "bug 1: the holder lifting first is heard even with a tap finger still down");

        // bug 2: moves of another finger were dropped
        Recorder heli = new Recorder(StageKit.game(320), true);
        Game g3 = stageGame(heli);
        g3.touchDown(0, 40, 90);
        g3.touchDown(1, 280, 90);
        g3.touchMove(1, 285, 95);
        k.check(heli.moves == 1 && heli.lastMoveX == 285, "bug 2: the second finger's move reaches a two thumb stage");
        g3.touchMove(0, 45, 95);
        k.check(heli.moves == 2 && heli.lastMoveX == 45, "bug 2: the first finger's move still reaches it");
        g3.touchUp(1, 280, 90);
        k.check(heli.ups == 1, "bug 2: each thumb's lift is heard by a two thumb stage");

        Recorder one = new Recorder(StageKit.game(320), false);
        Game g4 = stageGame(one);
        g4.touchDown(0, 250, 90);
        g4.touchMove(0, 255, 90);
        g4.touchDown(1, 40, 90);
        g4.touchMove(1, 45, 90);
        k.check(one.moves == 1 && one.lastMoveX == 255, "bug 2: a tap finger does not steer a stage while a hold finger is down");
        g4.touchUp(0, 255, 90);
        g4.touchMove(1, 50, 90);
        k.check(one.moves == 2 && one.lastMoveX == 50, "bug 2: when the holder is gone the other finger's moves are heard");

        // bug 3: on foot, a finger that holds the back arrow does not jump; any other tap still does
        Game run = GameTest.started();
        run.introTime = Game.INTRO_TIME;
        run.grounded = true;
        run.bumpTime = 0;
        float[] b = run.backRect();
        k.check(run.backAllowed(), "bug 3: setup: the back arrow is allowed");
        float vy0 = run.vy;
        run.touchDown(0, b[0] + 5, b[1] + 5);
        k.check(run.router.ownerOf(0) == TouchRouter.Owner.HOLD && run.backHeld, "bug 3: the finger on the back arrow is a hold finger");
        k.check(run.grounded && run.vy == vy0, "bug 3: the hold finger does not jump");
        run.touchDown(1, 200, 60);
        k.check(!run.grounded && run.vy < 0, "bug 3: another tap still jumps (toddler option kept)");

        k.finish("TouchRouterTest");
    }
}
