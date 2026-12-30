package com.shalaboka.carhome;

/** The colours outside for a height of the sun, blended between a few fixed moments. */
final class Palette {
    private static final float[] ALTITUDES = {-14, -6, 0, 8, 25};
    // Sky top, middle and horizon; ground far and near; buildings.
    private static final int[][] COLOURS = {
            {0xFF070C18, 0xFF101B33, 0xFF22304A, 0xFF16222C, 0xFF0B1319, 0xFF3B4D6B},
            {0xFF141B46, 0xFF4A3271, 0xFFB5506F, 0xFF2A1F38, 0xFF150F20, 0xFF3A2250},
            {0xFF3A3F86, 0xFFB5586F, 0xFFFFAE68, 0xFF5A3A4A, 0xFF2C1C2C, 0xFF5B2C52},
            {0xFF2A6298, 0xFF6F9BB6, 0xFFF3CF9B, 0xFF7D6450, 0xFF4A3A30, 0xFF6F6A7C},
            {0xFF15538C, 0xFF3F86B8, 0xFFA9D3E6, 0xFF8A7158, 0xFF5C4A3A, 0xFF5E86A3}};

    final int top, middle, horizon, far, near, buildings;
    /** 0 by day to 1 at night. */
    final float darkness;

    Palette(float altitude) {
        int next = 1;
        while (next < ALTITUDES.length - 1 && altitude > ALTITUDES[next]) next++;
        float part = clamp((altitude - ALTITUDES[next - 1]) / (ALTITUDES[next] - ALTITUDES[next - 1]));
        int[] from = COLOURS[next - 1], to = COLOURS[next];
        top = blend(from[0], to[0], part);
        middle = blend(from[1], to[1], part);
        horizon = blend(from[2], to[2], part);
        far = blend(from[3], to[3], part);
        near = blend(from[4], to[4], part);
        buildings = blend(from[5], to[5], part);
        darkness = clamp((3 - altitude) / 9);
    }

    static float clamp(float value) {
        return Math.max(0, Math.min(1, value));
    }

    static int blend(int from, int to, float part) {
        int mixed = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int a = from >>> shift & 255, b = to >>> shift & 255;
            mixed |= Math.round(a + (b - a) * part) << shift;
        }
        return mixed;
    }
}
