package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * Good night: the same bedroom at night, moon and stars in the window. Drag the pajamas to the boy (he puts them on and
 * climbs into bed), drag the teddy to the bed, tuck him in by dragging the blanket up, the companion reads a tiny story of 3
 * pictures (one tap turns each page), then tap the lamp: a starry night light, "ZZZ" and "BOA NOITE!".
 * Words shown in three languages: SOL, LUA, ESTRELA (in the story) and BOA NOITE.
 * Rules only, no Android classes: the drawing lives in SleepBonusView.
 */
final class SleepBonus extends Bonus {
    static final int ST_PAJAMAS = 0, ST_TEDDY = 1, ST_BLANKET = 2, ST_STORY = 3, ST_LAMP = 4, ST_END = 5;
    static final int GRAB_NONE = 0, GRAB_PAJAMAS = 1, GRAB_TEDDY = 2, GRAB_BLANKET = 3;
    static final float T_DRESS = 0.9f, T_CLIMB = 1.2f;       // the pajamas go on, then he jumps into bed
    static final float T_COMPANION = 1.0f;                   // the companion walks in
    static final float T_END = 4.2f;                         // seconds from the lamp to the end
    static final float WORD_TIME = 2.8f;
    static final float HIT = 18, SNAP = 26;
    static final float UP_PULL = 30, LEFT_PULL = 46;         // finger travel that tucks the blanket
    static final float STEP = 0.5f;                          // a tap or help() pulls the blanket this much
    static final float FLOOR_Y = 168;
    static final int PAGES = 3;

    static final String[][] PAGE_WORDS = {
            {"SOL", "SUN", "SOL"},
            {"LUA", "MOON", "LUNA"},
            {"ESTRELA", "STAR", "ESTRELLA"}};
    static final String[] W_NIGHT = {"BOA NOITE!", "GOOD NIGHT", "BUENAS NOCHES"};

    final float cx, gx, bedL, bedR;
    final int pajama, blanketColor;
    final float pajStartX, pajStartY, teddyStartX, teddyStartY;
    float pajX, pajY, pajShake, teddyX, teddyY, teddyShake, grabX, grabY;
    boolean dressed, teddySnapped, tucked, lampOff;
    float dressT, cover, companionT, pageT, lampT, wordT, sparkT;
    int page;                                        // 0..2 the picture on show, 3 when the story is over
    int grab = GRAB_NONE;
    String[] words = {"", "", ""};
    final List<String> seen = new ArrayList<>();
    private float offX, offY, downX, downY, moved;
    private boolean ended;

    SleepBonus(Game game, long seed) {
        super(game, seed);
        cx = viewW / 2f;
        gx = cx - 120;
        bedL = gx + 8;
        bedR = bedL + 140;
        pajama = rnd.nextInt(3);
        blanketColor = rnd.nextInt(3);
        pajStartX = gx + 128 + rnd.nextFloat() * 12;
        pajStartY = 152 + rnd.nextFloat() * 6;
        teddyStartX = gx + 72 + rnd.nextFloat() * 14;
        teddyStartY = 154 + rnd.nextFloat() * 6;
        pajX = pajStartX;
        pajY = pajStartY;
        teddyX = teddyStartX;
        teddyY = teddyStartY;
    }

    @Override
    String title() {
        return Lines.get("bonus.sleep.title");
    }

    float boyX() {
        return gx + 206;
    }

    float lampX() {
        return gx + 169;
    }

    float lampY() {
        return 98;
    }

    float teddyTargetX() {
        return bedL + 112;
    }

    float teddyTargetY() {
        return 97;
    }

    int stage() {
        if (!dressed) return ST_PAJAMAS;
        if (!teddySnapped) return ST_TEDDY;
        if (!tucked) return ST_BLANKET;
        if (page < PAGES) return ST_STORY;
        if (!lampOff) return ST_LAMP;
        return ST_END;
    }

    /** True once he is in bed: the child can play with the bed. */
    boolean inBed() {
        return dressed && dressT >= T_DRESS + T_CLIMB;
    }

    /** True when the companion is in place and the book is open. */
    boolean storyOpen() {
        return tucked && companionT >= 1 && page < PAGES;
    }

