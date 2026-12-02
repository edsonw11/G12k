package com.g12k.papai;

import com.g12k.papai.crossing.CrossingLight;

/** The word of each light color and the hint of a bump, from the lines catalog in the language the child chose. No Android classes. */
final class CrossingWords {
    private static final String[] COLOR_KEYS = {"stage.traffic.word_red", "stage.traffic.word_yellow", "stage.traffic.word_green"};

    private CrossingWords() {
    }

    /** The word of a CrossingLight color (RED, YELLOW, GREEN) in the catalog language: RED / ROJO, GREEN / VERDE... */
    static String color(LineCatalog catalog, int color) {
        return catalog.get(COLOR_KEYS[color]);
    }

    /** The hint after a bump: the color word of the lamp and what to do (wait, or look at the car). */
    static String bumpHint(LineCatalog catalog, int lightColor, int reason) {
        String word = color(catalog, lightColor);
        String key = reason == com.g12k.papai.crossing.CrossingRules.R_CAR ? "stage.traffic.bump_car"
                : lightColor == CrossingLight.YELLOW ? "stage.traffic.bump_yellow" : "stage.traffic.bump_green";
        return catalog.get(key, java.util.Collections.singletonMap("word", word));
    }

    /** The line when the walkers get their light. */
    static String walkNow(LineCatalog catalog) {
        return catalog.get("stage.traffic.walk_now", java.util.Collections.singletonMap("word", color(catalog, CrossingLight.RED)));
    }
}
