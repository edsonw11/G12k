package com.g12k.papai;

/**
 * The weekday of a chapter: chapter 1 is Monday ... chapter 5 is Friday. Pure rules, no Android classes: it maps the chapter
 * to the line keys (day name, short wake up line) and to the small look variation of the wake up screen (sky and sun colors,
 * the plate color). Friday is the special day: it leads to the finale, so the screen gets a festive touch.
 */
final class Weekday {
    static final int COUNT = 5;
    static final int FRIDAY = 4;

    private static final String[] NAME_KEYS = {
        "bonus.weekday.mon", "bonus.weekday.tue", "bonus.weekday.wed", "bonus.weekday.thu", "bonus.weekday.fri"};
    private static final String[] WAKE_KEYS = {
        "bonus.weekday.wake.mon", "bonus.weekday.wake.tue", "bonus.weekday.wake.wed", "bonus.weekday.wake.thu", "bonus.weekday.wake.fri"};
    /** The window sky at the top, the sun and the day plate, one per weekday. */
    private static final int[] SKY = {0xFF9BDDF7, 0xFFA8E6B8, 0xFFC3B4F0, 0xFFF7C79B, 0xFFF9A8C8};
    private static final int[] SUN = {0xFFFFD84A, 0xFFFFE066, 0xFFFFC857, 0xFFFF9F43, 0xFFFF6B6B};
    private static final int[] PLATE = {0xFF3D7BE0, 0xFF2E9E48, 0xFF8A5CD6, 0xFFE07A1F, 0xFFE0463C};

    private final int index;

    /** The weekday of a chapter number (1..5); anything else is clamped into that range. */
    Weekday(int chapterNo) {
        index = Math.max(1, Math.min(COUNT, chapterNo)) - 1;
    }

    /** 0 = Monday ... 4 = Friday. */
    int index() {
        return index;
    }

    /** The key of the day name line (MONDAY, LUNES, SEGUNDA). */
    String nameKey() {
        return NAME_KEYS[index];
    }

    /** The key of the short wake up line of the day. */
    String wakeKey() {
        return WAKE_KEYS[index];
    }

    /** The day name in the language of the catalog. */
    String name(LineCatalog lines) {
        return lines.get(nameKey());
    }

    /** The wake up line of the day in the language of the catalog. */
    String wakeLine(LineCatalog lines) {
        return lines.get(wakeKey());
    }

    /** The variation id of the day (the same as its index): each weekday looks a little different. */
    int variation() {
        return index;
    }

    /** True on Friday: the festive touch (confetti, stars) because the finale comes next. */
    boolean special() {
        return index == FRIDAY;
    }

    int skyColor() {
        return SKY[index];
    }

    int sunColor() {
        return SUN[index];
    }

    int plateColor() {
        return PLATE[index];
    }
}
