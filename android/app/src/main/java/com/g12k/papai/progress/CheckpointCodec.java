package com.g12k.papai.progress;

import com.g12k.papai.CheckpointRules;

/**
 * Packs the checkpoint flags of a run into a ProgressStore: one value `cp_<chapter>_<node>` per run, plus a
 * `save_version` key. Value is (reached + 1) << 8 | lettersMask. An unknown version, a missing key or a corrupt value
 * reads as "no checkpoint", never as a crash. No Android classes.
 */
public final class CheckpointCodec {
    public static final String VERSION_KEY = "save_version";
    static final int VERSION = 1;
    static final int MAX_MASK = 0xFF;
    private static final String PREFIX = "cp_";

    private CheckpointCodec() {
    }

    public static String key(int chapter, int node) {
        return PREFIX + chapter + "_" + node;
    }

    public static int pack(int reached, int lettersMask) {
        return (reached + 1) << 8 | (lettersMask & MAX_MASK);
    }

    /** {reached, lettersMask} or null when the text is not a valid packed value. */
    public static int[] unpack(String text) {
        if (text == null || text.isEmpty()) return null;
        int v;
        try {
            v = Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
        int reached = (v >> 8) - 1;
        if (v < 0 || reached < 0 || reached >= CheckpointRules.COUNT) return null;
        return new int[]{reached, v & MAX_MASK};
    }

    public static void save(ProgressStore store, int chapter, int node, int reached, int lettersMask) {
        if (reached < 0 || reached >= CheckpointRules.COUNT) return;
        store.put(VERSION_KEY, String.valueOf(VERSION));
        store.put(key(chapter, node), String.valueOf(pack(reached, lettersMask)));
    }

    /** The node got its flag: its checkpoint is gone. */
    public static void clear(ProgressStore store, int chapter, int node) {
        if (store.get(key(chapter, node)) != null) store.put(key(chapter, node), "");
    }

    /** {reached, lettersMask} saved for the node, or null (none, other version, corrupt). */
    public static int[] load(ProgressStore store, int chapter, int node) {
        if (!String.valueOf(VERSION).equals(store.get(VERSION_KEY))) return null;
        return unpack(store.get(key(chapter, node)));
    }
}
