package com.g12k.papai.notes;

import java.util.function.ToIntFunction;

/** Text for the pixel font: upper case, and the characters the font lacks (% ( ) / = and the like) turned into spaces. No Android classes. */
public final class SafeText {
    private static final String MISSING = "%()/=[]{}<>\\|_*#@$^~`\"";

    private SafeText() {
    }

    public static String clean(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : s.toUpperCase(java.util.Locale.ROOT).toCharArray()) b.append(MISSING.indexOf(c) >= 0 || c < ' ' ? ' ' : c);
        return b.toString();
    }

    /** The longest start of the text whose width fits. */
    public static String fit(String s, float maxWidth, ToIntFunction<String> width) {
        String t = s;
        while (t.length() > 1 && width.applyAsInt(t) > maxWidth) t = t.substring(0, t.length() - 1);
        return t;
    }
}