    /** True while something plays that the child must wait for. */
    boolean busy() {
        switch (stage()) {
            case ST_TEDDY:
            case ST_BLANKET:
                return !inBed();
            case ST_STORY:
                return !storyOpen();
            case ST_END:
                return true;
            default:
                return false;
        }
    }

    /** Where the hint hand points, or null when the child has to wait. */
    float[] hintTarget() {
        if (busy()) return null;
        switch (stage()) {
            case ST_PAJAMAS:
                return new float[]{pajX, pajY - 4};
            case ST_TEDDY:
                return new float[]{teddyX, teddyY - 4};
            case ST_BLANKET:
                return new float[]{bedL + 108, 104};
            case ST_STORY:
                return new float[]{gx + 168, 70};
            default:
                return new float[]{lampX(), lampY() - 4};
        }
    }

    @Override
    float progress() {
        if (ended) return 1f;
        float p = (dressed ? 0.15f : 0) + (inBed() ? 0.05f : 0) + (teddySnapped ? 0.15f : 0) + 0.2f * cover
                + 0.2f * Math.min(page, PAGES) / PAGES + (lampOff ? 0.15f : 0) + 0.1f * clamp(lampT / T_END, 0, 1);
        return Math.min(0.99f, p); // 1 only when the night light has had its moment, so float rounding cannot finish it early
    }

    boolean onBed(float x, float y) {
        return x >= bedL - 4 && x <= bedR + 4 && y >= 66 && y <= 130;
    }

    boolean onBoy(float x, float y) {
        return Math.abs(x - boyX()) <= 36 && y >= 60 && y <= 176;
    }

    boolean onLamp(float x, float y) {
        return Math.abs(x - lampX()) <= 26 && Math.abs(y - lampY()) <= 30;
    }

    @Override
    void onDown(float x, float y) {
        grab = GRAB_NONE;
        grabX = x;
        grabY = y;
        switch (stage()) {
            case ST_PAJAMAS:
                if (Math.abs(x - pajX) <= HIT + 4 && Math.abs(y - pajY) <= HIT) {
                    grab(GRAB_PAJAMAS, pajX - x, pajY - y);
                }
                break;
            case ST_TEDDY:
                if (inBed() && Math.abs(x - teddyX) <= HIT && Math.abs(y - teddyY) <= HIT + 4) {
                    grab(GRAB_TEDDY, teddyX - x, teddyY - y);
                }
                break;
            case ST_BLANKET:
                if (inBed() && onBed(x, y)) {
                    grab = GRAB_BLANKET;
                    downX = x;
                    downY = y;
                    moved = 0;
                    sound(Game.S_BUTTON);
                }
                break;
            case ST_STORY:
                if (storyOpen() && y >= Bonus.TOP) {
                    turnPage();
                    progressed();
                }
                break;
            case ST_LAMP:
                if (onLamp(x, y)) {
                    switchOff();
                    progressed();
                }
                break;
            default:
                break;
        }
    }

    private void grab(int what, float ox, float oy) {
        grab = what;
        offX = ox;
        offY = oy;
        sound(Game.S_BUTTON);
    }

    @Override
    void onMove(float x, float y) {
        grabX = x;
        grabY = y;
        if (grab == GRAB_PAJAMAS) {
            pajX = clamp(x + offX, 4, viewW - 4);
            pajY = clamp(y + offY, Bonus.TOP + 4, Game.H - 4);
            if (Math.hypot(pajX - boyX(), pajY - 126) <= SNAP + 8) {
                putOn();
                progressed();
            }
        } else if (grab == GRAB_TEDDY) {
            teddyX = clamp(x + offX, 4, viewW - 4);
            teddyY = clamp(y + offY, Bonus.TOP + 4, Game.H - 4);
            if (Math.hypot(teddyX - teddyTargetX(), teddyY - teddyTargetY()) <= SNAP) {
                snapTeddy();
                progressed();
            }
        } else if (grab == GRAB_BLANKET) {
            moved = Math.max(moved, (float) Math.hypot(x - downX, y - downY));
            float v = Math.max((downY - y) / UP_PULL, (downX - x) / LEFT_PULL);
            if (pullTo(v)) progressed();
        }
    }

