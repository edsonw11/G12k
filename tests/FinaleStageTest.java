package com.g12k.papai;

import com.g12k.papai.FinaleStage.Step;
import com.g12k.papai.finale.CreditsRoll;
import com.g12k.papai.finale.PlayAgainChoice;
import com.g12k.papai.progress.CheckpointCodec;
import com.g12k.papai.progress.ProgressStore;

import java.util.HashMap;
import java.util.Map;

/**
 * The finale of the week: stage contract, each step, and the whole flow in strict mode: boss done -> school entrance ->
 * party -> credits -> play again, yes (new week, checkpoints gone, coins kept) and no (title).
 */
public final class FinaleStageTest {
    static final float DT = StageKit.DT;

    private static final class MemoryStore implements ProgressStore {
        final Map<String, String> map = new HashMap<>();

        public String get(String key) {
            return map.get(key);
        }

        public void put(String key, String value) {
            map.put(key, value);
        }
    }

    private static void run(Game g, float seconds) {
        for (float t = 0; t < seconds; t += DT) g.update(DT);
    }

    private static void waitPassage(Game g) {
        for (int i = 0; i < 600 && g.transition.active(); i++) g.update(DT);
    }

    /** Chapter 5 on the map with ESCOLA next, strict, then ENTRAR; plays the crossing and the boss (defeated at once) up to the finale. */
    private static Game atFinale(MemoryStore store) {
        Game g = MapBot.toMap(Game.C_PAPAI);
        g.bonuses.rnd = new java.util.Random(4);
        g.bonuses.on = false;
        g.strict = true;
        g.goals.attachStore(store);
        g.devOpenSecretMap(Chapter.COUNT);
        int school = Chapter.of(Chapter.COUNT).indexOf(NodeKind.SCHOOL);
        if (!MapBot.enter(g, school)) throw new IllegalStateException("cannot enter ESCOLA");
        boolean bossDown = false;
        for (float t = 0; t < 900 && !(g.stage instanceof FinaleStage); t += DT) {
            if (g.stage instanceof BossStage && !bossDown && !g.stage.finished()) {
                ((BossStage) g.stage).startDefeatForTest();
                bossDown = true;
            }
            if (g.stage != null) g.onUp();
            g.update(DT);
        }
        waitPassage(g);
        return g;
    }

