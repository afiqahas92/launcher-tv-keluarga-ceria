package com.poknik910.launchertv;

import android.content.Context;

/**
 * Ciri berbayar "Kawalan telefon" (RM15). Kata laluan pengaktifan diberi oleh pembuat selepas bayaran.
 * Hanya cincangan (hash) disimpan di sini, bukan kata laluan itu sendiri.
 */
final class Lesen {
    static final String HARGA = "RM15";
    static final String WA_PEMBUAT = "60199409950";
    private static final String HASH = "04b77d787a237ef9e3b095d1f619832642b3a378a1d8c7a7d7c2fbc340dd5bc9";
    private static final int MAKS_SALAH = 5;
    private static final long KUNCI_MS = 30 * 60_000L;

    static final int OK = 0, SALAH = 1, DIKUNCI = 2;

    private Lesen() {}

    static boolean aktif(Context c) {
        return Prefs.bool(c, "lesenAktif", false);
    }

    /** Minit lagi sebelum boleh cuba semula (0 jika boleh cuba sekarang). */
    static long minitDikunci(Context c) {
        long left = Prefs.lng(c, "lesenKunci", 0) - System.currentTimeMillis();
        return left > 0 ? left / 60_000L + 1 : 0;
    }

    static int cuba(Context c, String kod) {
        if (minitDikunci(c) > 0) return DIKUNCI;
        if (HASH.equals(Prefs.sha("ltvk-lesen-v1:" + kod.trim()))) {
            Prefs.putBool(c, "lesenAktif", true);
            Prefs.putNum(c, "lesenSalah", 0);
            return OK;
        }
        int salah = Prefs.num(c, "lesenSalah", 0) + 1;
        if (salah >= MAKS_SALAH) {
            Prefs.putLng(c, "lesenKunci", System.currentTimeMillis() + KUNCI_MS);
            salah = 0;
        }
        Prefs.putNum(c, "lesenSalah", salah);
        return minitDikunci(c) > 0 ? DIKUNCI : SALAH;
    }

    static String mesejWhatsApp() {
        return T.t("Assalamualaikum. Saya nak aktifkan Kawalan telefon untuk Launcher TV Keluarga (" + HARGA + ").",
                "Hi. I'd like to activate Phone control for Launcher TV Keluarga (" + HARGA + ").");
    }
}
