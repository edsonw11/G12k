package com.g12k.papai;

import java.util.Random;

/** Counting the cars by tapping them: forgiving boxes, numbers in order, each car once, hint after a wait. */
public final class CarCounterTest {
    static TrafficLightTraffic.Car car(TrafficLightTraffic t, int kind, int lane, float front) {
        TrafficLightTraffic.Car c = t.make(kind, lane);
        c.x = front;
        t.cars.add(c);
        return c;
    }

    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        TrafficLightTraffic t = new TrafficLightTraffic(new Random(2), 320);
        t.cars.clear();
        CarCounter n = new CarCounter();
        TrafficLightTraffic.Car a = car(t, TrafficLightTraffic.CAR, 0, 100);
        TrafficLightTraffic.Car b = car(t, TrafficLightTraffic.PICKUP, 1, 220);
        k.check(n.tap(t, 10, 60) == null && n.count == 0, "a tap in the sky counts nothing");
        k.check(n.tap(t, a.lo() + 5, CarCounter.base(0) - 10) == a && a.number == 1 && n.count == 1, "the first car tapped is number 1");
        k.check(n.tap(t, a.lo() + 5, CarCounter.base(0) - 10) == null && n.count == 1, "the same car is not counted twice");
        k.check(n.tap(t, b.lo() + 3, CarCounter.base(1) - 12) == b && b.number == 2, "the next car is number 2");
        TrafficLightTraffic.Car c = car(t, TrafficLightTraffic.MOTO, 0, 40);
        k.check(n.tap(t, c.hi() + CarCounter.PAD_X - 1, CarCounter.base(0) - 8) == c && c.number == 3, "a tap just beside the car still counts");
        k.check(n.tap(t, c.hi() + CarCounter.PAD_X + 30, CarCounter.base(0) - 8) == null, "far beside the car does not");
        k.check(!CarCounter.onCar(a, a.lo() + 5, CarCounter.base(0) + 20), "below the wheels is not the car (the buttons live there)");
        k.check(CarCounter.AREA_BOTTOM > CarCounter.base(0) + 6 && CarCounter.AREA_BOTTOM < TrafficLightStageView_BUTTON_Y(), "the car area ends above the buttons");
        // overlap: the near lane car is on top
        TrafficLightTraffic t2 = new TrafficLightTraffic(new Random(3), 320);
        t2.cars.clear();
        TrafficLightTraffic.Car far = car(t2, TrafficLightTraffic.CAR, 1, 200);
        TrafficLightTraffic.Car near = car(t2, TrafficLightTraffic.CAR, 0, 230);
        CarCounter m = new CarCounter();
        float px = near.lo() + 10, py = CarCounter.base(1) + 3; // inside both boxes
        TrafficLightTraffic.Car got = m.tap(t2, px, py);
        k.check(got == near || got == far, "an overlap picks one car");
        k.check(m.tap(t2, px, py) != got && m.count == 2, "a second tap takes the other one");
        // hint
        TrafficLightTraffic t3 = new TrafficLightTraffic(new Random(4), 320);
        t3.cars.clear();
        TrafficLightTraffic.Car h = car(t3, TrafficLightTraffic.HATCH, 0, 150);
        CarCounter q = new CarCounter();
        k.check(q.hint(t3) == null, "no hint right away");
        q.tick(CarCounter.HINT_AFTER + 0.1f);
        k.check(q.hint(t3) == h, "the hint points at the car nearest the zebra after a wait");
        q.tap(t3, h.lo() + 5, CarCounter.base(0) - 10);
        k.check(q.since == 0f && q.hint(t3) == null, "a tap clears the hint");
        q.reset();
        k.check(q.count == 0, "a new street starts at zero");
        k.finish("CarCounterTest");
    }

    static float TrafficLightStageView_BUTTON_Y() {
        return 160f; // TrafficLightStageView.BUTTON_Y (the view is not on the plain JVM class path)
    }
}
