package com.g12k.papai;

import com.g12k.papai.input.ActionButtonLayout;
import com.g12k.papai.input.ControlPad;
import com.g12k.papai.input.JoystickModel;
import com.g12k.papai.input.JumpCharge;

/** The floating joystick, the JUMP button layout, the charge and who owns each finger. */
public final class ControlPadTest {
    static final BonusKit k = new BonusKit();

    static float[] zone(int w) {
        return ActionButtonLayout.stickZone(w, 0, 0, false);
    }

    static boolean near(float a, float b) {
        return Math.abs(a - b) < 0.001f;
    }

    public static void main(String[] args) {
        math();
        deadZone();
        clamp();
        release();
        owner();
        layouts();
        mirror();
        charge();
        padRoles();
        k.finish("ControlPadTest");
    }

    static void math() {
        JoystickModel j = new JoystickModel(zone(320));
        k.check(!j.active() && j.axisX() == 0 && j.axisY() == 0, "an idle stick reads zero");
        k.check(j.down(1, 60, 120), "a finger in the zone takes the stick");
        float cx = j.centerX(), cy = j.centerY();
        k.check(near(cx, 60) && near(cy, 120), "the centre is the landing point (inside the safe inset)");
        j.move(1, cx + JoystickModel.RING_R, cy);
        k.check(near(j.axisX(), 1) && near(j.axisY(), 0), "full push right reads x = 1");
        j.move(1, cx, cy + JoystickModel.RING_R);
        k.check(near(j.axisX(), 0) && near(j.axisY(), 1), "full push down reads y = +1");
        j.move(1, cx - JoystickModel.RING_R / 2, cy);
        k.check(j.axisX() < 0 && j.axisX() > -1, "half push left reads between -1 and 0");
        j.down(2, 80, 120);
        k.check(j.owner() == 1, "a second finger cannot take a held stick");
    }

    static void deadZone() {
        JoystickModel j = new JoystickModel(zone(320));
        j.down(1, 60, 120);
        float cx = j.centerX(), cy = j.centerY();
        j.move(1, cx + JoystickModel.RING_R * JoystickModel.DEAD * 0.9f, cy);
        k.check(j.axisX() == 0 && j.magnitude() == 0, "a small touch inside the dead zone reads zero");
        j.move(1, cx + JoystickModel.RING_R * (JoystickModel.DEAD + 0.1f), cy);
        k.check(j.axisX() > 0, "just outside the dead zone it reads something");
    }

    static void clamp() {
        JoystickModel j = new JoystickModel(zone(320));
        j.down(1, 60, 120);
        j.move(1, 400, 120);
        float dx = j.knobX() - j.centerX(), dy = j.knobY() - j.centerY();
        k.check(Math.sqrt(dx * dx + dy * dy) <= JoystickModel.RING_R + 0.01f, "the knob never leaves the ring");
        k.check(j.axisX() <= 1f && j.axisX() >= -1f && near(j.axisX(), 1), "a far finger still reads exactly 1");
        j.move(1, 400, 400);
        float m = (float) Math.sqrt(j.axisX() * j.axisX() + j.axisY() * j.axisY());
        k.check(m <= 1.0001f, "the diagonal output stays within 1");
        boolean inside = true;
        for (float x = 0; x < 330; x += 40) {
            for (float y = 56; y <= 180; y += 31) {
                JoystickModel t = new JoystickModel(zone(320));
                if (!t.down(1, x, y)) continue;
                inside &= t.centerX() - JoystickModel.RING_R >= 0 && t.centerY() + JoystickModel.RING_R <= 180 && t.centerX() <= zone(320)[0] + zone(320)[2];
            }
        }
        k.check(inside, "the ring stays inside the screen wherever the finger lands");
        k.check(!new JoystickModel(zone(320)).down(1, 250, 120), "a finger outside the zone does not take the stick");
        k.check(!new JoystickModel(zone(320)).down(1, 60, 20), "a finger in the title band does not take the stick");
    }

    static void release() {
        JoystickModel j = new JoystickModel(zone(320));
        j.down(1, 60, 120);
        j.move(1, 90, 120);
        k.check(j.axisX() > 0, "pushed");
        k.check(j.up(1), "the owner lifts");
        k.check(!j.active() && j.axisX() == 0 && j.axisY() == 0 && j.owner() == -1, "release resets the stick to zero");
        k.check(j.down(3, 50, 100), "a new finger can take it after the release");
    }

    static void owner() {
        JoystickModel j = new JoystickModel(zone(320));
        j.down(1, 60, 120);
        k.check(!j.move(2, 100, 120) && j.axisX() == 0, "a move of another finger changes nothing");
        k.check(!j.up(2) && j.active(), "the lift of another finger changes nothing");
    }

