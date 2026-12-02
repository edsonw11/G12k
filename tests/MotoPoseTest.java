package com.g12k.papai;

/** MotoPose and MotoLook: only the boy rides the bike, he is fully visible from behind and he is never shirtless. */
public class MotoPoseTest {
    static boolean failed;
    static final float DT = 1f / 60f;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (!ok) failed = true;
    }

    public static void main(String[] args) throws Exception {
        MotoPose p = new MotoPose();
        p.reset();
        // a turn to the right: the bike leans and the boy looks into the curve and steers the bars
        for (int i = 0; i < 30; i++) p.update(DT, 20f, 0, 0, i * DT, false);
        check("the boy leans with the bike", p.driverLean > 4f && p.driverLean < 20f);
        check("the boy looks into the curve and steers the bars", p.headTurn > 0.5f && p.steer > 5f);

        // the wheelie: the boy pulls forward and lifts his hands
        MotoPose w = new MotoPose();
        w.reset();
        for (int i = 0; i < 60; i++) w.update(DT, 0, 0, 1f, i * DT, false);
        check("on the wheelie the boy goes forward and lifts his hands", w.driverPitch < -6f && w.armLift > 0.9f);

        // a jump: the boy crouches
        MotoPose j = new MotoPose();
        j.reset();
        for (int i = 0; i < 40; i++) j.update(DT, 0, 30f, 0, i * DT, false);
        check("in the air the boy crouches", j.crouch > 0.8f);
        for (int i = 0; i < 60; i++) j.update(DT, 0, 0, 0, (40 + i) * DT, false);
        check("and stands up again on the road", j.crouch < 0.1f);

        // a crash: he wobbles
        MotoPose c = new MotoPose();
        c.reset();
        float most = 0;
        for (int i = 0; i < 40; i++) {
            c.update(DT, 0, 0, 0, 0.1f + i * DT, true);
            most = Math.max(most, Math.abs(c.driverLean));
        }
        check("after a crash the boy wobbles", most > 3f);

        // the layout: one rider, in the middle of the seat, nothing next to him
        check("the boy sits in the middle of the seat", MotoPose.BOY_X == 0f);
        check("his shoulders stay on the seat width", 5.8f + 1f <= MotoPose.SEAT_HALF_W + 1f);
        check("his helmet is well above the seat", MotoPose.boyHeadY() < MotoPose.BOY_HIP_Y - 10f);

        // the passenger is gone from the pose, the look and the drawing
        String pose = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("android/app/src/main/java/com/g12k/papai/MotoPose.java")));
        String look = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("android/app/src/main/java/com/g12k/papai/MotoLook.java")));
        String art = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("android/app/src/main/java/com/g12k/papai/DriveMotoArt.java")));
        String lower = (pose + look + art).toLowerCase();
        check("no passenger, scarf or companion in the pose, the look and the drawing", !lower.contains("passenger") && !lower.contains("scarf") && !lower.contains("companion"));

        // clothes: the boy only, with a shirt, a helmet of his own color
        boolean shirt = (MotoLook.BOY_JERSEY >>> 24) == 0xFF && MotoLook.BOY_JERSEY != MotoLook.BOY_SKIN && MotoLook.BOY_JERSEY != 0;
        check("the boy wears a jersey that is not his skin color (never shirtless)", shirt);
        check("his helmet has a different color than the jersey", MotoLook.BOY_HELMET != MotoLook.BOY_JERSEY && (MotoLook.BOY_HELMET >>> 24) == 0xFF);
        System.out.println(failed ? "MOTO POSE FAILED" : "MOTO POSE PASSED");
        if (failed) System.exit(1);
    }
}
