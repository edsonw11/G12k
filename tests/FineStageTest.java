package com.g12k.papai;

/** The fine cutscene: the steps in order, taps speed it up, the vehicles honk, the coins are never touched. */
public final class FineStageTest {
    static final float DT = StageKit.DT;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        k.contract("fine", FineStage::new);
        k.contract("fine fusca", (g, seed) -> new FineStage(g, seed, true));
        order(k, false, Game.C_PAPAI);
        order(k, true, Game.C_MAMAE);
        order(k, false, Game.C_TRIO);
        tapsAreFaster(k);
        honks(k);
        learning(k);
        k.finish("FineStageTest");
    }

    static Game game(int companion, int w) {
        Game g = StageKit.game(w);
        g.coins = 20;
        g.companion = companion;
        return g;
    }

    static void order(StageKit k, boolean fusca, int companion) {
        String tag = (fusca ? "fusca" : "truck") + " companion " + companion;
        Game g = game(companion, 320);
        FineStage s = new FineStage(g, 5, fusca);
        k.check(s.people == (companion == Game.C_TRIO ? 3 : 2), tag + ": the right number of passengers");
        int last = 0;
        boolean ordered = true, coinsOk = true;
        float[] at = new float[FineStage.STEPS];
        boolean sawOfficerOut = false, sawAllOut = false, sawTicket = false, sawTilt = false, towedAway = false, sirenWhileLights = true;
        float t = 0;
        for (; t < 40 && !s.finished(); t += DT) {
            s.update(DT);
            if (s.step != last) {
                if (s.step != last + 1) ordered = false;
                last = s.step;
                at[s.step] = t;
            }
            if (g.coins != 20) coinsOk = false;
            if (s.siren() != (s.lights && !s.finished())) sirenWhileLights = false;
            if (s.step == FineStage.OFFICER_OUT && s.officerShown) sawOfficerOut = true;
            if (s.step == FineStage.TICKET) {
                boolean all = true;
                for (boolean o : s.pOut) all &= o;
                if (all) sawAllOut = true;
                if (s.ticketOn) sawTicket = true;
            }
            if (s.step == FineStage.HOOK && s.carTilt > 8f) sawTilt = true;
            if (s.step == FineStage.FAREWELL && s.carL > s.viewW && s.policeL > s.viewW) towedAway = true;
            if (s.step == FineStage.ARRIVE && (s.officerShown || s.towOn)) ordered = false;
            if (s.step < FineStage.PASSENGERS_OUT) for (boolean o : s.pOut) if (o) ordered = false;
            if (s.step < FineStage.TOW_ARRIVE && s.towOn) ordered = false;
        }
        k.check(s.finished() && last == FineStage.STEPS - 1, tag + ": ran through every step and finished (" + (int) t + " s)");
        k.check(ordered, tag + ": the steps happen in order");
        k.check(t >= 16 && t <= 24, tag + ": lasts about 16 to 24 s (" + t + ")");
        k.check(sawOfficerOut && sawAllOut && sawTicket && sawTilt && towedAway, tag + ": officer out, passengers out, ticket, car lifted, towed away");
        k.check(coinsOk && g.coins == 20, tag + ": never changes the coins");
        k.check(sirenWhileLights, tag + ": the siren sounds exactly while the lights flash");
        k.check(s.progress() >= 0.999f, tag + ": progress reaches 1");
    }

    static float run(boolean tap, long seed) {
        FineStage s = new FineStage(game(Game.C_PAPAI, 320), seed);
        float t = 0;
        float since = 1f;
        for (; t < 40 && !s.finished(); t += DT) {
            since += DT;
            if (tap && since > 0.25f) {
                s.onDown(200, 20);
                since = 0;
            }
            s.update(DT);
        }
        return s.finished() ? t : -1;
    }

    static void tapsAreFaster(StageKit k) {
        float idle = run(false, 3), tapped = run(true, 3);
        k.check(tapped > 0 && tapped < idle * 0.6f, "tapping finishes much sooner than waiting (" + tapped + " vs " + idle + ")");
        FineStage s = new FineStage(game(Game.C_PAPAI, 320), 3);
        s.onDown(10, 10);
        k.check(s.rate() > 2f && !s.sparks.isEmpty() && !s.idle(), "a tap speeds up the step and gives a sparkle");
        s.update(DT);
        for (int i = 0; i < 400; i++) s.update(DT);
        k.check(s.rate() < 1.3f, "the speed up fades away");
    }

    static void honks(StageKit k) {
        Game g = game(Game.C_PAPAI, 320);
        FineStage s = new FineStage(g, 1);
        for (float t = 0; t < 2.6f; t += DT) s.update(DT);
        g.sounds.clear();
        s.onDown(s.policeL + 20, FineStage.BASE - 10);
        k.check(g.sounds.contains(Game.S_POLICE), "tapping the police car plays the police sound");
        while (s.step < FineStage.TOW_ARRIVE) s.update(DT);
        for (float t = 0; t < 1.2f; t += DT) s.update(DT);
        for (int i = 0; i < 60; i++) s.update(DT);
        g.sounds.clear();
        s.update(DT);
        g.sounds.clear();
        s.onDown(s.towX + 30, s.towY - 10);
        k.check(g.sounds.contains(Game.S_HONK), "tapping the tow truck plays the honk");
        k.check(g.coins == 20, "honking costs nothing");
    }

    static void learning(StageKit k) {
        Game g = game(Game.C_PAPAI, 320);
        FineStage s = new FineStage(g, 1);
        while (s.step < FineStage.OFFICER_OUT) s.update(DT);
        boolean police = false, tow = false;
        for (String[] v : g.voice) if (v[1].equals("POLICE") || v[1].equals("POLICÍA")) police = true;
        k.check(police, "says POLICE and POLICÍA when the officer appears");
        while (s.step < FineStage.TOW_ARRIVE) s.update(DT);
        for (String[] v : g.voice) if (v[1].equals("TOW TRUCK") || v[1].equals("GRÚA")) tow = true;
        k.check(tow, "says TOW TRUCK and GRÚA when the tow truck appears");
        k.check(s.title().equals("MULTA!") && s.music() == 0, "title and music");
    }
}
