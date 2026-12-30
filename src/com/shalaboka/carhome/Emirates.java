package com.shalaboka.carhome;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Which emirate a place is in, from borders of OpenStreetMap (made by tools/build_emirates.py). */
final class Emirates {
    /** Anywhere else. */
    static final String NONE = "desert";

    private final List<String> names = new ArrayList<>();
    private final List<float[]> rings = new ArrayList<>();

    Emirates(InputStream borders) throws IOException {
        try (BufferedReader lines = new BufferedReader(new InputStreamReader(borders, StandardCharsets.US_ASCII))) {
            for (String line = lines.readLine(); line != null; line = lines.readLine()) {
                String[] parts = line.split(" ");
                float[] ring = new float[parts.length - 1];
                for (int i = 0; i < ring.length; i++) ring[i] = Float.parseFloat(parts[i + 1]);
                names.add(parts[0]);
                rings.add(ring);
            }
        }
    }

    String at(double lat, double lon) {
        Set<String> inside = new HashSet<>();
        for (int i = 0; i < rings.size(); i++) {
            // A second ring around the same place is a hole in the first.
            if (isInside(rings.get(i), lat, lon) && !inside.add(names.get(i))) inside.remove(names.get(i));
        }
        return inside.isEmpty() ? NONE : inside.iterator().next();
    }

    private static boolean isInside(float[] ring, double lat, double lon) {
        boolean isInside = false;
        for (int i = 0, j = ring.length - 2; i < ring.length; j = i, i += 2) {
            boolean crosses = ring[i] > lat != ring[j] > lat
                    && lon < (ring[j + 1] - ring[i + 1]) * (lat - ring[i]) / (ring[j] - ring[i]) + ring[i + 1];
            if (crosses) isInside = !isInside;
        }
        return isInside;
    }
}
