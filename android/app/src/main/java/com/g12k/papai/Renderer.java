package com.g12k.papai;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;

/** Draws the game into the low resolution canvas (viewW x 180). Only drawing, no rules. */
final class Renderer {
    static final int OUTLINE = 0xFF2B1D1A, WHITE = 0xFFFFFFFF;
    // a bright arcade palette: teal sky, cloud band, pale city, bushes, striped ground
    static final int SKY = 0xFF4EC0CA, SKY_HI = 0xFF3FB0C4, CLOUD = 0xFFE9FCF4, CITY = 0xFFA6E6C4, CITY_WIN = 0xFFC9F4DD;
    private static final int BUSH = 0xFF5EE270, BUSH_DARK = 0xFF3FB84E;
    private static final int GRASS = 0xFF73BF2E, GRASS_HI = 0xFF9CE659, SAND = 0xFFDED895, SAND_DOT = 0xFFC9C27A, EDGE = 0xFF543847;
    private static final int[] HOUSE_BODY = {0xFFFFD9A0, 0xFFB8E0F0, 0xFFF4C2D7};
    private static final int[] HOUSE_ROOF = {0xFFE0504D, 0xFF4F7FC0, 0xFF8E5BB5};
    private static final int[] BUILDING = {0xFFC5705F, 0xFF8C9BAE, 0xFFD3A86C};
    private static final int[] CONFETTI = {0xFFFF5A5A, 0xFFFFD23A, 0xFF4FC3F7, 0xFF7ED957, 0xFFC27BFF};

    final Bitmap kid0, kid1, kidJump, zombie0, zombie1, dog0, dog1, raccoon0, raccoon1, monster0, monster1;
    final Bitmap sack, box, heart, star, coin, soundOn, soundOff, truckSide, jeepSide, ticket, spring0, spring1, plank;
    final Bitmap[] fruit = new Bitmap[4];
    // the companions: [who][0, 1 = running frames, 2 = jump]
    final Bitmap[][] comp = new Bitmap[Game.COMPANIONS][3];
    private final Bitmap kidTank0, kidTank1, pedroTank0, pedroTank1, classicCarSide, trike, trash0, trash1;
    private final Bitmap[] cats = new Bitmap[2];
    private final Bitmap[][] zombies = new Bitmap[4][2];
    final PixelFont font;
    private Pix pix;
    private final BonusViews bonusViews = new BonusViews();
    private final PrankView prankView = new PrankView();
    private final SkateView skateView;
    private final WeatherView weatherView = new WeatherView();
    private DevPanelView devPanelView;
    private Game cur; // the game being drawn this frame
    private final StageViews stageViews = new StageViews();
    private final MapView mapView = new MapView();
    private final RunExtrasView runExtras = new RunExtrasView();
    private final ClearCardView clearView = new ClearCardView();
    final Paint p = new Paint();
    final Paint bmp = new Paint();
    private final Paint faded = new Paint();
    final Path path = new Path();
    final RectF rf = new RectF();
    final Rect dst = new Rect();
    private final DriveRenderer driveRenderer;

    Renderer(Resources res) {
        kid0 = load(res, R.drawable.kid_0);
        kid1 = load(res, R.drawable.kid_1);
        kidJump = load(res, R.drawable.kid_jump);
        zombie0 = load(res, R.drawable.zombie_0);
        zombie1 = load(res, R.drawable.zombie_1);
        dog0 = load(res, R.drawable.dog_0);
        dog1 = load(res, R.drawable.dog_1);
        raccoon0 = load(res, R.drawable.raccoon_0);
        raccoon1 = load(res, R.drawable.raccoon_1);
        monster0 = load(res, R.drawable.monster_0);
        monster1 = load(res, R.drawable.monster_1);
        sack = load(res, R.drawable.sack);
        box = load(res, R.drawable.box);
        heart = load(res, R.drawable.heart);
        star = load(res, R.drawable.star);
        coin = load(res, R.drawable.coin);
        soundOn = load(res, R.drawable.sound_on);
        soundOff = load(res, R.drawable.sound_off);
        truckSide = load(res, R.drawable.truck_side);
        jeepSide = load(res, R.drawable.jeep_side);
        ticket = load(res, R.drawable.ticket);
        spring0 = load(res, R.drawable.spring_0);
        spring1 = load(res, R.drawable.spring_1);
        plank = load(res, R.drawable.plank);
        fruit[0] = load(res, R.drawable.fruit_0);
        fruit[1] = load(res, R.drawable.fruit_1);
        fruit[2] = load(res, R.drawable.fruit_2);
        fruit[3] = load(res, R.drawable.fruit_3);
        font = new PixelFont(load(res, R.drawable.font), smoothFont(res), bigFont(res));
        int[][] ids = {
            {R.drawable.papai_0, R.drawable.papai_1, R.drawable.papai_jump},
            {R.drawable.mamae_0, R.drawable.mamae_1, R.drawable.mamae_jump},
            {R.drawable.vovo_a_0, R.drawable.vovo_a_1, R.drawable.vovo_a_jump},
            {R.drawable.vovo_b_0, R.drawable.vovo_b_1, R.drawable.vovo_b_jump},
            {R.drawable.vovo_0, R.drawable.vovo_1, R.drawable.vovo_jump},
            {R.drawable.tia_0, R.drawable.tia_1, R.drawable.tia_jump},
            {R.drawable.pedro_0, R.drawable.pedro_1, R.drawable.pedro_jump},
            {R.drawable.bia_0, R.drawable.bia_1, R.drawable.bia_jump},
            {R.drawable.pedro_0, R.drawable.pedro_1, R.drawable.pedro_jump}, // the trio: Pedro in front, Beatriz behind the boy
        };
        for (int i = 0; i < ids.length; i++) for (int k = 0; k < 3; k++) comp[i][k] = load(res, ids[i][k]);
        kidTank0 = load(res, R.drawable.kid_tank_0);
        kidTank1 = load(res, R.drawable.kid_tank_1);
        pedroTank0 = load(res, R.drawable.pedro_tank_0);
        pedroTank1 = load(res, R.drawable.pedro_tank_1);
        classicCarSide = load(res, R.drawable.classic_car_side);
        trike = load(res, R.drawable.trike);
        trash0 = load(res, R.drawable.trash_0);
        trash1 = load(res, R.drawable.trash_1);
        cats[0] = load(res, R.drawable.cat_0);
        cats[1] = load(res, R.drawable.cat_1);
        zombies[0][0] = zombie0;
        zombies[0][1] = zombie1;
        zombies[1][0] = load(res, R.drawable.zombie_cone_0);
        zombies[1][1] = load(res, R.drawable.zombie_cone_1);
        zombies[2][0] = load(res, R.drawable.zombie_cool_0);
        zombies[2][1] = load(res, R.drawable.zombie_cool_1);
        zombies[3][0] = load(res, R.drawable.zombie_skate);
        zombies[3][1] = zombies[3][0];
        p.setAntiAlias(false);
        bmp.setFilterBitmap(false);
        faded.setFilterBitmap(false);
        faded.setAlpha(120);
        driveRenderer = new DriveRenderer(res, this);
        skateView = new SkateView(res);
        pix = new Pix(font, kid0, kid1, kidJump, coin, star, heart, dog0, dog1, cats[0], cats[1], fruit, comp);
        pix.truckSide = truckSide;
        pix.classicCarSide = classicCarSide;
    }

    // ------------------------------------------------------------------ bonus screens

    private static final int[] BONUS_SKY = {0xFFFFE9B8, 0xFFCFEFFF, 0xFFE4D8FF, 0xFFD8F5D0};

    /** Background, title, progress bar, the bonus itself, and the celebration when it is done. */
    private void bonusScreen(Canvas c, Game g, Bonus b) {
        int w = g.viewW;
        int bg = BONUS_SKY[g.bonuses.history.size() % BONUS_SKY.length];
        p.setColor(bg);
        c.drawRect(0, 0, w, Game.H, p);
        // soft polka dots so it looks like a play mat
        p.setColor(0x22FFFFFF);
        for (int y = 30; y < Game.H; y += 24) for (int x = (y / 24) % 2 * 12; x < w; x += 24) c.drawCircle(x, y, 4, p);
        BonusView v = bonusViews.of(b);
        if (v != null) v.draw(c, pix, b);
        // title and progress bar
        p.setColor(0xCC27304A);
        c.drawRect(0, 0, w, Bonus.TOP, p);
        pix.text(c, b.title(), w / 2f, 3, 1, Pix.WHITE);
        float bw = Math.min(160, w - 40), bx = (w - bw) / 2f;
        pix.box(c, bx, 14, bw, 5, 0xFF4A4A60);
        pix.rect(c, bx, 14, bw * Math.max(0, Math.min(1, b.progress())), 5, 0xFF7CDB5A);
        if (b.done()) {
            float t = Math.min(1f, b.doneTime / 0.4f);
            int scale = PixelFont.width("MUITO BEM!", 3) <= w - 10 ? 3 : 2;
            pix.text(c, "MUITO BEM!", w / 2f, 70 - (1 - t) * 30, scale, 0xFFFFE04A);
            pix.sparkle(c, w / 2f - 70, 80, b.doneTime % 1f);
            pix.sparkle(c, w / 2f + 70, 80, (b.doneTime + 0.5f) % 1f);
            int power = b.reward();
            if (power != Game.POWER_NONE) pix.text(c, power == Game.POWER_MAGNET ? "PODER: ÍMÃ!" : "PODER: ESCUDO!", w / 2f, 110, 2, Pix.WHITE);
        }
    }

