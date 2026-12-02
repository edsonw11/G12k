package com.g12k.papai;

import com.g12k.papai.notes.ListScroll;

import java.util.ArrayList;
import java.util.List;

/**
 * The validation menu of the -dev build: every bonus screen with how often it shows, each phase with its map nodes in
 * order (JOGAR: its map with no flag, MAPA: its map with the flags), and every special stage. Tapping an item plays it and
 * comes back here (the maps go on from there like in the game). No Android classes.
 */
final class DevMenu {
    static final String[] TABS = {"BÔNUS", "FASE 1", "FASE 2", "FASE 3", "FASE 4", "FASE 5", "TELAS"};
    static final int INFO = 0, BONUS = 1, STAGE = 2, CHAPTER = 3, DRIVE = 4, SKATE = 5, MAP = 6, SECRET = 7,
            MOTO = 8, DIVE_BOSS = 9, FINALE = 10, WAKE_DAY = 11, LINES = 12, AUDIO = 13, NOTES = 14;
    static final float TOP = 30, ROW = 15;

    static final class Item {
        final int type, kind;
        final String text;

        Item(int type, int kind, String text) {
            this.type = type;
            this.kind = kind;
            this.text = text;
        }
    }

    /** The dev tools: three chips at the top right of the menu, each opens a list screen. */
    static final String[] TOOLS = {"BALOES", "AUDIO", "NOTAS"};
    static final int[] TOOL_TYPES = {LINES, AUDIO, NOTES};

    static final float STEP = 17f, ITEM_H = 14f; // comfortable rows (about 5 mm): a long page scrolls instead of shrinking

    int page;
    private ListScroll scroll = new ListScroll(STEP, Game.H - TOP);

    private void setPage(int p) {
        page = p;
        scroll = new ListScroll(STEP, Game.H - TOP);
    }

    float[] toolRect(int i, int viewW) {
        float w = 40;
        return new float[]{viewW - 3 * (w + 2) - 2 + i * (w + 2), 2, w, 9};
    }

    static DevPanel panelOf(int type, Game g) {
        return type == LINES ? new LinesPanel(Lines.catalog()) : type == AUDIO ? new AudioPanel(Lines.catalog()) : new NotesPanel(g.noteStore);
    }

    float[] tabRect(int i, int viewW) {
        float w = (viewW - 36f) / TABS.length;
        return new float[]{4 + i * w, 12, w - 2, 14};
    }

    /** Items in two columns under the tabs, row by row, moved by the scroll. */
    float[] itemRect(int i, int viewW, int count) {
        scroll.setRows((count + 1) / 2);
        int row = i / 2, col = i % 2;
        float w = (viewW - 12) / 2f;
        return new float[]{4 + col * (w + 4), TOP + scroll.rowTop(row), w, ITEM_H};
    }

