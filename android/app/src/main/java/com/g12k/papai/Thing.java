package com.g12k.papai;

/** Something on the side scrolling path: a coin, a fruit, a crate, a zombie, a spring... (kinds in Game). */
final class Thing {
    int kind, variant, state;
    float x, y, w, h, vx, vy, t;
    boolean active, gone, hit;
}
