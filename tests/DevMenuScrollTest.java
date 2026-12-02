package com.g12k.papai;

/** The validation menu: comfortable rows, drag scrolls without playing, a tap plays, and the dev build opens every phase and pad. */
public final class DevMenuScrollTest {
    private static int failures;

    private static void check(boolean ok, String what) {
        System.out.println((ok ? "PASS " : "FAIL ") + what);
        if (!ok) failures++;
    }

    private static Game dev() {
        Game g = new Game();
        g.viewW = 320;
        g.dev = true;
        g.mode = Game.Mode.DEV;
        return g;
    }

    public static void main(String[] args) {
        Game g = dev();
        g.devMenu.page = 0;
        int n = g.devMenu.items(g).size();
        float[] first = g.devMenu.itemRect(0, g.viewW, n);
        float[] second = g.devMenu.itemRect(2, g.viewW, n);
        check(first[3] >= 12 && second[1] - first[1] >= 16, "rows are comfortable to touch (" + n + " items)");
        float[] cell = g.devMenu.itemRect(0, g.viewW, n);
        float[] right = g.devMenu.itemRect(1, g.viewW, n);
        check(cell[1] == right[1] && right[0] > cell[0] + cell[2], "two columns share the same row, no overlap");

        // a drag scrolls and does not play anything
        g.touchDown(0, 40, 100);
        g.touchMove(0, 40, 60);
        g.touchUp(0, 40, 60);
        float[] moved = g.devMenu.itemRect(0, g.viewW, n);
        check(moved[1] < first[1], "dragging up scrolls the list");
        check(g.mode == Game.Mode.DEV, "a drag does not start a screen");

        // a tap on a playable item plays it (the tab bonus list: tap the first bonus row that is not an info line)
        Game t = dev();
        t.devMenu.page = 6;
        java.util.List<DevMenu.Item> items = t.devMenu.items(t);
        int idx = -1;
        for (int i = 0; i < items.size(); i++) if (items.get(i).type == DevMenu.STAGE) { idx = i; break; }
        float[] r = t.devMenu.itemRect(idx, t.viewW, items.size());
        if (r[1] + r[3] > Game.H) { // bring it into view first (a drag), then tap
            t.touchDown(1, 40, 150);
            t.touchMove(1, 40, 10);
            t.touchUp(1, 40, 10);
            r = t.devMenu.itemRect(idx, t.viewW, items.size());
        }
        t.touchDown(2, r[0] + r[2] / 2, r[1] + r[3] / 2);
        t.touchUp(2, r[0] + r[2] / 2, r[1] + r[3] / 2);
        check(t.mode != Game.Mode.DEV, "a tap on a stage item plays it");

        // the dev build opens every pad and phase
        Game o = GameTest.started(Game.C_PAPAI);
        o.dev = true;
        o.devOpenMap(3);
        check(o.map.openAll && o.map.unlocked(o.map.size() - 1) && o.bestChapter == Chapter.COUNT, "the dev build opens every pad and phase");
        check(o.map.walker.max == o.map.size() - 1, "the marker may walk to the last pad in the dev build (" + o.map.walker.max + ")");
        Game rel = GameTest.started(Game.C_PAPAI);
        rel.devOpenMap(2);
        check(!rel.map.openAll, "the release build keeps the pads locked");

        System.out.println(failures == 0 ? "DevMenuScrollTest PASSED" : "DevMenuScrollTest FAILED: " + failures);
        if (failures > 0) System.exit(1);
    }
}
