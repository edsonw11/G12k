package com.g12k.papai;

import java.util.List;

/** ESTOURA A LETRA / A PALAVRA: the contract of every bonus, the prompt, right and wrong pops, the cannon, idle help, the pools. */
public final class PopBonusTest {
    private static final String FONT_OK = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789 !?.,:ÀÁÂÃÉÊÍÓÔÕÚÇÑ";

    private static boolean fontSafe(String s) {
        for (char ch : s.toCharArray()) if (FONT_OK.indexOf(ch) < 0) return false;
        return true;
    }

    static Game game(int w, int chapter) {
        Game g = BonusKit.game(w);
        g.chapterNo = chapter;
        return g;
    }

    /** Runs the bonus until the answer floats high enough to be tapped, returns it. */
    static PopTarget answer(PopBonus b) {
        for (int i = 0; i < 600 && b.answerTarget() == null; i++) b.update(BonusKit.DT);
        return b.answerTarget();
    }

    /** Taps a target and runs the bonus until the shot lands (or never). */
    static void tap(PopBonus b, PopTarget t) {
        b.gun.cooldown = 0;
        b.onDown(t.x, t.y);
        for (int i = 0; i < 120 && !b.gun.shots.isEmpty(); i++) b.update(BonusKit.DT);
    }

    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("pop", PopBonus::new);

        // the bonus is registered everywhere it must be
        k.check(Bonuses.POP == 18, "POP is the last kind");
        k.check(Bonuses.in(Bonuses.SCHOOL, Bonuses.POP) && Bonuses.in(Bonuses.SECRET, Bonuses.POP), "POP is in the school pool and the secret pool");
        k.check(Bonuses.create(Bonuses.POP, BonusKit.game(320), 1) instanceof PopBonus, "Bonuses.create makes it");
        for (int kind : Bonuses.SECRET) k.check(!Bonuses.in(new int[]{Bonuses.WAKE, Bonuses.SLEEP, Bonuses.LUNCH, Bonuses.DINNER}, kind), "secret pool kind " + kind + " is a learning or pop screen");

        // the prompt and the title follow the chapter
        for (int ch = 1; ch <= Chapter.COUNT; ch++) {
            for (long seed = 1; seed <= 8; seed++) {
                PopBonus b = new PopBonus(game(320, ch), seed);
                boolean letters = ch <= 2;
                k.check(b.prompt().startsWith(letters ? "ESTOURE A LETRA " : "ESTOURE A PALAVRA ") && fontSafe(b.prompt()) && b.prompt().length() <= 30,
                        "ch" + ch + " seed " + seed + " prompt: " + b.prompt());
                k.check(b.title().equals(letters ? "ESTOURA A LETRA!" : "ESTOURA A PALAVRA!"), "title: " + b.title());
            }
        }
        PopBonus l = new PopBonus(game(320, 1), 1);
        k.check(l.prompt().equals("ESTOURE A LETRA " + l.rules.answer().label), "a letter prompt names the letter");
        PopBonus w = new PopBonus(game(320, 3), 1);
        k.check(w.prompt().equals("ESTOURE A PALAVRA " + PopTargetRules.key(w.rules.answer())), "a word prompt names the foreign word");

        // a right pop makes progress, burst and voice
        PopBonus b = new PopBonus(game(320, 1), 5);
        PopTarget a = answer(b);
        float p0 = b.progress();
        b.game.sounds.clear();
        b.game.voice.clear();
        tap(b, a);
        k.check(a.popped && b.progress() > p0 && b.rightPops == 1 && b.rules.hits() == 1, "tapping the answer pops it and makes progress");
        k.check(!b.gun.bits.isEmpty(), "a right pop bursts into confetti");
        k.check(!b.game.voice.isEmpty(), "the voice says the popped item");
        k.check(b.wrongPops == 0 && b.wrongTime == 0, "no wrong message after a right pop");

