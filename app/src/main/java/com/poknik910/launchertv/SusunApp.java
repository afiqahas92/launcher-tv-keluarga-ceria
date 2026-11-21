package com.poknik910.launchertv;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

/** Susunan app kegemaran di baris bawah skrin utama. */
final class SusunApp {
    static final String KEY = "susunApp";
    static final int SLOT = 4;
    private static boolean dalam;

    private SusunApp() {}

    static List<String> simpanan(Context c) {
        List<String> out = new ArrayList<>();
        String s = Prefs.str(c, KEY, "");
        if (s == null || s.isEmpty()) return out;
        for (String p : s.split(",")) if (!p.trim().isEmpty()) out.add(p.trim());
        return out;
    }

    static void simpan(Context c, List<String> pkgs) {
        Prefs.putStr(c, KEY, TextUtils.join(",", pkgs));
    }

    static void setSemula(Context c) {
        Prefs.putStr(c, KEY, "");
    }

    /** Dipanggil di awal Apps.favourites. null = guna susunan asal. */
    static List<Apps.Entry> kegemaran(Context c, int n) {
        if (dalam) return null;
        List<String> pilih = simpanan(c);
        if (pilih.isEmpty()) return null;
        try {
            List<Apps.Entry> all = Apps.all(c);
            List<Apps.Entry> out = new ArrayList<>();
            for (String p : pilih) {
                for (Apps.Entry e : all) {
                    if (e.pkg.equals(p) && out.size() < n && !out.contains(e)) out.add(e);
                }
            }
            if (out.size() < n) {
                dalam = true;
                List<Apps.Entry> asal;
                try { asal = Apps.favourites(c, n + pilih.size()); } finally { dalam = false; }
                for (Apps.Entry e : asal) {
                    if (out.size() >= n) break;
                    boolean ada = false;
                    for (Apps.Entry o : out) if (o.pkg.equals(e.pkg)) ada = true;
                    if (!ada) out.add(e);
                }
            }
            return out;
        } catch (Exception e) {
            return null;
        }
    }

    /** Dipanggil selepas baris app dilukis: tekan lama pada app untuk susun. */
    static void pasang(final Activity a, LinearLayout row) {
        try {
            int n = Math.max(0, row.getChildCount() - 2);
            for (int i = 0; i < n; i++) {
                View v = row.getChildAt(i);
                v.setOnLongClickListener(x -> { buka(a); return true; });
            }
            if (row.getChildCount() > 0) {
                row.getChildAt(row.getChildCount() - 1).setOnLongClickListener(x -> { buka(a); return true; });
            }
        } catch (Exception ignored) {
        }
    }

    static void buka(Activity a) {
        try {
            a.startActivity(new Intent(a, SusunAppActivity.class));
        } catch (Exception e) {
            Toast.makeText(a, "Tidak dapat dibuka", Toast.LENGTH_SHORT).show();
        }
    }
}
