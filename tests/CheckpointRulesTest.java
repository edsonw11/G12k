package com.g12k.papai;

/** The checkpoint flags at 1/3 and 2/3 of a run, and the restart from the last one. */
public final class CheckpointRulesTest {
    public static void main(String[] args) {
        StageKit k = new StageKit();
        CheckpointRules c = new CheckpointRules(100, 1300);
        k.check(c.count() == 2 && Math.abs(c.at(0) - 500) < 0.01f && Math.abs(c.at(1) - 900) < 0.01f, "flags at a third (500) and two thirds (900)");
        k.check(c.reached() == -1 && c.restartX() == 100 && !c.passed(0), "before any flag a restart goes to the start");
        k.check(c.update(499, 0) == -1 && c.reached() == -1, "just before the first flag nothing happens");
        k.check(c.update(500, 0b101) == 0 && c.reached() == 0 && c.passed(0) && !c.passed(1), "the first flag is reached at its x");
        k.check(c.restartX() == 500 && c.lettersMask() == 0b101, "a restart goes to the first flag with the letters of that moment");
        k.check(c.update(520, 0b1111) == -1 && c.lettersMask() == 0b101, "the same flag is not reached twice");
        k.check(c.update(901, 0b11111) == 1 && c.restartX() == 900 && c.lettersMask() == 0b11111, "the second flag");
        k.check(c.update(1200, 0) == -1 && c.reached() == 1, "there is no third flag");
        k.check(c.update(300, 0) == -1 && c.restartX() == 900, "walking back never loses a flag");

        CheckpointRules fast = new CheckpointRules(0, 3000);
        k.check(fast.update(2500, 7) == 0 && fast.update(2500, 7) == 1 && fast.reached() == 1, "a long jump past both flags takes them one frame each");

        CheckpointRules resumed = new CheckpointRules(100, 1300, 0, 0b11);
        k.check(resumed.reached() == 0 && resumed.restartX() == 500 && resumed.lettersMask() == 0b11 && resumed.passed(0), "a resumed run knows its flag and letters");
        k.check(resumed.update(600, 3) == -1 && resumed.update(900, 0b111) == 1, "a resumed run only has the next flag left");
        CheckpointRules bad = new CheckpointRules(0, 3000, 9, 5);
        k.check(bad.reached() == 1, "a saved flag number too high is clamped");
        CheckpointRules none = new CheckpointRules(0, 3000, -1, 77);
        k.check(none.lettersMask() == 0, "no flag reached: no letters kept");

        CheckpointRules shortRun = new CheckpointRules(0, CheckpointRules.MIN_LENGTH - 1);
        k.check(shortRun.count() == 0 && shortRun.update(500, 0) == -1 && shortRun.restartX() == 0, "a run too short has no flags");

        // the two real runs
        CheckpointRules rua = new CheckpointRules(Game.START_X, Game.BOTTLE_X);
        CheckpointRules rua2 = new CheckpointRules(Game.BOTTLE_X, Game.GARAGE_X - 40);
        k.check(rua.count() == 2 && rua2.count() == 2, "RUA and RUA 2 both have two flags");
        k.check(rua.at(0) > Game.START_X + 500 && rua.at(1) < Game.BOTTLE_X - 500, "RUA flags are well inside the run");
        k.check(rua2.at(1) < Game.GARAGE_X - 40 && rua2.at(0) > Game.BOTTLE_X + 300, "RUA 2 flags come before the garage");
        k.finish("CheckpointRulesTest");
    }
}
