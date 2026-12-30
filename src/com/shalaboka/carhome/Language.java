package com.shalaboka.carhome;

import android.content.Context;
import android.content.res.Configuration;

import java.util.Locale;

/** Arabic unless the driver picks English; head units are often stuck on one system language. */
final class Language {
    private static final String KEY = "language", ARABIC = "ar", ENGLISH = "en";

    private Language() {}

    static Context wrap(Context base) {
        Configuration only = new Configuration();
        only.fontScale = 0; // undefined: keep the head unit's own
        only.setLocale(locale(base));
        return base.createConfigurationContext(only);
    }

    static void switchOver(Context context) {
        String other = isArabic(context) ? ENGLISH : ARABIC;
        context.getSharedPreferences(MainActivity.PREFS, Context.MODE_PRIVATE).edit().putString(KEY, other).commit();
    }

    /** With 0-9 in both, and the Egyptian names of the months. */
    static Locale locale(Context context) {
        return Locale.forLanguageTag(isArabic(context) ? "ar-EG-u-nu-latn" : "en-GB");
    }

    static boolean isArabic(Context context) {
        return now(context).equals(ARABIC);
    }

    private static String now(Context context) {
        return context.getSharedPreferences(MainActivity.PREFS, Context.MODE_PRIVATE).getString(KEY, ARABIC);
    }
}
