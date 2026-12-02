package com.g12k.papai.progress;

/** A tiny key and string value store for the progress that must survive closing the app. No Android classes. */
public interface ProgressStore {
    /** The value of the key, or null when it was never written. */
    String get(String key);

    void put(String key, String value);
}
