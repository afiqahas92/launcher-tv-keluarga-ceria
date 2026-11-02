package com.poknik910.launchertv;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Buang iklan & bloatware secara dipandu: senarai aplikasi iklan yang dijumpai di TV ini,
 * setiap satu membuka halaman aplikasi di Tetapan TV supaya pengguna sendiri menekan "Lumpuhkan".
 */
public class BersihActivity extends Activity {
    /** {pakej, nama, keterangan, "1" = disyorkan / "0" = pilihan} */
    static final String[][] SENARAI = {
            {"com.google.android.tvrecommendations", "Cadangan kandungan Android TV", "Iklan dan cadangan filem di home screen asal", "1"},
            {"com.google.android.leanbacklauncher.recommendations", "Cadangan home Android TV", "Iklan dan cadangan di home screen asal", "1"},
            {"com.google.android.apps.tv.dreamx", "Ambient mode Google TV", "Gambar dan cadangan kandungan bila TV terbiar", "1"},
            {"com.google.android.backdrop", "Backdrop (Ambient mode)", "Screensaver yang memaparkan cadangan", "1"},
            {"com.google.android.videos", "Google TV / Play Filem", "Promosi filem untuk dibeli atau disewa", "1"},
            {"com.google.android.play.games", "Google Play Games", "Jarang digunakan di TV", "1"},
            {"com.google.android.music", "Google Play Music", "Perkhidmatan lama yang sudah ditutup", "1"},
            {"com.google.android.youtube.tvmusic", "YouTube Music", "Lumpuhkan hanya jika tidak digunakan", "0"},
            {"com.amazon.amazonvideo.livingroom", "Prime Video", "Lumpuhkan hanya jika tidak melanggan", "0"}};

    private LinearLayout list;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = Ui.screen(this);
        root.setPadding(Ui.dp(this, 56), Ui.dp(this, 28), Ui.dp(this, 56), Ui.dp(this, 16));
        root.addView(Ui.text(this, "Buang iklan & bloatware", 28, Ui.TEKS, true));
        TextView sub = Ui.text(this, "Tekan \"Buka\" pada aplikasi di bawah, kemudian pilih \"Lumpuhkan\" (Disable) di halaman Tetapan TV. "
                + "Untuk memulihkan, buka semula dan pilih \"Dayakan\" (Enable).", 14, 0xFFC9D2D0, false);
        sub.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 10));
        root.addView(sub);
        ScrollView sv = new ScrollView(this);
        list = Ui.vbox(this);
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        TextView tip = Ui.text(this, "Tip: matikan juga Screensaver / Ambient mode di Tetapan TV › Sistem supaya iklan tidak muncul bila TV terbiar. "
                + "Sesetengah TV tidak membenarkan aplikasi sistem dilumpuhkan; jika butang Lumpuhkan tiada, aplikasi itu tidak boleh dibuang.", 12, Ui.PUDAR, false);
        tip.setPadding(0, Ui.dp(this, 10), 0, 0);
        root.addView(tip);
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        build();
    }

    private void build() {
        list.removeAllViews();
        PackageManager pm = getPackageManager();
        View first = null;
        int found = 0;
        for (String[] a : SENARAI) {
            ApplicationInfo ai;
            try {
                ai = pm.getApplicationInfo(a[0], 0);
            } catch (PackageManager.NameNotFoundException e) {
                continue;
            }
            found++;
            boolean aktif = ai.enabled;
            LinearLayout row = Ui.hbox(this);
            row.setBackground(Ui.round(this, Ui.KAD, 14));
            row.setPadding(Ui.dp(this, 18), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
            LinearLayout txt = Ui.vbox(this);
            txt.addView(Ui.text(this, a[1] + ("1".equals(a[3]) ? "" : "  (pilihan)"), 16, Ui.TEKS, true));
            txt.addView(Ui.text(this, a[2], 12, Ui.PUDAR, false));
            TextView st = Ui.text(this, aktif ? "AKTIF" : "DILUMPUHKAN", 12, aktif ? Ui.KUNING : Ui.HIJAU, true);
            txt.addView(st);
            row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            Button open = Ui.button(this, aktif ? "Buka & lumpuhkan" : "Buka", aktif);
            open.setTextSize(14);
            open.setOnClickListener(v -> openDetails(a[0]));
            row.addView(open);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            p.setMargins(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
            list.addView(row, p);
            if (first == null) first = open;
        }
        if (found == 0) {
            list.addView(Ui.text(this, "Tiada aplikasi iklan yang dikenali dijumpai di TV ini. Bagus!", 15, Ui.HIJAU, false));
        }
        if (first != null) first.requestFocus();
    }

    private void openDetails(String pkg) {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg)));
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }
}