    /** The 4x rounded letters of the 32 bit look, loaded at their real size. */
    private static Bitmap smoothFont(Resources res) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        return BitmapFactory.decodeResource(res, R.drawable.font_x4, o);
    }

    /** The 8x smooth outline letters for big 32 bit text, loaded at their real size. */
    private static Bitmap bigFont(Resources res) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        return BitmapFactory.decodeResource(res, R.drawable.font_x8, o);
    }

    static Bitmap load(Resources res, int id) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        Bitmap b = BitmapFactory.decodeResource(res, id, o);
        int hd = res.getIdentifier(res.getResourceEntryName(id) + "_hd", "drawable", res.getResourcePackageName(id));
        if (hd != 0) HdCanvas.TWINS.put(b, BitmapFactory.decodeResource(res, hd, o)); // the 32 bit look
        int hd4 = res.getIdentifier(res.getResourceEntryName(id) + "_hd4", "drawable", res.getResourcePackageName(id));
        if (hd4 != 0) HdCanvas.TWINS4.put(b, BitmapFactory.decodeResource(res, hd4, o)); // the same, for sprites blown up more than 2x
        return b;
    }

    // ------------------------------------------------------------------ frame

    void draw(Canvas c, Game g) {
        int w = g.viewW;
        cur = g;
        c.save();
        if (g.shake > 0) c.translate(g.rnd.nextInt(5) - 2, g.rnd.nextInt(5) - 2);
        if (g.mode == Game.Mode.PLAY && g.phase == Game.Phase.BONUS && g.bonuses.current != null) {
            bonusScreen(c, g, g.bonuses.current);
        } else if (g.inStage()) {
            StageView v = stageViews.of(g.stage);
            if (v != null) v.draw(c, pix, g.stage);
        } else if (g.mode == Game.Mode.PLAY && g.phase == Game.Phase.DRIVE && g.drive != null) {
            driveRenderer.draw(c, g, g.drive);
        } else if (g.mode == Game.Mode.PLAY && g.phase == Game.Phase.CLEAR) {
            clearView.draw(pix, c, g);
        } else if ((g.mode == Game.Mode.MAP || g.mode == Game.Mode.END) && g.map != null) {
            mapView.draw(c, pix, g); // the chapter map (and behind the phase complete card)
        } else {
            side(c, g);
        }
        if (g.mode == Game.Mode.PLAY && !g.inStage() && g.phase != Game.Phase.BONUS && g.phase != Game.Phase.DRIVE && g.phase != Game.Phase.CLEAR && g.weather.kind != Weather.DAY) {
            weatherView.overlay(c, pix, g.weather, w, Game.H, g.time);
        }
        c.restore();
        if (g.mode == Game.Mode.DEV) devMenu(c, g);
        else if (g.mode == Game.Mode.TITLE) title(c, g);
        else if (g.mode == Game.Mode.PICK) picker(c, g);
        else if (g.mode == Game.Mode.PLAY && g.phase != Game.Phase.ENDING && g.phase != Game.Phase.BONUS && g.phase != Game.Phase.STAGE && g.phase != Game.Phase.CLEAR) hud(c, g);
        if (g.mode == Game.Mode.PLAY && g.phase != Game.Phase.CLEAR) speech(c, g);
        if (g.mode == Game.Mode.PLAY && g.phase == Game.Phase.RUN) skateView.hud(pix, c, g); // ALVOS counter and the cheering banner
        if (g.mode == Game.Mode.PLAY && g.phase == Game.Phase.RUN && (g.cross == Game.Cross.WAIT || g.cross == Game.Cross.PRESSED
                || (g.cross == Game.Cross.GREEN && g.crossTime < 1.2f))) {
            bigSignal(c, w / 2f, 52, g.lightIsGreen(), true, g.cross == Game.Cross.WAIT && g.crossTime > 0.3f, g.time);
        }
        if (g.mode == Game.Mode.END) endPanel(c, g);
        if (g.flash > 0) {
            p.setColor(((int) (Math.min(1f, g.flash / 0.5f) * 255) << 24) | 0xFFFFFF);
            c.drawRect(0, 0, w, Game.H, p);
        }
        if (g.transition.active()) passage(c, g);
        sprite(c, g.muted ? soundOff : soundOn, g.muteRect()[0] + 5, g.muteRect()[1] + 5);
        ExitView.draw(c, pix, g);
        if (g.dev) { // the dev build only: the NOTA button over every screen
            if (devPanelView == null) devPanelView = new DevPanelView(font);
            devPanelView.noteButton(c, g);
        }
    }

    private final android.graphics.Path iris = new android.graphics.Path();

    /** The passage between screens: a circle closes on the middle of the screen, the caption bounces in, it opens again. */
    private void passage(Canvas c, Game g) {
        int w = g.viewW;
        float k = g.transition.cover();
        float cx = w / 2f, cy = 100;
        float r = (1 - k) * (float) Math.hypot(w, Game.H);
        iris.reset();
        iris.setFillType(android.graphics.Path.FillType.EVEN_ODD);
        iris.addRect(-2, -2, w + 2, Game.H + 2, android.graphics.Path.Direction.CW);
        if (r > 0.5f) iris.addCircle(cx, cy, r, android.graphics.Path.Direction.CW);
        p.setColor(0xFF1E1B3A);
        c.drawPath(iris, p);
        if (r > 0.5f) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3);
            p.setColor(0xFFFFD23A);
            c.drawCircle(cx, cy, r, p);
            p.setStyle(Paint.Style.FILL);
        }
        if (!g.transition.showCaption()) return;
        float t = g.transition.time() - Transition.CLOSE * 0.6f;
        float drop = Math.max(0, 1 - t / 0.35f);
        float bounce = (float) Math.abs(Math.sin(t * 6)) * (t < 0.6f ? 4 : 1);
        float y = 70 - drop * 60 - bounce;
        for (int i = 0; i < 9; i++) { // little stars around the caption
            float a = i * 0.7f + g.time * 1.5f;
            sprite(c, star, w / 2f + (float) Math.cos(a) * (60 + i * 6) - 4, 78 + (float) Math.sin(a) * 34 - 4);
        }
        String text = g.transition.caption;
        int scale = PixelFont.width(text, 2) <= w - 16 ? 2 : 1;
        font.drawCentered(c, text, w / 2f, y, scale, 0xFFFFD23A, OUTLINE);
    }

    /** Night, sunset, rain, snow skies; false on a sunny day (the normal sky is drawn then). */
    boolean weatherSky(Canvas c, Game g, int w, int skyH) {
        if (g.mode != Game.Mode.PLAY || g.weather == null || g.weather.kind == Weather.DAY) return false;
        weatherView.sky(c, pix, g.weather, w, skyH);
        return true;
    }

    private void side(Canvas c, Game g) {
        float cam = Math.round(g.camX());
        backdrop(c, g.viewW, cam);
        for (Decor d : g.decor) decor(c, g, d, d.x - cam);
        road(c, cam);
        ground(c, g.viewW, cam);
        trafficLight(c, g, cam);
        boolean menu = g.mode == Game.Mode.TITLE || g.mode == Game.Mode.PICK;
        if (!menu) for (Thing t : g.things) if (!t.gone) thing(c, g, t, t.x - cam);
        if (!menu) skateView.world(pix, c, g, cam); // the skate pickup and the street of the ride
        if (!menu && g.mode == Game.Mode.PLAY) runExtras.world(pix, c, g, cam); // checkpoint flags and the floating letters
        if (g.pranks.neighborTime > 0) neighbor(c, g, g.pranks.neighborX - cam);
        if (g.pranks.windowTime > 0) windowShout(c, g, g.pranks.windowX - cam);
        truck(c, g, cam);
        if (g.walkingBack) { // walking back: the whole group turns around
            c.save();
            c.scale(-1, 1, g.x - cam + 2, 0);
            pair(c, g, cam);
            c.restore();
        } else {
            pair(c, g, cam);
        }
        if (g.pranks.target != null && g.mode == Game.Mode.PLAY) prankButton(c, g, g.pranks.target, g.pranks.target.x - cam);
        cars(c, g, cam);
        particles(c, g, cam);
    }

    // ------------------------------------------------------------------ scenery

    /** Weight of each place theme on screen and the order to draw them (weakest first), filled by placeWeights(). */
    private float[] placeW = new float[0];
    private int[] placeOrder = new int[0];

    void backdrop(Canvas c, int w, float cam) {
        boolean places = cur != null && cur.mode == Game.Mode.PLAY && placeWeights(cur, w, cam);
        if (cur == null || !weatherSky(c, cur, w, 124)) {
            c.drawColor(SKY);
            rect(c, 0, 0, w, 14, SKY_HI);
            for (int y = 14; y < 22; y += 2) rect(c, 0, y, w, 1, SKY_HI);
        }
        if (places) placeLayer(c, cur, PlaceArt.LAYER_SKY, w, cam);
        // cloud band
        float off = cam * 0.15f;
        for (int k = (int) Math.floor(off / 26) - 1; k < off / 26 + w / 26f + 2; k++) {
            float cx = k * 26 - off;
            float r = 12 + Math.floorMod(k * 7, 9);
            p.setColor(CLOUD);
            c.drawCircle(cx, 104, r, p);
        }
        rect(c, 0, 104, w, 20, CLOUD);
        // pale city skyline
        float cOff = cam * 0.3f;
        for (int k = (int) Math.floor(cOff / 22) - 1; k < cOff / 22 + w / 22f + 2; k++) {
            float bx = k * 22 - cOff;
            int h = 18 + Math.floorMod(k * 37, 26);
            rect(c, bx, 124 - h, 20, h, CITY);
            for (int yy = 124 - h + 3; yy < 120; yy += 5) {
                rect(c, bx + 3, yy, 3, 2, CITY_WIN);
                rect(c, bx + 11, yy, 3, 2, CITY_WIN);
            }
        }
        if (places) placeLayer(c, cur, PlaceArt.LAYER_FAR, w, cam);
        if (cur != null && cur.mode == Game.Mode.PLAY) landmarks(c, cur, w, cam);
        // bushes
        float bOff = cam * 0.55f;
        for (int k = (int) Math.floor(bOff / 18) - 1; k < bOff / 18 + w / 18f + 2; k++) {
            float bx = k * 18 - bOff;
            float r = 9 + Math.floorMod(k * 5, 5);
            p.setColor(BUSH_DARK);
            c.drawCircle(bx, 133, r + 1, p);
            p.setColor(BUSH);
            c.drawCircle(bx, 133, r, p);
        }
        rect(c, 0, 133, w, 18, BUSH);
        if (places) {
            placeLayer(c, cur, PlaceArt.LAYER_GROUND, w, cam);
            placeLayer(c, cur, PlaceArt.LAYER_MID, w, cam);
        }
    }

    /** Computes how strongly each famous place shows now (PlaceTheme.weight) and sorts them weakest first. */
    private boolean placeWeights(Game g, int w, float cam) {
        int n = g.landmarks.length;
        if (placeW.length != n) {
            placeW = new float[n];
            placeOrder = new int[n];
        }
        float far = cam * Game.LANDMARK_PARALLAX;
        boolean any = false;
        for (int i = 0; i < n; i++) {
            placeW[i] = PlaceTheme.weight(g.landmarkAt[i] - far, Landmarks.width(g.landmarks[i]), w);
            any |= placeW[i] > 0.01f;
            int j = i;
            while (j > 0 && placeW[placeOrder[j - 1]] > placeW[i]) {
                placeOrder[j] = placeOrder[j - 1];
                j--;
            }
            placeOrder[j] = i;
        }
        return any;
    }

    private void placeLayer(Canvas c, Game g, int layer, int w, float cam) {
        boolean night = g.weather != null && g.weather.night();
        for (int o = 0; o < placeOrder.length; o++) {
            int i = placeOrder[o];
            PlaceArt.draw(c, pix, PlaceTheme.of(g.landmarks[i]), layer, placeW[i], w, cam, night, CITY);
        }
    }

    private void decor(Canvas c, Game g, Decor d, float sx) {
        if (sx < -170 || sx > g.viewW + 20) return;
        float gy = Game.GROUND;
        switch (d.kind) {
            case Game.D_HOME: {
                house(c, sx, 64, 48, 0xFFF6E3B4, 0xFFE0504D);
                float door = Game.HOME_DOOR_X - Math.round(g.camX());
                rect(c, door - 2, gy - 26, 16, 26, OUTLINE);
                rect(c, door - 1, gy - 25, 14, 25, 0xFF9C5B2E);
                break;
            }
            case Game.D_HOUSE: {
                int v = d.variant;
                house(c, sx, 70, 42, HOUSE_BODY[v], HOUSE_ROOF[v]);
                rect(c, sx + 28, gy - 22, 14, 22, OUTLINE);
                rect(c, sx + 29, gy - 21, 12, 21, 0xFF9C5B2E);
                for (int i = -2; i < 5; i++) rect(c, sx + 74 + i * 6, gy - 9, 3, 9, WHITE);
                rect(c, sx + 62, gy - 7, 40, 2, WHITE);
                break;
            }
            case Game.D_TREE: {
                int green = d.variant == 1 ? 0xFF3FA34D : 0xFF4DB85A;
                rect(c, sx + 9, gy - 22, 6, 22, 0xFF8A5A2B);
                p.setColor(OUTLINE);
                c.drawCircle(sx + 12, gy - 30, 15, p);
                p.setColor(green);
                c.drawCircle(sx + 12, gy - 30, 14, p);
                p.setColor(0xFF6FD07A);
                c.drawCircle(sx + 8, gy - 35, 5, p);
                break;
            }
            case Game.D_BUSH:
                oval(c, sx + 15, gy - 6, 18, 8, OUTLINE);
                oval(c, sx + 15, gy - 6, 17, 7, 0xFF4DB85A);
                break;
            case Game.D_BUILDING: {
                int h = 70 + d.variant * 12;
                rect(c, sx - 1, gy - h - 1, 62, h + 1, OUTLINE);
                rect(c, sx, gy - h, 60, h, BUILDING[d.variant]);
                for (int yy = 10; yy < h - 14; yy += 14) {
                    for (int xx = 7; xx < 54; xx += 14) rect(c, sx + xx, gy - h + yy, 8, 8, 0xFFFFF3B0);
                }
                break;
            }
            case Game.D_LAMP:
                rect(c, sx, gy - 56, 3, 56, 0xFF3B3F46);
                rect(c, sx - 3, gy - 60, 9, 5, 0xFFFFE680);
                break;
            case Game.D_SCHOOL:
                school(c, g, sx);
                break;
            default:
                break;
        }
    }

    private void house(Canvas c, float sx, int w, int h, int body, int roof) {
        float gy = Game.GROUND;
        rect(c, sx - 1, gy - h - 1, w + 2, h + 1, OUTLINE);
        rect(c, sx, gy - h, w, h, body);
        path.reset();
        path.moveTo(sx - 7, gy - h + 1);
        path.lineTo(sx + w / 2f, gy - h - 23);
        path.lineTo(sx + w + 7, gy - h + 1);
        path.close();
        p.setColor(OUTLINE);
        c.drawPath(path, p);
        path.reset();
        path.moveTo(sx - 5, gy - h);
        path.lineTo(sx + w / 2f, gy - h - 21);
        path.lineTo(sx + w + 5, gy - h);
        path.close();
        p.setColor(roof);
        c.drawPath(path, p);
        rect(c, sx + 8, gy - h + 8, 12, 10, OUTLINE);
        rect(c, sx + 9, gy - h + 9, 10, 8, 0xFFBFE8FF);
        rect(c, sx + w - 20, gy - h + 8, 12, 10, OUTLINE);
        rect(c, sx + w - 19, gy - h + 9, 10, 8, 0xFFBFE8FF);
    }

    private void school(Canvas c, Game g, float sx) {
        float gy = Game.GROUND;
        int w = 140, h = 72;
        rect(c, sx + w + 10, gy - 100, 2, 100, 0xFF6B6B6B);
        float wave = (float) Math.sin(g.time * 5) * 2;
        rect(c, sx + w + 12, gy - 100 + wave / 2, 18, 11, 0xFF2E9B4E);
        rect(c, sx + w + 17, gy - 97 + wave / 2, 8, 5, 0xFFFFD23A);
        rect(c, sx - 1, gy - h - 1, w + 2, h + 1, OUTLINE);
        rect(c, sx, gy - h, w, h, 0xFFF5B942);
        path.reset();
        path.moveTo(sx - 8, gy - h);
        path.lineTo(sx + w / 2f, gy - h - 26);
        path.lineTo(sx + w + 8, gy - h);
        path.close();
        p.setColor(0xFFD9534F);
        c.drawPath(path, p);
        p.setColor(0xFFFFD23A);
        c.drawCircle(sx + w / 2f, gy - h - 12, 4, p);
        rect(c, sx + 36, gy - h + 4, 68, 13, OUTLINE);
        rect(c, sx + 37, gy - h + 5, 66, 11, 0xFF3D7BE0);
        font.drawCentered(c, "ESCOLA", sx + w / 2f, gy - h + 7, 1, WHITE, 0);
        for (int i = 0; i < 4; i++) {
            if (i == 1 || i == 2) continue;
            float wx = sx + 10 + i * 34;
            rect(c, wx, gy - h + 24, 16, 14, OUTLINE);
            rect(c, wx + 1, gy - h + 25, 14, 12, 0xFFBFE8FF);
        }
        float door = Game.SCHOOL_DOOR_X - Math.round(g.camX()) - 4;
        rect(c, door - 1, gy - 31, 22, 31, OUTLINE);
        rect(c, door, gy - 30, 20, 30, g.endTime > 0.6f || g.mode == Game.Mode.END ? 0xFF3A2A20 : 0xFF9C5B2E);
    }

    private void road(Canvas c, float cam) {
        float l = Game.ROAD_START - cam, r = Game.ROAD_END - cam, mid = (l + r) / 2;
        path.reset();
        path.moveTo(l, Game.GROUND);
        path.lineTo(mid - 18, 96);
        path.lineTo(mid + 18, 96);
        path.lineTo(r, Game.GROUND);
        path.close();
        p.setColor(0xFF5A5F66);
        c.drawPath(path, p);
        for (int y = 100; y < 146; y += 12) rect(c, mid - 1, y, 2, 6, 0xFFFFE680);
    }

    private void ground(Canvas c, int w, float cam) {
        float gy = Game.GROUND;
        int tile = 8;
        int first = (int) Math.floor(cam / tile);
        rect(c, 0, gy, w, 1, EDGE);
        for (int k = first; k * tile - cam < w; k++) {
            float wx = k * tile, sx = wx - cam;
            boolean onRoad = wx + tile > Game.ROAD_START && wx < Game.ROAD_END;
            if (onRoad) {
                rect(c, sx, gy, tile, Game.H - gy, 0xFF5A5F66);
                if (k % 2 == 0) rect(c, sx + 1, gy + 2, 6, 6, WHITE);
                continue;
            }
            boolean park = wx >= Game.PARK_X && wx < Game.STREET_X;
            // striped band that scrolls with the ground
            rect(c, sx, gy + 1, tile, 2, GRASS_HI);
            rect(c, sx, gy + 3, tile, 6, park ? GRASS : 0xFFB9B3A6);
            path.reset();
            path.moveTo(sx, gy + 3);
            path.lineTo(sx + 4, gy + 3);
            path.lineTo(sx + 8, gy + 9);
            path.lineTo(sx + 4, gy + 9);
            path.close();
            p.setColor(park ? GRASS_HI : 0xFFD8D2C6);
            c.drawPath(path, p);
            rect(c, sx, gy + 9, tile, 1, EDGE);
            rect(c, sx, gy + 10, tile, Game.H - gy - 10, SAND);
            if (k % 3 == 0) rect(c, sx + 2, gy + 16 + Math.floorMod(k, 4) * 3, 2, 1, SAND_DOT);
        }
    }

    private void trafficLight(Canvas c, Game g, float cam) {
        float sx = Game.ROAD_START + 2 - cam, gy = Game.GROUND;
        if (sx < -20 || sx > g.viewW + 20) return;
        boolean green = g.lightIsGreen();
        rect(c, sx + 5, gy - 60, 3, 60, 0xFF3B3F46);
        rect(c, sx, gy - 82, 14, 26, OUTLINE);
        rect(c, sx + 1, gy - 81, 12, 24, 0xFF22252A);
        pedestrian(c, sx + 4, gy - 79, false, green ? 0xFF5A3030 : 0xFFFF4040, 1);
        pedestrian(c, sx + 4, gy - 67, true, green ? 0xFF50FF70 : 0xFF2F5A36, 1);
        if (g.mode == Game.Mode.PLAY && g.cross == Game.Cross.WAIT && g.crossTime > 0.3f) {
            float r = 6 + (float) Math.abs(Math.sin(g.time * 6)) * 3;
            p.setColor(0x88FFF176);
            c.drawCircle(sx + 6, gy - 30, r, p);
        }
        rect(c, sx + 2, gy - 35, 9, 10, OUTLINE);
        rect(c, sx + 3, gy - 34, 7, 8, g.cross == Game.Cross.PRESSED ? 0xFFFF9C2A : 0xFFFFD23A);
    }

    void pedestrian(Canvas c, float x, float y, boolean walking, int color, float s) {
        rect(c, x + 2 * s, y, 2 * s, 2 * s, color);
        rect(c, x + s, y + 2 * s, 4 * s, 4 * s, color);
        if (walking) {
            rect(c, x, y + 6 * s, 2 * s, 3 * s, color);
            rect(c, x + 4 * s, y + 6 * s, 2 * s, 3 * s, color);
        } else {
            rect(c, x + s, y + 6 * s, 2 * s, 3 * s, color);
            rect(c, x + 3 * s, y + 6 * s, 2 * s, 3 * s, color);
        }
    }

    // ------------------------------------------------------------------ things and characters

    private void thing(Canvas c, Game g, Thing t, float sx) {
        if (sx < -30 || sx > g.viewW + 30) return;
        boolean step = ((int) (t.t * 8)) % 2 == 0;
        float gy = Game.GROUND;
        switch (t.kind) {
            case Game.COIN:
            case Game.LOOSE: {
                if (t.kind == Game.LOOSE && t.t > 2.2f && ((int) (t.t * 12)) % 2 == 0) break;
                float spin = Math.abs((float) Math.cos(g.time * 5 + t.x * 0.05f));
                int half = Math.max(1, Math.round(4 * spin));
                float bob = t.kind == Game.COIN ? (float) Math.sin(g.time * 3 + t.x) * 1.5f : 0;
                dst.set(Math.round(sx + 4 - half), Math.round(t.y + bob), Math.round(sx + 4 + half), Math.round(t.y + bob) + 8);
                c.drawBitmap(coin, null, dst, bmp);
                break;
            }
            case Game.FRUIT:
                sprite(c, fruit[t.variant], sx, t.y + (float) Math.sin(g.time * 3 + t.x) * 1.5f);
                break;
            case Game.BOX:
                shadow(c, sx + 6, 8);
                sprite(c, box, sx, gy - 12);
                break;
            case Game.PUDDLE:
                oval(c, sx + 12, gy + 2, 13, 3, 0xFF2F7FC0);
                oval(c, sx + 12, gy + 2, 11, 2, 0xFF6EC6FF);
                rect(c, sx + 7, gy + 1, 4, 1, WHITE);
                break;
            case Game.HOLE:
                oval(c, sx + 10, gy + 3, 11, 4, OUTLINE);
                oval(c, sx + 10, gy + 4, 9, 3, 0xFF000000);
                break;
            case Game.SPRING:
                sprite(c, t.state == 1 && t.t < 0.25f ? spring1 : spring0, sx, gy - 13);
                break;
            case Game.BOOST: {
                rect(c, sx, gy - 1, t.w, 3, OUTLINE);
                int on = ((int) (g.time * 10)) % 3;
                for (int i = 0; i < 3; i++) {
                    float ax = sx + 3 + i * 8;
                    path.reset();
                    path.moveTo(ax, gy - 1);
                    path.lineTo(ax + 5, gy + 0.5f);
                    path.lineTo(ax, gy + 2);
                    path.close();
                    p.setColor(i == on ? WHITE : 0xFF29E0FF);
                    c.drawPath(path, p);
                }
                break;
            }
            case Game.DOG:
                shadow(c, sx + 9, 8);
                sprite(c, step ? dog0 : dog1, sx, gy - 12 - (step ? 1 : 0));
                break;
            case Game.MONSTER:
                if (t.state == Game.POOFED) break;
                shadow(c, sx + 7, 6);
                sprite(c, t.y > gy - t.h - 2 ? monster1 : monster0, sx, t.y);
                break;
            case Game.ZOMBIE: {
                if (t.state == Game.POOFED) break;
                shadow(c, sx + 7, 6);
                Bitmap[] z = zombies[Math.max(0, Math.min(3, t.variant))];
                Bitmap b = z[((int) (t.t * 4)) % 2];
                float dance = t.variant == 2 ? -Math.abs((float) Math.sin(t.t * 9)) * 4 : 0; // the cool one dances
                float lean = t.variant == 3 ? (float) Math.sin(t.t * 5) * 1.5f : 0;          // the skater wobbles
                sprite(c, b, sx + lean, gy - b.getHeight() + dance);
                break;
            }
            case Game.TRASH:
                if (t.state == 0) {
                    shadow(c, sx + 6, 6);
                    sprite(c, trash0, sx, gy - 16);
                } else {
                    sprite(c, trash1, sx - 2, gy - 11);
                }
                break;
            case Game.DOORBELL:
                if (!t.hit || ((int) (g.time * 6)) % 2 == 0) rect(c, sx + 9, gy - 14, 2, 2, 0xFFFFD23A);
                break;
            case Game.BALL: { // a soccer ball on the sidewalk, it flies into the window when kicked
                float bx = sx, by = gy - 8;
                if (t.state == 1) {
                    float k = Math.min(1f, t.t * 1.6f);
                    bx = sx + 40 * k;
                    by = gy - 8 - 52 * (float) Math.sin(k * Math.PI * 0.5f);
                    if (k >= 1) break;
                }
                p.setColor(OUTLINE);
                c.drawCircle(bx + 4, by + 4, 4.5f, p);
                p.setColor(WHITE);
                c.drawCircle(bx + 4, by + 4, 3.5f, p);
                rect(c, bx + 3, by + 3, 2, 2, OUTLINE);
                rect(c, bx + 1, by + 5, 1, 1, OUTLINE);
                rect(c, bx + 6, by + 2, 1, 1, OUTLINE);
                break;
            }
            case Game.HOSE: { // a green garden hose rolled up on the lawn, with the nozzle
                p.setColor(OUTLINE);
                c.drawCircle(sx + 6, gy - 4, 5.5f, p);
                p.setColor(0xFF3FAE4A);
                c.drawCircle(sx + 6, gy - 4, 4.5f, p);
                p.setColor(0xFF2A7F35);
                c.drawCircle(sx + 6, gy - 4, 2, p);
                rect(c, sx + 10, gy - 3, 6, 2, 0xFF3FAE4A);
                rect(c, sx + 15, gy - 4, 3, 4, 0xFFE5B83A);
                break;
            }
            case Game.PIGEONS: // a little flock pecking on the sidewalk
                if (!t.hit) for (int i = 0; i < 4; i++) pigeon(c, sx + i * 6, gy - 4, ((int) (g.time * 5 + i)) % 2 == 0);
                break;
            case Game.TRIKE: {
                float bob = (float) Math.abs(Math.sin(g.time * 4)) * 2;
                sprite(c, trike, sx, gy - 20);
                for (int i = 0; i < 2; i++) sprite(c, star, sx + 8 + i * 10, gy - 32 - bob - i * 3);
                break;
            }
            case Game.THIEF:
                thief(c, g, t, sx, step);
                break;
            default:
                break;
        }
    }

    private void thief(Canvas c, Game g, Thing t, float sx, boolean step) {
        float gy = Game.GROUND;
        if (t.state == Game.T_PEEK) {
            float rise = Math.min(1f, t.t * 3) * 20;
            c.save();
            c.clipRect(sx - 4, 0, sx + 20, gy);
            sprite(c, raccoon0, sx, gy - rise);
            c.restore();
            if (((int) (g.time * 6)) % 2 == 0) font.drawCentered(c, "!", sx + 8, gy - 36, 2, 0xFFFF4040, OUTLINE);
            return;
        }
        shadow(c, sx + 8, 7);
        if (t.state == Game.T_TRIPPED || t.state == Game.T_STOMPED) {
            dst.set(Math.round(sx - 2), Math.round(gy - 12), Math.round(sx + 18), Math.round(gy));
            c.drawBitmap(raccoon0, null, dst, bmp); // squashed and dizzy, nobody gets hurt
            dizzy(c, g, sx + 8, gy - 16);
            return;
        }
        sprite(c, step ? raccoon0 : raccoon1, sx, gy - 20);
        if (t.state == Game.T_GOT_COINS) sprite(c, sack, sx + 9, gy - 20);
    }

    private void truck(Canvas c, Game g, float cam) {
        if (g.mode == Game.Mode.TITLE) return;
        boolean classicCarWaits = g.phase == Game.Phase.RUN && g.classicCarUnlocked && !g.classicCarUsed;
        boolean atGarage = (g.phase == Game.Phase.RUN && g.truckUnlocked && !g.truckLost && g.cross != Game.Cross.BEFORE)
                || g.phase == Game.Phase.BOARD || classicCarWaits;
        boolean atSchool = g.cameByTruck && (g.phase == Game.Phase.ENDING || g.mode == Game.Mode.END);
        if (!atGarage && !atSchool) return;
        float sx = g.truckX - cam;
        if (sx > g.viewW + 10 || sx < -100) return;
        float bounce = g.engineOn() && ((int) (g.time * 20)) % 2 == 0 ? 1 : 0;
        Bitmap b = atSchool ? (g.cameByJeep ? jeepSide : g.cameByClassicCar ? classicCarSide : truckSide)
                : (classicCarWaits || (g.phase == Game.Phase.BOARD && g.boardingClassicCar) ? classicCarSide : truckSide);
        oval(c, sx + 43, Game.GROUND + 2, 40, 3, 0x55000000);
        sprite(c, b, sx + (b == truckSide ? 0 : 14), Game.GROUND - b.getHeight() + 1 - bounce);
        boolean blink = atGarage && ((int) (g.time * 4)) % 2 == 0;
        if (blink) {
            p.setColor(0x99FFFFC0);
            c.drawCircle(sx + truckSide.getWidth() - 2, Game.GROUND - 20, 6, p);
        }
        if (g.phase == Game.Phase.RUN) {
            float by = Game.GROUND - 52 - (float) Math.abs(Math.sin(g.time * 5)) * 4;
            for (int i = 0; i < 3; i++) sprite(c, star, sx + 28 + i * 10, by + (i == 1 ? -4 : 0));
        }
    }

    /** Title screen order: grandpa, grandma, mom, the boy in the middle, dad, cousin Pedro, aunt, little grandma. -1 is the boy. */
    private static final int[] FAMILY = {Game.C_VOVO, Game.C_VOVO_A, Game.C_MAMAE, -1, Game.C_PAPAI, Game.C_BIA, Game.C_PEDRO, Game.C_TIA, Game.C_VOVO_B};

    /** The whole family walking in a row on the title screen, holding hands. */
    private void familyLine(Canvas c, Game g) {
        if (g.hd) { // the 32 bit look: big vector cartoon people, scaled to fit the width
            FamilyArt.line(c, pix, g.viewW, Game.GROUND, g.time, FAMILY);
            return;
        }
        int n = FAMILY.length, gap = 4;
        Bitmap[] b = new Bitmap[n];
        int frame = ((int) (g.time * 5)) % 2;
        float total = -gap;
        float[] hop = new float[n];
        for (int i = 0; i < n; i++) {
            // now and then someone gives a happy little jump (never two neighbours at once)
            float phase = (g.time * 0.8f + i * 1.37f) % 4.5f;
            hop[i] = phase < 0.5f ? (float) Math.sin(phase / 0.5f * Math.PI) * 9 : 0;
            boolean up = hop[i] > 0;
            b[i] = FAMILY[i] < 0 ? (up ? kidJump : frame == 1 ? kid1 : kid0) : comp[FAMILY[i]][up ? 2 : frame];
            total += b[i].getWidth() + gap;
        }
        float x = (g.viewW - total) / 2f;
        float[] left = new float[n], right = new float[n], hand = new float[n];
        for (int i = 0; i < n; i++) {
            float bounce = ((int) (g.time * 5) + i) % 2 == 0 ? 0 : 1; // not all in step: it looks like a happy walk
            float top = Game.GROUND - b[i].getHeight() - bounce - hop[i];
            sprite(c, b[i], x, top);
            left[i] = x + 2;
            right[i] = x + b[i].getWidth() - 2;
            hand[i] = top + b[i].getHeight() * 0.58f;
            x += b[i].getWidth() + gap;
        }
        // the joined hands, swinging a little
        for (int i = 0; i + 1 < n; i++) {
            float swing = (float) Math.sin(g.time * 5 + i) * 1.5f;
            float x1 = right[i], y1 = hand[i], x2 = left[i + 1], y2 = hand[i + 1];
            float mx = (x1 + x2) / 2, my = Math.max(y1, y2) + 1 + swing;
            arm(c, x1, y1, mx, my);
            arm(c, mx, my, x2, y2);
            p.setColor(OUTLINE);
            c.drawRect(mx - 1.5f, my - 1.5f, mx + 1.5f, my + 1.5f, p);
            p.setColor(0xFFF0BE96);
            c.drawRect(mx - 0.5f, my - 0.5f, mx + 0.5f, my + 0.5f, p);
        }
    }

    private void arm(Canvas c, float x1, float y1, float x2, float y2) {
        p.setColor(OUTLINE);
        p.setStrokeWidth(3);
        c.drawLine(x1, y1, x2, y2, p);
        p.setColor(0xFFF0BE96);
        p.setStrokeWidth(1);
        c.drawLine(x1, y1, x2, y2, p);
        p.setStrokeWidth(0);
    }

    private void pair(Canvas c, Game g, float cam) {
        float board = g.boardProgress();
        if (board < 0) return; // inside the truck
        boolean title = g.mode == Game.Mode.TITLE;
        if (title) {
            familyLine(c, g);
            return;
        }
        if (g.skate.active()) { // Pedro on the skateboard, the boy and Beatriz running behind
            skateView.rider(pix, c, g, cam);
            return;
        }
        boolean ending = g.phase == Game.Phase.ENDING || g.mode == Game.Mode.END;
        boolean stopped = !title && (g.bumpTime > 0 || g.cross == Game.Cross.WAIT || g.cross == Game.Cross.PRESSED
                || g.introTime < Game.INTRO_TIME || g.phase == Game.Phase.BOARD || ending);
        boolean air = !g.grounded && !title;
        int frame = ((int) (g.walkAnim * 10)) % 2;
        float feet = title ? Game.GROUND : g.feetY;
        if (g.bumpTime > 0 && g.bumpKind == Game.HOLE) feet += 4;
        float dx = (title ? g.titleScroll + Game.PAIR_SCREEN_X : g.x) - cam;
        float kx = title ? dx - 13 : g.kidX() - cam;
        float hop = 0, kidHop = 0;
        if (ending && (g.endTime >= 2.0f || g.mode == Game.Mode.END)) {
            hop = -Math.abs((float) Math.sin(g.time * 7)) * 5;
            kidHop = -Math.abs((float) Math.sin(g.time * 7 + 1)) * 7;
        }
        if (board > 0) { // jumping into the truck
            float tx = g.truckX + 34 - cam;
            float arc = (float) Math.sin(board * Math.PI) * 26;
            dx = dx + (tx - dx) * board;
            kx = kx + (tx - 8 - kx) * board;
            hop = -arc;
            kidHop = -arc - 4;
        }
        boolean bob = !stopped && !air && frame == 1;
        Paint use = (g.safeTime > 0 && g.bumpTime <= 0 && ((int) (g.time * 12)) % 2 == 0) ? faded : bmp;
        float height = Game.GROUND - feet;
        oval(c, dx + 2, Game.GROUND + 2, Math.max(3, 14 - height / 8), 2, 0x55000000);
        int who = title ? Game.C_PAPAI : g.companion;
        Bitmap[] cs = comp[who];
        boolean pedro = who == Game.C_PEDRO || who == Game.C_TRIO;
        if (who == Game.C_TRIO && !title) { // Beatriz runs right behind the boy
            Bitmap bia = air ? comp[Game.C_BIA][2] : comp[Game.C_BIA][((int) (g.walkAnim * 10) + 1) % 2 == 0 || stopped ? 0 : 1];
            sprite(c, bia, kx - 15, feet - bia.getHeight() + kidHop - (air ? 3 : 0), use);
        }
        boolean tank = pedro && g.pranks.shirtTime > 0 && !title;
        float ch = cs[0].getHeight();
        if (g.boostTime > 0 && !title) { // afterimages
            sprite(c, cs[1], dx - 14, feet - ch, faded);
            sprite(c, kid1, kx - 14, feet - 20, faded);
        }
        if (g.pranks.trikeLeft > 0 && !title) { // both cousins on the tricycle: the boy pedals, Pedro stands on the back
            trikeRide(c, g, dx, feet);
            return;
        }
        float sqX = 1, sqY = 1;
        if (g.squash > 0) {
            sqX = 1.15f;
            sqY = 0.82f;
        } else if (air && g.vy < -120) {
            sqX = 0.92f;
            sqY = 1.1f;
        }
        float b = bob ? -1 : 0;
        if (!(ending && g.endTime > 0.6f) && board == 0 && !pedro) { // holding hands
            float hand = feet - ch * 0.34f;
            p.setColor(0xFFF6CCA6);
            c.drawRect(kx + 9, Math.min(feet - 10, hand) + kidHop + b, dx + 4, feet - 9 + kidHop + b, p);
        }
        boolean kidRunning = !stopped || (ending && g.endTime > 0.6f && g.endTime < 2.0f);
        Bitmap kid = air || board > 0 ? kidJump : (kidRunning && frame == 1 ? kid1 : kid0);
        Bitmap dad = air || board > 0 ? cs[2] : (!stopped && frame == 1 ? cs[1] : cs[0]);
        if (tank) {
            kid = frame == 1 ? kidTank1 : kidTank0;
            dad = frame == 1 ? pedroTank1 : pedroTank0;
        }
        squashed(c, kid, kx, feet + kidHop + b, sqX, sqY, use);
        float jitter = g.fearTime > 0 ? (((int) (g.time * 30)) % 2 == 0 ? -1 : 1) : 0; // grandma shaking with fright
        if (g.backTime > 0) { // grandpa holding his back
            c.save();
            c.rotate(14, dx + 8, feet);
            squashed(c, dad, dx, feet + hop + b, sqX, sqY, use);
            c.restore();
        } else {
            squashed(c, dad, dx + jitter, feet + hop + b, sqX, sqY, use);
        }
        if (g.skate.carrying && pedro && !title) skateView.carried(pix, c, dx, feet + hop + b); // the board under his arm
        if (g.fearTime > 0) { // sweat drops and hands up
            float k = (g.time * 3) % 1f;
            p.setColor(0xFF6EC6FF);
            c.drawRect(dx - 2, feet - ch + 4 + k * 6, dx, feet - ch + 7 + k * 6, p);
            c.drawRect(dx + 16, feet - ch + 2 + k * 6, dx + 18, feet - ch + 5 + k * 6, p);
        }
        if (tank) { // shirt helicopter: both spin their shirts over their heads
            shirtSpin(c, g, kx + 6, feet - 24 + kidHop, 0xFFDC2830, 0xFF2A3FA8);
            shirtSpin(c, g, dx + 6, feet - ch - 4 + hop, 0xFFA0222E, WHITE);
        }
        boolean shades = who == Game.C_PAPAI || who == Game.C_MAMAE || who == Game.C_VOVO || who == Game.C_TIA;
        if (g.cameByTruck && ending && shades) rect(c, dx + 7, feet + hop - 27, 7, 2, OUTLINE); // cool sunglasses after the ride
        if (g.bumpTime > 0) dizzy(c, g, dx + 6, feet - ch - 4);
    }

    private void shirtSpin(Canvas c, Game g, float cx, float cy, int body, int stripe) {
        float a = g.time * 18;
        float ex = cx + (float) Math.cos(a) * 6, ey = cy + (float) Math.sin(a) * 2;
        p.setColor(0xFFF6CCA6);
        c.drawRect(cx - 1, cy, cx + 1, cy + 7, p); // the arm up
        c.save();
        c.rotate((float) Math.toDegrees(a), ex, ey);
        rect(c, ex - 4, ey - 2, 8, 4, OUTLINE);
        rect(c, ex - 3, ey - 1, 6, 2, body);
        rect(c, ex - 1, ey - 1, 2, 2, stripe);
        c.restore();
    }

    private void trikeRide(Canvas c, Game g, float dx, float feet) {
        float lift = Game.GROUND - feet;
        float x = dx - 10, bottom = Game.GROUND - lift;
        oval(c, x + 15, Game.GROUND + 2, 14, 2, 0x55000000);
        int frame = ((int) (g.time * 12)) % 2;
        // Pedro standing on the back step, the boy on the seat
        int rider = g.companion == Game.C_BIA ? Game.C_BIA : Game.C_PEDRO;
        Bitmap pedro = frame == 0 ? comp[rider][0] : comp[rider][1];
        sprite(c, pedro, x - 3, bottom - 6 - pedro.getHeight());
        sprite(c, trike, x, bottom - 20);
        dst.set(Math.round(x + 6), Math.round(bottom - 30), Math.round(x + 18), Math.round(bottom - 15));
        c.drawBitmap(kid0, new Rect(0, 0, 12, 15), dst, bmp);
        rect(c, x + 12 + (frame == 0 ? 0 : 2), bottom - 15, 3, 4, 0xFF1D1D29); // pedaling legs
        if (((int) (g.time * 20)) % 3 == 0) dust(c, x + 2, Game.GROUND);
    }

    private void dust(Canvas c, float x, float y) {
        p.setColor(0xCCFFFFFF);
        c.drawCircle(x, y - 2, 2, p);
    }

    /** The scene of the current prank (props, the victim and the funny reaction). */
    private void neighbor(Canvas c, Game g, float sx) {
        prankView.scene(pix, c, g, sx);
    }

    /** The TRAVESSURA! banner after a prank. */
    private void windowShout(Canvas c, Game g, float wx) {
        prankView.banner(pix, c, g);
    }

    private void pigeon(Canvas c, float x, float y, boolean wingUp) {
        rect(c, x - 1, y - 1, 6, 4, OUTLINE);
        rect(c, x, y, 4, 2, 0xFF9AA0B0);
        rect(c, x + 3, y - 2, 2, 2, 0xFF6A7088);
        rect(c, x + 5, y - 1, 1, 1, 0xFFE5B83A);
        rect(c, x + 1, y + (wingUp ? -3 : 1), 3, 2, 0xFF7A8098);
    }

    /** The tap icons, the hiding bush and the giggle of the prank they stopped for. */
    private void prankButton(Canvas c, Game g, Thing t, float sx) {
        prankView.overlay(pix, c, g);
    }

    private void squashed(Canvas c, Bitmap b, float x, float feet, float sx, float sy, Paint paint) {
        float w = b.getWidth() * sx, h = b.getHeight() * sy;
        float cx = x + b.getWidth() / 2f;
        dst.set(Math.round(cx - w / 2), Math.round(feet - h), Math.round(cx + w / 2), Math.round(feet));
        c.drawBitmap(b, null, dst, paint);
    }

    private void shadow(Canvas c, float cx, float rx) {
        oval(c, cx, Game.GROUND + 2, rx, 2, 0x44000000);
    }

    void dizzy(Canvas c, Game g, float cx, float cy) {
        for (int i = 0; i < 3; i++) {
            double a = g.time * 7 + i * 2.1;
            sprite(c, star, cx + (float) Math.cos(a) * 9 - 3, cy + (float) Math.sin(a) * 3 - 3);
        }
    }

    private void cars(Canvas c, Game g, float cam) {
        float mid = (Game.ROAD_START + Game.ROAD_END) / 2 - cam;
        if (mid < -80 || mid > g.viewW + 80) return;
        for (Game.Car car : g.cars) car(c, mid, car.y, car.color);
        if (g.lightIsGreen() && g.phase == Game.Phase.RUN) car(c, mid, 104, 1);
    }

    private void car(Canvas c, float cx, float y, int color) {
        Bitmap b = driveRenderer.cars[color];
        float s = 0.4f + (y - 100) / 70f;
        float w = b.getWidth() * s, h = b.getHeight() * s;
        dst.set(Math.round(cx - w / 2), Math.round(y - h), Math.round(cx + w / 2), Math.round(y));
        c.drawBitmap(b, null, dst, bmp);
    }

    private void particles(Canvas c, Game g, float cam) {
        for (Fx.Particle pt : g.fx.list) {
            float sx = pt.x - cam;
            switch (pt.kind) {
                case Game.P_SPARKLE:
                    sprite(c, star, sx - 3, pt.y - 3);
                    break;
                case Game.P_LOST_COIN:
                    sprite(c, coin, sx - 4, pt.y - 4);
                    break;
                case Game.P_HEART:
                    sprite(c, heart, sx - 3, pt.y - 3);
                    break;
                case Game.P_DUST: {
                    float k = 1 - pt.life / pt.max;
                    p.setColor(pt.color == 1 ? 0xCC6EC6FF : 0xCCFFFFFF);
                    c.drawCircle(sx, pt.y, 1.5f + k * 3, p);
                    break;
                }
                case Game.P_TEXT:
                    font.drawCentered(c, pt.text, sx, pt.y, pt.life > pt.max - 0.12f ? 3 : 2, 0xFFFFD23A, OUTLINE);
                    break;
                case Game.P_PLANK:
                    sprite(c, plank, sx - 3, pt.y - 1);
                    break;
                case Game.P_BIRD:
                    pigeon(c, sx, pt.y, ((int) (pt.life * 12)) % 2 == 0);
                    break;
                case Game.P_CAT:
                    sprite(c, cats[((int) (pt.life * 10)) % 2], sx - 6, Game.GROUND - 8);
                    break;
                case Game.P_JUNK: {
                    int[] junk = {0xFFF2F2F2, 0xFFFFD23A, 0xFF9AA0A8};
                    rect(c, sx, pt.y, pt.color == 1 ? 4 : 3, 2, junk[pt.color]);
                    break;
                }
                case Game.P_POOF: {
                    float k = 1 - pt.life / pt.max;
                    p.setColor(0xDDFFFFFF);
                    c.drawCircle(sx, pt.y, 4 + k * 10, p);
                    p.setColor(SKY);
                    c.drawCircle(sx, pt.y, 2 + k * 9, p);
                    break;
                }
                default:
                    rect(c, sx, pt.y, 2, 3, CONFETTI[pt.color]);
                    break;
            }
        }
    }

    // ------------------------------------------------------------------ screens

    /** The back arrow (hold to walk back), bottom left on the sidewalk. */
    private void backButton(Canvas c, Game g) {
        float[] r = g.backRect();
        boolean on = g.backAllowed();
        int a = on ? 0xFF : 0x66;
        rf.set(r[0] - 1, r[1] - 1, r[0] + r[2] + 1, r[1] + r[3] + 1);
        p.setColor(OUTLINE & 0x00FFFFFF | (a << 24));
        c.drawRoundRect(rf, 5, 5, p);
        rf.set(r[0], r[1], r[0] + r[2], r[1] + r[3]);
        p.setColor((g.backHeld ? 0xFFFFD23A : 0xFFFFF6DE) & 0x00FFFFFF | (a << 24));
        c.drawRoundRect(rf, 5, 5, p);
        float cx = r[0] + r[2] / 2, cy = r[1] + r[3] / 2;
        pix.poly(c, (0x2E9B4E & 0xFFFFFF) | (a << 24), cx - 9, cy, cx + 1, cy - 8, cx + 1, cy - 3, cx + 9, cy - 3, cx + 9, cy + 3, cx + 1, cy + 3, cx + 1, cy + 8);
    }

    void hud(Canvas c, Game g) {
        runExtras.hud(pix, c, g); // the letters of the word (nothing outside a run)
        if (g.phase == Game.Phase.RUN) backButton(c, g);
        if (g.chapterSign > 0) chapterSign(c, g);
        else if (g.landmarkSign > 0 && g.landmarkShown >= 0 && g.phase == Game.Phase.RUN) landmarkSign(c, g);
        float l = 4 + g.safeL;
        int pop = g.coinPop > 0 ? 2 : 0;
        dst.set(Math.round(l - pop / 2f), 5 - pop / 2, Math.round(l + 8 + pop / 2f), 13 + pop / 2);
        c.drawBitmap(coin, null, dst, bmp);
        font.draw(c, String.valueOf(g.coins), l + 12, 6, 1, WHITE, OUTLINE);
        // on foot the fruit meter fills up the pickup; in a vehicle the ticket meter fills up the plane
        float mx = l + 36;
        boolean driving = g.phase == Game.Phase.DRIVE;
        if (driving) sprite(c, ticket, mx - 1, 6 - (g.ticketPop > 0 ? 2 : 0));
        else sprite(c, fruit[0], mx, 4 - (g.meterPop > 0 ? 2 : 0));
        float bx = mx + 13, bw = 44;
        rect(c, bx - 1, 6, bw + 2, 7, OUTLINE);
        rect(c, bx, 7, bw, 5, 0xFF5A3A3A);
        boolean forClassicCar = !driving && g.truckLost && !g.classicCarUsed;
        boolean full = driving ? g.tickets >= Game.TICKETS_FOR_PLANE : forClassicCar ? g.classicCarUnlocked : g.truckUnlocked;
        float f = driving ? Math.min(1f, g.tickets / (float) Game.TICKETS_FOR_PLANE)
                : forClassicCar ? Math.min(1f, g.classicCarFruits / (float) Game.FRUITS_FOR_CLASSIC_CAR)
                : Math.min(1f, g.fruits / (float) Game.FRUITS_FOR_TRUCK);
        int fill = full ? (((int) (g.time * 8)) % 2 == 0 ? 0xFFFFD23A : 0xFFFF8A3A) : (driving ? 0xFF3D7BE0 : 0xFFFF5252);
        rect(c, bx, 7, bw * f, 5, fill);
        rect(c, bx, 7, bw * f, 1, 0x66FFFFFF);
        if (driving) miniPlane(c, bx + bw + 3, 3, full);
        else if (forClassicCar) miniClassicCar(c, bx + bw + 3, 3, full);
        else miniTruck(c, bx + bw + 3, 3, g.truckUnlocked);
        // progress path: home to school
        float x0 = Math.max(g.viewW / 2f - 30, bx + bw + 32), x1 = Math.min(g.viewW / 2f + 70, g.muteRect()[0] - 14);
        if (x1 - x0 < 30) return;
        if (c instanceof HdCanvas) {
            pix.round(c, x0 - 0.5f, 8.5f, x1 - x0 + 1, 4, 2, OUTLINE);
            pix.round(c, x0 + 0.5f, 9.5f, x1 - x0 - 1, 2, 1, WHITE);
        } else {
            rect(c, x0, 9, x1 - x0, 3, OUTLINE);
            rect(c, x0 + 1, 10, x1 - x0 - 2, 1, WHITE);
        }
        pix.miniHouse(c, x0 - 9, 4, 0xFFE0504D);
        pix.miniHouse(c, x1 + 2, 4, 0xFFF5B942);
        float prog = g.phase == Game.Phase.DRIVE && g.drive != null ? g.courseStart + g.courseSpan * g.drive.progress() : g.runProgress();
        float px = x0 + prog * (x1 - x0);
        pix.marker(c, px, 6);
    }

    private void miniTruck(Canvas c, float x, float y, boolean on) {
        path.reset();
        path.moveTo(x, y + 5);
        path.lineTo(x + 7, y + 1);
        path.lineTo(x + 16, y + 5);
        path.lineTo(x + 16, y + 8);
        path.lineTo(x, y + 8);
        path.close();
        p.setColor(OUTLINE);
        c.drawPath(path, p);
        path.reset();
        path.moveTo(x + 1, y + 5);
        path.lineTo(x + 7, y + 2);
        path.lineTo(x + 15, y + 5);
        path.lineTo(x + 15, y + 7);
        path.lineTo(x + 1, y + 7);
        path.close();
        p.setColor(on ? 0xFFD8DEE6 : 0xFF7E848C);
        c.drawPath(path, p);
        rect(c, x + 2, y + 8, 3, 2, OUTLINE);
        rect(c, x + 11, y + 8, 3, 2, OUTLINE);
    }

    private void miniPlane(Canvas c, float x, float y, boolean on) {
        int body = on ? WHITE : 0xFF9AA0A8;
        rect(c, x, y + 3, 16, 4, OUTLINE);
        rect(c, x + 1, y + 4, 14, 2, body);
        rect(c, x + 6, y, 4, 10, OUTLINE);
        rect(c, x + 7, y + 1, 2, 8, body);
        rect(c, x, y + 1, 2, 3, on ? 0xFFE53935 : 0xFF7E848C);
    }

    private void miniClassicCar(Canvas c, float x, float y, boolean on) {
        p.setColor(OUTLINE);
        c.drawCircle(x + 8, y + 6, 6, p);
        rect(c, x, y + 5, 16, 4, OUTLINE);
        p.setColor(on ? 0xFFA0CE78 : 0xFF7E848C);
        c.drawCircle(x + 8, y + 6, 5, p);
        rect(c, x + 1, y + 6, 14, 2, on ? 0xFFA0CE78 : 0xFF7E848C);
        rect(c, x + 2, y + 8, 3, 2, OUTLINE);
        rect(c, x + 11, y + 8, 3, 2, OUTLINE);
    }

    // ------------------------------------------------------------------ the picker and the speech bubbles

    /** "QUEM VAI TE LEVAR?": seven cards, one tap picks who takes the boy to school. */
    private void picker(Canvas c, Game g) {
        p.setAntiAlias(c instanceof HdCanvas);
        pickerCards(c, g);
        p.setAntiAlias(false);
    }

    private void pickerCards(Canvas c, Game g) {
        int w = g.viewW;
        float b = (float) Math.abs(Math.sin(g.time * 2.5f)) * 2;
        font.drawCentered(c, "QUEM VAI TE LEVAR?", w / 2f, 14 - b, 2, 0xFFFFD23A, OUTLINE);
        int invite = ((int) (g.pickTime * 1.5f)) % Game.COMPANIONS;
        for (int i = 0; i < Game.COMPANIONS; i++) {
            float[] r = g.pickRect(i);
            boolean hi = i == invite;
            float grow = hi ? 1 : 0;
            rf.set(r[0] - 1 - grow, r[1] - 1 - grow, r[0] + r[2] + 1 + grow, r[1] + r[3] + 1 + grow);
            p.setColor(OUTLINE);
            c.drawRoundRect(rf, 4, 4, p);
            rf.set(r[0] - grow, r[1] - grow, r[0] + r[2] + grow, r[1] + r[3] + grow);
            p.setColor(hi ? 0xFFFFF3B0 : 0xF0FFF6DE);
            c.drawRoundRect(rf, 4, 4, p);
            int f = ((int) (g.time * 4 + i)) % 2 == 0 || !hi ? 0 : 1;
            float cx = r[0] + r[2] / 2, bottom = r[1] + r[3] - 14;
            float hop = hi ? -Math.abs((float) Math.sin(g.time * 8)) * 3 : 0;
            if (c instanceof HdCanvas) { // the 32 bit look: the vector cartoon people, drawn at the card size like the title
                cardPeople(c, g, i, hi, cx, bottom + hop, r[2]);
            } else if (i == Game.C_TRIO) { // Beatriz, the boy and Pedro
                float o = r[2] >= 38 ? 8 : 5;
                cardSprite(c, comp[Game.C_BIA][f], cx - o, bottom + hop, r[2] - 2, r[2] >= 38 ? 1 : 2);
                cardSprite(c, comp[Game.C_PEDRO][f], cx + o, bottom + hop, r[2] - 2, r[2] >= 38 ? 1 : 2);
                cardSprite(c, kid0, cx, bottom + hop + 1, r[2] - 2, r[2] >= 38 ? 1 : 2);
            } else {
                cardSprite(c, comp[i][f], cx, bottom + hop, r[2] - 2, 1);
            }
            font.drawCentered(c, Companions.get(i).label, cx, r[1] + r[3] - 10, 1, OUTLINE, 0);
        }
    }

    /** The base height of the people on a picker card, from the card width (share people on the card). */
    private static float cardBase(float cardW, int share) {
        return Math.min(share == 1 ? 71f : 62f, (cardW - 2) / (share == 1 ? 0.46f : 0.8f));
    }

    /** The 32 bit people of one picker card: vector figures standing on the card, the chosen one walks and hops. */
    private void cardPeople(Canvas c, Game g, int i, boolean hi, float cx, float feet, float cardW) {
        float t = g.time;
        if (i == Game.C_TRIO) { // Beatriz, Pedro and the boy
            float base = cardBase(cardW, 3), o = cardW * 0.24f;
            cardFigure(c, Game.C_BIA, cx - o, feet, base, hi, t, 0f);
            cardFigure(c, Game.C_PEDRO, cx + o, feet, base, hi, t, 1.7f);
            cardFigure(c, -1, cx, feet + 1, base, hi, t, 3.4f);
        } else {
            cardFigure(c, i, cx, feet, cardBase(cardW, 1), hi, t, 0f);
        }
    }

    private void cardFigure(Canvas c, int who, float cx, float feet, float base, boolean hi, float t, float beat) {
        float h = base * FamilyArt.factor(who);
        FamilyArt.Pose pose = new FamilyArt.Pose();
        if (hi) {
            FamilyArt.walk(pose, t, beat);
            if (Math.sin(t * 8) > 0.3) FamilyArt.hop(pose);
        }
        pix.oval(c, cx, feet + 1, h * 0.2f, h * 0.04f, 0x33000000);
        if (who < 0) {
            BoyArt.Look lk = new BoyArt.Look();
            lk.hair = BoyArt.HAIR_COMBED;
            lk.backpack = true;
            lk.mouth = hi ? BoyArt.MOUTH_GIGGLE : BoyArt.MOUTH_SMILE;
            lk.legL = pose.legL;
            lk.legR = pose.legR;
            lk.armL = pose.armL;
            lk.armR = pose.armR;
            BoyArt.figure(c, pix, cx, feet, h, lk, t);
        } else {
            FamilyArt.figure(c, pix, who, cx, feet, h, pose, t);
        }
    }

    /** A picker sprite at 2x, or 1x when `share` of them do not fit the card width. */
    private void cardSprite(Canvas c, Bitmap s, float cx, float bottom, float cardW, int share) {
        int scale = s.getWidth() * 2 * share <= cardW + 8 ? 2 : 1;
        float sw = s.getWidth() * scale, sh = s.getHeight() * scale;
        dst.set(Math.round(cx - sw / 2), Math.round(bottom - sh), Math.round(cx + sw / 2), Math.round(bottom));
        c.drawBitmap(s, null, dst, bmp);
    }

    /** The speech bubble of whoever is talking: above the head on foot, at the top of the screen in a vehicle. */
    private void speech(Canvas c, Game g) {
        Speech.Line l = g.currentLine();
        if (l == null) return;
        float bx, by;
        if (g.phase == Game.Phase.DRIVE || g.phase == Game.Phase.STAGE || g.boardProgress() < 0) {
            bx = l.who == 0 ? g.viewW * 0.33f : l.who == 1 ? g.viewW * 0.67f : g.viewW * 0.5f;
            by = 34;
        } else {
            float cam = Math.round(g.camX());
            bx = l.who == 0 ? g.x - cam + 8 : l.who == 1 ? g.kidX() - cam + 6 : g.kidX() - cam - 9;
            by = g.feetY - (l.who == 0 ? g.companionHeight() : l.who == 1 ? 20 : 24) - 6;
        }
        bubble(c, g, l.text, bx, by);
    }

    private void bubble(Canvas c, Game g, String text, float cx, float bottom) {
        float tw = PixelFont.width(text, 1) + 8, th = 15;
        cx = Math.max(tw / 2 + 2 + g.safeL, Math.min(g.viewW - tw / 2 - 2 - g.safeR, cx));
        bottom = Math.max(th + 16, bottom);
        rf.set(cx - tw / 2 - 1, bottom - th - 1, cx + tw / 2 + 1, bottom + 1);
        p.setColor(OUTLINE);
        c.drawRoundRect(rf, 4, 4, p);
        rf.set(cx - tw / 2, bottom - th, cx + tw / 2, bottom);
        p.setColor(WHITE);
        c.drawRoundRect(rf, 4, 4, p);
        path.reset();
        path.moveTo(cx - 3, bottom - 1);
        path.lineTo(cx + 3, bottom - 1);
        path.lineTo(cx, bottom + 4);
        path.close();
        c.drawPath(path, p);
        font.drawCentered(c, text, cx, bottom - th + 5, 1, OUTLINE, 0);
    }

    /** "FASE 2" and the phase name, big, when the run starts; it slides away at the end. */
    private void chapterSign(Canvas c, Game g) {
        float t = g.chapterSign, out = t < 0.5f ? (0.5f - t) * 120 : 0;
        float cy = 44 - out;
        String a = "FASE " + g.chapter.number, b = g.chapter.name;
        String wx = Weather.namePt(g.weather.kind);
        float pw = Math.max(PixelFont.width(b, 1), PixelFont.width(a, 2)) + 24;
        rf.set(g.viewW / 2f - pw / 2 - 1, cy - 1, g.viewW / 2f + pw / 2 + 1, cy + 41);
        p.setColor(OUTLINE);
        c.drawRoundRect(rf, 6, 6, p);
        rf.set(g.viewW / 2f - pw / 2, cy, g.viewW / 2f + pw / 2, cy + 40);
        p.setColor(0xF0FFF6DE);
        c.drawRoundRect(rf, 6, 6, p);
        font.drawCentered(c, a, g.viewW / 2f, cy + 4, 2, 0xFFFF7043, OUTLINE);
        font.drawCentered(c, b, g.viewW / 2f, cy + 21, 1, OUTLINE, 0);
        font.drawCentered(c, wx, g.viewW / 2f, cy + 31, 1, 0xFF3A7BD5, 0);
    }

    /** The famous places far away, in front of the pale city. */
    private void landmarks(Canvas c, Game g, int w, float cam) {
        float far = cam * Game.LANDMARK_PARALLAX;
        boolean night = g.weather != null && g.weather.night();
        for (int i = 0; i < g.landmarks.length; i++) {
            float sx = g.landmarkAt[i] - far;
            if (sx > w || sx + Landmarks.width(g.landmarks[i]) < 0) continue;
            LandmarkArt.draw(c, pix, g.landmarks[i], sx, 125, 1f, night);
        }
    }

    /** The name of the place in view, under the HUD bar. */
    private void landmarkSign(Canvas c, Game g) {
        float a = Math.min(1f, g.landmarkSign / 0.4f);
        float y = 20 - (1 - a) * 30;
        String place = Landmarks.place(g.landmarkShown), city = Landmarks.city(g.landmarkShown);
        float pw = Math.max(PixelFont.width(place, 1), PixelFont.width(city, 1)) + 14;
        rf.set(g.viewW / 2f - pw / 2 - 1, y - 1, g.viewW / 2f + pw / 2 + 1, y + 22);
        p.setColor(OUTLINE);
        c.drawRoundRect(rf, 4, 4, p);
        rf.set(g.viewW / 2f - pw / 2, y, g.viewW / 2f + pw / 2, y + 21);
        p.setColor(0xE6FFF6DE);
        c.drawRoundRect(rf, 4, 4, p);
        font.drawCentered(c, place, g.viewW / 2f, y + 3, 1, 0xFFE0483A, 0);
        font.drawCentered(c, city, g.viewW / 2f, y + 12, 1, 0xFF3A7BD5, 0);
    }

    /** The validation menu of the -dev build: tabs, then the items in two columns. */
    private void devMenu(Canvas c, Game g) {
        int w = g.viewW;
        if (g.devPanel != null) {
            if (devPanelView == null) devPanelView = new DevPanelView(font);
            devPanelView.draw(c, g);
            return;
        }
        c.drawColor(0xFF263248);
        java.util.List<DevMenu.Item> items = g.devMenu.items(g);
        for (int i = 0; i < items.size(); i++) {
            DevMenu.Item it = items.get(i);
            float[] r = g.devMenu.itemRect(i, w, items.size());
            int bg = it.type == DevMenu.INFO ? 0x00000000 : it.type == DevMenu.CHAPTER ? 0xFF2E9B4E : 0xFF3A7BD5;
            if (bg != 0) rect(c, r[0], r[1], r[2], r[3], bg);
            String text = it.text;
            while (text.length() > 1 && PixelFont.width(text, 1) > r[2] - 4) text = text.substring(0, text.length() - 1);
            font.draw(c, text, r[0] + 2, r[1] + 3, 1, it.type == DevMenu.INFO ? 0xFFCFE3FF : WHITE, 0);
        }
        rect(c, 0, 0, w, DevMenu.TOP - 1, 0xFF263248); // the header hides the rows that scrolled up
        font.draw(c, "VALIDAÇÃO", 4, 3, 1, 0xFFFFD23A, 0);
        for (int i = 0; i < DevMenu.TOOLS.length; i++) { // the dev tools: speech lines, sounds, notes
            float[] r = g.devMenu.toolRect(i, w);
            rect(c, r[0], r[1], r[2], r[3], 0xFF2E9B4E);
            font.drawCentered(c, DevMenu.TOOLS[i], r[0] + r[2] / 2, r[1] + 1, 1, WHITE, 0);
        }
        for (int i = 0; i < DevMenu.TABS.length; i++) {
            float[] r = g.devMenu.tabRect(i, w);
            boolean on = i == g.devMenu.page;
            rect(c, r[0], r[1], r[2], r[3], on ? 0xFFFF8A3D : 0xFF3E4C66);
            font.drawCentered(c, DevMenu.TABS[i], r[0] + r[2] / 2, r[1] + 4, 1, WHITE, 0);
        }
    }

    /** A small labeled switch on the title screen. */
    private void chip(Canvas c, float[] r, String text, int color) {
        rf.set(r[0] - 1, r[1] - 1, r[0] + r[2] + 1, r[1] + r[3] + 1);
        p.setColor(OUTLINE);
        c.drawRoundRect(rf, 5, 5, p);
        rf.set(r[0], r[1], r[0] + r[2], r[1] + r[3]);
        p.setColor(color);
        c.drawRoundRect(rf, 5, 5, p);
        font.drawCentered(c, text, r[0] + r[2] / 2, r[1] + (r[3] - 7) / 2f, 1, WHITE, OUTLINE);
    }

    private void title(Canvas c, Game g) {
        int w = g.viewW;
        chip(c, g.hdRect(), g.hd ? "32 BITS" : "16 BITS", g.hd ? 0xFF7E57C2 : 0xFF26A69A);
        chip(c, g.chapterRect(), "FASE " + g.chapterNo, 0xFFFF8A3D);
        chip(c, g.languageRect(), g.language.label(), 0xFF3A7BD5);
        if (g.dev) chip(c, g.devRect(), "MENU", 0xFFE0483A);
        float b = (float) Math.abs(Math.sin(g.time * 2.5f)) * 3;
        font.drawCentered(c, "PAPAI VAI ME LEVAR", w / 2f, 26 - b, 2, 0xFFFFD23A, OUTLINE);
        font.drawCentered(c, "À ESCOLA", w / 2f, 50 - b, 2, 0xFFFF7043, OUTLINE);
        button(c, g.buttonRect(), "JOGAR", (float) Math.abs(Math.sin(g.time * 4)) * 3);
    }

    void bigSignal(Canvas c, float cx, float cy, boolean green, boolean walker, boolean invite, float time) {
        p.setColor(OUTLINE);
        c.drawCircle(cx, cy, 17, p);
        p.setColor(green ? 0xFF35C759 : 0xFFE53935);
        c.drawCircle(cx, cy, 15, p);
        if (walker) {
            pedestrian(c, cx - 6.6f, cy - 11, green, WHITE, 2.2f);
        } else {
            p.setColor(0x55FFFFFF);
            c.drawCircle(cx - 4, cy - 4, 5, p);
        }
        if (invite) {
            float r = 9 + (float) Math.abs(Math.sin(time * 6)) * 3;
            float bx = cx + 34;
            p.setColor(OUTLINE);
            c.drawCircle(bx, cy, r + 1, p);
            p.setColor(0xFFFFD23A);
            c.drawCircle(bx, cy, r, p);
            p.setColor(0xFFFFF59D);
            c.drawCircle(bx - 2, cy - 2, r / 3, p);
        }
    }

    private void endPanel(Canvas c, Game g) {
        int w = g.viewW;
        float pw = 172, px = (w - pw) / 2, top = 5, bottom = 64;
        rf.set(px - 1, top - 1, px + pw + 1, bottom + 1);
        p.setColor(OUTLINE);
        c.drawRoundRect(rf, 6, 6, p);
        rf.set(px, top, px + pw, bottom);
        p.setColor(0xF0FFF6DE);
        c.drawRoundRect(rf, 6, 6, p);
        font.drawCentered(c, "MUITO BEM!", w / 2f, top + 5, 2, 0xFF2E9B4E, 0);
        font.drawCentered(c, g.hasNextChapter() ? "FASE " + g.chapterNo + " COMPLETA!" : "VOCÊ COMPLETOU TUDO!", w / 2f, top + 25, 1, OUTLINE, 0);
        float rowY = top + 38;
        boolean three = g.tickets > 0;
        float cell = three ? 56 : 82, x0 = w / 2f - (three ? 84 : 76);
        dst.set(Math.round(x0), Math.round(rowY), Math.round(x0 + 16), Math.round(rowY + 16));
        c.drawBitmap(fruit[0], null, dst, bmp);
        font.draw(c, "x" + g.fruits, x0 + 19, rowY + 2, 2, OUTLINE, 0);
        if (three) {
            dst.set(Math.round(x0 + cell), Math.round(rowY + 2), Math.round(x0 + cell + 17), Math.round(rowY + 13));
            c.drawBitmap(ticket, null, dst, bmp);
            font.draw(c, "x" + g.tickets, x0 + cell + 20, rowY + 2, 2, OUTLINE, 0);
        }
        float cx = x0 + cell * (three ? 2 : 1);
        dst.set(Math.round(cx), Math.round(rowY), Math.round(cx + 16), Math.round(rowY + 16));
        c.drawBitmap(coin, null, dst, bmp);
        font.draw(c, "x" + g.coins, cx + 19, rowY + 2, 2, OUTLINE, 0);
        if (g.endPanelTime > 1.0f) button(c, g.buttonRect(), g.hasNextChapter() ? "PRÓXIMA FASE" : "JOGAR NOVAMENTE", (float) Math.abs(Math.sin(g.time * 3)) * 2);
    }

    private void button(Canvas c, float[] r, String text, float grow) {
        rf.set(r[0] - grow - 1, r[1] - grow - 1, r[0] + r[2] + grow + 1, r[1] + r[3] + grow + 1);
        p.setColor(OUTLINE);
        c.drawRoundRect(rf, 6, 6, p);
        rf.set(r[0] - grow, r[1] - grow, r[0] + r[2] + grow, r[1] + r[3] + grow);
        p.setColor(0xFFFF7043);
        c.drawRoundRect(rf, 6, 6, p);
        rect(c, r[0] + 4, r[1] + r[3] - 5 + grow, r[2] - 8, 2, 0xFFD84315);
        int scale = PixelFont.width(text, 2) <= r[2] - 8 ? 2 : 1;
        font.drawCentered(c, text, r[0] + r[2] / 2, r[1] + r[3] / 2 - 7 * scale / 2f, scale, WHITE, OUTLINE);
    }

    // ------------------------------------------------------------------ helpers

    void sprite(Canvas c, Bitmap b, float x, float y) {
        sprite(c, b, x, y, bmp);
    }

    void sprite(Canvas c, Bitmap b, float x, float y, Paint paint) {
        c.drawBitmap(b, Math.round(x), Math.round(y), paint);
    }

    void rect(Canvas c, float x, float y, float w, float h, int color) {
        if (w <= 0 || h <= 0) return;
        p.setColor(color);
        c.drawRect(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h), p);
    }

    void oval(Canvas c, float cx, float cy, float rx, float ry, int color) {
        p.setColor(color);
        rf.set(cx - rx, cy - ry, cx + rx, cy + ry);
        c.drawOval(rf, p);
    }
}
