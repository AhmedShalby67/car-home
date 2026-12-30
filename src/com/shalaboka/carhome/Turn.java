package com.shalaboka.carhome;

/** How much the road bends, from the change of heading between two positions. */
final class Turn {
    /** This sharp (a street corner) is the most the drawing shows. */
    private static final float SHARPEST_M = 40;
    /** Straighter than this is the noise of the receiver. */
    private static final float STRAIGHT_M = 1_200;
    private static final float SLOWEST_MS = 2, SMOOTHING = 0.5f;
    private static final long LONGEST_GAP_MS = 3_000;

    private float bend;
    private float lastHeading;
    private long lastAt;

    /** From -1 (sharp left) to 1 (sharp right); 0 is straight on. */
    float add(boolean hasHeading, float heading, float metresPerSecond, long now) {
        if (!hasHeading || metresPerSecond < SLOWEST_MS) {
            lastAt = 0;
            return bend = 0;
        }
        long gap = now - lastAt;
        if (lastAt != 0 && gap > 0 && gap <= LONGEST_GAP_MS) {
            bend += (bendOf(difference(lastHeading, heading), metresPerSecond * gap / 1000f) - bend) * SMOOTHING;
        }
        lastHeading = heading;
        lastAt = now;
        return bend;
    }

    private static float bendOf(float degrees, float metres) {
        double sharpness = Math.toRadians(Math.abs(degrees)) / metres;
        if (sharpness < 1 / STRAIGHT_M) return 0;
        // The root keeps a gentle motorway bend visible next to a street corner.
        return Math.signum(degrees) * (float) Math.min(1, Math.sqrt(sharpness * SHARPEST_M));
    }

    /** The short way round, -180 to 180. */
    static float difference(float from, float to) {
        return ((to - from) % 360 + 540) % 360 - 180;
    }
}
