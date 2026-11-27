package com.g12k.papai;

/** The list of special stages. No Android classes. */
final class Stages {
    static final int FLIGHT = 0, HELICOPTER = 1, TAXI = 2, BOTTLE = 3, POLICE_CAR = 4, BOSS = 5,
            FINE = 6, FINE_FUSCA = 7, FARM_RIDE = 8, CITY_RIDE = 9, BRIDGE = 10, MONSTERS = 11, BOAT = 12, DIVE = 13, SPACE = 14, MOON = 15;
    /** The adventures on foot a phase picks from (the flight comes with the airport, the boss and the fine have their place). */
    static final int[] ON_FOOT = {BOTTLE, TAXI, POLICE_CAR, FARM_RIDE, CITY_RIDE, BRIDGE, MONSTERS, BOAT, DIVE, SPACE, MOON};

    private Stages() {
    }

    static Stage create(int kind, Game g, long seed) {
        switch (kind) {
            case FLIGHT: return new FlightStage(g, seed, false);
            case HELICOPTER: return new FlightStage(g, seed, true);
            case TAXI: return new TaxiStage(g, seed);
            case BOTTLE: return new BottleStage(g, seed);
            case POLICE_CAR: return new PoliceCarStage(g, seed);
            case BOSS: return new BossStage(g, seed);
            case MONSTERS: return new MonsterStage(g, seed);
            case BRIDGE: return new BridgeStage(g, seed);
            case FINE: return new FineStage(g, seed, false);
            case FINE_FUSCA: return new FineStage(g, seed, true);
            case FARM_RIDE: return new FarmRideStage(g, seed);
            case CITY_RIDE: return new CityRideStage(g, seed);
            case BOAT: return new BoatStage(g, seed);
            case DIVE: return new DiveStage(g, seed);
            case SPACE: return new SpaceStage(g, seed);
            case MOON: return new MoonStage(g, seed);
            default: return null;
        }
    }
}
