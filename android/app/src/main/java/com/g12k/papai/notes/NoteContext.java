package com.g12k.papai.notes;

/** What a NOTA tap asks to note: the screen id and the subject (a line key or a sound) when the screen has a selection. */
public final class NoteContext {
    public final String screen, subject;

    public NoteContext(String screen, String subject) {
        this.screen = screen == null ? "" : screen;
        this.subject = subject == null ? "" : subject;
    }
}
