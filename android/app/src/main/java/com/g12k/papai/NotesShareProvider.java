package com.g12k.papai;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import com.g12k.papai.notes.NoteFilename;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Hands the notes zip to the share sheet without any storage permission. Declared only in the -dev manifest
 * (android/app/src/dev/AndroidManifest.xml), so the release build has no provider at all. Read only, one folder: cache/share.
 */
public final class NotesShareProvider extends ContentProvider {
    static final String FOLDER = "share";

    static String authority(android.content.Context ctx) {
        return ctx.getPackageName() + ".notes";
    }

    static Uri uriOf(android.content.Context ctx, String zipName) {
        return new Uri.Builder().scheme("content").authority(authority(ctx)).appendPath(zipName).build();
    }

    private File fileOf(Uri uri) throws FileNotFoundException {
        String name = uri.getLastPathSegment();
        if (!NoteFilename.isSafeZipName(name)) throw new FileNotFoundException("not a notes zip");
        File f = new File(new File(getContext().getCacheDir(), FOLDER), name);
        if (!f.isFile()) throw new FileNotFoundException(name);
        return f;
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        return ParcelFileDescriptor.open(fileOf(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
        try {
            File f = fileOf(uri);
            MatrixCursor c = new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
            c.addRow(new Object[]{f.getName(), f.length()});
            return c;
        } catch (FileNotFoundException e) {
            return null;
        }
    }

    @Override
    public String getType(Uri uri) {
        return "application/zip";
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int delete(Uri uri, String selection, String[] args) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] args) {
        throw new UnsupportedOperationException();
    }
}
