package com.poknik910.launchertv;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

/** Semua tetapan yang disimpan dalam TV ini sahaja. */
final class Prefs {
    static final String[] YOUTUBE = {"com.google.android.youtube.tv", "com.google.android.youtube",
            "org.smarttube.stable", "org.smarttube.beta", "com.teamsmart.videomanager.tv"};
    static final String[] NETFLIX = {"com.netflix.ninja", "com.netflix.mediaclient"};

    private Prefs() {}

    static SharedPreferences p(Context c) {
        return c.getApplicationContext().getSharedPreferences("tetapan", Context.MODE_PRIVATE);
    }

    static boolean bool(Context c, String k, boolean def) { return p(c).getBoolean(k, def); }
    static void putBool(Context c, String k, boolean v) { p(c).edit().putBoolean(k, v).apply(); }
    static int num(Context c, String k, int def) { return p(c).getInt(k, def); }
    static void putNum(Context c, String k, int v) { p(c).edit().putInt(k, v).apply(); }
    static long lng(Context c, String k, long def) { return p(c).getLong(k, def); }
    static void putLng(Context c, String k, long v) { p(c).edit().putLong(k, v).apply(); }
    static String str(Context c, String k, String def) { return p(c).getString(k, def); }
    static void putStr(Context c, String k, String v) { p(c).edit().putString(k, v).apply(); }

    // ---- Persediaan ----
    static boolean setupDone(Context c) { return bool(c, "setupDone", false); }
    static String zone(Context c) {
        Solat.aturTz(str(c, "zoneTz", null));
        return str(c, "zone", "SGR01");
    }
    static String zoneLabel(Context c) { return str(c, "zoneLabel", ""); }

    // ---- Kuiz ----
    static int numQuestions(Context c) { return num(c, "numQ", 50); }
    static int passMark(Context c) { return Math.min(num(c, "pass", 45), numQuestions(c)); }
    static int rewardMinutes(Context c) { return num(c, "reward", 30); }

    /** Pakej yang dikunci sekarang, mengikut suis Admin. */
    static String lockGroup(Context c, String pkg) {
        if (pkg == null) return null;
        if (bool(c, "kuizYt", true)) for (String s : YOUTUBE) if (s.equals(pkg)) return "YouTube";
        if (bool(c, "kuizNf", true)) for (String s : NETFLIX) if (s.equals(pkg)) return "Netflix";
        if (KunciAppLain.ada(c, pkg)) return KunciAppLain.nama(c, pkg);
        return null;
    }

    static boolean isLocked(Context c, String pkg) {
        return lockGroup(c, pkg) != null;
    }

    /** Boleh buka app ini tanpa kuiz? App tambahan ada kuiz berasingan. */
    static boolean watchAllowed(Context c, String pkg) {
        if (!KunciAppLain.ada(c, pkg)) return watchAllowed(c);
        long now = System.currentTimeMillis();
        return bool(c, "adminSession", false)
                || lng(c, "pauseUntil", 0) > now
                || lng(c, KunciAppLain.kunciMasa(pkg), 0) > now;
    }

    /** Boleh tonton sekarang tanpa kuiz? */
    static boolean watchAllowed(Context c) {
        long now = System.currentTimeMillis();
        return bool(c, "adminSession", false)
                || lng(c, "unlockUntil", 0) > now
                || lng(c, "pauseUntil", 0) > now;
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

    static String randomHex(int bytes) {
        byte[] b = new byte[bytes];
        new SecureRandom().nextBytes(b);
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(String.format("%02x", x));
        return s.toString();
    }

    // ---- Profil anak ----
    static final class Child {
        String id;
        String name;
        int age;
        long failUntil;
    }

    static List<Child> children(Context c) {
        List<Child> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(str(c, "profiles", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                Child k = new Child();
                k.id = o.getString("id");
                k.name = o.getString("name");
                k.age = o.getInt("age");
                k.failUntil = o.optLong("failUntil", 0);
                out.add(k);
            }
        } catch (JSONException ignored) {
        }
        return out;
    }

    static void saveChildren(Context c, List<Child> list) {
        JSONArray a = new JSONArray();
        try {
            for (Child k : list) {
                JSONObject o = new JSONObject();
                o.put("id", k.id);
                o.put("name", k.name);
                o.put("age", k.age);
                o.put("failUntil", k.failUntil);
                a.put(o);
            }
        } catch (JSONException ignored) {
        }
        putStr(c, "profiles", a.toString());
    }

    static Child child(Context c, String id) {
        for (Child k : children(c)) if (k.id.equals(id)) return k;
        return null;
    }

    static void updateChild(Context c, Child changed) {
        List<Child> list = children(c);
        for (int i = 0; i < list.size(); i++) if (list.get(i).id.equals(changed.id)) list.set(i, changed);
        saveChildren(c, list);
    }

    static void addChild(Context c, String name, int age) {
        List<Child> list = children(c);
        Child k = new Child();
        k.id = randomHex(4);
        k.name = name;
        k.age = age;
        list.add(k);
        saveChildren(c, list);
    }

    static void removeChild(Context c, String id) {
        List<Child> list = children(c);
        for (int i = list.size() - 1; i >= 0; i--) if (list.get(i).id.equals(id)) list.remove(i);
        saveChildren(c, list);
    }

    /** "Prasekolah", "Tahun 3", "Tingkatan 2". */
    static String level(int age) {
        if (age <= 6) return T.t("Prasekolah", "Preschool");
        if (age <= 12) return T.t("Tahun ", "Year ") + (age - 6);
        return T.t("Tingkatan ", "Form ") + Math.min(5, age - 12);
    }
}
