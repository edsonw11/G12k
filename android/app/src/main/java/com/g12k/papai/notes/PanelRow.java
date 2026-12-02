package com.g12k.papai.notes;

/** One row of a dev list screen: a section header, a speech line (subject "line:key") or a sound (subject "sound:NAME"). */
public final class PanelRow {
    public enum Kind { HEADER, LINE, SOUND }

    public final Kind kind;
    public final String subject, label, text;
    /** The sound number of a SOUND row, -1 otherwise. */
    public final int sound;

    public PanelRow(Kind kind, String subject, String label, String text, int sound) {
        this.kind = kind;
        this.subject = subject;
        this.label = label;
        this.text = text;
        this.sound = sound;
    }

    public boolean selectable() {
        return kind != Kind.HEADER;
    }
}
