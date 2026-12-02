package com.g12k.papai;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.g12k.papai.notes.NoteEntry;
import com.g12k.papai.notes.NoteFilename;
import com.g12k.papai.notes.NoteType;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * The note editor of the -dev build, always upright (portrait) so the phone can be held in one hand: the game stays paused
 * behind it. It shows the captured frame, the note type, a big text box with the keyboard open, and saves the note with its
 * picture next to the other notes. Declared only in the dev manifest. No game logic here.
 */
public final class NoteEditorActivity extends Activity {
    static final String EXTRA_FRAME = "frame", EXTRA_SCREEN = "screen", EXTRA_SUBJECT = "subject",
            EXTRA_LANG = "lang", EXTRA_VERSION = "version";

    private EditText text;
    private RadioGroup types;
    private File frameFile;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        String screen = orEmpty(getIntent().getStringExtra(EXTRA_SCREEN));
        String subject = orEmpty(getIntent().getStringExtra(EXTRA_SUBJECT));
        String path = getIntent().getStringExtra(EXTRA_FRAME);
        frameFile = path == null ? null : new File(path);
        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (12 * d);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundColor(0xFF1B2433);

        TextView title = new TextView(this);
        title.setText("NOTA: " + (subject.isEmpty() ? screen : subject));
        title.setTextColor(0xFFFFD23A);
        root.addView(title);

        if (frameFile != null && frameFile.exists()) {
            ImageView shot = new ImageView(this);
            Bitmap b = BitmapFactory.decodeFile(frameFile.getAbsolutePath());
            if (b != null) shot.setImageBitmap(b);
            shot.setAdjustViewBounds(true);
            shot.setScaleType(ImageView.ScaleType.FIT_CENTER);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (int) (150 * d));
            lp.topMargin = pad / 2;
            root.addView(shot, lp);
        }

        types = new RadioGroup(this);
        types.setOrientation(RadioGroup.HORIZONTAL);
        NoteType first = NoteType.defaultFor(subject);
        for (NoteType t : NoteType.values()) {
            RadioButton r = new RadioButton(this);
            r.setText(t.name());
            r.setTextColor(0xFFFFFFFF);
            r.setId(100 + t.ordinal());
            types.addView(r);
            if (t == first) r.setChecked(true);
        }
        root.addView(types);

        text = new EditText(this);
        text.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        text.setHint("Escreva o bug ou a ideia");
        text.setHintTextColor(0xFF8895AA);
        text.setTextColor(0xFFFFFFFF);
        text.setGravity(Gravity.TOP);
        text.setMinLines(5);
        root.addView(text, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        Button cancel = new Button(this);
        cancel.setText("CANCELAR");
        cancel.setOnClickListener(v -> finishAndClean());
        Button save = new Button(this);
        save.setText("SALVAR");
        save.setOnClickListener(v -> save(screen, subject));
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        buttons.addView(cancel, half);
        buttons.addView(save, half);
        root.addView(buttons);

        setContentView(root);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        text.requestFocus();
    }

    private void save(String screen, String subject) {
        try {
            File base = getExternalFilesDir(null);
            if (base == null) base = getFilesDir();
            NoteFiles files = new NoteFiles(new File(base, "notes"), System::currentTimeMillis);
            NoteType type = NoteType.values()[types.getCheckedRadioButtonId() - 100];
            NoteEntry e = new NoteEntry("", type, text.getText().toString(), screen, subject,
                    orEmpty(getIntent().getStringExtra(EXTRA_LANG)), orEmpty(getIntent().getStringExtra(EXTRA_VERSION)),
                    NoteFilename.iso(System.currentTimeMillis()));
            String id = files.save(e);
            if (frameFile != null && frameFile.exists()) copy(frameFile, files.pngOf(id));
            Toast.makeText(this, "NOTA SALVA: " + id, Toast.LENGTH_SHORT).show();
            finishAndClean();
        } catch (IOException | RuntimeException ex) {
            Toast.makeText(this, "ERRO AO SALVAR A NOTA", Toast.LENGTH_LONG).show();
        }
    }

    private static void copy(File from, File to) throws IOException {
        try (InputStream in = new FileInputStream(from); OutputStream out = new FileOutputStream(to)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
    }

    private void finishAndClean() {
        if (frameFile != null) frameFile.delete();
        finish();
    }

    private static String orEmpty(String s) {
        return s == null ? "" : s;
    }
}
