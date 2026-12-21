package com.vietanh.bilingualquiz;

import android.content.Context;
import android.content.res.Configuration;

import java.util.Locale;

/** Reads and updates the app-wide language choice shared by every screen. */
public final class LanguageSettings {
    private static final String SETTINGS = "settings";
    private static final String LANGUAGE_KEY = "vietnamese";

    private LanguageSettings() { }

    public static boolean isVietnamese(Context context) {
        return context.getSharedPreferences(SETTINGS, Context.MODE_PRIVATE)
                .getBoolean(LANGUAGE_KEY, true);
    }

    public static void setVietnamese(Context context, boolean vietnamese) {
        context.getSharedPreferences(SETTINGS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(LANGUAGE_KEY, vietnamese)
                .apply();
        updateLocale(context, vietnamese);
    }

    public static void updateLocale(Context context, boolean vietnamese) {
        Locale locale = new Locale(vietnamese ? "vi" : "en");
        Locale.setDefault(locale);
        Configuration config = new Configuration();
        config.setLocale(locale);
        context.getResources().updateConfiguration(config, context.getResources().getDisplayMetrics());
    }
}
