package com.g12k.papai;

/**
 * The exit option: a house chip in the top corner during play and on the map, and a confirm with two big buttons
 * (CONTINUAR, SAIR). SAIR inside a node goes back to the map without a flag; SAIR on the map goes to the title.
 * The game is frozen only while the confirm is open and during a short grace after CONTINUAR. No Android classes.
 */
final class Exit {
    enum Action { NONE, CONTINUE, LEAVE }

    enum Back { OPEN, CONTINUE, EXIT_APP, TO_TITLE, IGNORE }

    static final float GRACE = 1.0f;
    static final float BUTTON_W = 84, BUTTON_H = 84, GAP = 16, BUTTON_Y = 48;

    boolean open;
    float grace;

    /** The house chip: left of the sound chip (which is 23 wide at viewW - safeR - 26), 20 x 20 virtual pixels. */
    static float[] chipRect(int viewW, int safeR) {
        return new float[]{viewW - safeR - 26 - 22, 3, 20, 20};
    }

    /** The chip shows while playing a node and on the map (not on the title, the picker, the dev menu or the end panel). */
    static boolean chipVisible(Game.Mode mode) {
        return mode == Game.Mode.PLAY || mode == Game.Mode.MAP;
    }

    static float[] continueRect(int viewW) {
        return new float[]{(viewW - 2 * BUTTON_W - GAP) / 2f, BUTTON_Y, BUTTON_W, BUTTON_H};
    }

    static float[] leaveRect(int viewW) {
        return new float[]{(viewW + GAP) / 2f, BUTTON_Y, BUTTON_W, BUTTON_H};
    }

    /** True while the game must not update. */
    boolean freezing() {
        return open || grace > 0;
    }

    void show() {
        open = true;
        grace = 0;
    }

    /** CONTINUAR: the game stays frozen for GRACE seconds so the child is not hit at once. */
    void resume() {
        if (!open) return;
        open = false;
        grace = GRACE;
    }

    void close() {
        open = false;
        grace = 0;
    }

    void tick(float dt) {
        if (grace > 0) grace = Math.max(0, grace - dt);
    }

    /** What a tap does: only the two buttons act, every other tap is swallowed while the confirm or the grace is on. */
    Action tap(float px, float py, int viewW) {
        if (!open) return Action.NONE;
        if (Game.inside(continueRect(viewW), px, py)) return Action.CONTINUE;
        if (Game.inside(leaveRect(viewW), px, py)) return Action.LEAVE;
        return Action.NONE;
    }

    /**
     * The Android back button: in a node and on the map it asks (SAIR goes from a node to the map, from the map to the title),
     * then keeps playing; on the title it leaves the app; elsewhere to the title.
     */
    Back onBack(Game.Mode mode) {
        if (chipVisible(mode)) {
            if (open) return Back.CONTINUE;
            return grace > 0 ? Back.IGNORE : Back.OPEN;
        }
        return mode == Game.Mode.TITLE ? Back.EXIT_APP : Back.TO_TITLE;
    }

    /** 3, 2, 1 while the grace runs, 0 otherwise. */
    int countdown() {
        return grace <= 0 ? 0 : Math.min(3, (int) Math.ceil(grace / (GRACE / 3f)));
    }
}
