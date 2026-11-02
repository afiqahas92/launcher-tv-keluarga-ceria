package com.poknik910.launchertv;

import android.content.Context;

/** Bahasa paparan: Bahasa Malaysia (asal) atau English. Dipilih di persediaan pertama atau Tetapan. */
final class T {
    private static volatile boolean en;

    private T() {}

    /** Baca pilihan bahasa dari tetapan. Panggil di onCreate setiap skrin. */
    static void load(Context c) {
        en = "en".equals(Prefs.str(c, "lang", "ms"));
    }

    static void set(Context c, String lang) {
        Prefs.putStr(c, "lang", lang);
        en = "en".equals(lang);
    }

    static boolean en() {
        return en;
    }

    /** Teks dalam bahasa semasa. */
    static String t(String ms, String english) {
        return en ? english : ms;
    }
}
