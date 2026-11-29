package com.poknik910.launchertv;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;

/** Skrin pilih app di TV untuk dikunci dengan kuiz. Dibuka dari Panel Admin. */
public class KunciAppActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        LinearLayout screen = Ui.screen(this);
        screen.addView(Ui.text(this, T.t("Tambah app untuk dikunci", "Add an app to lock"), 28.0f, Ui.TEKS, true));
        TextView sub = Ui.text(this, T.t("Pilih app. Anak perlu lulus kuiz sebelum membuka app itu. Setiap app ada kuiz sendiri.",
                "Choose an app. Children must pass a quiz before opening it. Each app has its own quiz."), 14.0f, Ui.PUDAR, false);
        sub.setPadding(0, Ui.dp(this, 6f), 0, Ui.dp(this, 16f));
        screen.addView(sub);

        GridLayout g = new GridLayout(this);
        g.setColumnCount(4);
        Button pertama = null;
        List<Apps.Entry> all = Apps.all(this);
        for (final Apps.Entry e : all) {
            if (!KunciAppLain.bolehPilih(this, e.pkg)) continue;
            Button x = Ui.button(this, e.label, false);
            x.setTextSize(14.0f);
            x.setAllCaps(false);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = Ui.dp(this, 210f);
            lp.height = Ui.dp(this, 52f);
            lp.setMargins(0, 0, Ui.dp(this, 10f), Ui.dp(this, 10f));
            x.setLayoutParams(lp);
            x.setOnClickListener(v -> {
                KunciAppLain.tambah(this, e.pkg);
                Toast.makeText(this, e.label + T.t(" dikunci", " locked"), Toast.LENGTH_SHORT).show();
                finish();
            });
            g.addView(x);
            if (pertama == null) pertama = x;
        }
        if (pertama == null) {
            screen.addView(Ui.text(this, T.t("Tiada app lain untuk dikunci.", "No other apps to lock."), 16.0f, Ui.PUDAR, false));
        }
        ScrollView sv = new ScrollView(this);
        sv.addView(g);
        screen.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        TextView hak = Ui.text(this, "© 2026 poknik910", 12.0f, Ui.PUDAR, false);
        hak.setGravity(17);
        screen.addView(hak, Ui.lp(-1, -2));
        setContentView(screen);
        if (pertama != null) pertama.requestFocus();
    }
}
