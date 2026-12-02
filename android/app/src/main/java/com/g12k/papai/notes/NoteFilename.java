package com.g12k.papai.notes;

import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;
import java.util.function.Predicate;

/** File names of the notes: "20261202-153045-123" plus ".txt" (the note) and ".png" (the screenshot). No Android classes. */
public final class NoteFilename {
    public static final String TEXT = ".txt", IMAGE = ".png";

    private NoteFilename() {
    }

    /** The base name of a moment (UTC), sortable as text. */
    public static String base(long epochMillis) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.ROOT);
        c.setTimeInMillis(epochMillis);
        return String.format(Locale.ROOT, "%04d%02d%02d-%02d%02d%02d-%03d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1,
                c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), c.get(Calendar.SECOND),
                c.get(Calendar.MILLISECOND));
    }

    /** The base name of an ISO moment like 2026-12-02T15:30:45Z shown for people. */
    public static String iso(long epochMillis) {
        String b = base(epochMillis);
        return b.substring(0, 4) + "-" + b.substring(4, 6) + "-" + b.substring(6, 8) + "T" + b.substring(9, 11) + ":" + b.substring(11, 13) + ":" + b.substring(13, 15) + "Z";
    }

    /** The base name, or base-2, base-3 ... when a note with that name is already there. */
    public static String unique(String base, Predicate<String> taken) {
        String name = base;
        for (int n = 2; taken.test(name); n++) name = base + "-" + n;
        return name;
    }

    public static String text(String base) {
        return base + TEXT;
    }

    public static String image(String base) {
        return base + IMAGE;
    }

    /** True for the file name of a note text. */
    public static boolean isNote(String fileName) {
        return fileName != null && fileName.endsWith(TEXT) && fileName.length() > TEXT.length();
    }

    /** The base name of a note file name. */
    public static String baseOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? fileName : fileName.substring(0, dot);
    }

    /** The name of the zip that goes out in the share. */
    public static String zipName(long epochMillis) {
        return "notes-" + base(epochMillis) + ".zip";
    }

    /** True for a share file name that is a plain zip name (no folders, no dots going up). */
    public static boolean isSafeZipName(String name) {
        return name != null && name.matches("[A-Za-z0-9_-]+\\.zip");
    }
}
