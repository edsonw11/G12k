package com.g12k.papai.input;

/**
 * The joystick and the JUMP button of one screen, with the owner of each finger decided when it goes down: a finger in the
 * stick zone owns the stick, a finger in the button circle owns the button, any other finger is left to the old tap
 * controls (Role.NONE). A stick finger is never a jump finger. Fingers are told apart by pointer id. No Android classes.
 */
public final class ControlPad {
    public enum Role { NONE, STICK, BUTTON }

    public final boolean leftHanded;
    public final JoystickModel stick;
    public final JumpCharge charge = new JumpCharge();
    private final float[] touch;
    private int buttonId = -1;

    public ControlPad(int viewW, int safeL, int safeR, boolean leftHanded) {
        this.leftHanded = leftHanded;
        this.stick = new JoystickModel(ActionButtonLayout.stickZone(viewW, safeL, safeR, leftHanded));
        this.touch = ActionButtonLayout.jumpTouch(viewW, safeL, safeR, leftHanded);
    }

    /** Right handed pad. */
    public ControlPad(int viewW, int safeL, int safeR) {
        this(viewW, safeL, safeR, false);
    }

    /** A finger went down. The button wins inside its circle; the stick takes the zone when the screen allows it. */
    public Role down(int id, float x, float y, boolean stickAllowed, boolean buttonAllowed) {
        if (buttonAllowed && buttonId < 0 && ActionButtonLayout.inCircle(touch, x, y)) {
            buttonId = id;
            return Role.BUTTON;
        }
        if (stickAllowed && stick.down(id, x, y)) return Role.STICK;
        return Role.NONE;
    }

    /** A finger moved: true when it belongs to the pad (a button finger is simply kept). */
    public boolean move(int id, float x, float y) {
        if (id == buttonId) return true;
        return stick.move(id, x, y);
    }

    /** A finger went up: the role it had (NONE for a finger the pad does not own). */
    public Role up(int id) {
        if (id == buttonId) {
            buttonId = -1;
            return Role.BUTTON;
        }
        return stick.up(id) ? Role.STICK : Role.NONE;
    }

    public boolean buttonHeld() {
        return buttonId >= 0;
    }

    /** The system cancelled the touch: nothing is held any more. */
    public void reset() {
        buttonId = -1;
        stick.reset();
        charge.cancel();
    }
}
