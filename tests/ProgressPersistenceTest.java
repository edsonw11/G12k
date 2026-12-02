package com.g12k.papai;

import com.g12k.papai.progress.CheckpointCodec;
import com.g12k.papai.progress.LanguageChoice;
import com.g12k.papai.progress.ProgressStore;

import java.util.HashMap;
import java.util.Map;

/** Checkpoint persistence (codec, store, RunGoals) and the language choice of the speech lines. */
public final class ProgressPersistenceTest {
    private static int failures;

    private static void check(boolean ok, String what) {
        System.out.println((ok ? "PASS " : "FAIL ") + what);
        if (!ok) failures++;
    }

    /** An in-memory store standing in for SharedPreferences. */
    private static final class MemoryStore implements ProgressStore {
        final Map<String, String> m = new HashMap<>();

        @Override
        public String get(String key) {
            return m.get(key);
        }

        @Override
        public void put(String key, String value) {
            m.put(key, value);
        }
    }

    public static void main(String[] argv) {
        codec();
        restore();
        badData();
        language();
        if (failures > 0) {
            System.out.println("ProgressPersistenceTest FAILED: " + failures);
            System.exit(1);
        }
        System.out.println("ProgressPersistenceTest PASSED");
    }

    static void codec() {
        int[] u = CheckpointCodec.unpack(String.valueOf(CheckpointCodec.pack(1, 0x2D)));
        check(u != null && u[0] == 1 && u[1] == 0x2D, "codec: pack then unpack keeps the flag and the letters");
        check("cp_3_7".equals(CheckpointCodec.key(3, 7)), "codec: key is cp_<chapter>_<node>");
    }

    static void restore() {
        MemoryStore store = new MemoryStore();
        Game g = new Game();
        g.goals.attachStore(store);
        g.chapterNo = 2;
        g.nodeAt = 3;
        CheckpointCodec.save(store, 2, 3, 1, 0x15);
        check("1".equals(store.get(CheckpointCodec.VERSION_KEY)), "save: the version key is written");
        Game again = new Game(); // the app was closed and opened again
        again.goals.attachStore(store);
        int[] cp = again.goals.savedFor(2, 3);
        check(cp != null && cp[0] == 1 && cp[1] == 0x15, "restore: a new Game reads the checkpoint of the store");
        check(again.goals.savedFor(2, 4) == null, "restore: other nodes have none");
        again.goals.nodeFinished(2, 3);
        check(again.goals.savedFor(2, 3) == null && CheckpointCodec.load(store, 2, 3) == null, "a finished node loses its checkpoint, also in the store");
        Game third = new Game();
        third.goals.attachStore(store);
        check(third.goals.savedFor(2, 3) == null, "restore: a cleared checkpoint does not come back");
    }

    static void badData() {
        MemoryStore store = new MemoryStore();
        store.put("cp_1_2", String.valueOf(CheckpointCodec.pack(0, 3)));
        check(CheckpointCodec.load(store, 1, 2) == null, "no version key: ignored");
        store.put(CheckpointCodec.VERSION_KEY, "99");
        check(CheckpointCodec.load(store, 1, 2) == null, "unknown version: ignored");
        store.put(CheckpointCodec.VERSION_KEY, "0");
        check(CheckpointCodec.load(store, 1, 2) == null, "old version: ignored");
        store.put(CheckpointCodec.VERSION_KEY, "1");
        check(CheckpointCodec.load(store, 1, 2) != null, "current version: read");
        for (String bad : new String[]{"abc", "-5", "", "0", "999999999999", "70000", "1.5"}) {
            store.put("cp_1_2", bad);
            check(CheckpointCodec.load(store, 1, 2) == null, "corrupt value ignored: '" + bad + "'");
        }
        Game g = new Game();
        g.goals.attachStore(store); // must not throw
        check(g.goals.savedFor(1, 2) == null, "corrupt store: the game starts with no checkpoint");
        check(CheckpointCodec.load(store, 1, 3) == null, "missing key: none");
    }

    static void language() {
        check(LanguageChoice.parse("pt") == LanguageChoice.PT && LanguageChoice.parse("en") == LanguageChoice.EN
                && LanguageChoice.parse("es") == LanguageChoice.ES, "language: parse pt, en, es");
        check(LanguageChoice.parse(" EN ") == LanguageChoice.EN, "language: case and spaces are ignored");
        check(LanguageChoice.parse(null) == LanguageChoice.EN && LanguageChoice.parse("") == LanguageChoice.EN
                && LanguageChoice.parse("fr") == LanguageChoice.EN, "language: null, empty and unknown fall back to en");
        MemoryStore store = new MemoryStore();
        check(LanguageChoice.read(store) == LanguageChoice.EN, "language: nothing saved gives en");
        LanguageChoice.ES.write(store);
        check(LanguageChoice.read(store) == LanguageChoice.ES, "language: saved choice is read back");
        FileLineSource src = FileLineSource.ofProject();
        java.util.Set<String> ptKeys = LineCatalog.parse(src.load("pt")).keySet();
        for (LanguageChoice c : LanguageChoice.values()) {
            LineCatalog cat = new LineCatalog(src, c.code);
            check(c.code.equals(cat.language()), "catalog " + c.code + ": language is kept");
            check(LineCatalog.parse(src.load(c.code)).keySet().equals(ptKeys), "catalog " + c.code + ": same key set as pt");
            check(!cat.keys().isEmpty() && cat.keys().equals(new java.util.TreeSet<>(ptKeys)), "catalog " + c.code + ": keys match pt");
        }
        String pt = new LineCatalog(src, "pt").get("run.a_flag");
        String en = new LineCatalog(src, "en").get("run.a_flag");
        check(!pt.equals(en), "catalog en: loads the en text, not the pt one");
    }
}