    @Override
    void onUp(float x, float y) {
        if (grab == GRAB_PAJAMAS && !dressed) {
            // a small child lets go anywhere near the boy: that counts
            if (onBoy(x, y) || onBoy(pajX, pajY)) {
                putOn();
                progressed();
            } else {
                pajX = pajStartX;
                pajY = pajStartY;
                pajShake = 0.4f;
                sound(Game.S_BOING);
            }
        } else if (grab == GRAB_TEDDY && !teddySnapped) {
            if (onBed(teddyX, teddyY)) {
                snapTeddy();
                progressed();
            } else {
                teddyShake = 0.4f;
                sound(Game.S_BOING);
            }
        } else if (grab == GRAB_BLANKET && !tucked && moved < 5) {
            // a tap on the bed tucks him a little
            pullTo(cover + STEP);
            progressed();
        }
        grab = GRAB_NONE;
    }

    /** One step, only when autoHelp is on (the tests): in the game the child must do it, the screen only shows the hint. */
    @Override
    void help() {
        if (!autoHelp || busy()) return;
        switch (stage()) {
            case ST_PAJAMAS:
                putOn();
                break;
            case ST_TEDDY:
                snapTeddy();
                break;
            case ST_BLANKET:
                pullTo(cover + STEP);
                break;
            case ST_STORY:
                turnPage();
                break;
            case ST_LAMP:
                switchOff();
                break;
            default:
                break;
        }
    }

    @Override
    void tick(float dt) {
        pajShake = Math.max(0, pajShake - dt);
        teddyShake = Math.max(0, teddyShake - dt);
        sparkT = Math.max(0, sparkT - dt);
        wordT = Math.max(0, wordT - dt);
        pageT = Math.max(0, pageT - dt);
        if (dressed) {
            float before = dressT;
            dressT += dt;
            if (before < T_DRESS && dressT >= T_DRESS) sound(Game.S_JUMP);
            if (before < T_DRESS + T_CLIMB && dressT >= T_DRESS + T_CLIMB) {
                sound(Game.S_BUMP);
                sparkT = 0.5f;
            }
        }
        if (tucked && companionT < 1) {
            companionT = Math.min(1, companionT + dt / T_COMPANION);
            if (companionT >= 1) showPage();
        }
        if (lampOff) {
            lampT += dt;
            if (lampT >= T_END) ended = true;
        }
    }

    private void putOn() {
        if (dressed) return;
        dressed = true;
        dressT = 0;
        grab = GRAB_NONE;
        sparkT = 0.7f;
        sound(Game.S_UNLOCK);
    }

    private void snapTeddy() {
        if (teddySnapped) return;
        teddySnapped = true;
        teddyX = teddyTargetX();
        teddyY = teddyTargetY();
        grab = GRAB_NONE;
        sparkT = 0.6f;
        sound(Game.S_COIN);
    }

    /** Pulls the blanket up to v (never down). Returns true if it moved. */
    private boolean pullTo(float v) {
        v = Math.min(1, v);
        if (v <= cover) return false;
        boolean whoosh = (int) (v * 5) > (int) (cover * 5);
        cover = v;
        if (whoosh) sound(Game.S_WHOOSH);
        if (cover >= 1) {
            cover = 1;
            tucked = true;
            grab = GRAB_NONE;
            sparkT = 0.6f;
            sound(Game.S_COIN);
        }
        return true;
    }

    /** One tap: the next picture. The last tap closes the book. */
    private void turnPage() {
        if (page >= PAGES) return;
        page++;
        pageT = 0.35f;
        sound(Game.S_TWEET);
        showPage();
    }

    private void showPage() {
        if (page >= PAGES) return;
        String[] w = PAGE_WORDS[page];
        words = w;
        wordT = WORD_TIME;
        seen.add(w[0]);
        say("en", w[1]);
        say("es", w[2]);
        say("pt", w[0]);
    }

    private void switchOff() {
        if (lampOff) return;
        lampOff = true;
        lampT = 0;
        sound(Game.S_BUTTON);
        sound(Game.S_UNLOCK);
        words = W_NIGHT;
        wordT = WORD_TIME;
        seen.add(W_NIGHT[0]);
        say("en", W_NIGHT[1]);
        say("es", W_NIGHT[2]);
        say("pt", W_NIGHT[0]);
    }

    static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
