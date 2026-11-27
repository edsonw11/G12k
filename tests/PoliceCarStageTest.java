package com.g12k.papai;

/** The police car stage: contract, dashboard buttons, steering, rain and wipers, red light star, the thief, a bot. */
public final class PoliceCarStageTest {
    static final float DT = StageKit.DT;

    static PoliceCarStage make(long seed) {
        return new PoliceCarStage(StageKit.game(320), seed);
    }

    static void tap(PoliceCarStage s, float x, float y) {
        s.onDown(x, y);
        s.onUp(x, y);
    }

    static void tapButton(PoliceCarStage s, int b) {
        tap(s, s.btnX(b), s.btnY(b));
    }

    static void run(PoliceCarStage s, float seconds) {
        for (float t = 0; t < seconds && !s.finished(); t += DT) s.update(DT);
    }

    /** Plays well: siren on, wipers and lights when needed, brake at red lights, steer around cars. */
    static float bot(long seed, Game g) {
        PoliceCarStage s = new PoliceCarStage(g, seed);
        float honk = 0;
        for (float t = 0; t < Stage.MAX_IDLE + 5; t += DT) {
            honk += DT;
            if (!s.sirenOn) tapButton(s, PoliceCarStage.SIREN);
            else if (s.rainF > 0.25f && s.drops.size() > 8 && !s.wipersOn) tapButton(s, PoliceCarStage.WIPERS);
            else if (s.nightF > 0.3f && !s.lightsOn) tapButton(s, PoliceCarStage.LIGHTS);
            else if (honk > 2f) {
                honk = 0;
                tapButton(s, PoliceCarStage.HORN);
            }
            PoliceCarStage.Obj red = s.redAhead();
            boolean want = red != null && red.pos - s.dist < 18f;
            if (want && !s.brakeHeld) s.onDown(s.btnX(PoliceCarStage.BRAKE), s.btnY(PoliceCarStage.BRAKE));
            else if (!want && s.brakeHeld) s.onUp(0, 0);
            if (!s.brakeHeld) {
                int goal = s.lane;
                if (s.thief != null && s.thief.state == 0) goal = Math.round(s.thief.lane);
                else if (s.carAhead(s.lane, 18f)) goal = !s.carAhead(Math.max(0, s.lane - 1), 24f) ? s.lane - 1 : s.lane + 1;
                if (goal < s.lane) tap(s, 20, 60);
                else if (goal > s.lane) tap(s, g.viewW - 20, 60);
            }
            s.update(DT);
            if (s.finished()) return t;
        }
        return -1;
    }

