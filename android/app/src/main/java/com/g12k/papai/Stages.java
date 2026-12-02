package com.g12k.papai;

/** The list of special stages. No Android classes. */
final class Stages {
    static final int FLIGHT = 0, HELICOPTER = 1, TAXI = 2, BOTTLE = 3, BOSS = 5,
            FINE = 6, FINE_CLASSIC_CAR = 7, FARM_RIDE = 8, CITY_RIDE = 9, BRIDGE = 10, MONSTERS = 11, BOAT = 12, DIVE = 13, SPACE = 14, MOON = 15;
    static final int FINALE = 17; // the finale of the week after the boss (FinaleStage)
    static final int TRAFFIC = 16; // the crossing at the school gate (TrafficLightStage)
    /** The adventures on foot a phase picks from (the flight comes with the airport, the boss and the fine have their place). */
    static final int[] ON_FOOT = {BOTTLE, TAXI, FARM_RIDE, CITY_RIDE, BRIDGE, MONSTERS, BOAT, DIVE, SPACE, MOON};

    private Stages() {
    }

    /** The name of a stage in the validation menu. */
    static String label(int kind) {
        switch (kind) {
            case FLIGHT: return "AVIÃO";
            case HELICOPTER: return "HELICÓPTERO";
            case TAXI: return "MOTORISTA DE TÁXI";
            case BOTTLE: return "A MAMADEIRA";
            case BOSS: return "O VILÃO";
            case FINE: return "MULTA: CAMINHONETE";
            case FINE_CLASSIC_CAR: return "MULTA: CARRINHO VERDE";
            case FARM_RIDE: return "CARROÇA E TRATOR";
            case CITY_RIDE: return "BICICLETA, MOTO, PICAPE";
            case BRIDGE: return "A PONTE";
            case MONSTERS: return "CAÇA MONSTROS";
            case BOAT: return "O BARCO";
            case DIVE: return "MERGULHO";
            case SPACE: return "NAVE ESPACIAL";
            case MOON: return "NA LUA";
            case TRAFFIC: return "O SEMÁFORO";
            case FINALE: return "A FESTA FINAL";
            default: return "?";
        }
    }

    /** Every stage, for the validation menu. */
    static final int[] ALL = {FLIGHT, HELICOPTER, TAXI, BOTTLE, FARM_RIDE, CITY_RIDE, BRIDGE, BOAT, DIVE, MONSTERS, SPACE, MOON, TRAFFIC,
            FINE, FINE_CLASSIC_CAR, BOSS};

    static Stage create(int kind, Game g, long seed) {
        switch (kind) {
            case FLIGHT: return new FlightStage(g, seed, false);
            case HELICOPTER: return new FlightStage(g, seed, true);
            case TAXI: return new TaxiStage(g, seed);
            case BOTTLE: return new BottleStage(g, seed);
            case BOSS: return new BossStage(g, seed);
            case MONSTERS: return new MonsterStage(g, seed);
            case BRIDGE: return new BridgeStage(g, seed);
            case FINE: return new FineStage(g, seed, false);
            case FINE_CLASSIC_CAR: return new FineStage(g, seed, true);
            case FARM_RIDE: return new FarmRideStage(g, seed);
            case CITY_RIDE: return new CityRideStage(g, seed);
            case BOAT: return new BoatStage(g, seed);
            case DIVE: return new DiveStage(g, seed);
            case SPACE: return new SpaceStage(g, seed);
            case MOON: return new MoonStage(g, seed);
            case TRAFFIC: return new TrafficLightStage(g, seed);
            case FINALE: return new FinaleStage(g, seed);
            default: return null;
        }
    }
}
