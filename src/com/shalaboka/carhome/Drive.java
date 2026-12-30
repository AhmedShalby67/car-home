package com.shalaboka.carhome;

import java.util.Locale;

/** The last word of Speed Limit on this drive. */
final class Drive {
    static final int NO_LIMIT = 0;
    static final Drive NONE = new Drive(NO_LIMIT, false, 0, 0, 0);
    /** Speed Limit speaks every second; the limit of a road stays right through a tunnel. */
    static final long LIMIT_LOST_MS = 60_000;
    private static final int HIGHEST_LIMIT = 200, SHORTEST_TRIP_M = 100;
    private static final long MINUTE_MS = 60_000;

    final boolean isOver;
    private final int limit;
    private final int metres;
    private final long millis;
    private final long heardAt;

    Drive(int limit, boolean isOver, int metres, long millis, long heardAt) {
        this.limit = limit > 0 && limit <= HIGHEST_LIMIT ? limit : NO_LIMIT;
        this.isOver = isOver;
        this.metres = metres;
        this.millis = millis;
        this.heardAt = heardAt;
    }

    int limitAt(long now) {
        return now - heardAt > LIMIT_LOST_MS ? NO_LIMIT : limit;
    }

    boolean hasTrip() {
        return metres >= SHORTEST_TRIP_M && millis > 0;
    }

    String kilometres() {
        return metres < 10_000 ? String.format(Locale.ENGLISH, "%.1f", metres / 1000f) : String.valueOf(metres / 1000);
    }

    long minutes() {
        return millis / MINUTE_MS;
    }

    /** Hours and minutes, the same in every language. */
    String time() {
        return String.format(Locale.ENGLISH, "%d:%02d", minutes() / 60, minutes() % 60);
    }

    int average() {
        return Math.round(metres * 3600f / millis);
    }
}
