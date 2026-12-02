package com.g12k.papai;

import com.g12k.papai.notes.NoteEntry;
import com.g12k.papai.notes.NoteFilename;
import com.g12k.papai.notes.NoteFormat;
import com.g12k.papai.notes.NoteStore;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongSupplier;

/** The notes as files in one folder: notes/<base>.txt and notes/<base>.png. Plain java.io, so a JVM test can use a temp folder. */
final class NoteFiles implements NoteStore {
    private final File dir;
    private final LongSupplier clock;

    NoteFiles(File dir, LongSupplier clock) {
        this.dir = dir;
        this.clock = clock;
    }

    File dir() {
        return dir;
    }

    File pngOf(String id) {
        return new File(dir, NoteFilename.image(id));
    }

    @Override
    public String save(NoteEntry note) {
        dir.mkdirs();
        String base = note.id.isEmpty() ? NoteFilename.base(clock.getAsLong()) : note.id;
        String id = NoteFilename.unique(base, b -> new File(dir, NoteFilename.text(b)).exists());
        try (FileOutputStream out = new FileOutputStream(new File(dir, NoteFilename.text(id)))) {
            out.write(NoteFormat.serialize(note.withId(id)).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("cannot save the note", e);
        }
        return id;
    }

    @Override
    public List<NoteEntry> list() {
        List<NoteEntry> out = new ArrayList<>();
        File[] files = dir.listFiles();
        if (files == null) return out;
        for (File f : files) {
            if (!NoteFilename.isNote(f.getName())) continue;
            NoteEntry e = get(NoteFilename.baseOf(f.getName()));
            if (e != null) out.add(e);
        }
        out.sort((a, b) -> b.id.compareTo(a.id));
        return out;
    }

    @Override
    public NoteEntry get(String id) {
        File f = new File(dir, NoteFilename.text(id));
        if (!f.isFile()) return null;
        try (FileInputStream in = new FileInputStream(f)) {
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] b = new byte[4096];
            int r;
            while ((r = in.read(b)) > 0) buf.write(b, 0, r);
            return NoteFormat.parse(id, new String(buf.toByteArray(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            return null;
        }
    }

    @Override
    public boolean delete(String id) {
        boolean had = new File(dir, NoteFilename.text(id)).delete();
        pngOf(id).delete();
        return had;
    }
}
