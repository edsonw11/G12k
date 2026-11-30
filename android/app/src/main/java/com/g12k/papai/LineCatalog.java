package com.g12k.papai;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * The lines the people of the game say, by key ("companion.dad.spring"), for one language. A key missing in that
 * language falls back to Portuguese, and a key missing everywhere gives the key itself, so a typo never crashes the game.
 * Placeholders are written {name} and filled with the arguments. Pure: the text comes from a LineSource.
 */
final class LineCatalog {
    static final String DEFAULT_LANG = "pt";

    private final String lang;
    private final Map<String, String> own;
    private final Map<String, String> fallback;

    LineCatalog(LineSource source, String lang) {
        this.lang = lang;
        this.fallback = parse(source.load(DEFAULT_LANG));
        this.own = DEFAULT_LANG.equals(lang) ? fallback : parse(source.load(lang));
    }

    String language() {
        return lang;
    }

    /** The line of the key. */
    String get(String key) {
        String v = own.get(key);
        if (v == null) v = fallback.get(key);
        return v != null ? v : key;
    }

    /** The line of the key with every {name} replaced by its argument (a placeholder without an argument stays as it is). */
    String get(String key, Map<String, String> args) {
        return fill(get(key), args);
    }

    /** True when the key has a line in this language or in Portuguese. */
    boolean has(String key) {
        return own.containsKey(key) || fallback.containsKey(key);
    }

    /** Every key known, in this language or in Portuguese, sorted. */
    Set<String> keys() {
        Set<String> all = new TreeSet<>(fallback.keySet());
        all.addAll(own.keySet());
        return Collections.unmodifiableSet(all);
    }

    static String fill(String text, Map<String, String> args) {
        if (args == null || args.isEmpty() || text.indexOf('{') < 0) return text;
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            int open = text.indexOf('{', i);
            int close = open < 0 ? -1 : text.indexOf('}', open);
            if (close < 0) {
                out.append(text, i, text.length());
                break;
            }
            String name = text.substring(open + 1, close);
            out.append(text, i, open);
            out.append(args.containsKey(name) ? args.get(name) : text.substring(open, close + 1));
            i = close + 1;
        }
        return out.toString();
    }

    /** Parses "key=value" lines: blank lines and lines starting with # are ignored; the first = splits the line. */
    static Map<String, String> parse(String text) {
        Map<String, String> map = new LinkedHashMap<>();
        if (text == null) return map;
        if (text.startsWith("\uFEFF")) text = text.substring(1);
        for (String raw : text.split("\n", -1)) {
            String line = raw.endsWith("\r") ? raw.substring(0, raw.length() - 1) : raw;
            String t = line.trim();
            if (t.isEmpty() || t.startsWith("#")) continue;
            int eq = line.indexOf('=');
            if (eq <= 0) continue;
            String key = line.substring(0, eq).trim();
            if (!key.isEmpty()) map.put(key, line.substring(eq + 1).trim());
        }
        return map;
    }
}
