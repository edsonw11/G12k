package com.g12k.papai.notes;

/** What a note is about: a bug, an idea or an audio remark. No Android classes. */
public enum NoteType {
    BUG, IDEIA, AUDIO;

    /** The type of a stored name; an unknown name gives BUG. */
    public static NoteType parse(String name) {
        for (NoteType t : values()) if (t.name().equalsIgnoreCase(name == null ? "" : name.trim())) return t;
        return BUG;
    }

    /** The type a note starts with: AUDIO for a note about a sound, BUG otherwise. */
    public static NoteType defaultFor(String subject) {
        return subject != null && subject.startsWith("sound:") ? AUDIO : BUG;
    }
}
