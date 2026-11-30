package com.g12k.papai;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Reads lines_xx.properties from a folder: the tests and the plain JVM runs use the same files the app ships. */
final class FileLineSource implements LineSource {
    /** Where the files live in the project, seen from the project root. */
    static final String PROJECT_DIR = "android/app/src/main/assets/lines";

    private final File dir;

    FileLineSource(File dir) {
        this.dir = dir;
    }

    static FileLineSource ofProject() {
        return new FileLineSource(new File(PROJECT_DIR));
    }

    @Override
    public String load(String lang) {
        try {
            return new String(Files.readAllBytes(new File(dir, "lines_" + lang + ".properties").toPath()), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }
}
