package com.poknik910.kuizanak;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;

/** Semak GitHub Releases untuk versi baru, muat turun dan minta pengguna pasang. */
final class Updater {
    static final class Release {
        String version;
        String notes;
        String apkUrl;
    }

    private Updater() {}

    /** Semak sekali sehari (atau serta-merta jika force). Di luar thread utama. */
    static Release check(Context c, boolean force) {
        long now = System.currentTimeMillis();
        if (!force && now - Prefs.lng(c, "updateCheckedAt", 0) < 12 * 3_600_000L) {
            return cached(c);
        }
        try {
            // Aplikasi telefon diterbitkan dengan tag "telefon-vX.Y.Z" (berasingan daripada launcher TV).
            JSONArray rels = new JSONArray(Net.get("https://api.github.com/repos/" + BuildConfig.GITHUB_REPO + "/releases?per_page=30"));
            Prefs.putLng(c, "updateCheckedAt", now);
            JSONObject o = null;
            for (int i = 0; i < rels.length(); i++) {
                JSONObject r = rels.getJSONObject(i);
                if (r.optBoolean("draft") || r.optBoolean("prerelease")) continue;
                if (!r.optString("tag_name", "").startsWith("telefon-v")) continue;
                if (o == null || newer(r.optString("tag_name").replace("telefon-v", ""), o.optString("tag_name").replace("telefon-v", ""))) o = r;
            }
            if (o == null) return cached(c);
            String tag = o.optString("tag_name", "").replace("telefon-v", "");
            JSONArray assets = o.optJSONArray("assets");
            String url = null;
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject a = assets.getJSONObject(i);
                    if (a.optString("name").endsWith(".apk")) url = a.optString("browser_download_url");
                }
            }
            if (url != null && newer(tag, BuildConfig.VERSION_NAME)) {
                Prefs.putStr(c, "updVersion", tag);
                Prefs.putStr(c, "updNotes", o.optString("body", ""));
                Prefs.putStr(c, "updUrl", url);
            } else {
                Prefs.putStr(c, "updVersion", null);
            }
        } catch (Exception ignored) {
        }
        return cached(c);
    }

    static Release cached(Context c) {
        String v = Prefs.str(c, "updVersion", null);
        if (v == null || !newer(v, BuildConfig.VERSION_NAME)) return null;
        Release r = new Release();
        r.version = v;
        r.notes = Prefs.str(c, "updNotes", "");
        r.apkUrl = Prefs.str(c, "updUrl", null);
        return r.apkUrl == null ? null : r;
    }

    /** "1.2.0" lebih baru daripada "1.1.9"? Versi "-dev" dianggap lama. */
    static boolean newer(String a, String b) {
        int[] x = parse(a), y = parse(b);
        for (int i = 0; i < 3; i++) if (x[i] != y[i]) return x[i] > y[i];
        return false;
    }

    private static int[] parse(String v) {
        int[] out = new int[3];
        if (v == null) return out;
        String[] p = v.split("[^0-9]+");
        int k = 0;
        for (String s : p) {
            if (s.isEmpty() || k >= 3) continue;
            try { out[k++] = Integer.parseInt(s); } catch (NumberFormatException ignored) { }
        }
        if (v.contains("dev")) out[0] = 0;
        return out;
    }

    /** Pasang APK yang dimuat turun. Android akan tunjuk skrin pengesahan. */
    static void install(Context c, File apk) throws Exception {
        PackageInstaller pi = c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        int id = pi.createSession(params);
        try (PackageInstaller.Session s = pi.openSession(id)) {
            try (InputStream in = new FileInputStream(apk); OutputStream out = s.openWrite("app.apk", 0, apk.length())) {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                s.fsync(out);
            }
            Intent cb = new Intent(c, UpdateActivity.class).setAction("pasang_selesai");
            PendingIntent p = PendingIntent.getActivity(c, 7, cb, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
            s.commit(p.getIntentSender());
        }
    }
}
