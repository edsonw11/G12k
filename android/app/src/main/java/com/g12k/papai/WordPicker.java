package com.g12k.papai;

/**
 * The word spelled by the letters of a run: ESCOLA in the first phase, then a word of the family or the house by phase
 * (CASA, BOLA, PAPAI, MAMÃE). The Portuguese words that exist in Words use its English and Spanish; ESCOLA has its own.
 * Upper case, only font characters. No Android classes.
 */
final class WordPicker {
    /** The word of a run: its letters (Portuguese), the English and the Spanish word said when it is complete. */
    static final class Pick {
        final String word, en, es;

        Pick(String word, String en, String es) {
            this.word = word;
            this.en = en;
            this.es = es;
        }

        int length() {
            return word.length();
        }

        String letter(int i) {
            return word.substring(i, i + 1);
        }
    }

    /** The Words id of the word of each phase (index 0 = phase 1); null for ESCOLA, which is not in Words. */
    private static final String[] IDS = {null, "house", "ball", "dad", "mom"};
    private static final String[] PT = {"ESCOLA", "CASA", "BOLA", "PAPAI", "MAMÃE"};

    private WordPicker() {
    }

    /** The word of phase `chapter` (clamped to 1..5). */
    static Pick forChapter(int chapter) {
        int i = Math.max(1, Math.min(Chapter.COUNT, chapter)) - 1;
        if (IDS[i] == null) return new Pick(PT[i], "SCHOOL", "ESCUELA");
        for (Words.Word w : Words.all()) {
            if (w.id.equals(IDS[i])) return new Pick(w.pt, w.en, w.es);
        }
        return new Pick(PT[i], PT[i], PT[i]); // never: the tests check every id exists
    }

    /** The name of a letter as the phone speaks it ("Ã" is spoken as "A"). */
    static String spoken(String letter) {
        switch (letter) {
            case "Ã": return "A";
            case "Ê": return "E";
            case "Ç": return "C";
            default: return letter;
        }
    }
}