    static void layouts() {
        boolean inside = true, apart = true, clear = true, bigger = true;
        for (int w = 240; w <= 420; w += 10) {
            for (int safe = 0; safe <= 8; safe += 4) {
                for (boolean left : new boolean[]{false, true}) {
                    float[] box = ActionButtonLayout.jumpBox(w, safe, safe, left);
                    float[] zone = ActionButtonLayout.stickZone(w, safe, safe, left);
                    float[] t = ActionButtonLayout.jumpTouch(w, safe, safe, left);
                    inside &= box[0] >= safe && box[0] + box[2] <= w - safe && box[1] >= 30 && box[1] + box[3] <= 180;
                    inside &= t[0] - t[2] >= safe && t[0] + t[2] <= w - safe;
                    inside &= zone[0] >= safe && zone[0] + zone[2] <= w - safe;
                    apart &= !ActionButtonLayout.overlap(box, zone);
                    clear &= box[1] > 26; // the exit chip is above y 26
                    bigger &= t[2] > ActionButtonLayout.jumpVisual(w, safe, safe, left)[2];
                }
            }
        }
        k.check(inside, "the button, box and stick zone stay on screen for viewW 240..420");
        k.check(apart, "the button box never overlaps the stick zone");
        k.check(clear, "the button stays clear of the exit chip");
        k.check(bigger, "the touch circle is larger than the drawn button");
        k.check(Math.abs(ActionButtonLayout.VISUAL_R * 2 * 0.353f - 11.5f) < 0.1f, "the drawn button is about 11.5 mm across");
        k.check(ActionButtonLayout.alpha(false) == 0.3f && ActionButtonLayout.alpha(true) == 0.7f, "see-through: alpha 0.3 at rest, 0.7 pressed");
    }

    static void mirror() {
        float r = ActionButtonLayout.jumpX(320, 4, 6, false), l = ActionButtonLayout.jumpX(320, 4, 6, true);
        k.check(r > 160 && l < 160, "right handed puts the button right, left handed puts it left");
        k.check(near(r, 320 - 6 - ActionButtonLayout.EDGE - ActionButtonLayout.TOUCH_R) && near(l, 4 + ActionButtonLayout.EDGE + ActionButtonLayout.TOUCH_R),
            "the left layout mirrors the right one around the safe margins");
        float[] zr = ActionButtonLayout.stickZone(320, 4, 6, false), zl = ActionButtonLayout.stickZone(320, 4, 6, true);
        k.check(zr[0] < 160 && zl[0] > 160 && near(zr[2], zl[2]), "the stick zone mirrors to the right side");
        ControlPad right = new ControlPad(320, 0, 0), left = new ControlPad(320, 0, 0, true);
        k.check(!right.leftHanded && left.leftHanded, "a pad is right handed by default");
        k.check(right.down(1, 60, 120, true, true) == ControlPad.Role.STICK && left.down(1, 260, 120, true, true) == ControlPad.Role.STICK,
            "the left handed stick starts on the right side");
    }

    static void charge() {
        JumpCharge c = new JumpCharge();
        k.check(c.release() == 0 && !c.charging(), "nothing to release without a hold");
        c.start();
        c.tick(0.01f);
        float tap = c.release();
        k.check(tap >= JumpCharge.MIN_POWER && tap < 0.7f, "a quick tap gives a small hop");
        c.start();
        c.tick(1f);
        k.check(near(c.fill(), 1) && near(c.release(), 1), "a full hold gives the whole jump");
        k.check(!c.charging() && c.fill() == 0, "releasing resets the charge");
    }

    static void padRoles() {
        ControlPad p = new ControlPad(320, 0, 0);
        float[] t = ActionButtonLayout.jumpTouch(320, 0, 0, false);
        k.check(p.down(1, t[0], t[1], true, true) == ControlPad.Role.BUTTON && p.buttonHeld(), "a finger on the button owns it");
        k.check(p.down(2, 60, 120, true, true) == ControlPad.Role.STICK, "another finger takes the stick at the same time");
        k.check(p.down(3, 200, 100, true, true) == ControlPad.Role.NONE, "a finger elsewhere is left to the old tap controls");
        k.check(p.up(2) == ControlPad.Role.STICK && p.buttonHeld(), "lifting the stick finger keeps the button held");
        k.check(p.up(3) == ControlPad.Role.NONE, "an unknown finger has no role");
        k.check(p.up(1) == ControlPad.Role.BUTTON && !p.buttonHeld(), "lifting the button finger frees the button");
        k.check(new ControlPad(320, 0, 0).down(1, 60, 120, false, true) == ControlPad.Role.NONE, "a screen that disallows the stick leaves the finger alone");
        ControlPad q = new ControlPad(320, 0, 0);
        q.down(1, 60, 120, true, true);
        q.charge.start();
        q.reset();
        k.check(!q.stick.active() && !q.charge.charging(), "a cancel lets everything go");
    }
}
