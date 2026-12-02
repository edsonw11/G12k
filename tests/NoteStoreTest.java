package com.g12k.papai;

import com.g12k.papai.notes.MemoryNoteStore;
import com.g12k.papai.notes.NoteEntry;
import com.g12k.papai.notes.NoteStore;
import com.g12k.papai.notes.NoteType;
import com.g12k.papai.notes.NoteZip;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.util.zip.ZipFile;

/** Both note stores (memory and files) obey the same contract; the zip holds every file. */
public final class NoteStoreTest {
    private static int failures;

    private static void check(boolean ok, String what) {
        System.out.println((ok ? "PASS " : "FAIL ") + what);
        if (!ok) failures++;
    }

    private static NoteEntry note(String text) {
        return new NoteEntry("", NoteType.BUG, text, "TITLE", "", "pt", "5.3", "t");
    }

    private static void contract(String name, NoteStore s) {
        String a = s.save(note("first"));
        String b = s.save(note("second"));
        check(!a.equals(b), name + ": ids are unique");
        check(s.get(a).text.equals("first") && s.get(a).id.equals(a), name + ": a note is read back with its id");
        check(s.list().size() == 2 && s.list().get(0).id.compareTo(s.list().get(1).id) > 0, name + ": list is newest first");
        check(s.delete(a) && !s.delete(a) && s.get(a) == null && s.list().size() == 1, name + ": delete removes once");
        check(s.get("nope") == null, name + ": an unknown id is null");
    }

    public static void main(String[] args) throws Exception {
        contract("memory", new MemoryNoteStore());
        File dir = Files.createTempDirectory("notes").toFile();
        long[] clock = {1_800_000_000_000L};
        NoteFiles files = new NoteFiles(new File(dir, "notes"), () -> clock[0]++);
        contract("files", files);
        String same = files.save(new NoteEntry("fixed", NoteType.AUDIO, "a", "s", "sound:S_COIN", "en", "v", "t"));
        String again = files.save(new NoteEntry("fixed", NoteType.AUDIO, "b", "s", "", "en", "v", "t"));
        check(same.equals("fixed") && again.equals("fixed-2"), "files: a taken id gets a number");
        try (FileOutputStream out = new FileOutputStream(files.pngOf("fixed"))) {
            out.write(new byte[]{1, 2, 3});
        }
        check(new File(files.dir(), "fixed.txt").isFile() && files.pngOf("fixed").isFile(), "files: the text and the picture sit side by side");
        File zip = new File(dir, "out.zip");
        int n = NoteZip.pack(files.dir(), zip);
        try (ZipFile z = new ZipFile(zip)) {
            check(n == z.size() && z.getEntry("fixed.png") != null && z.getEntry("fixed.txt") != null, "zip: every file of the folder is inside");
        }
        check(files.delete("fixed") && !files.pngOf("fixed").exists(), "files: delete removes the picture too");
        check(NoteZip.pack(new File(dir, "missing"), new File(dir, "e.zip")) == 0, "zip: a missing folder packs nothing");
        check(files.list().size() == 2, "files: the list reads only note files");
        if (failures > 0) {
            System.out.println("NoteStoreTest FAILED: " + failures);
            System.exit(1);
        }
        System.out.println("NoteStoreTest PASSED");
    }
}
