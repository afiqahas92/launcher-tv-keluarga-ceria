package com.poknik910.launchertv;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** App tambahan (selain YouTube dan Netflix) yang dikunci oleh admin. Setiap app ada kuiz berasingan. */
final class KunciAppLain {
    static final String KEY = "kunciLain";

    private KunciAppLain() {}

    static List<String> senarai(Context c) {
        List<String> out = new ArrayList<>();
        String s = Prefs.str(c, KEY, "");
        if (s == null || s.isEmpty()) return out;
        for (String p : s.split(",")) if (!p.trim().isEmpty() && !out.contains(p.trim())) out.add(p.trim());
        return out;
    }

    static void simpan(Context c, List<String> pkgs) {
        Prefs.putStr(c, KEY, TextUtils.join(",", pkgs));
    }

    static boolean ada(Context c, String pkg) {
        return pkg != null && senarai(c).contains(pkg);
    }

    static void tambah(Context c, String pkg) {
        List<String> l = senarai(c);
        if (!l.contains(pkg)) { l.add(pkg); simpan(c, l); }
    }

    static void buang(Context c, String pkg) {
        List<String> l = senarai(c);
        l.remove(pkg);
        simpan(c, l);
        Prefs.putLng(c, kunciMasa(pkg), 0L);
    }

    /** Nama kunci masa buka untuk app ini (kuiz berasingan). */
    static String kunciMasa(String pkg) { return "unlock_" + pkg; }

    static String nama(Context c, String pkg) {
        try {
            PackageManager pm = c.getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Exception e) {
            return pkg;
        }
    }

    /** App yang tidak boleh dipilih: launcher ini, YouTube/Netflix (ada suis sendiri), dan yang sudah dikunci. */
    static boolean bolehPilih(Context c, String pkg) {
        if (pkg.equals(c.getPackageName())) return false;
        for (String s : Prefs.YOUTUBE) if (s.equals(pkg)) return false;
        for (String s : Prefs.NETFLIX) if (s.equals(pkg)) return false;
        return !ada(c, pkg);
    }

    // ---------- Bahagian dalam Panel Admin › Mod Kuiz ----------

    static void tambahTetapan(final Activity a, LinearLayout list) {
        try {
            final LinearLayout kotak = Ui.vbox(a);
            list.addView(kotak);
            lukis(a, kotak);
            // Lukis semula bila kembali dari skrin pilih app.
            kotak.getViewTreeObserver().addOnWindowFocusChangeListener(f -> { if (f) lukis(a, kotak); });
        } catch (Exception ignored) {
        }
    }

    private static void lukis(final Activity a, final LinearLayout kotak) {
        kotak.removeAllViews();
        List<String> l = senarai(a);
        TextView t = Ui.text(a, T.t("App lain yang dikunci · kuiz berasingan untuk setiap app", "Other locked apps · a separate quiz for each app"), 13.0f, Ui.PUDAR, false);
        t.setPadding(Ui.dp(a, 4f), Ui.dp(a, 10f), 0, Ui.dp(a, 6f));
        kotak.addView(t);
        for (final String pkg : l) {
            LinearLayout kad = Ui.hbox(a);
            kad.setBackground(Ui.round(a, Ui.KAD, 14.0f));
            kad.setPadding(Ui.dp(a, 20f), Ui.dp(a, 12f), Ui.dp(a, 14f), Ui.dp(a, 12f));
            LinearLayout teks = Ui.vbox(a);
            teks.addView(Ui.text(a, nama(a, pkg), 16.0f, Ui.TEKS, true));
            teks.addView(Ui.text(a, T.t("Dikunci · perlu lulus kuiz untuk dibuka", "Locked · pass the quiz to open"), 13.0f, Ui.HIJAU, false));
            kad.addView(teks, new LinearLayout.LayoutParams(0, -2, 1.0f));
            Button buang = Ui.button(a, T.t("Buang", "Remove"), false);
            buang.setTextSize(14.0f);
            buang.setTextColor(Ui.MERAH);
            buang.setOnClickListener(v -> { buang(a, pkg); lukis(a, kotak); });
            kad.addView(buang);
            kotak.addView(kad, Ui.lpm(a, -1, -2, 0f, 0f, 0f, 8f));
        }
        Button tambah = Ui.button(a, T.t("+ Tambah app untuk dikunci", "+ Add an app to lock"), false);
        tambah.setTextSize(15.0f);
        tambah.setTextColor(Ui.KUNING);
        tambah.setOnClickListener(v -> a.startActivity(new Intent(a, KunciAppActivity.class)));
        kotak.addView(tambah, Ui.lpm(a, -1, -2, 0f, 2f, 0f, 10f));
    }
}
