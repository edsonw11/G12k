package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * The validation menu of the -dev build: every bonus screen with how often it shows, each phase with its map nodes in
 * order (JOGAR: its map with no flag, MAPA: its map with the flags), and every special stage. Tapping an item plays it and
 * comes back here (the maps go on from there like in the game). No Android classes.
 */
final class DevMenu {
    static final String[] TABS = {"BÔNUS", "FASE 1", "FASE 2", "FASE 3", "FASE 4", "FASE 5", "TELAS"};
    static final int INFO = 0, BONUS = 1, STAGE = 2, CHAPTER = 3, DRIVE = 4, SKATE = 5, MAP = 6, SECRET = 7;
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

    int page;

    float[] tabRect(int i, int viewW) {
        float w = (viewW - 36f) / TABS.length;
        return new float[]{4 + i * w, 12, w - 2, 14};
    }

    /** Items in two columns under the tabs. */
    float[] itemRect(int i, int viewW, int count) {
        int rows = (count + 1) / 2;
        int col = i / rows, row = i % rows;
        float w = (viewW - 12) / 2f;
        float step = Math.min(ROW, (Game.H - TOP - 2f) / rows); // a long page shrinks its rows so the last one stays on the screen
        return new float[]{4 + col * (w + 4), TOP + row * step, w, step - 2};
    }

    List<Item> items(Game g) {
        List<Item> out = new ArrayList<>();
        if (page == 0) {
            out.add(new Item(INFO, 0, "O DIA: ACORDAR, DORMIR E AS REFEIÇÕES"));
            out.add(new Item(BONUS, Bonuses.WAKE, title(g, Bonuses.WAKE)));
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
            out.add(new Item(DRIVE, Drive.FUSCA, "CORRIDA: FUSCA"));
            out.add(new Item(DRIVE, Drive.JEEP, "CORRIDA: JIPE"));
            out.add(new Item(SKATE, 0, "SKATE DO PEDRO"));
            for (int k : Stages.ALL) out.add(new Item(STAGE, k, Stages.label(k)));
        }
        return out;
    }

    private static String title(Game g, int kind) {
        Bonus b = Bonuses.create(kind, g, 1);
        return b == null ? "?" : b.title();
    }

    /** True when the tap started something. */
    boolean onDown(Game g, float x, float y) {
        for (int i = 0; i < TABS.length; i++) {
            if (Game.inside(tabRect(i, g.viewW), x, y)) {
                page = i;
                return false;
            }
        }
        List<Item> list = items(g);
        for (int i = 0; i < list.size(); i++) {
            Item it = list.get(i);
            if (it.type == INFO || !Game.inside(itemRect(i, g.viewW, list.size()), x, y)) continue;
            if (it.type == BONUS) g.devPlayBonus(it.kind);
            else if (it.type == STAGE) g.devPlayStage(it.kind);
            else if (it.type == DRIVE) g.devPlayDrive(it.kind);
            else if (it.type == SKATE) g.devPlaySkate();
            else if (it.type == MAP) g.devOpenMap(it.kind);
            else if (it.type == SECRET) g.devOpenSecretMap(it.kind);
            else g.devPlayChapter(it.kind);
            return true;
        }
        return false;
    }
}
