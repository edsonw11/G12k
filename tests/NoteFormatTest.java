package com.g12k.papai;

import com.g12k.papai.notes.NoteEntry;
import com.g12k.papai.notes.NoteFilename;
import com.g12k.papai.notes.NoteFormat;
import com.g12k.papai.notes.NoteType;
import com.g12k.papai.notes.SafeText;
import com.g12k.papai.notes.ScreenTag;

/** The note text file (round trip), the file names, the screen tag and the text clean up for the pixel font. */
public final class NoteFormatTest {
    private static int failures;

    private static void check(boolean ok, String what) {
        System.out.println((ok ? "PASS " : "FAIL ") + what);
        if (!ok) failures++;
    }

    public static void main(String[] args) {
        NoteEntry e = new NoteEntry("x", NoteType.IDEIA, "line one\nline two with = and \\ back\r\nend", "PLAY/BONUS/MathBonus#4 chapter2 TUE",
                "line:stage.a.b", "pt", "5.3-dev", "2026-12-02T15:30:45Z");
        NoteEntry back = NoteFormat.parse("x", NoteFormat.serialize(e));
        check(e.equals(back), "a note survives the round trip with line breaks, = and backslash");
        check(NoteFormat.serialize(e).split("\n").length == 7, "the file has one line per field");
        NoteEntry empty = new NoteEntry("y", NoteType.BUG, "", "TITLE", "", "en", "5.3", "t");
        check(empty.equals(NoteFormat.parse("y", NoteFormat.serialize(empty))), "empty text and subject round trip");
        check(NoteFormat.parse("z", "nothing useful") == null, "a file without a type is not a note");
        check(NoteFormat.parse("z", null) == null, "null content is not a note");
        check(NoteType.parse("audio") == NoteType.AUDIO && NoteType.parse("???") == NoteType.BUG, "types parse, unknown gives BUG");
        check(NoteType.defaultFor("sound:S_COIN") == NoteType.AUDIO && NoteType.defaultFor("line:a.b") == NoteType.BUG, "a sound note starts as AUDIO");

        check(NoteFilename.base(0L).equals("19700101-000000-000"), "the base name of the epoch");
        check(NoteFilename.base(1_800_000_000_123L).compareTo(NoteFilename.base(1_800_000_000_124L)) < 0, "base names sort by time");
        check(NoteFilename.iso(0L).equals("1970-01-01T00:00:00Z"), "the iso timestamp");
        check(NoteFilename.unique("a", n -> n.equals("a") || n.equals("a-2")).equals("a-3"), "a taken name gets a number");
        check(NoteFilename.isNote("a.txt") && !NoteFilename.isNote("a.png") && !NoteFilename.isNote(".txt"), "only .txt files are notes");
        check(NoteFilename.baseOf("a-2.txt").equals("a-2") && NoteFilename.text("a").equals("a.txt") && NoteFilename.image("a").equals("a.png"), "names of the two files");
        check(NoteFilename.isSafeZipName(NoteFilename.zipName(5L)), "the zip name is a safe share name");
        check(!NoteFilename.isSafeZipName("../x.zip") && !NoteFilename.isSafeZipName("a/b.zip") && !NoteFilename.isSafeZipName(null), "a path is not a safe share name");

        check(ScreenTag.of("PLAY", "STAGE", "TaxiStage", 3, "WED").equals("PLAY/STAGE/TaxiStage chapter3 WED"), "the screen tag of a stage");
        check(ScreenTag.of("DEV", "", "", 0, "").equals("DEV"), "the screen tag of the menu");
        check(SafeText.clean("Fala (isso) 50% a/b=c").equals("FALA  ISSO  50  A B C"), "the characters the font lacks become spaces");
        check(SafeText.fit("ABCDEFGH", 18, t -> t.length() * 6 - 1).equals("ABC"), "text is cut to fit the width");
        if (failures > 0) {
            System.out.println("NoteFormatTest FAILED: " + failures);
            System.exit(1);
        }
        System.out.println("NoteFormatTest PASSED");
    }
}
