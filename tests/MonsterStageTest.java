package com.g12k.papai;

/** The monster hunt: taps, big monsters, stolen coins, waves, learning words, bot vs idle child. */
public final class MonsterStageTest {
    static final float DT = StageKit.DT;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        k.contract("monster", MonsterStage::new);
        tap(k);
        big(k);
        steal(k);
        power(k);
        jar(k);
        learning(k);
        botBeatsIdle(k);
        k.finish("MonsterStageTest");
    }

    static MonsterStage make(long seed) {
        return new MonsterStage(StageKit.game(320), seed);
    }

    static void run(MonsterStage s, float seconds) {
        for (float t = 0; t < seconds; t += DT) s.update(DT);
    }

    static void tap(StageKit k) {
        MonsterStage s = make(1);
        s.game.coins = 3;
        MonsterStage.Monster m = s.spawn(MonsterStage.SLIME, 0, false, 200);
        s.onDown(m.x, m.y);
        k.check(!s.monsters.contains(m) && s.game.coins == 4 && s.zapped == 1, "a tap on a monster removes it and gives a coin");
        k.check(s.shots.size() == 1 && s.game.sounds.contains(Game.S_BOING), "the shot travels and the pop makes a sound");
        MonsterStage.Monster far = s.spawn(MonsterStage.SLIME, 1, false, 250);
        s.onDown(100, 60);
        k.check(s.monsters.contains(far) && s.game.coins == 4, "a tap on empty air does nothing");
        k.check(s.music() == 1 && s.title().equals("CAÇA MONSTROS!"), "title and music");
    }

    static void big(StageKit k) {
        MonsterStage s = make(2);
        MonsterStage.Monster m = s.spawn(MonsterStage.JELLY, 2, true, 200);
        int hp = m.hp;
        k.check(hp >= 2, "a big monster needs more than one tap (" + hp + ")");
        s.onDown(m.x, m.y);
        k.check(s.monsters.contains(m) && s.game.coins == 0, "the first tap only bonks it");
        for (int i = 1; i < hp; i++) s.onDown(m.x, m.y);
        k.check(!s.monsters.contains(m) && s.monsters.size() == 2 && !s.monsters.get(0).big, "a big monster splits into 2 small ones");
        k.check(s.game.coins == 1, "the big one gives its coin when it pops");
    }

    static void steal(StageKit k) {
        MonsterStage s = make(3);
        s.game.coins = 5;
        MonsterStage.Monster m = s.spawn(MonsterStage.FUZZ, 3, false, MonsterStage.REACH_X + 9);
        run(s, 1f);
        k.check(s.game.coins == 4 && s.stolen == 1 && m.state == 1, "a monster that reaches the family takes 1 coin and flees");
        run(s, 6f);
        k.check(!s.monsters.contains(m) && s.game.coins == 4, "the thief bounces away and takes no more");
        MonsterStage z = make(3);
        z.game.coins = 0;
        z.spawn(MonsterStage.BAT, 0, true, MonsterStage.REACH_X + 9);
        run(z, 1f);
        k.check(z.game.coins == 0, "coins never go below zero");
    }

    static void power(StageKit k) {
        MonsterStage s = make(4);
        s.pickups.add(pickup(0, 150, 100));
        s.onDown(150, 100);
        k.check(s.powerT > 0 && s.pickups.isEmpty(), "the power star starts the big splash");
        s.spawn(MonsterStage.SLIME, 0, false, 200).y = 120;
        s.spawn(MonsterStage.SLIME, 1, false, 210).y = 120;
        s.onDown(205, 120);
        k.check(s.zapped == 2, "a splash tap pops every monster around");
    }

    static MonsterStage.Pickup pickup(int kind, float x, float y) {
        MonsterStage.Pickup p = new MonsterStage.Pickup();
        p.kind = kind; p.x = x; p.y = y; p.life = 7;
        return p;
    }

    static void jar(StageKit k) {
        MonsterStage s = make(5);
        s.spawn(MonsterStage.SLIME, 0, false, 160).y = 110;
        s.spawn(MonsterStage.FUZZ, 1, false, 190).y = 110;
        s.pickups.add(pickup(1, 175, 100));
        s.onDown(175, 100);
        run(s, 1.2f);
        k.check(s.zapped == 2 && s.monsters.isEmpty(), "the jar sucks nearby monsters away");
    }

    static void learning(StageKit k) {
        MonsterStage s = make(6);
        run(s, 3f);
        boolean color = false;
        for (String[] v : s.game.voice) if (v[0].equals("en") && v[1].equals("RED")) color = true;
        k.check(color && s.bannerColor == 0, "the first color is named aloud in English");
        boolean es = false;
        for (String[] v : s.game.voice) if (v[0].equals("es") && v[1].equals("ROJO")) es = true;
        k.check(es, "and in Spanish");
        MonsterStage w = make(6);
        w.wave = 2;
        w.waveActive = true;
        w.waveTotal = 1;
        w.waveSpawned = 1;
        w.update(DT);
        boolean count = false;
        for (String[] v : w.game.voice) if (v[1].equals("ONE, TWO, THREE")) count = true;
        k.check(count && w.countT > 0, "a cleared wave counts ONE, TWO, THREE");
    }

    static void botBeatsIdle(StageKit k) {
        float idle = StageKit.idle(make(7));
        MonsterStage b = make(7);
        float t = 0, next = 0;
        for (; t < Stage.MAX_IDLE && !b.finished(); t += DT) {
            next -= DT;
            if (next <= 0) {
                MonsterStage.Monster best = null;
                for (MonsterStage.Monster m : b.monsters) if (m.state == 0 && (best == null || m.x < best.x)) best = m;
                if (best != null) {
                    b.onDown(best.x, best.y);
                    next = 0.3f;
                }
            }
            b.update(DT);
        }
        System.out.println("idle " + (int) idle + " s, bot " + (int) t + " s, bot coins " + b.game.coins + ", stolen " + b.stolen);
        k.check(b.finished() && t < idle, "a tapping bot finishes faster than the idle child");
        k.check(t >= 50 && t <= 110 && idle <= 180, "it lasts about a minute or more for a player, idle still under 180 s");
        k.check(b.helperZaps == 0, "the helper stays out of the way while the child plays");
    }
}
