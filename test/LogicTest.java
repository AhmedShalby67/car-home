package com.shalaboka.carhome;

import java.util.Arrays;
import java.util.Collections;

public final class LogicTest {
    public static void main(String[] args) throws java.io.IOException {
        same(100, Speed.shown(true, 27.78f, 200));
        same(0, Speed.shown(true, 0.6f, 200));
        same(Speed.UNKNOWN, Speed.shown(false, 20, 200));
        same(Speed.UNKNOWN, Speed.shown(true, 20, Speed.LOST_MS + 1));
        same(Speed.UNKNOWN, Speed.shown(true, Float.NaN, 0));
        same(Arrays.asList("com.shalaboka.speedlimit/.M", "com.tw.Radio/.M", ""),
                Shortcuts.defaults(Arrays.asList("com.tw.Radio/.M", "com.x/.music", "com.shalaboka.speedlimit/.M")));
        same(Arrays.asList("", "", ""), Shortcuts.defaults(Collections.emptyList()));
        Drive drive = new Drive(100, false, 37_400, 28 * 60_000, 1_000);
        same(100, drive.limitAt(2_000));
        same(Drive.NO_LIMIT, drive.limitAt(1_001 + Drive.LIMIT_LOST_MS));
        same("37 0:28 80", drive.kilometres() + " " + drive.time() + " " + drive.average());
        same("1.3", new Drive(0, false, 1_260, 60_000, 0).kilometres());
        same(false, Drive.NONE.hasTrip());
        same(Drive.NO_LIMIT, new Drive(999, false, 0, 0, 0).limitAt(0));
        // Dubai, 24 December: sunrise about 07:01 in the south-east, sunset 17:34 in the south-west, noon 41 degrees high.
        sun("2026-12-24T03:01:00Z", -0.8f, 116);
        sun("2026-12-24T13:34:00Z", -0.8f, 244);
        sun("2026-12-24T08:19:00Z", 41.4f, 180);
        Emirates emirates = new Emirates(new java.io.FileInputStream(args[0]));
        same("abudhabi", emirates.at(24.412, 54.475)); // the mosque
        same("abudhabi", emirates.at(24.207, 55.745)); // Al Ain
        same("dubai", emirates.at(25.197, 55.274));
        same("dubai", emirates.at(24.80, 56.12)); // Hatta
        same("sharjah", emirates.at(25.337, 55.412));
        same("sharjah", emirates.at(25.335, 56.355)); // Khor Fakkan
        same("ajman", emirates.at(25.405, 55.48));
        same("ummalquwain", emirates.at(25.55, 55.55));
        same("rasalkhaimah", emirates.at(25.79, 55.95));
        same("fujairah", emirates.at(25.12, 56.33));
        same(Emirates.NONE, emirates.at(23.6, 58.4)); // Muscat
        same(20f, Turn.difference(350, 10));
        same(-20f, Turn.difference(10, 350));
        same(true, bend(20, 8) > 0.7f);
        same(true, bend(-20, 8) < -0.7f);
        same(0f, bend(0.8f, 30)); // noise on a motorway
        same(0f, bend(20, 1)); // hardly moving
        System.out.println("LogicTest passed");
    }

    /** The bend after a steady turn of so many degrees a second. */
    private static float bend(float degrees, float metresPerSecond) {
        Turn turn = new Turn();
        float bend = 0;
        for (int second = 1; second <= 6; second++) bend = turn.add(true, (360 + degrees * second) % 360, metresPerSecond, second * 1_000);
        return bend;
    }

    private static void sun(String time, float altitude, float azimuth) {
        Sun sun = Sun.at(25.2, 55.3, java.time.Instant.parse(time).toEpochMilli());
        if (Math.abs(sun.altitude - altitude) > 0.7f || Math.abs(sun.azimuth - azimuth) > 1.5f) {
            throw new AssertionError(time + " " + sun.altitude + " " + sun.azimuth);
        }
    }

    private static void same(Object expected, Object actual) {
        if (!expected.equals(actual)) throw new AssertionError("expected " + expected + " but was " + actual);
    }
}
