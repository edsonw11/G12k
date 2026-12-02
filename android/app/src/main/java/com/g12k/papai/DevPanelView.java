package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

import com.g12k.papai.notes.NoteButtonLayout;
import com.g12k.papai.notes.NoteEntry;
import com.g12k.papai.notes.PanelRow;
import com.g12k.papai.notes.SafeText;

import java.io.File;

/** Draws the list screens of the validation menu (BALOES, AUDIO, NOTAS) and the NOTA button of the -dev build, with canvas shapes and the pixel font only. */
final class DevPanelView {
    private static final int WHITE = 0xFFFFFFFF, YELLOW = 0xFFFFD23A, BG = 0xFF263248, ROW_A = 0xFF2F3E5A, ROW_B = 0xFF34466A, HEAD = 0xFFFF8A3D, SEL = 0xFF2E9B4E;

    private final PixelFont font;
    private final Paint p = new Paint();
    private final RectF rf = new RectF();
    private String shotId;
    private Bitmap shot;

    DevPanelView(PixelFont font) {
        this.font = font;
    }

    private void rect(Canvas c, float x, float y, float w, float h, int color) {
        p.setColor(color);
        rf.set(x, y, x + w, y + h);
        c.drawRoundRect(rf, 2, 2, p);
    }

    private void chip(Canvas c, float[] r, String text, int color) {
        rect(c, r[0], r[1], r[2], r[3], color);
        font.drawCentered(c, text, r[0] + r[2] / 2, r[1] + (r[3] - 7) / 2f, 1, WHITE, 0);
    }

    private String fit(String text, float width) {
        return SafeText.fit(SafeText.clean(text), width, t -> PixelFont.width(t, 1));
    }

    void draw(Canvas c, Game g) {
        DevPanel panel = g.devPanel;
        int w = g.viewW;
        c.drawColor(BG);
        chip(c, DevPanel.backRect(g.safeL), "VOLTAR", 0xFF3E4C66);
        font.draw(c, fit(panel.title(), w - 140), g.safeL + 48, 8, 1, YELLOW, 0);
        if (panel instanceof NotesPanel) {
            NotesPanel np = (NotesPanel) panel;
            if (np.viewing != null) {
                chip(c, NotesPanel.deleteRect(w, g.safeR), "APAGAR", 0xFFC0392B);
                note(c, g, np.viewing);
                return;
            }
            chip(c, NotesPanel.sendRect(w, g.safeR), "ENVIAR NOTAS", 0xFF3A7BD5);
        }
        c.save();
        c.clipRect(0, DevPanel.LIST_TOP, w, Game.H);
        for (int i = 0; i < panel.rows.size(); i++) {
            float y = DevPanel.LIST_TOP + panel.scroll.rowTop(i);
            if (y > Game.H || y + DevPanel.ROW_H < DevPanel.LIST_TOP) continue;
            PanelRow row = panel.rows.get(i);
            if (row.kind == PanelRow.Kind.HEADER) {
                rect(c, 2, y + 1, w - 4, DevPanel.ROW_H - 2, HEAD);
                font.draw(c, fit(row.label, w - 12), 6, y + 6, 1, WHITE, 0);
                continue;
            }
            rect(c, 2, y + 1, w - 4, DevPanel.ROW_H - 2, i == panel.selected ? SEL : (i % 2 == 0 ? ROW_A : ROW_B));
            font.draw(c, fit(row.label, w - 12), 6, y + 3, 1, YELLOW, 0);
            font.draw(c, fit(row.text, w - 12), 6, y + 11, 1, WHITE, 0);
        }
        c.restore();
    }

    /** One note opened to read: its fields, its text and its picture. */
    private void note(Canvas c, Game g, NoteEntry e) {
        float x = g.safeL + 6, y = 26;
        String[] lines = {"TIPO " + e.type.name(), "TELA " + e.screen, e.subject.isEmpty() ? "" : "ITEM " + e.subject,
                "IDIOMA " + e.language + " VERSAO " + e.version, e.timestamp, e.text};
        float w = g.viewW - x - 100;
        for (String line : lines) {
            if (line.isEmpty()) continue;
            String rest = SafeText.clean(line);
            while (!rest.isEmpty() && y < Game.H - 8) {
                String part = SafeText.fit(rest, w, t -> PixelFont.width(t, 1));
                font.draw(c, part, x, y, 1, WHITE, 0);
                y += 9;
                rest = rest.substring(part.length()).trim();
            }
        }
        Bitmap b = image(g, e.id);
        if (b != null) {
            float h = Math.min(Game.H - 30, 90f), bw = h * b.getWidth() / b.getHeight();
            // the saved screenshot is a runtime picture, not a sprite with a 32 bit twin: a drawable draws it
            android.graphics.drawable.BitmapDrawable d = new android.graphics.drawable.BitmapDrawable(b);
            d.setBounds(Math.round(g.viewW - g.safeR - 4 - bw), 24, g.viewW - g.safeR - 4, Math.round(24 + h));
            d.draw(c);
        }
    }

    private Bitmap image(Game g, String id) {
        if (!(g.noteStore instanceof NoteFiles)) return null;
        if (id.equals(shotId)) return shot;
        File f = ((NoteFiles) g.noteStore).pngOf(id);
        shotId = id;
        shot = f.isFile() ? BitmapFactory.decodeFile(f.getPath()) : null;
        return shot;
    }

    /** The see through NOTA button: no plate, faint at rest and brighter while pressed. */
    void noteButton(Canvas c, Game g) {
        float[] r = NoteButtonLayout.rect(g.safeL, Game.H);
        c.saveLayerAlpha(r[0] - 1, r[1] - 1, r[0] + r[2] + 1, r[1] + r[3] + 1, (int) (255 * NoteButtonLayout.alpha(g.devNotes.pressed())));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1);
        p.setColor(WHITE);
        rf.set(r[0], r[1], r[0] + r[2], r[1] + r[3]);
        c.drawRoundRect(rf, 3, 3, p);
        p.setStyle(Paint.Style.FILL);
        font.drawCentered(c, "NOTA", r[0] + r[2] / 2, r[1] + (r[3] - 7) / 2f, 1, WHITE, 0);
        c.restore();
    }
}
