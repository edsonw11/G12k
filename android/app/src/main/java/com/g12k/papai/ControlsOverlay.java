package com.g12k.papai;

import android.graphics.Canvas;

import com.g12k.papai.input.ActionButtonLayout;
import com.g12k.papai.input.ControlPad;
import com.g12k.papai.input.JoystickModel;

/**
 * Draws the touch controls over a stage: the semi transparent ring and knob of the floating joystick (only while a finger
 * holds it) and the small see-through JUMP button (faint at rest, brighter while held, a simple arrow, no plate and no text), with a thin charge bar while it is held. Drawing only: the positions come
 * from the input package.
 */
final class ControlsOverlay {
    private static final int RING = 0x40FFFFFF, RING_LINE = 0x40101010, KNOB = 0x73FFFFFF; // alpha 0.25 and 0.45
    private static final int CHARGE = 0xFF4CD860;

    private ControlsOverlay() {
    }

    static void draw(Canvas c, Pix px, ControlPad pad, int viewW, int safeL, int safeR, String label) {
        stick(c, px, pad.stick);
        button(c, px, pad, viewW, safeL, safeR, label);
    }

    static void stick(Canvas c, Pix px, JoystickModel j) {
        if (!j.active()) return;
        px.circle(c, j.centerX(), j.centerY(), JoystickModel.RING_R, RING);
        int steps = 24;
        for (int i = 0; i < steps; i++) {
            double a0 = 2 * Math.PI * i / steps, a1 = 2 * Math.PI * (i + 1) / steps;
            float r = JoystickModel.RING_R;
            px.line(c, j.centerX() + (float) Math.cos(a0) * r, j.centerY() + (float) Math.sin(a0) * r,
                j.centerX() + (float) Math.cos(a1) * r, j.centerY() + (float) Math.sin(a1) * r, 1, RING_LINE);
        }
        px.circle(c, j.knobX(), j.knobY(), JoystickModel.KNOB_R, KNOB);
    }

    private static void button(Canvas c, Pix px, ControlPad pad, int viewW, int safeL, int safeR, String label) {
        float[] b = ActionButtonLayout.jumpVisual(viewW, safeL, safeR, pad.leftHanded);
        int a255 = (int) (255 * ActionButtonLayout.alpha(pad.buttonHeld()));
        int white = a255 << 24 | 0xFFFFFF;
        px.circle(c, b[0], b[1], b[2], (a255 / 3) << 24 | 0xFFFFFF); // a faint disc
        float fill = pad.charge.fill();
        if (fill > 0) px.rect(c, b[0] - 8, b[1] + 9, 16 * fill, 2, CHARGE);
        px.poly(c, white, b[0], b[1] - 7, b[0] + 6, b[1], b[0] + 2, b[1], b[0] + 2, b[1] + 6, b[0] - 2, b[1] + 6, b[0] - 2, b[1], b[0] - 6, b[1]);
    }
}
