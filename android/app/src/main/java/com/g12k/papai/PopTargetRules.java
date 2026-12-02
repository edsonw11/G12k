package com.g12k.papai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * The learning rounds of the "pop it" screens: rules only, no Android classes, seedable, reusable by any stage or bonus.
 * A round is HITS correct answers in a row, every answer a different item (no duplicates in a round). The prompt says
 * what to pop (a letter, a word to hit, a word to catch). A wrong target is harmless: it only says WRONG, nothing is
 * taken away and the same prompt stays. By chapter: letters in chapters 1 and 2 (vowels first), English words in
 * chapter 3, Spanish words in chapter 4, English and Spanish rounds alternating from chapter 5. Words come from Words.
 */
final class PopTargetRules {
    static final int HITS = 3;
    static final int LETTER = 0, HIT_WORD = 1, CATCH_WORD = 2;
    static final String VOWELS = "AEIOU", ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    static final int MAX_LEN = 8;     // longest word on a target (fits a balloon)

    enum Verdict {WRONG, CORRECT, ROUND_COMPLETE}

    /** One thing a target can show: the big label, a small line under it (the foreign word), and what the voice says. */
    static final class Item {
        final String id, label, sub, lang, speak;

        Item(String id, String label, String sub, String lang, String speak) {
            this.id = id;
            this.label = label;
            this.sub = sub;
            this.lang = lang;
            this.speak = speak;
        }
    }

    private final long seed;
    private final int chapter;
    private int roundNo, hits, attempt, completed;
    private int mode;
    private String lang = "pt";
    private final List<Item> answers = new ArrayList<>();
    private Random rnd;

    PopTargetRules(long seed, int chapter) {
        this.seed = seed;
        this.chapter = Math.max(1, Math.min(Chapter.COUNT, chapter));
        startRound();
    }

    /** The language of the words of a round: "pt" for letters, "en" or "es". */
    static String langFor(int chapter, int round) {
        if (chapter <= 2) return Lines.catalog().language();
        if (chapter == 3) return "en";
        if (chapter == 4) return "es";
        return round % 2 == 0 ? "en" : "es";
    }

    private void startRound() {
        lang = langFor(chapter, roundNo);
        mode = chapter <= 2 ? LETTER : (roundNo % 2 == 0 ? HIT_WORD : CATCH_WORD);
        rnd = new Random(seed * 1000003L + roundNo * 7919L + attempt * 104729L);
        answers.clear();
        List<Item> pool = pool();
        Collections.shuffle(pool, rnd);
        for (int i = 0; i < HITS; i++) answers.add(pool.get(i));
        hits = 0;
    }

    private List<Item> pool() {
        List<Item> out = new ArrayList<>();
        if (mode == LETTER) {
            String letters = chapter == 1 && roundNo == 0 ? VOWELS : ALPHABET;
            for (char ch : letters.toCharArray()) out.add(letter(ch));
        } else {
            out.addAll(words(lang));
        }
        return out;
    }

    static Item letter(char ch) {
        String s = String.valueOf(ch);
        return new Item("L" + s, s, "", Lines.catalog().language(), s);
    }

    /** Short nouns of the word bank as target items: the Portuguese word big, the foreign word under it. */
    static List<Item> words(String lang) {
        List<Item> out = new ArrayList<>();
        for (Words.Word w : Words.nouns()) {
            String f = w.in(lang);
            if (w.pt.length() > MAX_LEN || f.length() > MAX_LEN || w.pt.equals(f)) continue;
            out.add(new Item("W" + w.id + "_" + lang, w.pt, f, lang, f));
        }
        return out;
    }

    int mode() {
        return mode;
    }

    String lang() {
        return lang;
    }

    int roundNo() {
        return roundNo;
    }

    int hits() {
        return hits;
    }

    int completed() {
        return completed;
    }

    /** What to pop now. */
    Item answer() {
        return answers.get(hits);
    }

    /** The answers of this round, in order (all different). */
    List<Item> roundAnswers() {
        return Collections.unmodifiableList(answers);
    }

    /** The text the answer is read from: the letter, or the foreign word (what the prompt names). */
    static String key(Item it) {
        return it.sub.isEmpty() ? it.label : it.sub;
    }

    /** The banner at the top, upper case, only characters the font has. */
    String banner() {
        Item a = answer();
        switch (mode) {
            case LETTER:
                return Lines.get("bonus.pop.banner_letter", "label", a.label);
            case CATCH_WORD:
                return Lines.get("bonus.pop.banner_catch", "word", key(a));
            default:
                return Lines.get("bonus.pop.banner_hit", "word", key(a));
        }
    }

    /** True when the item is the current answer. */
    boolean isAnswer(Item it) {
        return it != null && it.id.equals(answer().id);
    }

    /** n different items: the current answer and n-1 others (same kind, never the same label), shuffled. */
    List<Item> choices(int n) {
        List<Item> pool = pool();
        Collections.shuffle(pool, rnd);
        Item a = answer();
        List<Item> out = new ArrayList<>();
        out.add(a);
        Set<String> seen = new HashSet<>();
        seen.add(a.label);
        seen.add(a.sub);
        for (Item it : pool) {
            if (out.size() >= n) break;
            if (seen.contains(it.label) || (!it.sub.isEmpty() && seen.contains(it.sub))) continue;
            seen.add(it.label);
            seen.add(it.sub);
            out.add(it);
        }
        Collections.shuffle(out, rnd);
        return out;
    }

    /** Judges a target. A wrong one changes nothing. A right one moves to the next prompt (and to the next round on the 3rd). */
    Verdict judge(Item picked) {
        if (!isAnswer(picked)) return Verdict.WRONG;
        hits++;
        if (hits >= HITS) {
            completed++;
            roundNo++;
            attempt = 0;
            startRound();
            return Verdict.ROUND_COMPLETE;
        }
        return Verdict.CORRECT;
    }

    /** After a restart of the stage: the round starts again from its first hit (a new draw of the same round). */
    void restart() {
        attempt++;
        startRound();
    }
}
