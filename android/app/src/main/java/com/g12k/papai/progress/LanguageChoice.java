package com.g12k.papai.progress;

/** The language of the speech lines: en (default), es or pt. Any unknown value falls back to en. No Android classes. */
public enum LanguageChoice {
    PT("pt"), EN("en"), ES("es");

    static final String KEY = "language";
    public static final LanguageChoice DEFAULT = EN;

    public final String code;

    LanguageChoice(String code) {
        this.code = code;
    }

    /** The order the title chip goes round: EN, ES, PT, then EN again. */
    public LanguageChoice next() {
        switch (this) {
            case EN: return ES;
            case ES: return PT;
            default: return EN;
        }
    }

    /** The text of the title chip: EN, ES or PT. */
    public String label() {
        return code.toUpperCase(java.util.Locale.ROOT);
    }

    public static LanguageChoice parse(String text) {
        if (text == null) return DEFAULT;
        String t = text.trim();
        for (LanguageChoice c : values()) if (c.code.equalsIgnoreCase(t)) return c;
        return DEFAULT;
    }

    public static LanguageChoice read(ProgressStore store) {
        return parse(store.get(KEY));
    }

    public void write(ProgressStore store) {
        store.put(KEY, code);
    }
}
