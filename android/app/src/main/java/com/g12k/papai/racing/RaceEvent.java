package com.g12k.papai.racing;

/** Something that happened in the race: the stage turns it into sounds, coins and words. */
public final class RaceEvent {
    public enum Type { LANE, HIT, COIN, BOOST, WARN, FINISH }

    public final Type type;
    public final RaceObstacle obstacle;
    /** Coins lost for a HIT. */
    public final int coins;

    RaceEvent(Type type, RaceObstacle obstacle, int coins) {
        this.type = type;
        this.obstacle = obstacle;
        this.coins = coins;
    }
}
