package com.poknik910.kuizanak;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

/** Tetapan ibu bapa (selepas PIN). */
public class AdminActivity extends Activity {
    static final String EXTRA_RESET_PIN = "resetPin";

    private LinearLayout root;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        if (getIntent().getBooleanExtra(EXTRA_RESET_PIN, false)) tukarPin(true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        build();
    }

    private int dp(float v) { return Ui.dp(this, v); }

    private void build() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.LATAR);
        root = Ui.screen(this);
        sv.addView(root);

        TextView tag = Ui.text(this, T.t("PIN ADMIN DISAHKAN", "ADMIN PIN VERIFIED"), 13, Ui.KUNING, true);
        tag.setLetterSpacing(0.12f);
        root.addView(tag);
        root.addView(Ui.text(this, T.t("Tetapan ibu bapa", "Parent settings"), 26, Ui.TEKS, true));

        // Status servis
        if (!KunciService.running()) {
            LinearLayout w = card();
            w.setBackground(Ui.outline(this, 0xFF3A2220, 0xFFE86A5C, 1, 18));
            w.addView(Ui.text(this, T.t("Kunci Kuiz belum dihidupkan", "Quiz Lock is not turned on"), 16, Ui.MERAH, true));
            TextView t = Ui.text(this, T.t("Aplikasi tidak akan dikunci sehingga ia dihidupkan di Tetapan › Kebolehcapaian.",
                    "Apps won't be locked until it's turned on in Settings › Accessibility."), 13, 0xFFC9D2D0, false);
            t.setPadding(0, dp(4), 0, dp(10));
            w.addView(t);
            Button bt = Ui.button(this, T.t("Hidupkan sekarang", "Turn on now"), true);
            bt.setOnClickListener(v -> bukaKebolehcapaian());
            w.addView(bt);
            root.addView(w, gap(16));
        }

        // Aplikasi
        LinearLayout apps = card();
        apps.addView(head(T.t("APLIKASI YANG PERLU KUIZ", "APPS THAT NEED THE QUIZ")));
        long now = System.currentTimeMillis();
        for (String g : Apps.all(this)) {
            boolean on = Prefs.lockOn(this, g);
            boolean ada = Apps.installed(this, g) != null;
            long left = Prefs.unlockedUntil(this, g) - now;
            String st = !on ? T.t("Dibuka tanpa kuiz", "Open without quiz")
                    : left > 0 ? T.t("Dibuka · baki ", "Open · ") + Apps.minit(left) + T.t("", " left")
                    : T.t("Perlu kuiz", "Needs quiz");
            if (!ada) st += T.t(" · tidak dipasang", " · not installed");
            Switch sw = sw(Apps.name(this, g), st, on, on && left <= 0 ? Ui.HIJAU : (on ? Ui.KUNING : Ui.MERAH), ikon(g));
            sw.setOnCheckedChangeListener((v, c) -> {
                Prefs.putBool(this, "lock_" + g, c);
                KunciService.recheck();
                build();
            });
            apps.addView(sw);
            if (Apps.custom(g)) {
                TextView buang = Ui.text(this, T.t("Buang daripada senarai", "Remove from list"), 13, Ui.MERAH, true);
                buang.setPadding(dp(48), 0, 0, dp(8));
                buang.setOnClickListener(v -> {
                    Apps.removeCustom(this, g.substring(Apps.PREFIX.length()));
                    KunciService.recheck();
                    build();
                });
                apps.addView(buang);
            }
        }
        Button tambah = Ui.button(this, T.t("+ Tambah aplikasi lain", "+ Add another app"), true);
        tambah.setOnClickListener(v -> startActivity(new Intent(this, TambahAppActivity.class)));
        apps.addView(tambah, gap(10));
        Button kunci = Ui.button(this, T.t("Kunci semula semua sekarang", "Lock everything again now"), false);
        kunci.setOnClickListener(v -> {
            for (String g : Apps.all(this)) Prefs.putLng(this, "until_" + g, 0);
            Prefs.putLng(this, "pauseUntil", 0);
            Toast.makeText(this, T.t("Semua aplikasi dikunci semula", "All apps locked again"), Toast.LENGTH_SHORT).show();
            build();
        });
        apps.addView(kunci, gap(10));
        root.addView(apps, gap(16));

        // Kuiz
        LinearLayout kuiz = card();
        kuiz.addView(head(T.t("KUIZ", "QUIZ")));
        kuiz.addView(stepper(T.t("Bilangan soalan", "Number of questions"), String.valueOf(Prefs.numQuestions(this)),
                () -> { int q = Math.max(5, Prefs.numQuestions(this) - 5); Prefs.putNum(this, "numQ", q); Prefs.putNum(this, "pass", Math.min(Prefs.passMark(this), q)); },
                () -> Prefs.putNum(this, "numQ", Math.min(100, Prefs.numQuestions(this) + 5))));
        kuiz.addView(stepper(T.t("Markah lulus", "Pass mark"), String.valueOf(Prefs.passMark(this)),
                () -> Prefs.putNum(this, "pass", Math.max(1, Prefs.passMark(this) - 1)),
                () -> Prefs.putNum(this, "pass", Math.min(Prefs.numQuestions(this), Prefs.passMark(this) + 1))));
        kuiz.addView(stepper(T.t("Masa main", "Play time"), Prefs.rewardMinutes(this) + T.t(" min", " min"),
                () -> Prefs.putNum(this, "reward", Math.max(10, Prefs.rewardMinutes(this) - 10)),
                () -> Prefs.putNum(this, "reward", Math.min(180, Prefs.rewardMinutes(this) + 10))));
        root.addView(kuiz, gap(16));

        // Subjek
        LinearLayout subj = card();
        subj.addView(head(T.t("SUBJEK KUIZ", "QUIZ SUBJECTS")));
        TextView sn = Ui.text(this, T.t("Soalan bergilir antara subjek yang dipilih, ikut tahap ", "Questions rotate between the chosen subjects, at level ")
                + Prefs.level(Prefs.childAge(this)) + T.t(". Soalan tidak berulang sehingga semua soalan habis.", ". Questions don't repeat until all have been used."), 13, 0xFFC9D2D0, false);
        sn.setPadding(0, 0, 0, dp(4));
        subj.addView(sn);
        for (String id : Soalan.SUBJEK) {
            boolean on = Prefs.bool(this, "subj_" + id, true);
            Switch sw = sw(Soalan.nama(id), on ? T.t("Dipilih", "Selected") : T.t("Tidak dipilih", "Not selected"), on, on ? Ui.HIJAU : Ui.PUDAR, null);
            sw.setOnCheckedChangeListener((v, c) -> {
                if (!c && Soalan.aktif(this).size() <= 1) {
                    Toast.makeText(this, T.t("Pilih sekurang-kurangnya satu subjek", "Choose at least one subject"), Toast.LENGTH_SHORT).show();
                    v.setChecked(true);
                    return;
                }
                Prefs.putBool(this, "subj_" + id, c);
                build();
            });
            subj.addView(sw);
        }
        root.addView(subj, gap(16));

        // Jeda
        LinearLayout jeda = card();
        jeda.addView(head(T.t("JEDA KUIZ", "PAUSE QUIZ")));
        long p = Prefs.lng(this, "pauseUntil", 0) - now;
        TextView ps = Ui.text(this, p > 0 ? T.t("Kuiz dijeda · baki ", "Quiz paused · ") + Apps.minit(p) + T.t("", " left")
                : T.t("Semua aplikasi dibuka tanpa kuiz semasa jeda.", "All apps open without the quiz while paused."), 13, p > 0 ? Ui.KUNING : 0xFFC9D2D0, false);
        ps.setPadding(0, 0, 0, dp(10));
        jeda.addView(ps);
        LinearLayout row = Ui.hbox(this);
        row.addView(pill(T.t("1 jam", "1 hour"), () -> Prefs.putLng(this, "pauseUntil", System.currentTimeMillis() + 3_600_000L)), weight());
        row.addView(pill(T.t("Hingga esok", "Until tomorrow"), () -> Prefs.putLng(this, "pauseUntil", Prefs.endOfToday())), weight());
        row.addView(pill(T.t("Batal", "Cancel"), () -> Prefs.putLng(this, "pauseUntil", 0)), weight());
        jeda.addView(row);
        root.addView(jeda, gap(16));

        // Anak
        LinearLayout anak = card();
        anak.addView(head(T.t("ANAK", "CHILD")));
        int age = Prefs.childAge(this);
        anak.addView(Ui.text(this, Prefs.childName(this) + " · " + age + T.t(" tahun · ", " years · ") + Prefs.level(age), 16, Ui.TEKS, true));
        anak.addView(stepper(T.t("Umur", "Age"), String.valueOf(age),
                () -> Prefs.putNum(this, "childAge", Math.max(5, Prefs.childAge(this) - 1)),
                () -> Prefs.putNum(this, "childAge", Math.min(17, Prefs.childAge(this) + 1))));
        Button nama = Ui.button(this, T.t("Tukar nama", "Change name"), false);
        nama.setOnClickListener(v -> tukarNama());
        anak.addView(nama, gap(8));
        root.addView(anak, gap(16));

        // Keselamatan
        LinearLayout sec = card();
        sec.addView(head(T.t("KESELAMATAN", "SECURITY")));
        Switch lindung = sw(T.t("Lindungi Tetapan dengan PIN", "Protect Settings with PIN"),
                T.t("Anak tidak boleh mematikan Kunci Kuiz atau memadam aplikasi ini", "Child can't turn off Quiz Lock or remove this app"),
                Prefs.protectSettings(this), Ui.HIJAU, null);
        lindung.setOnCheckedChangeListener((v, c) -> { Prefs.putBool(this, "protect", c); build(); });
        sec.addView(lindung);
        Button pin = Ui.button(this, T.t("Tukar PIN admin", "Change admin PIN"), false);
        pin.setOnClickListener(v -> tukarPin(false));
        sec.addView(pin, gap(10));
        TextView tip = Ui.text(this, T.t("Tip: guna juga Google Family Link supaya aplikasi ini tidak boleh dipadam melalui Play Store.",
                "Tip: also use Google Family Link so this app can't be removed through the Play Store."), 12, Ui.PUDAR, false);
        tip.setPadding(0, dp(10), 0, 0);
        sec.addView(tip);
        root.addView(sec, gap(16));

        // Lain-lain
        LinearLayout lain = Ui.hbox(this);
        Button bahasa = Ui.button(this, T.en() ? "Bahasa Melayu" : "English", false);
        bahasa.setOnClickListener(v -> { T.set(this, T.en() ? "ms" : "en"); build(); });
        Button upd = Ui.button(this, T.t("Semak kemas kini", "Check for updates"), false);
        upd.setOnClickListener(v -> startActivity(new Intent(this, UpdateActivity.class)));
        lain.addView(bahasa, weight());
        lain.addView(upd, weight());
        root.addView(lain, gap(16));

        Button siap = Ui.button(this, T.t("Siap", "Done"), true);
        siap.setOnClickListener(v -> finish());
        root.addView(siap, gap(16));

        TextView foot = Ui.text(this, Ui.hakMilik() + "\n" + Ui.hubungi() + "\nVersi " + BuildConfig.VERSION_NAME, 12, Ui.PUDAR, false);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(18), 0, dp(10));
        root.addView(foot, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(sv);
    }

    // ---------------------------------------------------------------- pembantu

    private LinearLayout card() {
        LinearLayout c = Ui.vbox(this);
        c.setBackground(Ui.round(this, Ui.KAD, 18));
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        return c;
    }

    private TextView head(String s) {
        TextView t = Ui.text(this, s, 12, Ui.PUDAR, true);
        t.setLetterSpacing(0.12f);
        t.setPadding(0, 0, 0, dp(8));
        return t;
    }

    private LinearLayout.LayoutParams gap(float top) {
        return Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, top, 0, 0);
    }

    private LinearLayout.LayoutParams weight() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p.setMargins(dp(3), 0, dp(3), 0);
        return p;
    }

    /** Ikon kecil untuk senarai: kotak warna bagi aplikasi asal, ikon sebenar bagi aplikasi tambahan. */
    private android.graphics.drawable.Drawable ikon(String g) {
        android.graphics.drawable.Drawable d = null;
        if (Apps.custom(g)) {
            try { d = getPackageManager().getApplicationIcon(g.substring(Apps.PREFIX.length())); } catch (Exception ignored) { }
        }
        if (d == null) d = Ui.round(this, Apps.color(g), 10);
        d.setBounds(0, 0, dp(36), dp(36));
        return d;
    }

    private Switch sw(String name, String sub, boolean on, int subColor, android.graphics.drawable.Drawable icon) {
        Switch s = new Switch(this);
        s.setText(name + "\n" + sub);
        s.setTextColor(Ui.TEKS);
        s.setTextSize(15);
        s.setChecked(on);
        s.setPadding(0, dp(10), 0, dp(10));
        android.text.SpannableString sp = new android.text.SpannableString(name + "\n" + sub);
        sp.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, name.length(), 0);
        sp.setSpan(new android.text.style.ForegroundColorSpan(subColor), name.length() + 1, sp.length(), 0);
        sp.setSpan(new android.text.style.RelativeSizeSpan(0.85f), name.length() + 1, sp.length(), 0);
        s.setText(sp);
        if (icon != null) {
            s.setCompoundDrawablesRelative(icon, null, null, null);
            s.setCompoundDrawablePadding(dp(12));
        }
        return s;
    }

    private View stepper(String label, String val, Runnable down, Runnable up) {
        LinearLayout r = Ui.hbox(this);
        r.setPadding(0, dp(6), 0, dp(6));
        r.addView(Ui.text(this, label, 15, Ui.TEKS, false), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(round("−", () -> { down.run(); build(); }));
        TextView v = Ui.text(this, val, 17, Ui.KUNING, true);
        v.setGravity(Gravity.CENTER);
        r.addView(v, new LinearLayout.LayoutParams(dp(76), ViewGroup.LayoutParams.WRAP_CONTENT));
        r.addView(round("+", () -> { up.run(); build(); }));
        return r;
    }

    private View round(String s, Runnable r) {
        TextView t = Ui.text(this, s, 20, Ui.TEKS, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.round(this, Ui.KAD2, 999));
        t.setOnClickListener(v -> r.run());
        t.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
        return t;
    }

    private View pill(String s, Runnable r) {
        Button b = Ui.button(this, s, false);
        b.setTextSize(13);
        b.setPadding(dp(6), dp(10), dp(6), dp(10));
        b.setOnClickListener(v -> { r.run(); KunciService.recheck(); build(); });
        return b;
    }

    private EditText field(String hint, int type) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setInputType(type);
        e.setTextColor(0xFF12191B);
        return e;
    }

    private void tukarNama() {
        EditText e = field(T.t("Nama anak", "Child's name"), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        e.setText(Prefs.childName(this));
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Light_Dialog_Alert)
                .setTitle(T.t("Nama anak", "Child's name"))
                .setView(e)
                .setPositiveButton("OK", (d, w) -> {
                    String n = e.getText().toString().trim();
                    if (!n.isEmpty()) Prefs.putStr(this, "childName", n);
                    build();
                })
                .setNegativeButton(T.t("Batal", "Cancel"), null)
                .show();
    }

    private void tukarPin(boolean lupa) {
        LinearLayout box = Ui.vbox(this);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        int t = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD;
        EditText a = field(T.t("PIN baru (4–8 nombor)", "New PIN (4–8 digits)"), t);
        EditText c = field(T.t("Ulang PIN baru", "Repeat new PIN"), t);
        box.addView(a);
        box.addView(c);
        AlertDialog d = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Light_Dialog_Alert)
                .setTitle(lupa ? T.t("Cipta PIN baru", "Create a new PIN") : T.t("Tukar PIN admin", "Change admin PIN"))
                .setView(box)
                .setCancelable(!lupa)
                .setPositiveButton("OK", null)
                .setNegativeButton(lupa ? null : T.t("Batal", "Cancel"), null)
                .create();
        d.setOnShowListener(x -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String p1 = a.getText().toString(), p2 = c.getText().toString();
            if (p1.length() < 4 || p1.length() > 8) { a.setError(T.t("4 hingga 8 nombor", "4 to 8 digits")); return; }
            if (!p1.equals(p2)) { c.setError(T.t("PIN tidak sama", "PINs don't match")); return; }
            Prefs.setPin(this, p1);
            d.dismiss();
            if (lupa) tunjukKodPemulihan(this, Prefs.newRecoveryCode(this), null);
            else Toast.makeText(this, T.t("PIN ditukar", "PIN changed"), Toast.LENGTH_SHORT).show();
        }));
        d.show();
    }

    static void tunjukKodPemulihan(Activity a, String code, Runnable after) {
        TextView t = Ui.text(a, code, 30, 0xFF12191B, true);
        t.setGravity(Gravity.CENTER);
        t.setLetterSpacing(0.1f);
        t.setPadding(0, Ui.dp(a, 16), 0, Ui.dp(a, 8));
        new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Light_Dialog_Alert)
                .setTitle(T.t("Kod pemulihan", "Recovery code"))
                .setMessage(T.t("Simpan kod ini (tangkap gambar atau tulis). Ia digunakan jika anda lupa PIN. Jangan tunjuk kepada anak.",
                        "Keep this code (take a photo or write it down). It's used if you forget the PIN. Don't show it to your child."))
                .setView(t)
                .setCancelable(false)
                .setPositiveButton(T.t("Sudah disimpan", "I've saved it"), (d, w) -> { if (after != null) after.run(); })
                .show();
    }

    private void bukaKebolehcapaian() {
        try {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (Exception ignored) {
        }
    }
}
