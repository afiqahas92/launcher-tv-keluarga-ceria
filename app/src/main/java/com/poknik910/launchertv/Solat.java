package com.poknik910.launchertv;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * Waktu solat rasmi JAKIM e-Solat melalui api.waktusolat.app.
 * Disimpan sebulan demi sebulan supaya tetap dipaparkan bila internet terputus.
 */
final class Solat {
    static final String[] KEYS = {"fajr", "syuruk", "dhuhr", "asr", "maghrib", "isha"};
    private static final String[] NAMA_MS = {"Subuh", "Syuruk", "Zohor", "Asar", "Maghrib", "Isyak"};
    private static final String[] NAMA_EN = {"Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha"};

    static String nama(int i) {
        return (T.en() ? NAMA_EN : NAMA_MS)[Math.max(0, Math.min(5, i))];
    }
    static final int SYURUK = 1;
    static final TimeZone TZ = TimeZone.getTimeZone("Asia/Kuala_Lumpur");
    private static final String API = "https://api.waktusolat.app";
    private static final String[] BULAN_HIJRI_EN = {"Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani", "Jumada al-Awwal",
            "Jumada al-Thani", "Rajab", "Shaban", "Ramadan", "Shawwal", "Dhu al-Qadah", "Dhu al-Hijjah"};
    private static final String[] BULAN_HIJRI = {"Muharam", "Safar", "Rabiulawal", "Rabiulakhir", "Jamadilawal",
            "Jamadilakhir", "Rejab", "Syaaban", "Ramadan", "Syawal", "Zulkaedah", "Zulhijah"};

    static final class Hari {
        final long[] masa = new long[6];
        String hijri = "";
    }

    static final class Seterusnya {
        int index;
        long at;
    }

    private Solat() {}

    private static SharedPreferences cache(Context c) {
        return c.getApplicationContext().getSharedPreferences("solat_cache", Context.MODE_PRIVATE);
    }

    static Calendar now() {
        return Calendar.getInstance(TZ);
    }

    private static String key(String zone, int year, int month1) {
        return zone + "_" + year + "_" + month1;
    }

    static Hari hari(Context c, String zone, Calendar cal) {
        String raw = cache(c).getString(key(zone, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1), null);
        if (raw == null) return null;
        try {
            JSONObject o = new JSONObject(raw);
            JSONArray arr = o.has("prayers") ? o.getJSONArray("prayers") : o.getJSONArray("prayerTime");
            int dom = cal.get(Calendar.DAY_OF_MONTH);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject d = arr.getJSONObject(i);
                if (d.optInt("day", -1) != dom) continue;
                Hari h = new Hari();
                for (int j = 0; j < KEYS.length; j++) h.masa[j] = d.getLong(KEYS[j]) * 1000L;
                h.hijri = d.optString("hijri", "");
                return h;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    static Hari today(Context c) {
        return hari(c, Prefs.zone(c), now());
    }

    /** Solat seterusnya selepas sekarang (Syuruk dilangkau). Lihat hari ini dan esok. */
    static Seterusnya next(Context c, long nowMs) {
        Calendar cal = now();
        cal.setTimeInMillis(nowMs);
        for (int off = 0; off < 2; off++) {
            Hari h = hari(c, Prefs.zone(c), cal);
            if (h != null) {
                for (int i = 0; i < 6; i++) {
                    if (i == SYURUK) continue;
                    if (h.masa[i] > nowMs) {
                        Seterusnya s = new Seterusnya();
                        s.index = i;
                        s.at = h.masa[i];
                        return s;
                    }
                }
            }
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }
        return null;
    }

    /** Pastikan bulan ini (dan bulan depan bila hujung bulan) sudah disimpan. Di luar thread utama. */
    static boolean ensure(Context c) {
        String zone = Prefs.zone(c);
        Calendar cal = now();
        boolean ok = ensureMonth(c, zone, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1);
        if (cal.get(Calendar.DAY_OF_MONTH) >= 20) {
            cal.add(Calendar.MONTH, 1);
            ensureMonth(c, zone, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1);
        }
        return ok;
    }

    private static boolean ensureMonth(Context c, String zone, int year, int month1) {
        String k = key(zone, year, month1);
        if (cache(c).contains(k)) return true;
        try {
            String raw = Net.get(API + "/v2/solat/" + zone + "?year=" + year + "&month=" + month1);
            JSONObject o = new JSONObject(raw);
            JSONArray arr = o.has("prayers") ? o.getJSONArray("prayers") : o.getJSONArray("prayerTime");
            if (arr.length() < 28) return false;
            cache(c).edit().putString(k, raw).apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static void clear(Context c) {
        cache(c).edit().clear().apply();
    }

    /** Senarai zon JAKIM: [{jakimCode, negeri, daerah}]. */
    static JSONArray zones(Context c) {
        try {
            JSONArray z = new JSONArray(Net.get(API + "/zones"));
            if (z.length() > 0) {
                cache(c).edit().putString("zones", z.toString()).apply();
                return z;
            }
        } catch (Exception ignored) {
        }
        try {
            String saved = cache(c).getString("zones", null);
            if (saved != null) return new JSONArray(saved);
        } catch (Exception ignored) {
        }
        return null;
    }

    static String hm(long ms) {
        Calendar cal = now();
        cal.setTimeInMillis(ms);
        int h = cal.get(Calendar.HOUR_OF_DAY);
        int m = cal.get(Calendar.MINUTE);
        return (h < 10 ? "0" : "") + h + ":" + (m < 10 ? "0" : "") + m;
    }

    /** "1448-05-22" jadi "22 Jamadilawal 1448H". */
    static String hijriText(String iso) {
        try {
            String[] p = iso.split("-");
            return Integer.parseInt(p[2]) + " " + (T.en() ? BULAN_HIJRI_EN : BULAN_HIJRI)[Integer.parseInt(p[1]) - 1] + " " + p[0] + (T.en() ? " AH" : "H");
        } catch (RuntimeException e) {
            return "";
        }
    }
}
