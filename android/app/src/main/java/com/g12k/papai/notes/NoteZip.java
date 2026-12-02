package com.g12k.papai.notes;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Packs every file of the notes folder into one zip, so it goes out in a single share. No Android classes. */
public final class NoteZip {
    private NoteZip() {
    }

    /** Writes the zip; returns how many files went in. */
    public static int pack(File dir, File zip) throws IOException {
        File[] files = dir.listFiles(File::isFile);
        if (files == null) files = new File[0];
        Arrays.sort(files);
        int n = 0;
        try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(zip))) {
            byte[] buf = new byte[8192];
            for (File f : files) {
                out.putNextEntry(new ZipEntry(f.getName()));
                try (InputStream in = new FileInputStream(f)) {
                    int r;
                    while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
                }
                out.closeEntry();
                n++;
            }
        }
        return n;
    }
}
