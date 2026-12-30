package com.shalaboka.carhome;

/** Where the sun stands, by the Astronomical Almanac's short formula (good to a small part of a degree). */
final class Sun {
    private static final double DAYS_1970_TO_2000 = 10957.5;

    /** Degrees over the horizon, and clockwise from north. */
    final float altitude, azimuth;

    private Sun(double altitude, double azimuth) {
        this.altitude = (float) Math.toDegrees(altitude);
        this.azimuth = (float) ((Math.toDegrees(azimuth) + 360) % 360);
    }

    static Sun at(double lat, double lon, long utcMillis) {
        double days = utcMillis / 86_400_000.0 - DAYS_1970_TO_2000;
        double anomaly = Math.toRadians(357.529 + 0.98560028 * days);
        double longitude = Math.toRadians(280.459 + 0.98564736 * days + 1.915 * Math.sin(anomaly) + 0.020 * Math.sin(2 * anomaly));
        double tilt = Math.toRadians(23.439);
        double ascension = Math.atan2(Math.cos(tilt) * Math.sin(longitude), Math.cos(longitude));
        double declination = Math.asin(Math.sin(tilt) * Math.sin(longitude));
        double hour = Math.toRadians((18.697374558 + 24.06570982441908 * days) * 15 + lon) - ascension;
        double here = Math.toRadians(lat);
        double altitude = Math.asin(Math.sin(here) * Math.sin(declination) + Math.cos(here) * Math.cos(declination) * Math.cos(hour));
        double azimuth = Math.atan2(-Math.sin(hour) * Math.cos(declination),
                Math.sin(declination) * Math.cos(here) - Math.cos(declination) * Math.sin(here) * Math.cos(hour));
        return new Sun(altitude, azimuth);
    }
}
