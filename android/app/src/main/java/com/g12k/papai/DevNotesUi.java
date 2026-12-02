package com.g12k.papai;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.widget.Toast;

import com.g12k.papai.notes.NoteContext;
import com.g12k.papai.notes.NoteFilename;
import com.g12k.papai.notes.NoteZip;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/** The Android side of the notes of the -dev build: the dialog (text and type), the PNG of the frame, and the share of the zip. */
final class DevNotesUi implements GameView.NoteSink {
    private final Activity activity;
    private final NoteFiles files;
    private final Game game;
    private final String version;

    DevNotesUi(Activity activity, NoteFiles files, Game game, String version) {
        this.activity = activity;
        this.files = files;
        this.game = game;
        this.version = version;
    }

    /** Opens the upright editor (NoteEditorActivity) over the paused game, with the captured frame in the cache. */
    @Override
    public void onNote(NoteContext context, Bitmap frame) {
        new Thread(() -> {
            String path = null;
            if (frame != null) {
                File f = new File(activity.getCacheDir(), "note_frame_" + System.currentTimeMillis() + ".png");
                try (FileOutputStream out = new FileOutputStream(f)) {
                    frame.compress(Bitmap.CompressFormat.PNG, 100, out);
                    path = f.getAbsolutePath();
                } catch (IOException ignored) {
                    // the note is still written, only without a picture
                }
            }
            final String frameFile = path;
            activity.runOnUiThread(() -> activity.startActivity(new Intent(activity, NoteEditorActivity.class)
                    .putExtra(NoteEditorActivity.EXTRA_FRAME, frameFile)
                    .putExtra(NoteEditorActivity.EXTRA_SCREEN, context.screen)
                    .putExtra(NoteEditorActivity.EXTRA_SUBJECT, context.subject)
                    .putExtra(NoteEditorActivity.EXTRA_LANG, game.language.code)
                    .putExtra(NoteEditorActivity.EXTRA_VERSION, version)));
        }, "note-frame").start();
    }

    @Override
    public void onShare() {
        new Thread(() -> {
            try {
                File dir = new File(activity.getCacheDir(), NotesShareProvider.FOLDER);
                dir.mkdirs();
                File[] old = dir.listFiles();
                if (old != null) for (File f : old) f.delete();
                String name = NoteFilename.zipName(System.currentTimeMillis());
                int n = NoteZip.pack(files.dir(), new File(dir, name));
                activity.runOnUiThread(() -> {
                    if (n == 0) {
                        Toast.makeText(activity, "SEM NOTAS PARA ENVIAR", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Uri uri = NotesShareProvider.uriOf(activity, name);
                    Intent send = new Intent(Intent.ACTION_SEND).setType("application/zip").putExtra(Intent.EXTRA_STREAM, uri)
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    activity.startActivity(Intent.createChooser(send, "ENVIAR NOTAS").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
                });
            } catch (IOException | RuntimeException ex) {
                activity.runOnUiThread(() -> Toast.makeText(activity, "ERRO AO ENVIAR AS NOTAS", Toast.LENGTH_SHORT).show());
            }
        }, "note-share").start();
    }
}
