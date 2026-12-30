package com.shalaboka.carhome;

import java.util.ArrayList;
import java.util.List;

/** What the shortcut places hold before the driver chooses. */
final class Shortcuts {
    static final int COUNT = 3;
    // ponytail: guessed from the package name, since every head unit names its radio differently; a long press corrects it.
    private static final String[] WANTED = {"com.shalaboka.speedlimit", "radio", "music"};

    private Shortcuts() {}

    /** One id per place, "" where nothing fits. */
    static List<String> defaults(List<String> installed) {
        List<String> chosen = new ArrayList<>();
        for (String wanted : WANTED) {
            String match = "";
            for (String id : installed) {
                boolean fits = id.substring(0, Math.max(0, id.indexOf('/'))).toLowerCase(java.util.Locale.ROOT).contains(wanted);
                if (fits && !chosen.contains(id)) {
                    match = id;
                    break;
                }
            }
            chosen.add(match);
        }
        return chosen;
    }
}
