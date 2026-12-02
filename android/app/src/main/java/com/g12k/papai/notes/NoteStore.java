package com.g12k.papai.notes;

import java.util.List;

/** Where the notes are kept. The phone keeps files (NoteFiles in the app); tests keep them in memory. No Android classes. */
public interface NoteStore {
    /** Keeps the note under a new unique id and returns that id. */
    String save(NoteEntry note);

    /** Every note, newest first. */
    List<NoteEntry> list();

    /** The note of an id, or null. */
    NoteEntry get(String id);

    /** Removes the note (and its picture); true when it existed. */
    boolean delete(String id);
}
