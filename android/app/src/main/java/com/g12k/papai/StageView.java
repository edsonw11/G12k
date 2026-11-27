package com.g12k.papai;

import android.graphics.Canvas;

/** Draws one kind of stage, the whole screen and its HUD. The speech bubbles and the sound button are drawn by the game. */
interface StageView {
    void draw(Canvas c, Pix px, Stage s);
}
