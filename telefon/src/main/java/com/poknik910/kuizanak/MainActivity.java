package com.poknik910.kuizanak;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Skrin utama: status kunci setiap aplikasi dan butang Tetapan ibu bapa. */
public class MainActivity extends Activity {
    private final Handler ui = new Handler(Looper.getMainLooper());
    private Updater.Release upd;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        if (!Prefs.setupDone(this) || !Prefs.hasPin(this)) {
            startActivity(new Intent(this, SetupActivity.class));
            finish();
            return;
        }
        new Thread(() -> {
            Updater.Release r = Updater.check(this, false);
            ui.post(() -> { upd = r; if (!isFinishing()) build(); });
        }).start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (Prefs.setupDone(this)) build();
    }

    private int dp(float v) { return Ui.dp(this, v); }

    private void build() {
        T.load(this);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.LATAR);
        LinearLayout root = Ui.screen(this);
        sv.addView(root);
        int age = Prefs.childAge(this);

        TextView tag = Ui.text(this, T.t("KUIZ ANAK", "KUIZ ANAK"), 13, Ui.KUNING, true);
        tag.setLetterSpacing(0.15f);
        root.addView(tag);
        root.addView(Ui.text(this, T.t("Hai, ", "Hi, ") + Prefs.childName(this) + "!", 28, Ui.TEKS, true));
        TextView lv = Ui.text(this, age + T.t(" tahun · ", " years · ") + Prefs.level(age), 15, 0xFFC9D2D0, false);
        lv.setPadding(0, dp(4), 0, 0);
        root.addView(lv);

        if (upd != null) {
            Button u = Ui.button(this, T.t("Versi baru ", "New version ") + upd.version + T.t(" tersedia", " available"), true);
            u.setOnClickListener(v -> startActivity(new Intent(this, UpdateActivity.class)));
            root.addView(u, gap(16));
        }

        boolean on = KunciService.running();
        LinearLayout st = card();
        st.setBackground(on ? Ui.round(this, 0xFF173A2A, 18) : Ui.outline(this, 0xFF3A2220, 0xFFE86A5C, 1, 18));
        st.addView(Ui.text(this, on ? T.t("Kunci Kuiz aktif", "Quiz Lock is on") : T.t("Kunci Kuiz belum dihidupkan", "Quiz Lock is off"),
                16, on ? 0xFF8FE3B0 : Ui.MERAH, true));
        TextView sd = Ui.text(this, on ? T.t("Aplikasi di bawah perlu kuiz sebelum dibuka.", "The apps below need the quiz before opening.")
                : T.t("Minta ibu bapa hidupkan di Tetapan › Kebolehcapaian.", "Ask a parent to turn it on in Settings › Accessibility."), 13, 0xFFC9D2D0, false);
        sd.setPadding(0, dp(4), 0, 0);
        st.addView(sd);
        if (!on) {
            Button bt = Ui.button(this, T.t("Hidupkan (ibu bapa)", "Turn on (parent)"), false);
            bt.setOnClickListener(v -> startActivity(new Intent(this, PinActivity.class).putExtra(PinActivity.EXTRA_MODE, PinActivity.MODE_ADMIN)));
            st.addView(bt, gap(10));
        }
        root.addView(st, gap(16));

        LinearLayout apps = card();
        long now = System.currentTimeMillis();
        boolean paused = Prefs.paused(this);
        for (int i = 0; i < Apps.GROUPS.length; i++) {
            String g = Apps.GROUPS[i];
            boolean lockOn = Prefs.lockOn(this, g);
            long left = Prefs.unlockedUntil(this, g) - now;
            String s;
            int col;
            if (Apps.installed(this, g) == null) { s = T.t("Tidak dipasang", "Not installed"); col = Ui.PUDAR; }
            else if (!lockOn || paused) { s = T.t("Dibuka tanpa kuiz", "Open without quiz"); col = Ui.KUNING; }
            else if (left > 0) { s = T.t("Dibuka · baki ", "Open · ") + Apps.minit(left) + T.t("", " left"); col = Ui.HIJAU; }
            else { s = T.t("Dikunci · perlu kuiz", "Locked · quiz needed"); col = Ui.MERAH; }
            apps.addView(appRow(i, s, col));
        }
        root.addView(apps, gap(14));

        if (paused) {
            TextView p = Ui.text(this, T.t("Kuiz dijeda oleh ibu bapa · baki ", "Quiz paused by a parent · ") + Apps.minit(Prefs.lng(this, "pauseUntil", 0) - now), 13, Ui.KUNING, true);
            p.setPadding(0, dp(10), 0, 0);
            root.addView(p);
        }

        long fail = Prefs.lng(this, "failUntil", 0) - now;
        if (fail > 0) {
            TextView f = Ui.text(this, T.t("Boleh cuba kuiz lagi dalam ", "You can try the quiz again in ") + Apps.minit(fail), 13, 0xFFC9D2D0, false);
            f.setPadding(0, dp(10), 0, 0);
            root.addView(f);
        }

        root.addView(new android.view.View(this), new LinearLayout.LayoutParams(1, dp(18)));
        Button admin = Ui.button(this, T.t("Tetapan ibu bapa (PIN)", "Parent settings (PIN)"), true);
        admin.setOnClickListener(v -> startActivity(new Intent(this, PinActivity.class).putExtra(PinActivity.EXTRA_MODE, PinActivity.MODE_ADMIN)));
        root.addView(admin, gap(0));

        TextView foot = Ui.text(this, Ui.hakMilik() + "\n" + Ui.hubungi(), 12, Ui.PUDAR, false);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(20), 0, dp(10));
        root.addView(foot, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(sv);
    }

    private LinearLayout appRow(int i, String status, int col) {
        LinearLayout r = Ui.hbox(this);
        r.setPadding(0, dp(8), 0, dp(8));
        TextView ic = Ui.text(this, Apps.LETTERS[i], 19, 0xFFFFFFFF, true);
        ic.setGravity(Gravity.CENTER);
        ic.setBackground(Ui.round(this, Apps.COLORS[i], 12));
        r.addView(ic, new LinearLayout.LayoutParams(dp(42), dp(42)));
        LinearLayout c = Ui.vbox(this);
        c.setPadding(dp(12), 0, 0, 0);
        c.addView(Ui.text(this, Apps.NAMES[i], 16, Ui.TEKS, true));
        c.addView(Ui.text(this, status, 13, col, false));
        r.addView(c, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return r;
    }

    private LinearLayout card() {
        LinearLayout c = Ui.vbox(this);
        c.setBackground(Ui.round(this, Ui.KAD, 18));
        c.setPadding(dp(16), dp(12), dp(16), dp(12));
        return c;
    }

    private LinearLayout.LayoutParams gap(float top) {
        return Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, top, 0, 0);
    }
}