        // a wrong pop only wobbles: no progress, same prompt, the message shows, it never pops
        PopBonus wb = new PopBonus(game(320, 1), 6);
        answer(wb);
        PopTarget wrong = null;
        for (PopTarget t : wb.field.targets) if (!wb.rules.isAnswer(t.item)) wrong = t;
        String prompt = wb.prompt();
        float before = wb.progress();
        tap(wb, wrong);
        k.check(wrong != null && wb.wrongPops == 1, "a wrong target wobbles");
        k.check(wb.progress() == before && wb.prompt().equals(prompt) && wb.wrongPops == 1 && wb.wrongTime > 0, "a wrong pop changes nothing but shows TENTE OUTRA");
        k.check(!wrong.popped, "a wrong target stays");
        tap(wb, wrong);
        tap(wb, wrong);
        k.check(wb.glow(), "after wrong pops in a row the answer glows");

        // two rounds of 3: progress steps, never goes back, the round dot moves, the screen ends
        PopBonus full = new PopBonus(game(320, 1), 9);
        float last = 0;
        boolean mono = true;
        int pops = 0;
        for (int i = 0; i < 6 * 40 && !full.done(); i++) {
            PopTarget t = answer(full);
            if (t == null) break;
            tap(full, t);
            pops++;
            mono &= full.progress() >= last;
            last = full.progress();
            if (pops == 3) k.check(full.round() == 1 && full.roundFlash > 0, "after 3 pops round 2 starts with a flash");
        }
        for (int i = 0; i < 5; i++) full.update(BonusKit.DT);
        k.check(full.done() && pops == 6 && mono, "6 right pops (2 rounds of 3) finish the screen (" + pops + ")");

        // the cannon has a cooldown, a tap on nothing near still aims, taps under the title do nothing
        PopBonus c = new PopBonus(game(240, 1), 2);
        answer(c);
        c.onDown(120, 100);
        int shots = c.gun.shots.size();
        c.onDown(120, 100);
        k.check(shots == 1 && c.gun.shots.size() == 1, "the cannon cools down between shots");
        PopBonus top = new PopBonus(game(240, 1), 2);
        top.onDown(120, 5);
        k.check(top.gun.shots.isEmpty(), "a tap in the title bar fires nothing");

        // idle: the hint shows, the targets get calmer, the prompt is repeated, help() finishes it
        PopBonus idle = new PopBonus(game(320, 4), 3);
        for (float t = 0; t < 7f; t += BonusKit.DT) idle.update(BonusKit.DT);
        k.check(idle.glow() && idle.answerTarget() != null, "an idle child sees the glowing answer");
        int said = idle.game.voice.size();
        for (float t = 0; t < 20f && !idle.done(); t += BonusKit.DT) idle.update(BonusKit.DT);
        k.check(said >= 2 && idle.game.voice.size() > said || idle.done(), "the prompt is repeated aloud while the child waits");
        float t = BonusKit.idleUntilDone(new PopBonus(game(320, 5), 4), 150);
        k.check(t > 0, "help() finishes an idle screen (" + (int) t + " s)");

        // voice languages follow the chapter
        PopBonus es = new PopBonus(game(320, 4), 1);
        for (float s = 0; s < 1.5f; s += BonusKit.DT) es.update(BonusKit.DT);
        boolean spanish = false;
        for (String[] v : es.game.voice) spanish |= "es".equals(v[0]);
        k.check(spanish, "chapter 4 says the Spanish word");

        // nothing is ever outside the play area under the title
        boolean inside = true;
        for (int ch = 1; ch <= 5; ch++) {
            PopBonus x = new PopBonus(game(240, ch), ch);
            for (int i = 0; i < 600; i++) {
                x.update(BonusKit.DT);
                for (PopTarget tg : x.field.targets) inside &= tg.x > 0 && tg.x < 240;
            }
        }
        k.check(inside, "targets stay inside 240 wide");
        k.finish("PopBonusTest");
    }
}
