package com.g12k.papai.racing;

/** A coin on the road, in one lane. */
public final class RaceCoin {
    public final float x;
    public final int lane;
    public boolean taken;

    RaceCoin(float x, int lane) {
        this.x = x;
        this.lane = lane;
    }
}