    List<Item> items(Game g) {
        List<Item> out = new ArrayList<>();
        if (page == 0) {
            out.add(new Item(INFO, 0, "O DIA: ACORDAR, DORMIR E AS REFEIÇÕES"));
            out.add(new Item(BONUS, Bonuses.WAKE, title(g, Bonuses.WAKE)));
            for (int d = 1; d <= Chapter.COUNT; d++) out.add(new Item(WAKE_DAY, d, "ACORDAR NO DIA " + d + ": " + new Weekday(d).name(Lines.catalog())));
            out.add(new Item(BONUS, Bonuses.SLEEP, title(g, Bonuses.SLEEP)));
            out.add(new Item(BONUS, Bonuses.LUNCH, title(g, Bonuses.LUNCH))); // the café da manhã is already under the morning
            out.add(new Item(BONUS, Bonuses.DINNER, title(g, Bonuses.DINNER)));
            out.add(new Item(INFO, 0, "MANHÃ DAS FASES 2 A 5: 1 DE " + Bonuses.ROUTINE.length));
            for (int k : Bonuses.ROUTINE) out.add(new Item(BONUS, k, title(g, k)));
            out.add(new Item(INFO, 0, "ESCOLA: 1 DE " + Bonuses.SCHOOL.length));
            for (int k : Bonuses.SCHOOL) out.add(new Item(BONUS, k, title(g, k)));
        } else if (page <= Chapter.COUNT) {
            Chapter c = Chapter.of(page);
            out.add(new Item(CHAPTER, page, "JOGAR A FASE " + page + ": " + c.name));
            out.add(new Item(MAP, page, "MAPA DA FASE " + page));
            out.add(new Item(SECRET, page, "MAPA COM PORTA SECRETA"));
            out.add(new Item(INFO, 0, "CLIMA: " + Weather.namePt(c.weather)));
            int n = 1;
            for (String step : c.plan()) out.add(new Item(INFO, 0, (n++) + ". " + step));
            out.add(new Item(STAGE, c.first, "VER: " + Stages.label(c.first)));
            out.add(new Item(STAGE, c.second, "VER: " + Stages.label(c.second)));
            if (c.boss) out.add(new Item(STAGE, Stages.BOSS, "VER: " + Stages.label(Stages.BOSS)));
        } else {
            out.add(new Item(DRIVE, Drive.TRUCK, "CORRIDA: PICAPE"));
            out.add(new Item(DRIVE, Drive.CLASSIC_CAR, "CORRIDA: CARRINHO VERDE"));
            out.add(new Item(DRIVE, Drive.JEEP, "CORRIDA: JIPE"));
            out.add(new Item(MOTO, Drive.CLASSIC_CAR, "CORRIDA: MOTO DO MENINO"));
            out.add(new Item(DIVE_BOSS, 0, "MERGULHO: CHEFE TUBARÃO"));
            String[] finale = {"ENTRADA DA ESCOLA", "FESTA", "CRÉDITOS", "JOGAR DE NOVO?"};
            for (int f = 0; f < finale.length; f++) out.add(new Item(FINALE, f, "FINAL " + (f + 1) + ": " + finale[f]));
            out.add(new Item(SKATE, 0, "SKATE DO PEDRO"));
            for (int k : Stages.ALL) out.add(new Item(STAGE, k, Stages.label(k)));
        }
        return out;
    }

    private static String title(Game g, int kind) {
        Bonus b = Bonuses.create(kind, g, 1);
        return b == null ? "?" : b.title();
    }

    /** A finger went down: the chips and tabs act now, a list touch waits for the lift (a drag scrolls). */
    boolean onDown(Game g, float x, float y) {
        for (int i = 0; i < TOOLS.length; i++) {
            if (Game.inside(toolRect(i, g.viewW), x, y)) {
                g.devOpenPanel(panelOf(TOOL_TYPES[i], g));
                return true;
            }
        }
        for (int i = 0; i < TABS.length; i++) {
            if (Game.inside(tabRect(i, g.viewW), x, y)) {
                setPage(i);
                return false;
            }
        }
        if (y >= TOP) scroll.down(y);
        return false;
    }

    void onMove(float y) {
        scroll.move(y);
    }

    /** The lift: a tap (not a drag) on an item plays it. */
    void onUp(Game g, float x, float y) {
        if (!scroll.up() || y < TOP) return;
        List<Item> list = items(g);
        for (int i = 0; i < list.size(); i++) {
            Item it = list.get(i);
            if (it.type == INFO || !Game.inside(itemRect(i, g.viewW, list.size()), x, y)) continue;
            if (it.type == BONUS) g.devPlayBonus(it.kind);
            else if (it.type == STAGE) g.devPlayStage(it.kind);
            else if (it.type == DRIVE) g.devPlayDrive(it.kind);
            else if (it.type == MOTO) g.devPlayDrive(it.kind, true);
            else if (it.type == DIVE_BOSS) g.devPlayDiveBoss();
            else if (it.type == FINALE) g.devPlayFinale(it.kind);
            else if (it.type == WAKE_DAY) g.devPlayWakeDay(it.kind);
            else if (it.type == SKATE) g.devPlaySkate();
            else if (it.type == MAP) g.devOpenMap(it.kind);
            else if (it.type == SECRET) g.devOpenSecretMap(it.kind);
            else g.devPlayChapter(it.kind);
            return;
        }
    }
}
