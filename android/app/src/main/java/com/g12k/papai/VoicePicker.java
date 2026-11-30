package com.g12k.papai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Chooses among the voices an engine offers for one language, without any Android class.
 * Only the best group (same country as wanted, best quality, installed, offline) is used, so nobody gets a poor voice.
 * The choice is deterministic: the same list always gives the same voice for the same slot.
 */
final class VoicePicker {
    /** One voice of the engine, copied to plain data. id is the position in the engine list. */
    static final class Option {
        final int id;
        final String name, language, country;
        final int quality, latency;
        final boolean needsNetwork, notInstalled;

        Option(int id, String name, String language, String country, int quality, int latency,
               boolean needsNetwork, boolean notInstalled) {
            this.id = id;
            this.name = name == null ? "" : name;
            this.language = language == null ? "" : language;
            this.country = country == null ? "" : country;
            this.quality = quality;
            this.latency = latency;
            this.needsNetwork = needsNetwork;
            this.notInstalled = notInstalled;
        }
    }

    private VoicePicker() {
    }

    private static boolean usable(Option o, String language) {
        return o.language.equals(language) && !o.needsNetwork && !o.notInstalled;
    }

    private static int score(Option o, String country) {
        return o.quality + (o.country.equals(country) ? 1000 : 0);
    }

    /** The ids of the best group of usable voices for the language, best first (latency, then name, break the ties). */
    static List<Integer> shortlist(List<Option> all, String language, String country) {
        List<Option> ok = new ArrayList<>();
        if (all != null) {
            for (Option o : all) if (o != null && usable(o, language)) ok.add(o);
        }
        if (ok.isEmpty()) return new ArrayList<>();
        int top = 0;
        for (Option o : ok) top = Math.max(top, score(o, country));
        List<Option> best = new ArrayList<>();
        for (Option o : ok) if (score(o, country) == top) best.add(o);
        Collections.sort(best, new Comparator<Option>() {
            @Override
            public int compare(Option a, Option b) {
                if (a.latency != b.latency) return Integer.compare(a.latency, b.latency);
                int n = a.name.compareTo(b.name);
                return n != 0 ? n : Integer.compare(a.id, b.id);
            }
        });
        List<Integer> ids = new ArrayList<>();
        for (Option o : best) ids.add(o.id);
        return ids;
    }

    /** The id of the voice for a slot, or -1 when the engine has no usable voice (the caller falls back to the language). */
    static int pick(List<Integer> shortlist, int slot) {
        if (shortlist == null || shortlist.isEmpty()) return -1;
        return shortlist.get(Math.floorMod(slot, shortlist.size()));
    }
}
