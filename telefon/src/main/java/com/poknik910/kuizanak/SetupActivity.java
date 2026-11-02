package com.poknik910.kuizanak;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Persediaan pertama oleh ibu bapa: bahasa, anak, PIN, kemudian hidupkan Kunci Kuiz. */
public class SetupActivity extends Activity {
    private int age = 10;
    private String name = "", pin1 = "", pin2 = "";
    private boolean tahap2;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        tahap2 = Prefs.hasPin(this);
        if (tahap2) age = Prefs.childAge(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tahap2) build2(); else build1();
    }

    private int dp(float v) { return Ui.dp(this, v); }

    private LinearLayout page(String step, String title, String sub) {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.LATAR);
        LinearLayout root = Ui.screen(this);
        sv.addView(root);
        TextView tag = Ui.text(this, step, 13, Ui.KUNING, true);
        tag.setLetterSpacing(0.12f);
        root.addView(tag);
        root.addView(Ui.text(this, title, 26, Ui.TEKS, true));
        TextView s = Ui.text(this, sub, 14, 0xFFC9D2D0, false);
        s.setPadding(0, dp(6), 0, dp(10));
        s.setLineSpacing(0, 1.2f);
        root.addView(s);
        setContentView(sv);
        return root;
    }

    private TextView label(String s) {
        TextView t = Ui.text(this, s, 14, Ui.PUDAR, true);
        t.setPadding(0, dp(16), 0, dp(6));
        return t;
    }

    private EditText field(String val, String hint, int type) {
        EditText e = new EditText(this);
        e.setText(val);
        e.setHint(hint);
        e.setInputType(type);
        e.setTextSize(18);
        e.setTextColor(Ui.TEKS);
        e.setHintTextColor(0xFF5E7377);
        e.setBackground(Ui.outline(this, Ui.KAD, Ui.KAD2, 2, 14));
        e.setPadding(dp(16), dp(12), dp(16), dp(12));
        return e;
    }

    // ---------------------------------------------------------------- tahap 1

    private void build1() {
        LinearLayout root = page(T.t("PERSEDIAAN PERTAMA · 1/2", "FIRST-TIME SETUP · 1/2"),
                T.t("Sediakan telefon anak", "Set up your child's phone"),
                T.t("Dibuat sekali sahaja oleh ibu bapa.", "Done once by a parent."));

        LinearLayout lang = Ui.hbox(this);
        Button ms = Ui.button(this, "Bahasa Melayu", !T.en());
        Button en = Ui.button(this, "English", T.en());
        ms.setOnClickListener(v -> { simpanSementara(null, null, null, null); T.set(this, "ms"); build1(); });
        en.setOnClickListener(v -> { simpanSementara(null, null, null, null); T.set(this, "en"); build1(); });
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        half.setMargins(0, 0, dp(6), 0);
        lang.addView(ms, half);
        lang.addView(en, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(lang);

        root.addView(label(T.t("Nama anak", "Child's name")));
        EditText nama = field(name, T.t("contoh: Along", "e.g. Adam"), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        root.addView(nama);

        root.addView(label(T.t("Umur (soalan ikut tahap umur)", "Age (questions match the age)")));
        LinearLayout ageRow = Ui.hbox(this);
        TextView ageTxt = Ui.text(this, "", 18, Ui.KUNING, true);
        Runnable showAge = () -> ageTxt.setText(age + T.t(" tahun · ", " years · ") + Prefs.level(age));
        showAge.run();
        ageRow.addView(ageTxt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button minus = Ui.button(this, "−", false);
        Button plus = Ui.button(this, "+", false);
        minus.setOnClickListener(v -> { age = Math.max(5, age - 1); showAge.run(); });
        plus.setOnClickListener(v -> { age = Math.min(17, age + 1); showAge.run(); });
        ageRow.addView(minus);
        ageRow.addView(plus, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0, 0, 0));
        root.addView(ageRow);

        int pt = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD;
        root.addView(label(T.t("Cipta PIN admin (4–8 nombor). Jangan beritahu anak.", "Create an admin PIN (4–8 digits). Don't tell your child.")));
        EditText p1 = field(pin1, "••••", pt);
        root.addView(p1);
        EditText p2 = field(pin2, T.t("Ulang PIN", "Repeat PIN"), pt);
        root.addView(p2, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8, 0, 0));

        TextView err = Ui.text(this, "", 14, Ui.MERAH, true);
        err.setPadding(0, dp(10), 0, 0);
        root.addView(err);

        // Simpan nilai bila bahasa ditukar
        ms.setOnClickListener(v -> { simpanSementara(nama, p1, p2, null); T.set(this, "ms"); build1(); });
        en.setOnClickListener(v -> { simpanSementara(nama, p1, p2, null); T.set(this, "en"); build1(); });

        Button next = Ui.button(this, T.t("Seterusnya", "Next"), true);
        next.setOnClickListener(v -> {
            simpanSementara(nama, p1, p2, null);
            if (name.isEmpty()) { err.setText(T.t("Masukkan nama anak", "Enter your child's name")); return; }
            if (pin1.length() < 4 || pin1.length() > 8) { err.setText(T.t("PIN mesti 4 hingga 8 nombor", "PIN must be 4 to 8 digits")); return; }
            if (!pin1.equals(pin2)) { err.setText(T.t("PIN tidak sama", "PINs don't match")); return; }
            Prefs.putStr(this, "childName", name);
            Prefs.putNum(this, "childAge", age);
            Prefs.setPin(this, pin1);
            Prefs.adminGrace(this);
            Prefs.putBool(this, "setupDone", true);
            AdminActivity.tunjukKodPemulihan(this, Prefs.newRecoveryCode(this), () -> {
                tahap2 = true;
                build2();
            });
        });
        root.addView(next, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 18, 0, 0));
    }

    private void simpanSementara(EditText n, EditText a, EditText b, Object unused) {
        if (n != null) name = n.getText().toString().trim();
        if (a != null) pin1 = a.getText().toString();
        if (b != null) pin2 = b.getText().toString();
    }

    // ---------------------------------------------------------------- tahap 2

    private void build2() {
        boolean on = KunciService.running();
        LinearLayout root = page(T.t("PERSEDIAAN PERTAMA · 2/2", "FIRST-TIME SETUP · 2/2"),
                T.t("Hidupkan Kunci Kuiz", "Turn on Quiz Lock"),
                T.t("Langkah terakhir. Tanpa ini, aplikasi tidak dapat dikunci.", "Last step. Without this, apps can't be locked."));

        root.addView(step(true, T.t("PIN admin & kod pemulihan", "Admin PIN & recovery code"), T.t("Disimpan", "Saved")));
        root.addView(step(true, T.t("Anak: ", "Child: ") + Prefs.childName(this) + " · " + Prefs.childAge(this) + T.t(" tahun", " years"),
                T.t("Soalan ikut tahap ", "Questions at level ") + Prefs.level(Prefs.childAge(this))));
        root.addView(step(true, T.t("Aplikasi dikunci", "Locked apps"), "YouTube, TikTok, Facebook, Roblox"));
        root.addView(step(on, T.t("Hidupkan \"Kunci Kuiz Anak\"", "Turn on \"Kunci Kuiz Anak\""),
                T.t("Tetapan › Kebolehcapaian › Aplikasi dipasang › Kunci Kuiz Anak › Hidup",
                        "Settings › Accessibility › Installed apps › Kunci Kuiz Anak › On")));

        if (!on) {
            Button buka = Ui.button(this, T.t("Buka Tetapan Kebolehcapaian", "Open Accessibility settings"), true);
            buka.setOnClickListener(v -> {
                Prefs.adminGrace(this);
                try { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); } catch (Exception ignored) { }
            });
            root.addView(buka, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 16, 0, 0));

            LinearLayout help = Ui.vbox(this);
            help.setBackground(Ui.outline(this, Ui.GELAP, 0xFF3A4F53, 1, 16));
            help.setPadding(dp(14), dp(12), dp(14), dp(12));
            help.addView(Ui.text(this, T.t("Suis kelabu / \"Tetapan terhad\"?", "Switch greyed out / \"Restricted setting\"?"), 14, Ui.KUNING, true));
            TextView ht = Ui.text(this, T.t("Android 13 ke atas menyekat aplikasi yang dipasang dari luar Play Store. Buka Maklumat aplikasi, tekan ⋮ di penjuru atas, pilih \"Benarkan tetapan terhad\", kemudian cuba hidupkan semula.",
                    "Android 13 and above restricts apps installed outside the Play Store. Open App info, tap ⋮ at the top corner, choose \"Allow restricted settings\", then try again."), 13, 0xFFC9D2D0, false);
            ht.setPadding(0, dp(4), 0, dp(10));
            ht.setLineSpacing(0, 1.2f);
            help.addView(ht);
            Button info = Ui.button(this, T.t("Buka Maklumat aplikasi", "Open App info"), false);
            info.setOnClickListener(v -> {
                Prefs.adminGrace(this);
                try {
                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
                } catch (Exception ignored) { }
            });
            help.addView(info);
            root.addView(help, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 14, 0, 0));
        } else {
            Button siap = Ui.button(this, T.t("Siap", "Done"), true);
            siap.setOnClickListener(v -> {
                startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
                finish();
            });
            root.addView(siap, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 16, 0, 0));
        }

        LinearLayout tip = Ui.vbox(this);
        tip.setBackground(Ui.outline(this, Ui.GELAP, 0xFF3A4F53, 1, 16));
        tip.setPadding(dp(14), dp(12), dp(14), dp(12));
        tip.addView(Ui.text(this, T.t("Tip keselamatan", "Safety tip"), 13, Ui.KUNING, true));
        TextView tt = Ui.text(this, T.t("Tetapan telefon kini dilindungi PIN supaya anak tidak boleh mematikan Kunci Kuiz. Untuk perlindungan lebih kuat, gunakan bersama Google Family Link.",
                "Phone Settings are now PIN-protected so your child can't turn off Quiz Lock. For stronger protection, use it together with Google Family Link."), 13, 0xFFC9D2D0, false);
        tt.setPadding(0, dp(4), 0, 0);
        tt.setLineSpacing(0, 1.2f);
        tip.addView(tt);
        root.addView(tip, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 14, 0, 0));

        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
    }

    private LinearLayout step(boolean done, String title, String sub) {
        LinearLayout r = Ui.hbox(this);
        r.setGravity(Gravity.TOP);
        r.setBackground(Ui.round(this, Ui.KAD, 16));
        r.setPadding(dp(14), dp(14), dp(14), dp(14));
        TextView dot = Ui.text(this, done ? "✓" : "!", 15, Ui.GELAP, true);
        dot.setGravity(Gravity.CENTER);
        dot.setBackground(Ui.round(this, done ? Ui.HIJAU : Ui.KUNING, 999));
        r.addView(dot, new LinearLayout.LayoutParams(dp(30), dp(30)));
        LinearLayout col = Ui.vbox(this);
        col.setPadding(dp(12), 0, 0, 0);
        col.addView(Ui.text(this, title, 16, Ui.TEKS, true));
        TextView s = Ui.text(this, sub, 13, 0xFFC9D2D0, false);
        s.setPadding(0, dp(3), 0, 0);
        col.addView(s);
        r.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        r.setLayoutParams(lp);
        return r;
    }
}
