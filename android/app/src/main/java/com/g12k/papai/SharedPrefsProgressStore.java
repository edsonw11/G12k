package com.g12k.papai;

import android.content.SharedPreferences;

import com.g12k.papai.progress.ProgressStore;

/** The thin Android side of ProgressStore: strings kept in SharedPreferences. */
final class SharedPrefsProgressStore implements ProgressStore {
    private final SharedPreferences prefs;

    SharedPrefsProgressStore(SharedPreferences prefs) {
        this.prefs = prefs;
    }

    @Override
    public String get(String key) {
        try {
            return prefs.getString(key, null);
        } catch (ClassCastException e) {
            return null; // a key that was saved as another type reads as missing
        }
    }

    @Override
    public void put(String key, String value) {
        prefs.edit().putString(key, value).apply();
    }
}
