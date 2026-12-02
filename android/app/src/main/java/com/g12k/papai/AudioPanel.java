package com.g12k.papai;

import com.g12k.papai.notes.LineIndex;
import com.g12k.papai.notes.PanelRow;
import com.g12k.papai.notes.SoundNames;

import java.util.List;

/** ÁUDIO: every sound effect, then every voice line; a tap plays or says it. No Android classes. */
final class AudioPanel extends DevPanel {
    AudioPanel(LineCatalog catalog) {
        List<PanelRow> all = SoundNames.rows();
        List<PanelRow> lines = new LineIndex(catalog.keys()).rows(catalog::get);
        all.add(new PanelRow(PanelRow.Kind.HEADER, "", "FALAS DA VOZ (" + catalog.keys().size() + ")", "", -1));
        all.addAll(lines);
        setRows(all);
    }

    @Override
    String title() {
        return "AUDIO: SONS E VOZES";
    }

    @Override
    void activate(Game g, PanelRow row) {
        if (row.kind == PanelRow.Kind.SOUND) g.sounds.add(row.sound);
        else g.devSpeak(row.text);
    }
}
