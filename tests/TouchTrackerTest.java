package com.g12k.papai;

/** Several fingers at once: a lifted finger leaves the other down, the first finger down stays the primary one. */
public final class TouchTrackerTest {
    public static void main(String[] args) {
        StageKit k = new StageKit();
        TouchTracker t = new TouchTracker();
        k.check(t.count() == 0 && !t.any() && t.primary() == -1 && t.latest() == -1, "starts with no finger");
        k.check(t.down(7, 10, 20) && t.count() == 1 && t.primary() == 7 && t.has(7), "one finger down");
        k.check(t.x(7) == 10 && t.y(7) == 20, "its position is kept");
        k.check(t.down(3, 200, 50) && t.count() == 2 && t.primary() == 7 && t.latest() == 3, "a second finger: the first stays primary, the second is the latest");
        k.check(t.move(3, 210, 60) && t.x(3) == 210 && t.y(3) == 60 && t.x(7) == 10, "moving one finger leaves the other where it was");
        k.check(!t.move(99, 1, 1), "a finger that is not down cannot move");
        k.check(t.up(7) && t.count() == 1 && !t.has(7) && t.has(3) && t.any(), "POINTER_UP: the first lifts, the second stays down");
        k.check(t.primary() == 3 && t.latest() == 3, "the remaining finger becomes the primary one");
        k.check(!t.up(7), "lifting a finger twice does nothing");
        k.check(t.up(3) && t.count() == 0 && !t.any(), "the last finger up: nothing is down");
        t.down(1, 5, 5);
        t.down(1, 6, 7);
        k.check(t.count() == 1 && t.x(1) == 6 && t.y(1) == 7, "the same id down again just moves it");
        t.down(2, 1, 1);
        t.clear();
        k.check(t.count() == 0 && t.primary() == -1, "cancel: every finger is gone");

        // the order of the primary finger follows who came first, also after ids are reused
        t.down(5, 0, 0);
        t.down(4, 0, 0);
        t.down(6, 0, 0);
        t.up(5);
        k.check(t.primary() == 4 && t.latest() == 6, "after the oldest lifts, the next oldest leads (4), the newest is 6");
        t.up(4);
        t.down(5, 0, 0);
        k.check(t.primary() == 6 && t.latest() == 5, "a reused id counts as new");
        t.clear();

        // left and right thumbs of the helicopter
        t.down(0, 40, 90);
        t.down(1, 300, 90);
        k.check(t.downOnSide(-1, 320) && t.downOnSide(1, 320), "a thumb on each half of a 320 wide screen");
        t.up(1);
        k.check(t.downOnSide(-1, 320) && !t.downOnSide(1, 320), "the right thumb lifts: only the left half is held");
        t.down(2, 50, 90);
        k.check(t.countIn(new float[]{0, 0, 160, 180}) == 2 && t.countIn(new float[]{160, 0, 160, 180}) == 0, "two fingers inside the left half");
        t.clear();

        // room for MAX fingers, no more
        boolean all = true;
        for (int i = 0; i < TouchTracker.MAX; i++) all &= t.down(i, i, i);
        k.check(all && t.count() == TouchTracker.MAX && !t.down(99, 0, 0) && t.count() == TouchTracker.MAX, "ten fingers fit, the eleventh is ignored");
        for (int i = 0; i < TouchTracker.MAX; i++) t.up(i);
        k.check(t.count() == 0, "all ten lifted");

        // through the game: two fingers, one lifts, the other keeps the run held; the last one releases
        Game g = new Game();
        g.touchDown(0, 100, 100);
        g.touchDown(1, 200, 100);
        g.holding = true;
        g.touchUp(0, 100, 100);
        k.check(g.touch.count() == 1 && g.holding, "game: one finger of two lifts, the other keeps the hold");
        g.touchUp(1, 200, 100);
        k.check(g.touch.count() == 0 && !g.holding, "game: the last finger up releases");
        g.touchDown(2, 10, 10);
        g.touchCancel();
        k.check(g.touch.count() == 0, "game: a cancel forgets every finger");
        g.touchUp(9, 1, 1);
        k.check(g.touch.count() == 0, "game: an up of an unknown finger is ignored");
        k.finish("TouchTrackerTest");
    }
}
