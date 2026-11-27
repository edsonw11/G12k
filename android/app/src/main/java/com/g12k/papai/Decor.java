package com.g12k.papai;

/** Scenery that is only drawn: houses, trees, buildings, the school (kinds in Game). */
final class Decor {
    final int kind, variant;
    final float x;

    Decor(int kind, float x, int variant) {
        this.kind = kind;
        this.x = x;
        this.variant = variant;
    }
}
