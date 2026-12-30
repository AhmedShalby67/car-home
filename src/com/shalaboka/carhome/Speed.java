package com.shalaboka.carhome;

/** The speed worth showing, from the last satellite fix. */
final class Speed {
    static final int UNKNOWN = -1;
    /** An older speed is no longer the car's speed. */
    static final long LOST_MS = 5_000;
    /** GPS of a parked car wanders by a few km/h. */
    private static final float STANDING_KMH = 3;
    private static final float KMH_PER_MS = 3.6f;

    private Speed() {}

    static int shown(boolean hasSpeed, float metresPerSecond, long ageMs) {
        if (!hasSpeed || ageMs < 0 || ageMs > LOST_MS || Float.isNaN(metresPerSecond)) return UNKNOWN;
        float kmh = metresPerSecond * KMH_PER_MS;
        return kmh < STANDING_KMH ? 0 : Math.round(kmh);
    }
}
