package com.poknik910.launchertv;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.util.Base64;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Kawalan dari jauh melalui ntfy.sh (percuma). TV mendengar saluran rahsia; semua mesej
 * dienkripsi AES-GCM dengan kunci yang hanya ada pada TV dan telefon yang diluluskan,
 * jadi pelayan ntfy.sh tidak boleh membaca atau memalsukan arahan.
 */
final class Jauh {
    static final String NTFY = "https://ntfy.sh/";
    static final String HALAMAN = "https://poknik910-cyber.github.io/launcher-tv-keluarga-ceria/kawalan.html";
    private static volatile int generasi;
    private static volatile Thread pendengar;
    private static String statusTerakhir = "";
    private static long statusMasa;

    private Jauh() {}

    // ------------------------------------------------------------------ kunci & saluran

    static synchronized String id(Context c) {
        String id = Prefs.str(c, "jauhId", null);
        if (id == null) {
            String chars = "abcdefghijkmnpqrstuvwxyz23456789";
            SecureRandom r = new SecureRandom();
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < 20; i++) b.append(chars.charAt(r.nextInt(chars.length())));
            id = b.toString();
            byte[] k = new byte[32];
            r.nextBytes(k);
            Prefs.putStr(c, "jauhId", id);
            Prefs.putStr(c, "jauhKey", Base64.encodeToString(k, Base64.NO_WRAP | Base64.URL_SAFE | Base64.NO_PADDING));
        }
        return id;
    }

    private static byte[] key(Context c) {
        id(c);
        return Base64.decode(Prefs.str(c, "jauhKey", ""), Base64.URL_SAFE | Base64.NO_PADDING | Base64.NO_WRAP);
    }

    /** Pautan untuk telefon yang diluluskan: saluran + kunci dalam #, tidak dihantar ke pelayan web. */
    static String pautan(Context c, String namaTelefon) {
        String n = namaTelefon == null ? "" : android.net.Uri.encode(namaTelefon);
        return HALAMAN + "#" + id(c) + "." + Prefs.str(c, "jauhKey", "") + "." + n + "." + (T.en() ? "en" : "ms");
    }

    /** Tukar kunci: semua telefon perlu buka pautan baru. */
    static void tukarKunci(Context c) {
        Prefs.putStr(c, "jauhId", null);
        Prefs.putStr(c, "jauhKey", null);
        Prefs.putStr(c, "jauhLast", null);
        generasi++;
        id(c);
        mula(c);
    }

    static String encrypt(Context c, byte[] plain) throws Exception {
        byte[] iv = new byte[12];
        new SecureRandom().nextBytes(iv);
        Cipher ci = Cipher.getInstance("AES/GCM/NoPadding");
        ci.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key(c), "AES"), new GCMParameterSpec(128, iv));
        byte[] ct = ci.doFinal(plain);
        byte[] out = new byte[12 + ct.length];
        System.arraycopy(iv, 0, out, 0, 12);
        System.arraycopy(ct, 0, out, 12, ct.length);
        return Base64.encodeToString(out, Base64.NO_WRAP);
    }

    static byte[] decrypt(Context c, byte[] data) throws Exception {
        Cipher ci = Cipher.getInstance("AES/GCM/NoPadding");
        ci.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key(c), "AES"), new GCMParameterSpec(128, data, 0, 12));
        return ci.doFinal(data, 12, data.length - 12);
    }

    // ------------------------------------------------------------------ mendengar arahan

    /** Mulakan pendengar (sekali sahaja). Dipanggil oleh servis Kunci Kuiz dan home screen. */
    static synchronized void mula(Context c) {
        if (!Lesen.aktif(c)) return;
        if (pendengar != null && pendengar.isAlive()) return;
        Context app = c.getApplicationContext();
        int gen = generasi;
        pendengar = new Thread(() -> dengar(app, gen), "jauh");
        pendengar.setDaemon(true);
        pendengar.start();
    }

    private static void dengar(Context c, int gen) {
        long tunggu = 5000;
        while (gen == generasi) {
            HttpURLConnection con = null;
            try {
                String since = Prefs.str(c, "jauhLast", null);
                URL u = new URL(NTFY + "ltvk" + id(c) + "c/json?since=" + (since == null ? "10m" : since));
                con = (HttpURLConnection) u.openConnection();
                con.setConnectTimeout(15000);
                con.setReadTimeout(120000);
                try (BufferedReader r = new BufferedReader(new InputStreamReader(con.getInputStream(), StandardCharsets.UTF_8))) {
                    tunggu = 5000;
                    String line;
                    while (gen == generasi && (line = r.readLine()) != null) {
                        if (line.trim().isEmpty()) continue;
                        JSONObject ev = new JSONObject(line);
                        if (!"message".equals(ev.optString("event"))) continue;
                        Prefs.putStr(c, "jauhLast", ev.optString("id"));
                        try {
                            proses(c, ev);
                        } catch (Exception ignored) {
                        }
                    }
                }
            } catch (Exception e) {
                try { Thread.sleep(tunggu); } catch (InterruptedException ie) { return; }
                tunggu = Math.min(60000, tunggu * 2);
            } finally {
                if (con != null) con.disconnect();
            }
        }
    }

    private static void proses(Context c, JSONObject ev) throws Exception {
        byte[] enc = Base64.decode(ev.optString("message"), Base64.DEFAULT);
        JSONObject cmd = new JSONObject(new String(decrypt(c, enc), StandardCharsets.UTF_8));
        long ts = cmd.optLong("ts", 0);
        long now = System.currentTimeMillis();
        // Tolak arahan lama atau ulangan.
        if (Math.abs(now - ts) > 15 * 60_000L || ts <= Prefs.lng(c, "jauhTs", 0)) return;
        Prefs.putLng(c, "jauhTs", ts);
        String from = cmd.optString("f", T.t("Telefon", "Phone"));
        switch (cmd.optString("c")) {
            case "msg":
                String text = cmd.optString("t", "").trim();
                if (text.length() > 200) text = text.substring(0, 200);
                if (!text.isEmpty()) Popup.show(c, T.t("Mesej daripada ", "Message from ") + from, text, cmd.optInt("d", 30), null);
                break;
            case "voice":
                JSONObject att = ev.optJSONObject("attachment");
                if (att == null) break;
                byte[] audio = decrypt(c, Net.bytes(att.optString("url")));
                File f = new File(c.getCacheDir(), "jauh_" + System.currentTimeMillis());
                try (FileOutputStream out = new FileOutputStream(f)) {
                    out.write(audio);
                }
                Popup.show(c, T.t("Mesej suara daripada ", "Voice message from ") + from, "🔊 " + T.t("Sedang dimainkan…", "Playing…"), 0, f);
                break;
            case "unlock":
                int min = cmd.optInt("m", 30);
                Prefs.putLng(c, "unlockUntil", now + (min <= 0 ? 24L * 60 : min) * 60_000L);
                break;
            case "lock":
                Prefs.putLng(c, "unlockUntil", 0);
                Prefs.putLng(c, "pauseUntil", 0);
                Prefs.putBool(c, "adminSession", false);
                KunciService.lockNow();
                break;
            case "pause":
                String h = cmd.optString("h", "0");
                long until = 0;
                if ("1".equals(h)) until = now + 3_600_000L;
                else if ("3".equals(h)) until = now + 3 * 3_600_000L;
                else if ("esok".equals(h)) {
                    java.util.Calendar cal = Solat.now();
                    cal.add(java.util.Calendar.DAY_OF_MONTH, 1);
                    cal.set(java.util.Calendar.HOUR_OF_DAY, 6);
                    cal.set(java.util.Calendar.MINUTE, 0);
                    until = cal.getTimeInMillis();
                }
                Prefs.putLng(c, "pauseUntil", until);
                break;
            case "tvoff":
                KunciService.sleep();
                break;
            default:
                break;
        }
        statusTerakhir = "";
        hantarStatus(c);
    }

    // ------------------------------------------------------------------ status untuk dipantau

    /** Hantar status (dienkripsi) jika berubah atau setiap 4 minit. Di luar thread utama. */
    static void hantarStatus(Context c) {
        if (!Lesen.aktif(c)) return;
        try {
            long now = System.currentTimeMillis();
            JSONObject o = new JSONObject();
            String pkg = KunciService.currentApp();
            o.put("app", label(c, pkg));
            o.put("since", KunciService.appSince());
            o.put("locked", pkg != null && Prefs.isLocked(c, pkg) && !Prefs.watchAllowed(c));
            long unlock = Prefs.lng(c, "unlockUntil", 0);
            o.put("unlockUntil", unlock > now ? unlock : 0);
            long pause = Prefs.lng(c, "pauseUntil", 0);
            o.put("pauseUntil", pause > now ? pause : 0);
            o.put("lastPass", Prefs.str(c, "lastPassName", ""));
            o.put("lastPassAt", Prefs.lng(c, "lastPassAt", 0));
            String kandungan = o.toString();
            if (kandungan.equals(statusTerakhir) && now - statusMasa < 4 * 60_000L) return;
            statusTerakhir = kandungan;
            statusMasa = now;
            o.put("ts", now);
            Net.post(NTFY + "ltvk" + id(c) + "s", encrypt(c, o.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ignored) {
        }
    }

    static void hantarStatusAsync(Context c) {
        if (!Lesen.aktif(c)) return;
        Context app = c.getApplicationContext();
        new Thread(() -> hantarStatus(app), "status").start();
    }

    private static String label(Context c, String pkg) {
        if (pkg == null) return "";
        if (pkg.equals(c.getPackageName())) return "Home screen";
        try {
            PackageManager pm = c.getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            return String.valueOf(pm.getApplicationLabel(ai));
        } catch (Exception e) {
            return pkg;
        }
    }
}
