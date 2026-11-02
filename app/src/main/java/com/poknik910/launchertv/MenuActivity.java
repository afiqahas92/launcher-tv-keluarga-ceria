package com.poknik910.launchertv;

import android.app.Activity;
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
        LinearLayout root = Ui.screen(this);
        root.setPadding(Ui.dp(this, 64), Ui.dp(this, 40), Ui.dp(this, 64), Ui.dp(this, 24));
        root.addView(Ui.text(this, "Tetapan", 30, Ui.TEKS, true));
        TextView s = Ui.text(this, "Launcher TV Keluarga · versi " + BuildConfig.VERSION_NAME, 14, Ui.PUDAR, false);
        s.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 22));
        root.addView(s);

        Button wp = item(root, "Tukar wallpaper & azan (imbas QR dengan telefon)");
        wp.setOnClickListener(v -> startActivity(new Intent(this, WallpaperActivity.class)));
        item(root, "Panel Admin (perlu PIN)").setOnClickListener(v -> startActivity(new Intent(this, PinActivity.class)
                .putExtra(PinActivity.EXTRA_THEN, PinActivity.THEN_ADMIN)));
        item(root, "Buang iklan & bloatware").setOnClickListener(v -> startActivity(new Intent(this, BersihActivity.class)));
        item(root, "Semak kemas kini").setOnClickListener(v -> startActivity(new Intent(this, UpdateActivity.class)));
        item(root, "Semua aplikasi").setOnClickListener(v -> startActivity(new Intent(this, AppsActivity.class)));
        item(root, "Tetapan TV").setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Exception ignored) {
            }
        });

        TextView hub = Ui.text(this, Ui.HUBUNGI, 14, 0xFFC9D2D0, false);
        hub.setPadding(0, Ui.dp(this, 26), 0, Ui.dp(this, 4));
        root.addView(hub);
        root.addView(Ui.text(this, Ui.HAK_MILIK, 12, Ui.PUDAR, false));
        setContentView(root);
        wp.requestFocus();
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
