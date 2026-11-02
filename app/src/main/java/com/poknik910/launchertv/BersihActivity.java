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
    static String[][] senarai() {
        return new String[][]{
            {"com.google.android.tvrecommendations", T.t("Cadangan kandungan Android TV", "Android TV content recommendations"), T.t("Iklan dan cadangan filem di home screen asal", "Ads and movie suggestions on the original home screen"), "1"},
            {"com.google.android.leanbacklauncher.recommendations", T.t("Cadangan home Android TV", "Android TV home recommendations"), T.t("Iklan dan cadangan di home screen asal", "Ads and suggestions on the original home screen"), "1"},
            {"com.google.android.apps.tv.dreamx", T.t("Ambient mode Google TV", "Google TV Ambient mode"), T.t("Gambar dan cadangan kandungan bila TV terbiar", "Photos and content suggestions when the TV is idle"), "1"},
            {"com.google.android.backdrop", "Backdrop (Ambient mode)", T.t("Screensaver yang memaparkan cadangan", "Screensaver that shows suggestions"), "1"},
            {"com.google.android.videos", T.t("Google TV / Play Filem", "Google TV / Play Movies"), T.t("Promosi filem untuk dibeli atau disewa", "Promotions for movies to buy or rent"), "1"},
            {"com.google.android.play.games", "Google Play Games", T.t("Jarang digunakan di TV", "Rarely used on a TV"), "1"},
            {"com.google.android.music", "Google Play Music", T.t("Perkhidmatan lama yang sudah ditutup", "An old service that has been shut down"), "1"},
            {"com.google.android.youtube.tvmusic", "YouTube Music", T.t("Lumpuhkan hanya jika tidak digunakan", "Disable only if you don't use it"), "0"},
            {"com.amazon.amazonvideo.livingroom", "Prime Video", T.t("Lumpuhkan hanya jika tidak melanggan", "Disable only if you don't subscribe"), "0"}};
    }

    private LinearLayout list;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        LinearLayout root = Ui.screen(this);
        root.setPadding(Ui.dp(this, 56), Ui.dp(this, 28), Ui.dp(this, 56), Ui.dp(this, 16));
        root.addView(Ui.text(this, T.t("Buang iklan & bloatware", "Remove ads & bloatware"), 28, Ui.TEKS, true));
        TextView sub = Ui.text(this, T.t("Tekan \"Buka\" pada aplikasi di bawah, kemudian pilih \"Lumpuhkan\" (Disable) di halaman Tetapan TV. "
                + "Untuk memulihkan, buka semula dan pilih \"Dayakan\" (Enable).", "Press \"Open\" on an app below, then choose \"Disable\" on the TV Settings page. "
                + "To restore it, open it again and choose \"Enable\"."), 14, 0xFFC9D2D0, false);
        sub.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 10));
        root.addView(sub);
        ScrollView sv = new ScrollView(this);
        list = Ui.vbox(this);
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        TextView tip = Ui.text(this, T.t("Tip: matikan juga Screensaver / Ambient mode di Tetapan TV › Sistem supaya iklan tidak muncul bila TV terbiar. "
                + "Sesetengah TV tidak membenarkan aplikasi sistem dilumpuhkan; jika butang Lumpuhkan tiada, aplikasi itu tidak boleh dibuang.", "Tip: also turn off Screensaver / Ambient mode in TV Settings › System so ads don't appear when the TV is idle. "
                + "Some TVs don't allow system apps to be disabled; if there is no Disable button, that app cannot be removed."), 12, Ui.PUDAR, false);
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
        for (String[] a : senarai()) {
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
            txt.addView(Ui.text(this, a[1] + ("1".equals(a[3]) ? "" : T.t("  (pilihan)", "  (optional)")), 16, Ui.TEKS, true));
            txt.addView(Ui.text(this, a[2], 12, Ui.PUDAR, false));
            TextView st = Ui.text(this, aktif ? T.t("AKTIF", "ACTIVE") : T.t("DILUMPUHKAN", "DISABLED"), 12, aktif ? Ui.KUNING : Ui.HIJAU, true);
            txt.addView(st);
            row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            Button open = Ui.button(this, aktif ? T.t("Buka & lumpuhkan", "Open & disable") : T.t("Buka", "Open"), aktif);
            open.setTextSize(14);
            open.setOnClickListener(v -> openDetails(a[0]));
            row.addView(open);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            p.setMargins(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
            list.addView(row, p);
            if (first == null) first = open;
        }
        if (found == 0) {
            list.addView(Ui.text(this, T.t("Tiada aplikasi iklan yang dikenali dijumpai di TV ini. Bagus!", "No known ad apps were found on this TV. Great!"), 15, Ui.HIJAU, false));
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
