package com.g12k.papai;

import android.graphics.Canvas;

/** Draws one kind of bonus screen. The title, the progress bar, the background and "MUITO BEM!" are drawn by the game. */
interface BonusView {
    void draw(Canvas c, Pix px, Bonus b);
}