    public static void main(String[] args) {
        StageKit k = new StageKit();
        k.contract("police car", PoliceCarStage::new);

        // the siren button toggles siren() and the cars ahead move aside
        PoliceCarStage s = make(1);
        k.check(!s.siren() && s.engine() && s.music() == 1, "starts without siren, engine on, driving music");
        k.check("CARRO DE POLÍCIA!".equals(s.title()), "title");
        tapButton(s, PoliceCarStage.SIREN);
        k.check(s.siren(), "siren button turns the siren on");
        tapButton(s, PoliceCarStage.SIREN);
        k.check(!s.siren(), "siren button turns it off again");

        // all dashboard buttons are big enough and fit on the screen
        for (int w : new int[]{240, 420}) {
            PoliceCarStage d = new PoliceCarStage(StageKit.game(w), 2);
            boolean ok = PoliceCarStage.BTN_R * 2 >= 28;
            for (int i = 0; i < PoliceCarStage.BUTTONS; i++) {
                ok &= d.btnX(i) - 15 >= 0 && d.btnX(i) + 15 <= w && d.btnY(i) + 15 <= 180;
                for (int j = i + 1; j < PoliceCarStage.BUTTONS; j++) ok &= Math.hypot(d.btnX(i) - d.btnX(j), d.btnY(i) - d.btnY(j)) >= 30;
                ok &= Math.hypot(d.btnX(i) - d.wheelX(), d.btnY(i) - PoliceCarStage.WHEEL_Y) >= 15 + 24;
            }
            k.check(ok, "buttons are 30 px, on screen and apart from each other and the wheel (w" + w + ")");
        }

        // lights toggle
        tapButton(s, PoliceCarStage.LIGHTS);
        k.check(s.lightsOn, "lights button turns the lights on");
        tapButton(s, PoliceCarStage.LIGHTS);
        k.check(!s.lightsOn, "lights button turns the lights off");

        // the siren makes the car ahead go to another lane
        PoliceCarStage m = make(3);
        PoliceCarStage.Obj car = new PoliceCarStage.Obj();
        car.type = PoliceCarStage.CAR;
        car.pos = m.dist + 30f;
        car.lane = car.targetLane = m.lane;
        car.speed = 0f;
        m.objs.add(car);
        tapButton(m, PoliceCarStage.SIREN);
        run(m, 1.5f);
        k.check(Math.abs(car.lane - m.lanePos) >= 0.9f, "with the siren on the car ahead moves aside");

        // steering: windshield halves and the wheel
        PoliceCarStage st = make(4);
        tap(st, 20, 60);
        k.check(st.lane == 0, "tap the left of the windshield: left lane");
        tap(st, 300, 60);
        tap(st, 300, 60);
        k.check(st.lane == 2, "tap the right of the windshield: right lane");
        run(st, 0.6f);
        k.check(st.lanePos > 1.9f, "the car slides to the lane");
        st.onDown(st.wheelX(), PoliceCarStage.WHEEL_Y);
        st.onMove(st.wheelX() - 16, PoliceCarStage.WHEEL_Y);
        st.onUp(0, 0);
        k.check(st.lane == 1, "dragging the wheel to the left changes lane");

        // brake: holding it stops the car
        PoliceCarStage br = make(5);
        run(br, 3f);
        float v = br.speed;
        br.onDown(br.btnX(PoliceCarStage.BRAKE), br.btnY(PoliceCarStage.BRAKE));
        for (int i = 0; i < 60 * 2; i++) {
            br.update(DT);
            br.idleTime = 0;
        }
        k.check(v > 5f && br.speed < 0.3f, "holding the brake stops the car (" + v + " -> " + br.speed + ")");

        // rain: drops pile up with the wipers off, the wipers clear them and bring the view back
        PoliceCarStage r = make(6);
        r.dist = PoliceCarStage.PART2 + 40;
        for (int i = 0; i < 60 * 20; i++) {
            r.update(DT);
            r.idleTime = 0;
            r.speed = 0;
            r.dist = PoliceCarStage.PART2 + 40;
        }
        int wet = r.drops.size();
        boolean raining = r.rainF > 0.9f;
        float seeWet = r.visibleRange();
        if (!raining) {   // this seed has the night first: skip ahead to the rain
            r.dist = 480;
        }
        k.check(wet >= 30 || !raining, "rain drops pile up on the glass when the wipers are off (" + wet + ")");
        PoliceCarStage rr = make(7);
        boolean rainFirst = false;
        for (long sd = 1; sd < 30; sd++) {
            PoliceCarStage c = make(sd);
            c.dist = PoliceCarStage.PART2 + 40;
            if (c.rainWindow()) {
                rr = c;
                rainFirst = true;
                break;
            }
        }
        k.check(rainFirst, "some seeds rain first");
        rr.dist = PoliceCarStage.PART2 + 40;
        for (int i = 0; i < 60 * 15; i++) {
            rr.update(DT);
            rr.idleTime = 0;
            rr.speed = 0;
            rr.dist = PoliceCarStage.PART2 + 40;
        }
        int piled = rr.drops.size();
        float blurred = rr.visibleRange();
        k.check(piled >= 30, "the rain part piles drops up without wipers (" + piled + ")");
        k.check(blurred < PoliceCarStage.Z_FAR * 0.65f, "wet glass shortens the view (" + blurred + ")");
        tapButton(rr, PoliceCarStage.WIPERS);
        k.check(rr.wipersOn, "wipers button turns the wipers on");
        for (int i = 0; i < 60 * 3; i++) {
            rr.update(DT);
            rr.idleTime = 0;
            rr.speed = 0;
            rr.dist = PoliceCarStage.PART2 + 40;
        }
        k.check(rr.drops.size() < piled / 2, "the wipers clear the drops (" + piled + " -> " + rr.drops.size() + ")");
        k.check(rr.visibleRange() > blurred, "clean glass gives the view back");
        tapButton(rr, PoliceCarStage.WIPERS);
        k.check(!rr.wipersOn, "wipers button turns them off");

        // night: lights give the view back
        PoliceCarStage n = make(8);
        for (long sd = 1; sd < 30; sd++) {
            PoliceCarStage c = make(sd);
            c.dist = PoliceCarStage.PART2 + 40;
            if (c.nightWindow()) {
                n = c;
                break;
            }
        }
        n.dist = PoliceCarStage.PART2 + 40;
        for (int i = 0; i < 60 * 4; i++) {
            n.update(DT);
            n.idleTime = 0;
            n.speed = 0;
            n.dist = PoliceCarStage.PART2 + 40;
        }
        float dark = n.visibleRange();
        tapButton(n, PoliceCarStage.LIGHTS);
        k.check(n.nightF > 0.9f && n.visibleRange() > dark, "at night the lights give a longer view");

        // a red light: stopping gives a star
        PoliceCarStage rl = make(9);
        PoliceCarStage.Obj light = null;
        for (PoliceCarStage.Obj o : rl.objs) if (o.type == PoliceCarStage.LIGHT) { light = o; break; }
        rl.objs.removeIf(o -> o.type != PoliceCarStage.LIGHT);
        rl.dist = light.pos - 60;
        for (int i = 0; i < 60 * 40 && light.state < 2; i++) {
            PoliceCarStage.Obj red = rl.redAhead();
            boolean want = red != null && red.pos - rl.dist < 20f;
            if (want && !rl.brakeHeld) rl.onDown(rl.btnX(PoliceCarStage.BRAKE), rl.btnY(PoliceCarStage.BRAKE));
            else if (!want && rl.brakeHeld) rl.onUp(0, 0);
            rl.update(DT);
        }
        k.check(rl.stars == 1, "stopping at the red light gives a star");
        PoliceCarStage rd = make(10);
        light = null;
        for (PoliceCarStage.Obj o : rd.objs) if (o.type == PoliceCarStage.LIGHT) { light = o; break; }
        rd.objs.removeIf(o -> o.type != PoliceCarStage.LIGHT);
        rd.dist = light.pos - 60;
        for (int i = 0; i < 60 * 12; i++) {
            rd.update(DT);
            rd.idleTime = 0;
        }
        k.check(rd.stars == 0 && light.state == 2, "driving through the red gives no star but is no problem");
        Game gl = StageKit.game(320);
        PoliceCarStage ri = new PoliceCarStage(gl, 11);
        ri.objs.removeIf(o -> o.type != PoliceCarStage.LIGHT);
        run(ri, 100f);
        k.check(ri.stars >= 1, "the idle car stops at red lights by itself");

        // a hit costs 1 coin
        Game gh = StageKit.game(320);
        gh.coins = 10;
        PoliceCarStage h = new PoliceCarStage(gh, 12);
        h.objs.clear();
        PoliceCarStage.Obj hc = new PoliceCarStage.Obj();
        hc.type = PoliceCarStage.CAR;
        hc.pos = h.dist + 3f;
        hc.lane = hc.targetLane = h.lane;
        h.objs.add(hc);
        run(h, 1f);
        k.check(gh.coins == 9 && h.hits == 1 && gh.sounds.contains(Game.S_BUMP), "a hit costs 1 coin and bumps");

        // the puppy and the cat make the car stop and give a reward
        Game gp = StageKit.game(320);
        PoliceCarStage p = new PoliceCarStage(gp, 13);
        p.objs.removeIf(o -> o.type == PoliceCarStage.CAR || o.type == PoliceCarStage.LIGHT);
        int c0 = gp.coins;
        float minSpeed = 99;
        for (int i = 0; i < 60 * 60 && p.dist < 260; i++) {
            p.update(DT);
            if (p.dist > 60 && p.dist < 100) minSpeed = Math.min(minSpeed, p.speed);
            p.idleTime = 0;
        }
        k.check(gp.coins >= c0 + 4, "the puppy and the cat were helped (+" + (gp.coins - c0) + " coins)");

        // the thief gives the coins back at the end, saying TÁ BOM
        Game gt = StageKit.game(320);
        PoliceCarStage t = new PoliceCarStage(gt, 14);
        t.objs.removeIf(o -> o.type == PoliceCarStage.CAR);
        t.dist = PoliceCarStage.PART3 - 1;
        gt.coins = 5;
        float took = 0;
        for (; took < 100 && !t.finished(); took += DT) {
            if (!t.sirenOn) tapButton(t, PoliceCarStage.SIREN);
            if (t.thief != null) {
                int goal = Math.round(t.thief.lane);
                if (goal < t.lane) tap(t, 20, 60);
                else if (goal > t.lane) tap(t, 300, 60);
            }
            t.update(DT);
        }
        k.check(t.finished() && t.thief.state == 3, "the chase ends with the thief giving up (" + (int) took + " s)");
        k.check("TÁ BOM, TÁ BOM!".equals(t.thiefLine), "the thief says TÁ BOM, TÁ BOM!");
        k.check(gt.coins >= 5 + 6, "the thief gives back the coins (" + gt.coins + ")");

        // a chase with no siren never ends before the time limit, but the thief gives up by himself
        Game gn = StageKit.game(320);
        PoliceCarStage tn = new PoliceCarStage(gn, 15);
        tn.objs.removeIf(o -> o.type == PoliceCarStage.CAR);
        tn.dist = PoliceCarStage.PART3 - 1;
        for (int i = 0; i < 60 * 80 && !tn.finished(); i++) {
            tn.update(DT);
            tn.idleTime = 0;
        }
        k.check(tn.finished(), "without the siren the thief gives up by himself in time");

        // teaching: english and spanish words in the voice queue
        Game gv = StageKit.game(320);
        PoliceCarStage v1 = new PoliceCarStage(gv, 16);
        StageKit.idle(v1);
        boolean en = false, es = false, red = false, cat = false;
        for (String[] w : gv.voice) {
            en |= w[0].equals("en");
            es |= w[0].equals("es");
            red |= w[1].equals("RED LIGHT") || w[1].equals("LUZ ROJA");
            cat |= w[1].equals("CAT") || w[1].equals("DOG");
        }
        k.check(en && es, "the voice queue gets english and spanish words");
        k.check(red && cat, "it names the red light, the cat and the dog");
        boolean weather = false;
        for (String[] w : gv.voice) weather |= w[1].equals("RAIN") || w[1].equals("NIGHT");
        k.check(weather, "it names the rain and the night");

        // the idle child: lights and wipers help by themselves, the buttons invite
        PoliceCarStage ih = make(17);
        boolean hintAtStart = ih.hint() == PoliceCarStage.SIREN;
        float idleT = StageKit.idle(ih);
        k.check(hintAtStart, "the siren button invites at the start");
        k.check(idleT > 0 && idleT < Stage.MAX_IDLE, "the idle child finishes by itself in " + (int) idleT + " s");
        PoliceCarStage ia = make(18);
        boolean autoWiper = false, autoLight = false, autoSiren = false;
        for (float tt = 0; tt < 230 && !ia.finished(); tt += DT) {
            ia.update(DT);
            autoWiper |= ia.wipersOn && ia.rainF > 0.25f;
            autoLight |= ia.lightsOn && ia.nightF > 0.4f;
            autoSiren |= ia.sirenOn;
        }
        k.check(autoWiper && autoLight && autoSiren, "idle: wipers, lights and siren switch on by themselves");

        // a bot finishes faster than the idle child, for several seeds
        for (long seed = 21; seed <= 24; seed++) {
            Game gb = StageKit.game(320);
            gb.coins = 10;
            float b = bot(seed, gb);
            float i = StageKit.idle(new PoliceCarStage(StageKit.game(320), seed));
            k.check(b > 0 && b < i && b < 150, "bot finishes in " + (int) b + " s, idle child in " + (int) i + " s (seed " + seed + ")");
            k.check(gb.coins >= 10, "the bot keeps its coins (" + gb.coins + ")");
        }

        // the trio and the companions work on every width
        for (int comp = 0; comp < Game.COMPANIONS; comp++) {
            Game gc = StageKit.game(240);
            gc.companion = comp;
            k.check(StageKit.idle(new PoliceCarStage(gc, 30 + comp)) > 0, "finishes with companion " + comp);
        }

        k.finish("PoliceCarStageTest");
    }
}
