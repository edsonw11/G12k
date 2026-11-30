package com.g12k.papai;

import android.content.res.AssetManager;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Reads assets/lines/lines_xx.properties inside the app: the only line source that needs Android. */
final class AssetLineSource implements LineSource {
    private final AssetManager assets;

    AssetLineSource(AssetManager assets) {
        this.assets = assets;
    }

    @Override
    public String load(String lang) {
        try (InputStream in = assets.open("lines/lines_" + lang + ".properties")) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }
}
