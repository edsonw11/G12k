package com.g12k.papai;

/** Finds the view that draws a stage. */
final class StageViews {
    private final StageView flight = new FlightStageView(), taxi = new TaxiStageView(), bottle = new BottleStageView(), boss = new BossStageView(),
            monsters = new MonsterStageView(),
            bridge = new BridgeStageView(),
            fine = new FineStageView(),
            farm = new FarmRideStageView(),
            city = new CityRideStageView(),
            boat = new BoatStageView(), dive = new DiveStageView(),
            space = new SpaceStageView(), moon = new MoonStageView(),
            traffic = new TrafficLightStageView(),
            finale = new FinaleStageView();

    StageView of(Stage s) {
        if (s instanceof FlightStage) return flight;
        if (s instanceof TaxiStage) return taxi;
        if (s instanceof BottleStage) return bottle;
        if (s instanceof BossStage) return boss;
        if (s instanceof MonsterStage) return monsters;
        if (s instanceof BridgeStage) return bridge;
        if (s instanceof FineStage) return fine;
        if (s instanceof FarmRideStage) return farm;
        if (s instanceof CityRideStage) return city;
        if (s instanceof BoatStage) return boat;
        if (s instanceof DiveStage) return dive;
        if (s instanceof SpaceStage) return space;
        if (s instanceof MoonStage) return moon;
        if (s instanceof TrafficLightStage) return traffic;
        if (s instanceof FinaleStage) return finale;
        return null;
    }
}
