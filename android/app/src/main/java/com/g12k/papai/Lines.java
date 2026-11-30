package com.g12k.papai;

import java.util.HashMap;
import java.util.Map;

/**
 * The one LineCatalog of the game. The app installs the one that reads its assets (MainActivity); anything that runs
 * before that, or on a plain JVM, reads the same files from the project folder. Say a line with
 * Lines.get("companion.dad.spring") or Lines.get("game.ride.thats_it_right_call", "call", "FILHO").
 */
final class Lines {
    private static LineCatalog catalog;

    private Lines() {
    }

    static synchronized void install(LineCatalog c) {
        catalog = c;
    }

    static synchronized LineCatalog catalog() {
        if (catalog == null) catalog = new LineCatalog(FileLineSource.ofProject(), LineCatalog.DEFAULT_LANG);
        return catalog;
    }

    static String get(String key) {
        return catalog().get(key);
    }

    /** The line with placeholders: pairs of name and value, e.g. get("x", "call", "FILHO", "name", "PAPAI"). */
    static String get(String key, String... pairs) {
        Map<String, String> args = new HashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) args.put(pairs[i], pairs[i + 1]);
        return catalog().get(key, args);
    }
}
