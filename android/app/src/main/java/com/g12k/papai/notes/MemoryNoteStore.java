package com.g12k.papai.notes;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A NoteStore in memory, for tests. The id comes from the note timestamp when it has none. */
public final class MemoryNoteStore implements NoteStore {
    private final Map<String, NoteEntry> notes = new LinkedHashMap<>();
    private long clock = 1_800_000_000_000L;

    @Override
    public String save(NoteEntry note) {
        String base = note.id.isEmpty() ? NoteFilename.base(clock++) : note.id;
        String id = NoteFilename.unique(base, notes::containsKey);
        notes.put(id, note.withId(id));
        return id;
    }

    @Override
    public List<NoteEntry> list() {
        List<NoteEntry> out = new ArrayList<>(notes.values());
        out.sort((a, b) -> b.id.compareTo(a.id));
        return Collections.unmodifiableList(out);
    }

    @Override
    public NoteEntry get(String id) {
        return notes.get(id);
    }

    @Override
    public boolean delete(String id) {
        return notes.remove(id) != null;
    }
}
