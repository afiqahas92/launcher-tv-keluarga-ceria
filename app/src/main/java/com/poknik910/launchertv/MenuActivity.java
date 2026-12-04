package com.poknik910.launchertv;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Menu butang Tetapan di home screen. */
public class MenuActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        LinearLayout root = Ui.screen(this);
        root.setPadding(Ui.dp(this, 64), Ui.dp(this, 40), Ui.dp(this, 64), Ui.dp(this, 24));
        root.addView(Ui.text(this, T.t("Tetapan", "Settings"), 30, Ui.TEKS, true));
        TextView s = Ui.text(this, T.t("Launcher TV Keluarga · versi ", "Launcher TV Keluarga · version ") + BuildConfig.VERSION_NAME, 14, Ui.PUDAR, false);
        s.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 22));
        root.addView(s);

        Button wp = item(root, T.t("Tukar wallpaper & azan (imbas QR dengan telefon)", "Change wallpaper & azan (scan QR with phone)"));
        wp.setOnClickListener(v -> startActivity(new Intent(this, WallpaperActivity.class)));
        Button hd = item(root, hadisLabel(this));
        hd.setOnClickListener(v -> {
            Prefs.putNum(this, "hadisMode", (Prefs.num(this, "hadisMode", 1) + 1) % 3);
            hd.setText(hadisLabel(this));
        });
        item(root, T.t("Panel Admin (perlu PIN)", "Admin Panel (PIN required)")).setOnClickListener(v -> startActivity(new Intent(this, PinActivity.class)
                .putExtra(PinActivity.EXTRA_THEN, PinActivity.THEN_ADMIN)));
        item(root, T.t("Kawalan telefon (ibu bapa)", "Phone control (parents)")).setOnClickListener(v -> startActivity(new Intent(this, PinActivity.class)
                .putExtra(PinActivity.EXTRA_THEN, PinActivity.THEN_KAWALAN)));
        item(root, T.t("Bahasa / Language: Bahasa Malaysia", "Bahasa / Language: English")).setOnClickListener(v -> {
            T.set(this, T.en() ? "ms" : "en");
            recreate();
        });
        item(root, T.t("Buang iklan & bloatware", "Remove ads & bloatware")).setOnClickListener(v -> startActivity(new Intent(this, BersihActivity.class)));
        item(root, T.t("Semak kemas kini", "Check for updates")).setOnClickListener(v -> startActivity(new Intent(this, UpdateActivity.class)));
        item(root, T.t("Semua aplikasi", "All apps")).setOnClickListener(v -> startActivity(new Intent(this, AppsActivity.class)));
        item(root, T.t("Tetapan TV", "TV settings")).setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Exception ignored) {
            }
        });

        TextView hub = Ui.text(this, Ui.hubungi(), 14, 0xFFC9D2D0, false);
        hub.setPadding(0, Ui.dp(this, 26), 0, Ui.dp(this, 4));
        root.addView(hub);
        root.addView(Ui.text(this, Ui.hakMilik(), 12, Ui.PUDAR, false));
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.setBackgroundColor(Ui.LATAR);
        sv.addView(root);
        setContentView(sv);
        wp.requestFocus();
    }

    static String hadisLabel(Context c) {
        switch (Prefs.num(c, "hadisMode", 1)) {
            case 0: return T.t("Hadis harian: Tidak dipaparkan", "Hadith of the day: Hidden");
            case 2: return T.t("Hadis harian: Besar di sebelah kanan", "Hadith of the day: Large on the right");
            default: return T.t("Hadis harian: Kecil, berganti dengan ayat", "Hadith of the day: Small, alternates with verse");
        }
    }

    private Button item(LinearLayout root, String label) {
        Button b = Ui.button(this, label, false);
        b.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
        b.setBackground(Ui.focusable(this, Ui.KAD, Ui.KAD2, 14));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Ui.dp(this, 520), ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, Ui.dp(this, 5), 0, Ui.dp(this, 5));
        root.addView(b, p);
        return b;
    }
}
