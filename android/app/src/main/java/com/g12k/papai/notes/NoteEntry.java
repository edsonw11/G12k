package com.g12k.papai.notes;

/**
 * One note written on a screen of the -dev build. The id is the file base name (see NoteFilename); subject is what the
 * note is about when it is not the whole screen (a line key or a sound name), empty otherwise. No Android classes.
 */
public final class NoteEntry {
    public final String id, screen, subject, language, version, timestamp, text;
    public final NoteType type;

    public NoteEntry(String id, NoteType type, String text, String screen, String subject, String language, String version, String timestamp) {
        this.id = nz(id);
        this.type = type == null ? NoteType.BUG : type;
        this.text = nz(text);
        this.screen = nz(screen);
        this.subject = nz(subject);
        this.language = nz(language);
        this.version = nz(version);
        this.timestamp = nz(timestamp);
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    /** The same note with another id (the store picks the id). */
    public NoteEntry withId(String newId) {
        return new NoteEntry(newId, type, text, screen, subject, language, version, timestamp);
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof NoteEntry)) return false;
        NoteEntry e = (NoteEntry) o;
        return id.equals(e.id) && type == e.type && text.equals(e.text) && screen.equals(e.screen) && subject.equals(e.subject)
                && language.equals(e.language) && version.equals(e.version) && timestamp.equals(e.timestamp);
    }

    @Override
    public int hashCode() {
        return id.hashCode() * 31 + text.hashCode();
    }
}
