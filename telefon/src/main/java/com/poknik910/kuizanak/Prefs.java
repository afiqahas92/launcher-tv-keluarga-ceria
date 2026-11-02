package com.poknik910.kuizanak;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Calendar;

/** Semua tetapan aplikasi telefon anak. Satu telefon = satu anak. */
final class Prefs {
    private Prefs() {}

    static SharedPreferences p(Context c) {
        return c.getApplicationContext().getSharedPreferences("kuiz", Context.MODE_PRIVATE);
    }

    static boolean bool(Context c, String k, boolean d) { return p(c).getBoolean(k, d); }
    static int num(Context c, String k, int d) { return p(c).getInt(k, d); }
    static long lng(Context c, String k, long d) { return p(c).getLong(k, d); }
    static String str(Context c, String k, String d) { return p(c).getString(k, d); }

    static void putBool(Context c, String k, boolean v) { p(c).edit().putBoolean(k, v).apply(); }
    static void putNum(Context c, String k, int v) { p(c).edit().putInt(k, v).apply(); }
    static void putLng(Context c, String k, long v) { p(c).edit().putLong(k, v).apply(); }
    static void putStr(Context c, String k, String v) { p(c).edit().putString(k, v).apply(); }

    // ---- persediaan & anak ----
    static boolean setupDone(Context c) { return bool(c, "setupDone", false); }
    static String childName(Context c) { return str(c, "childName", "Anak"); }
    static int childAge(Context c) { return num(c, "childAge", 10); }

    // ---- kuiz ----
    static int numQuestions(Context c) { return num(c, "numQ", 50); }
    static int passMark(Context c) { return Math.min(num(c, "pass", 45), numQuestions(c)); }
    static int rewardMinutes(Context c) { return num(c, "reward", 30); }

    /** Adakah kuiz dihidupkan untuk kumpulan aplikasi ini (youtube/tiktok/facebook/roblox)? */
    static boolean lockOn(Context c, String group) { return bool(c, "lock_" + group, true); }

    static long unlockedUntil(Context c, String group) { return lng(c, "until_" + group, 0); }

    static boolean paused(Context c) { return lng(c, "pauseUntil", 0) > System.currentTimeMillis(); }

    static boolean protectSettings(Context c) { return bool(c, "protect", true); }

    /** Ibu bapa baru masukkan PIN: Tetapan dan pemasang pakej dibuka sementara. */
    static void adminGrace(Context c) {
        putLng(c, "settingsUntil", System.currentTimeMillis() + 10 * 60_000L);
    }

    static boolean settingsOpen(Context c) { return lng(c, "settingsUntil", 0) > System.currentTimeMillis(); }

    static long endOfToday() {
        Calendar k = Calendar.getInstance();
        k.add(Calendar.DAY_OF_YEAR, 1);
        k.set(Calendar.HOUR_OF_DAY, 6);
        k.set(Calendar.MINUTE, 0);
        k.set(Calendar.SECOND, 0);
        return k.getTimeInMillis();
    }

    // ---- PIN ----
    static boolean hasPin(Context c) { return str(c, "pinHash", null) != null; }

    static void setPin(Context c, String pin) {
        String salt = randomHex(8);
        p(c).edit().putString("pinSalt", salt).putString("pinHash", sha(salt + pin)).apply();
    }

    static boolean checkPin(Context c, String pin) {
        String salt = str(c, "pinSalt", "");
        String h = str(c, "pinHash", null);
        return h != null && h.equals(sha(salt + pin));
    }

    static String newRecoveryCode(Context c) {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        SecureRandom r = new SecureRandom();
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            if (i == 4) b.append('-');
            b.append(chars.charAt(r.nextInt(chars.length())));
        }
        String code = b.toString();
        putStr(c, "recoveryHash", sha("pulih" + code.replace("-", "")));
        return code;
    }

    static boolean checkRecovery(Context c, String code) {
        String h = str(c, "recoveryHash", null);
        String clean = code.toUpperCase().replace("-", "").replace(" ", "");
        return h != null && h.equals(sha("pulih" + clean));
    }

    static String sha(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder b = new StringBuilder();
            for (byte x : d) b.append(String.format("%02x", x));
            return b.toString();
        } catch (Exception e) {
            return s;
        }
    }

    private static String randomHex(int bytes) {
        byte[] b = new byte[bytes];
        new SecureRandom().nextBytes(b);
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(String.format("%02x", x));
        return s.toString();
    }

    /** "Prasekolah", "Tahun 3", "Tingkatan 2". */
    static String level(int age) {
        if (age <= 6) return T.t("Prasekolah", "Preschool");
        if (age <= 12) return T.t("Tahun ", "Year ") + (age - 6);
        return T.t("Tingkatan ", "Form ") + Math.min(5, age - 12);
    }

    static String asset(Context c, String name) {
        try (InputStream in = c.getAssets().open(name)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toString(StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            return "{}";
        }
    }
}
