package com.g12k.papai.notes;

/** The id of a screen written in a note: "PLAY/BONUS/MathBonus#4 day2 TUE". No Android classes. */
public final class ScreenTag {
    private ScreenTag() {
    }

    /**
     * mode and phase come from the game (phase may be empty), detail is the stage or bonus class when there is one,
     * chapter is 1..5 (0 when none), weekday the three letter day or empty.
     */
    public static String of(String mode, String phase, String detail, int chapter, String weekday) {
        StringBuilder b = new StringBuilder(mode);
        if (phase != null && !phase.isEmpty()) b.append('/').append(phase);
        if (detail != null && !detail.isEmpty()) b.append('/').append(detail);
        if (chapter > 0) b.append(" chapter").append(chapter);
        if (weekday != null && !weekday.isEmpty()) b.append(' ').append(weekday);
        return b.toString();
    }
}
