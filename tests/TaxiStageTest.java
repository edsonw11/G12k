package com.g12k.papai;

import com.g12k.papai.racing.RaceEvent;
import com.g12k.papai.racing.RaceObstacle;
import com.g12k.papai.racing.TaxiRaceRules;

import java.util.HashSet;
import java.util.Set;

/** The taxi race stage: boarding, touch controls, hits and coins, autopilot, the drop off words in English and Spanish, bot against idle. */
public final class TaxiStageTest {
    static final float DT = StageKit.DT;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        k.contract("taxi", TaxiStage::new);
        boarding(k);
        oneBubbleAtATime(k);
        controls(k);
        boostButton(k);
        hitsAndCoins(k);
        animalNames(k);
        autopilot(k);
        dropOff(k);
        learning(k);
        layout(k);
        botBeatsIdle(k);
        k.finish("TaxiStageTest");
    }

    static TaxiStage make(long seed) {
        return new TaxiStage(StageKit.game(320), seed);
    }

    /** One frame: the stage and its speech bubbles, as Game.update runs them. */
    static void step(TaxiStage s) {
        s.update(DT);
        s.game.speech.update(DT);
    }

    static void run(TaxiStage s, float seconds) {
        for (float t = 0; t < seconds; t += DT) step(s);
    }

    static TaxiStage riding(long seed) {
        TaxiStage s = make(seed);
        run(s, TaxiStage.BOARD_TIME + 0.2f);
        return s;
    }

    static void boarding(StageKit k) {
        TaxiStage s = make(3);
        k.check(s.boarding && !s.riding && s.carX() == 0f, "the stage starts at the curb with the passenger waiting");
        s.onDown(160, 60);
        run(s, 0.8f);
        k.check(s.boarding && s.carX() == 0f && s.race.lane() == 1, "the car does not move while the passenger boards, and a tap is ignored");
        run(s, 1f);
        k.check(s.riding && !s.boarding && s.game.sounds.contains(Game.S_DOORBELL), "the passenger sits down (ding) and the race starts");
        k.check(s.bubble.isEmpty() && !s.game.speech.isEmpty(), "the passenger waits while the boy talks");
        run(s, 1f);
        k.check(s.carX() > 30f && s.engine() && s.music() == 1, "then the car drives by itself with engine sound");
        k.check(s.title().equals("CORRIDA DO TÁXI!"), "the title is in Portuguese");
    }

    /** The passenger line waits for the boy's talk bubble: the bubbles never overlap, and the line still comes. */
    static void oneBubbleAtATime(StageKit k) {
        TaxiStage s = make(3);
        boolean overlap = false, lineSeen = false;
        float lineAt = 0;
        for (float t = 0; t < 12f; t += DT) {
            step(s);
            if (s.bubbleT > 0 && s.bubble.equals(s.line)) {
                if (!lineSeen) lineAt = t;
                lineSeen = true;
                overlap |= !s.game.speech.isEmpty();
            }
        }
        k.check(lineSeen && !overlap, "one bubble at a time: the passenger line never shows over the boy's talk");
        k.check(lineSeen && lineAt > TaxiStage.BOARD_TIME + 1.4f, "the passenger line comes after the boy's bubbles (at " + (int) lineAt + " s)");
    }

    static void controls(StageKit k) {
        TaxiStage s = riding(1);
        float carY = TaxiStage.laneY(s.race.lanePos()) - 14f;
        s.onDown(200, carY - 30);
        s.onUp(200, carY - 30);
        k.check(s.race.lane() == 0, "tapping above the car moves one lane up");
        run(s, 0.4f);
        float cy0 = TaxiStage.laneY(s.race.lanePos()) - 14f;
        s.onDown(200, cy0 + 40);
        s.onUp(200, cy0 + 40);
        k.check(s.race.lane() == 1, "tapping below the car moves one lane down");
        run(s, 0.4f);
        float cy1 = TaxiStage.laneY(s.race.lanePos()) - 14f;
        s.onDown(60, cy1);
        s.onUp(60, cy1);
        k.check(s.race.lane() == 1, "tapping on the car changes nothing");
        // swipes
        float on = TaxiStage.laneY(s.race.lanePos()) - 14f;
        s.onDown(120, on);
        s.onMove(120, on + 20);
        s.onUp(120, on + 20);
        k.check(s.race.lane() == 2, "swiping down moves one lane down");
        run(s, 0.4f);
        on = TaxiStage.laneY(s.race.lanePos()) - 14f;
        s.onDown(120, on);
        s.onMove(120, on - 20);
        s.onUp(120, on - 20);
        k.check(s.race.lane() == 1, "swiping up moves one lane up");
        run(s, 0.4f);
        on = TaxiStage.laneY(s.race.lanePos()) - 14f;
        s.onDown(120, on);
        s.onMove(120, on + 5);
        s.onUp(120, on + 5);
        k.check(s.race.lane() == 1, "a tiny drag is not a swipe");
        // the cooldown
        TaxiStage c = riding(2);
        c.onDown(200, 20);
        c.onUp(200, 20);
        c.onDown(200, 20);
        c.onUp(200, 20);
        k.check(c.race.lane() == 0, "two quick taps move only one lane (cooldown)");
        run(c, 0.1f);
        k.check(c.game.sounds.contains(Game.S_WHOOSH), "a lane change whooshes");
        TaxiStage e = make(1);
        k.check(!e.engine(), "no engine sound at the curb");
    }

    static void boostButton(StageKit k) {
        TaxiStage s = riding(5);
        float[] b = s.boostRect();
        float bx = b[0] + b[2] / 2, by = b[1] + b[3] / 2;
        k.check(b[0] + b[2] <= s.viewW && b[1] + b[3] <= 180 && b[0] > s.viewW / 2f, "the boost button is inside the screen, on the right");
        run(s, 1f);
        float v0 = s.race.speed();
        s.onDown(bx, by);
        run(s, 0.8f);
        k.check(s.boostHeld && s.race.boosting() && s.race.speed() > v0 + 20f && s.race.lane() == 1, "holding the boost button speeds up and does not change lane");
        k.check(s.game.sounds.contains(Game.S_DASH), "the boost has its sound");
        s.onUp(bx, by);
        run(s, 0.1f);
        k.check(!s.race.boosting() && !s.boostHeld, "letting go ends the boost");
        s.onDown(bx, by);
        run(s, 0.3f);
        k.check(!s.race.boosting(), "the boost does not start again during the cooldown");
        s.onUp(bx, by);
        // taps elsewhere never boost
        TaxiStage t = riding(5);
        t.onDown(t.viewW / 2f, 100);
        run(t, 0.5f);
        k.check(!t.race.boosting() && t.hold, "a finger in the middle of the screen does not boost");
    }

    static void hitsAndCoins(StageKit k) {
        // a child who steers into everything: coins go down by 1 or 2 per hit but never below zero, the race goes on
        for (long seed = 1; seed <= 4; seed++) {
            TaxiStage s = make(seed);
            s.game.coins = 3;
            run(s, TaxiStage.BOARD_TIME + 0.1f);
            int low = 99;
            for (float t = 0; t < 200f && !s.finished(); t += DT) {
                s.idle = 0;
                s.hold = true;
                TaxiRaceRulesTest.stubborn(s.race);
                step(s);
                low = Math.min(low, s.game.coins);
            }
            k.check(s.hits >= 3 && low >= 0 && s.finished(), "seed " + seed + ": " + s.hits + " hits, coins never below zero (lowest " + low + "), and the stage still ends");
        }
        TaxiStage s = riding(6);
        s.game.coins = 10;
        s.game.sounds.clear();
        int before = 0;
        for (float t = 0; t < 100f && s.hits == 0; t += DT) {
            s.idle = 0;
            TaxiRaceRulesTest.stubborn(s.race);
            before = s.game.coins;
            step(s);
        }
        int cost = before - s.game.coins;
        k.check(s.hits == 1 && cost >= 1 && cost <= 2 && s.wobbleT > 0 && s.game.sounds.contains(Game.S_BUMP), "one hit costs " + cost + " coin(s), wobbles the car and bumps");
        k.check(!s.pops.isEmpty() && s.pops.get(0).text.startsWith("BUM!"), "a floating text shows the cost");
        // coins
        TaxiStage c = riding(4);
        int c0 = c.game.coins;
        for (RaceObstacle o : c.race.obstacles()) o.spent = true;
        for (float t = 0; t < 200f && !c.finished(); t += DT) {
            c.idle = 0;
            step(c);
        }
        k.check(c.coinsTaken > 0 && c.game.coins >= c0 + c.coinsTaken, "coins on the road pay one each (" + c.coinsTaken + ")");
    }

    static boolean said(TaxiStage s, String lang, String text) {
        for (String[] v : s.game.voice) if (v[0].equals(lang) && v[1].equals(text)) return true;
        return false;
    }

    static void animalNames(StageKit k) {
        Set<Integer> seen = new HashSet<>();
        for (long seed = 1; seed <= 12; seed++) {
            TaxiStage s = riding(seed);
            for (float t = 0; t < 200f && !s.finished(); t += DT) {
                s.idle = 0;
                step(s);
                if (s.nameKind >= 0 && !seen.contains(s.nameKind)) {
                    seen.add(s.nameKind);
                    k.check(said(s, "en", TaxiStage.ANIMAL_EN[s.nameKind]) && said(s, "es", TaxiStage.ANIMAL_ES[s.nameKind]) && s.nameT > 0,
                        "the phone says " + TaxiStage.ANIMAL_EN[s.nameKind] + " and " + TaxiStage.ANIMAL_ES[s.nameKind] + " when it starts to cross");
                }
            }
        }
        k.check(seen.size() == TaxiStage.ANIMALS, "every crossing animal shows up across the seeds " + seen);
        k.check(TaxiStage.label(TaxiStage.GIRAFFE).equals("GIRAFFE - JIRAFA") && TaxiStage.label(TaxiStage.HIPPO).equals("HIPPO - HIPOPÓTAMO")
            && TaxiStage.label(TaxiStage.LION).equals("LION - LEÓN") && TaxiStage.label(TaxiStage.DUCK).equals("DUCK - PATO")
            && !TaxiStage.label(TaxiStage.HIPPO).contains("/"), "the on screen names use a dash, never a slash");
    }

    static void autopilot(StageKit k) {
        TaxiStage s = riding(2);
        run(s, 1f);
        k.check(!s.auto, "the autopilot waits a few idle seconds");
        // a finger that touches resets the wait
        s.onDown(250, 100);
        s.onUp(250, 100);
        run(s, 2f);
        k.check(!s.auto, "touching resets the wait");
        run(s, 3f);
        k.check(s.auto, "after the idle seconds the autopilot is on");
        int hitsAuto = 0, hitsNone = 0;
        for (long seed = 1; seed <= 6; seed++) {
            TaxiStage a = make(seed);
            for (float t = 0; t < 200f && !a.finished(); t += DT) step(a);
            hitsAuto += a.hits;
            TaxiStage n = riding(seed);
            for (float t = 0; t < 200f && !n.finished(); t += DT) {
                n.idle = 0;
                step(n);
            }
            hitsNone += n.hits;
        }
        k.check(hitsAuto < hitsNone, "the autopilot dodges: fewer hits than driving with no steering (" + hitsAuto + " against " + hitsNone + ")");
    }

    static void dropOff(StageKit k) {
        TaxiStage s = riding(4);
        s.game.voice.clear();
        k.check(!said(s, "en", TaxiStage.EN[s.destId]) && !said(s, "es", TaxiStage.ES[s.destId]), "the place is not named before the end");
        int before = s.game.coins;
        for (float t = 0; t < 200f && !s.finished(); t += DT) {
            s.idle = 0;
            TaxiRaceRulesTest.bot(s.race, false);
            step(s);
        }
        int hits = s.hits;
        k.check(s.finished() && s.progress() == 1f && !s.riding && s.lastGain >= 3, "arriving drops the passenger and pays (" + s.lastGain + ")");
        k.check(said(s, "en", TaxiStage.EN[s.destId]) && said(s, "es", TaxiStage.ES[s.destId]) && s.learnId == s.destId && s.learnT > 0,
            "the place is said in English and Spanish and shown (" + TaxiStage.EN[s.destId] + ")");
        int said = 0;
        for (String[] v : s.game.voice) if (v[1].equals(TaxiStage.EN[s.destId])) said++;
        k.check(said == 1, "the English word is said once");
        k.check(s.game.speech.current() != null || !s.game.sounds.isEmpty(), "the boy talks and the stage celebrates at the end");
        TaxiStage clean = riding(4);
        for (RaceObstacle o : clean.race.obstacles()) o.spent = true;
        for (float t = 0; t < 200f && !clean.finished(); t += DT) {
            clean.idle = 0;
            step(clean);
        }
        k.check(clean.hits == 0 && clean.lastGain >= 5, "a clean ride pays more than a bumpy one (" + clean.lastGain + ")");
        k.check(s.game.coins >= before - 2 * hits, "the coins stay sane (" + before + " to " + s.game.coins + ")");
    }

    static void learning(StageKit k) {
        Set<Integer> seen = new HashSet<>();
        for (long seed = 1; seed <= 24; seed++) seen.add(make(seed).destId);
        k.check(seen.size() == TaxiStage.IDS, "every place can be the destination, taught in English and Spanish");
        k.check(TaxiStage.EN[TaxiStage.BAKERY].equals("BAKERY") && TaxiStage.ES[TaxiStage.BAKERY].equals("PANADERÍA")
            && TaxiStage.ES[TaxiStage.PARK].equals("PARQUE") && TaxiStage.ES[TaxiStage.SCHOOL].equals("ESCUELA")
            && TaxiStage.ES[TaxiStage.ZOO].equals("ZOOLÓGICO") && TaxiStage.ES[TaxiStage.BEACH].equals("PLAYA")
            && TaxiStage.EN[TaxiStage.HOSPITAL].equals("HOSPITAL") && TaxiStage.ES[TaxiStage.HOSPITAL].equals("HOSPITAL"), "the six names are right");
        Set<String> trips = new HashSet<>();
        for (long seed = 1; seed <= 12; seed++) {
            TaxiStage s = make(seed);
            trips.add(s.destId + "/" + s.ptype);
        }
        k.check(trips.size() >= 8, "destination and passenger vary across seeds (" + trips.size() + " of 12)");
        TaxiStage s = make(9);
        k.check(s.places.get(0).id == s.destId && s.places.get(0).x > TaxiRaceRules.LENGTH, "the destination building stands just after the finish line");
    }

    static void layout(StageKit k) {
        for (int w : new int[]{240, 320, 420}) {
            TaxiStage s = new TaxiStage(StageKit.game(w), 3);
            run(s, TaxiStage.BOARD_TIME + 0.1f);
            float min = 1e9f, max = 0, maxStep = 0, prev = s.cam;
            for (float t = 0; t < 40f; t += DT) {
                s.idle = 0;
                step(s);
                float scr = s.carX() - s.cam;
                min = Math.min(min, scr);
                max = Math.max(max, scr);
                maxStep = Math.max(maxStep, Math.abs(s.cam - prev));
                prev = s.cam;
            }
            k.check(min > 40f && max < w - 40f, "w" + w + ": the car stays inside the screen (" + (int) min + ".." + (int) max + ")");
            k.check(maxStep < 3f, "w" + w + ": the camera moves at most " + maxStep + " px per frame");
            float[] b = s.boostRect();
            k.check(b[0] >= w - 60f && b[0] + b[2] <= w, "w" + w + ": the boost button hugs the right edge, away from the sound button at the top");
        }
        TaxiStage s = make(2);
        k.check(TaxiStage.laneY(0) < TaxiStage.laneY(1) && TaxiStage.laneY(2) < 176f, "the three lanes fit on the road");
    }

    /** A child who plays: dodges and boosts. */
    static float botTime(TaxiStage s) {
        for (float t = 0; t < Stage.MAX_IDLE; t += DT) {
            s.idle = 0;
            TaxiRaceRulesTest.bot(s.race, true);
            if (s.riding) s.boostHeld = true;
            step(s);
            if (s.finished()) return t;
        }
        return -1;
    }

    static void botBeatsIdle(StageKit k) {
        for (long seed = 1; seed <= 3; seed++) {
            float b = botTime(make(seed));
            float i = StageKit.idle(make(seed));
            k.check(b > 55f && b < 100f && i > 0 && b < i, "seed " + seed + ": bot " + (int) b + " s (about 80) is faster than the idle child " + (int) i + " s");
            k.check(i < Stage.MAX_IDLE - 20, "seed " + seed + ": the idle child finishes in " + (int) i + " s, well under the limit");
        }
    }
}