    public static void main(String[] args) {
        StageKit k = new StageKit();
        k.contract("finale", FinaleStage::new);

        // the group photo: the boy, his little friends, the teachers and the one who came with him, nobody twice
        for (int who = 0; who < Game.COMPANIONS; who++) {
            int[] grp = FinaleStage.photoGroup(who);
            java.util.Set<Integer> seen = new java.util.HashSet<>();
            boolean unique = true, boy = false, friends = false, teachers = false;
            for (int p : grp) {
                unique &= seen.add(p);
                boy |= p == -1;
                friends |= p == Game.C_PEDRO || p == Game.C_BIA;
                teachers |= p == Game.C_MAMAE || p == Game.C_TIA;
            }
            k.check(unique && boy && friends && teachers, "finale: the group photo has the boy, friends and teachers once each (companion " + who + ")");
        }
        k.check(Stages.label(Stages.FINALE).equals("A FESTA FINAL") && Stages.create(Stages.FINALE, StageKit.game(320), 1) instanceof FinaleStage, "finale: it is a listed stage with a name");

        // the steps, one by one
        {
            Game g = StageKit.game(320);
            FinaleStage s = new FinaleStage(g, 5);
            k.check(s.step == Step.ENTER && s.title().equals("A FESTA!"), "finale: starts with the walk into the school");
            run(s, FinaleStage.ENTER_TIME + 0.1f);
            k.check(s.step == Step.CELEBRATE, "finale: the entrance leads to the party by itself");
            s.onDown(100, 90);
            k.check(s.party.taps() == 1 && g.sounds.contains(Game.S_HOORAY), "finale: a tap in the party throws confetti and cheers");
            for (int i = 0; i < 4; i++) s.onDown(60 + i * 40, 80);
            run(s, 0.1f);
            k.check(s.party.state() == com.g12k.papai.finale.CelebrationRules.State.PHOTO && g.sounds.contains(Game.S_UNLOCK), "finale: enough taps take the photo");
            run(s, 4f);
            k.check(s.step == Step.CREDITS, "finale: after the photo the credits roll");
            float before = s.credits.scroll();
            s.onDown(100, 100);
            run(s, 1f);
            k.check(s.credits.fast() && s.credits.scroll() - before > CreditsRoll.FAST - 1, "finale: a tap speeds the credits up");
            s.onDown(100, 100);
            run(s, 0.1f);
            k.check(s.step == Step.ASK && !s.finished(), "finale: a second tap skips to the question");
            s.onDown(5, 5);
            k.check(!s.ask.decided(), "finale: a tap off the buttons answers nothing");
            float[] y = PlayAgainChoice.yesRect(320);
            s.onDown(y[0] + 5, y[1] + 5);
            run(s, 0.1f);
            k.check(s.finished() && g.finaleReplay, "finale: SIM finishes it and asks for a new week");
        }
        {
            Game g = StageKit.game(320);
            FinaleStage s = new FinaleStage(g, 5);
            s.jumpTo(Step.ASK);
            float[] n = PlayAgainChoice.noRect(320);
            s.onDown(n[0] + 5, n[1] + 5);
            run(s, 0.1f);
            k.check(s.finished() && !g.finaleReplay, "finale: NÃO finishes it and asks for the title");
        }
        {
            Game g = StageKit.game(320);
            FinaleStage s = new FinaleStage(g, 5);
            s.jumpTo(Step.CREDITS);
            k.check(s.step == Step.CREDITS && s.credits.scroll() > 0, "finale: the dev jump to the credits shows them already rolling");
            s.jumpTo(Step.CELEBRATE);
            k.check(!s.party.pieces().isEmpty(), "finale: the dev jump to the party shows confetti");
        }

        // the whole flow in strict mode: yes
        {
            MemoryStore store = new MemoryStore();
            CheckpointCodec.save(store, 5, 1, 1, 3);
            Game g = atFinale(store);
            k.check(g.stage instanceof FinaleStage, "flow: the boss leads straight to the finale, not to the gate");
            FinaleStage s = (FinaleStage) g.stage;
            k.check(s.step == Step.ENTER, "flow: the finale opens with the school entrance");
            g.coins = 42;
            int best = g.bestChapter;
            run(g, FinaleStage.ENTER_TIME + 0.2f);
            k.check(s.step == Step.CELEBRATE, "flow: the entrance leads to the party");
            for (int i = 0; i < 5; i++) g.onDown(60 + i * 30, 80);
            run(g, 5f);
            k.check(s.step == Step.CREDITS, "flow: the party leads to the credits");
            g.onDown(100, 100);
            g.onDown(100, 100);
            run(g, 0.2f);
            k.check(s.step == Step.ASK, "flow: the credits lead to the question");
            float[] y = PlayAgainChoice.yesRect(g.viewW);
            g.onDown(y[0] + 5, y[1] + 5);
            run(g, Game.STAGE_CELEBRATION + 0.5f);
            waitPassage(g);
            run(g, 0.5f);
            boolean cleared = true;
            for (int f : g.flags) cleared &= f == 0;
            k.check(g.mode == Game.Mode.MAP && g.chapterNo == 1 && cleared, "flow: yes opens the map of the first phase with a clean week");
            k.check(CheckpointCodec.load(store, 5, 1) == null && g.goals.savedFor(5, 1) == null, "flow: yes clears the checkpoints, saved ones too");
            k.check(g.coins == 42 && g.bestChapter == best, "flow: yes keeps the coins and the phases reached");
        }
        // no
        {
            MemoryStore store = new MemoryStore();
            Game g = atFinale(store);
            FinaleStage s = (FinaleStage) g.stage;
            s.jumpTo(Step.ASK);
            float[] n = PlayAgainChoice.noRect(g.viewW);
            g.onDown(n[0] + 5, n[1] + 5);
            run(g, Game.STAGE_CELEBRATION + 0.5f);
            waitPassage(g);
            run(g, 0.5f);
            k.check(g.mode == Game.Mode.TITLE && g.stage == null, "flow: no goes back to the title");
        }
        // the child who never touches the screen ends on the title too
        {
            Game g = atFinale(new MemoryStore());
            for (float t = 0; t < 200 && g.mode == Game.Mode.PLAY; t += DT) g.update(DT);
            k.check(g.mode == Game.Mode.TITLE, "flow: a child who never touches it ends on the title");
        }
        k.finish("FinaleStageTest");
    }

    private static void run(Stage s, float seconds) {
        for (float t = 0; t < seconds; t += DT) s.update(DT);
    }
}
