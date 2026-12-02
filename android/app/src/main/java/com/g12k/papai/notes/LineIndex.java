package com.g12k.papai.notes;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

/**
 * The speech catalog as a list for the dev screens: every key grouped by its first part ("stage", "bonus", "game"...),
 * the groups and the keys inside each group sorted. No Android classes.
 */
public final class LineIndex {
    private final Map<String, List<String>> groups = new TreeMap<>();

    /** keys: every key of the catalog, in any order. */
    public LineIndex(Collection<String> keys) {
        for (String k : keys) groups.computeIfAbsent(prefix(k), p -> new ArrayList<>()).add(k);
        for (List<String> l : groups.values()) l.sort(null);
    }

    /** The group of a key: the text before the first dot, or "other" for a key without a dot. */
    public static String prefix(String key) {
        int dot = key.indexOf('.');
        return dot <= 0 ? "other" : key.substring(0, dot);
    }

    /** The groups in order. */
    public List<String> groupNames() {
        return new ArrayList<>(groups.keySet());
    }

    public List<String> keysOf(String group) {
        List<String> l = groups.get(group);
        return l == null ? new ArrayList<>() : new ArrayList<>(l);
    }

    public int size() {
        int n = 0;
        for (List<String> l : groups.values()) n += l.size();
        return n;
    }

    /** A header row per group followed by one row per key; text is read with the function (the current language). */
    public List<PanelRow> rows(Function<String, String> textOf) {
        List<PanelRow> out = new ArrayList<>();
        for (Map.Entry<String, List<String>> g : groups.entrySet()) {
            out.add(new PanelRow(PanelRow.Kind.HEADER, "", g.getKey() + " (" + g.getValue().size() + ")", "", -1));
            for (String k : g.getValue()) out.add(new PanelRow(PanelRow.Kind.LINE, "line:" + k, k, textOf.apply(k), -1));
        }
        return out;
    }

    /** Same as rows but a map is the text source; a missing key shows empty. */
    public List<PanelRow> rows(Map<String, String> texts) {
        return rows(k -> texts.getOrDefault(k, ""));
    }
}
