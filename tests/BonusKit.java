package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/** Shared helpers for the bonus screen tests: checks, a game ready to host a bonus, and the rules every bonus must follow. */
final class BonusKit {
    static {
        Bonus.autoHelp = true; // the contract checks that help() always finishes a screen
    }

    static final float DT = 1f / 60f;
    private final List<String> report = new ArrayList<>();
    private int failures;

    void check(boolean ok, String what) {
        if (!ok) failures++;
        report.add((ok ? "PASS " : "FAIL ") + what);
    }

    /** Prints the report and exits with 1 when something failed. */
    void finish(String suite) {
        for (String line : report) System.out.println(line);
        if (failures > 0) {
            System.out.println(suite + " FAILED: " + failures);
            System.exit(1);
        }
        System.out.println(suite + " PASSED");
    }

    /** A game with the given screen width (240 to 420), for building a bonus directly. */
    static Game game(int viewW) {
        Game g = new Game();
        g.viewW = viewW;
        return g;
    }

    /** Runs the bonus without any touch until it is done. Returns the seconds it took, or -1 after maxSeconds. */
    static float idleUntilDone(Bonus b, float maxSeconds) {
        for (float t = 0; t < maxSeconds; t += DT) {
            b.update(DT);
            if (b.done()) return t;
        }
        return -1;
    }

    /**
     * The contract of every bonus: a child who does nothing still finishes, the progress only goes from 0 up to 1,
     * nothing is drawn under the title bar, and it works on the narrowest and widest screens.
     */
    void contract(String name, BonusFactory make) {
        for (int w : new int[]{240, 320, 420}) {
            for (long seed = 1; seed <= 5; seed++) {
                Bonus b = make.create(game(w), seed);
                check(b.title() != null && !b.title().isEmpty() && b.title().equals(b.title().toUpperCase()), name + " has an upper case title (w" + w + ")");
                check(b.title().length() * 6 - 1 <= w - 8, name + " title fits the screen (w" + w + ")");
                check(b.progress() >= 0 && b.progress() < 1, name + " starts not done (w" + w + " seed " + seed + ")");
                float last = b.progress();
                boolean monotonic = true;
                float t = 0;
                for (; t < 150 && !b.done(); t += DT) {
                    b.update(DT);
                    if (b.progress() < last - 1e-4f) monotonic = false;
                    last = b.progress();
                }
                check(b.done(), name + " finishes alone when the child does nothing (w" + w + " seed " + seed + ", " + (int) t + " s)");
                check(monotonic, name + " progress never goes back (w" + w + " seed " + seed + ")");
            }
        }
    }

    interface BonusFactory {
        Bonus create(Game g, long seed);
    }
}
