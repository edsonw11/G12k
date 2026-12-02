package com.g12k.papai;

import com.g12k.papai.notes.LineIndex;
import com.g12k.papai.notes.PanelRow;

/** BALÕES: every line of the speech catalog in the current language, by group; a tap says it with the voice. No Android classes. */
final class LinesPanel extends DevPanel {
    LinesPanel(LineCatalog catalog) {
        setRows(new LineIndex(catalog.keys()).rows(catalog::get));
    }

    @Override
    String title() {
        return "BALOES: TODAS AS FALAS";
    }

    @Override
    void activate(Game g, PanelRow row) {
        g.devSpeak(row.text);
    }
}
