package com.g12k.papai.platform;

/**
 * The halfway plank. Once the boy has stood on it, a fall brings him back there and never to the start. To keep it
 * gentle, after two falls in a row at the same place, or five returns in all, the rescue carries him past the trouble
 * instead (a child who keeps falling gets a break).
 */
public final class Checkpoint {
    public static final int MAX_RETURNS = 2, MAX_TOTAL_RETURNS = 5;

    private final float x;
    private boolean reached;
    private int returns, total;
    private float lastFallX = Float.NEGATIVE_INFINITY;

    public Checkpoint(float x) {
        this.x = x;
    }

    public int totalReturns() {
        return total;
    }

    public float x() {
        return x;
    }

    public boolean reached() {
        return reached;
    }

    /** Call every step with the boy's world x while he is on the deck. */
    public void update(float boyX) {
        if (boyX >= x) reached = true;
        if (boyX > lastFallX + 16) returns = 0;
    }

    /** Where the rescue puts him after a fall at fallX; safeAhead is the first safe plank past the hazard. */
    public float respawn(float fallX, float safeAhead) {
        if (!reached || returns >= MAX_RETURNS || total >= MAX_TOTAL_RETURNS) {
            returns = 0;
            return safeAhead;
        }
        returns++;
        total++;
        lastFallX = fallX;
        return x;
    }
}
