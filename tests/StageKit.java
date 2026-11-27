package com.g12k.papai;

/** Shared checks for the special stages: no game over, an idle child finishes, it fits every screen width. */
final class StageKit {
    static final float DT = 1f / 60f;
    private final BonusKit k = new BonusKit();

    void check(boolean ok, String what) {
        k.check(ok, what);
    }

    void finish(String suite) {
        k.finish(suite);
    }

    static Game game(int viewW) {
        Game g = new Game();
        g.viewW = viewW;
        return g;
    }

    /** Runs the stage with no touch at all. Returns the seconds it took, or -1. */
    static float idle(Stage s) {
        for (float t = 0; t < Stage.MAX_IDLE + 5; t += DT) {
            s.update(DT);
            if (s.finished()) return t;
        }
        return -1;
    }

    interface Factory {
        Stage create(Game g, long seed);
    }

    /** The contract of every stage. */
    void contract(String name, Factory make) {
        for (int w : new int[]{240, 320, 420}) {
            for (long seed = 1; seed <= 3; seed++) {
                Game g = game(w);
                g.coins = 20;
                Stage s = make.create(g, seed);
                check(s.title() != null && !s.title().isEmpty() && s.title().equals(s.title().toUpperCase()), name + " has an upper case title");
                check(s.progress() >= 0 && s.progress() < 1 && !s.finished(), name + " starts at the beginning (w" + w + ")");
                float last = 0, t = 0;
                boolean ok = true;
                for (; t < Stage.MAX_IDLE + 5 && !s.finished(); t += DT) {
                    s.update(DT);
                    float p = s.progress();
                    if (p < 0 || p > 1.0001f) ok = false;
                    last = Math.max(last, p);
                }
                check(s.finished(), name + " ends by itself when the child does nothing (w" + w + " seed " + seed + ", " + (int) t + " s)");
                check(ok, name + " progress stays between 0 and 1");
                check(g.coins >= 0, name + " never takes the coins below zero");
            }
        }
    }
}
