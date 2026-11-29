package com.poknik910.launchertv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** Panel Admin ibu bapa (dibuka dengan PIN). */
public class AdminActivity extends Activity {
    private LinearLayout list;
    private LinearLayout profiles;
    private TextView pauseMsg, servisStatus;

    interface IntGetter { int get(); }
    interface IntSetter { void set(int v); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        LinearLayout root = Ui.screen(this);
        root.setPadding(Ui.dp(this, 56), Ui.dp(this, 28), Ui.dp(this, 56), Ui.dp(this, 16));
        LinearLayout head = Ui.hbox(this);
        head.addView(Ui.text(this, T.t("Panel Admin", "Admin Panel"), 28, Ui.TEKS, true));
        head.addView(Ui.grow(this));
        head.addView(Ui.text(this, T.t("Ibu / Ayah · PIN disahkan", "Parent · PIN verified"), 13, Ui.PUDAR, false));
        root.addView(head);

        ScrollView sv = new ScrollView(this);
        list = Ui.vbox(this);
        list.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        build();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshProfiles();
        if (servisStatus != null) servisStatus.setText(servisText());
    }

    private int dp(float v) { return Ui.dp(this, v); }

    private void build() {
        SolatKunci.tambahTetapan(this, list);
        section(T.t("Mod Kuiz", "Quiz Mode"));
        list.addView(toggle(T.t("Kuiz untuk YouTube", "Quiz for YouTube"), T.t("HIDUP · anak perlu lulus kuiz dulu", "ON · children must pass the quiz first"), T.t("DIMATIKAN · semua boleh tonton terus", "OFF · everyone can watch directly"), "kuizYt", true));
        list.addView(toggle(T.t("Kuiz untuk Netflix", "Quiz for Netflix"), T.t("HIDUP · anak perlu lulus kuiz dulu", "ON · children must pass the quiz first"), T.t("DIMATIKAN · semua boleh tonton terus", "OFF · everyone can watch directly"), "kuizNf", true));
        KunciAppLain.tambahTetapan(this, list);
        list.addView(toggle(T.t("PIN untuk profil anak", "PIN for child profiles"), T.t("HIDUP · PIN admin diperlukan sebelum kuiz, supaya anak tidak guna profil adik-beradik", "ON · admin PIN needed before the quiz, so children can't use a sibling's profile"), T.t("DIMATIKAN · anak terus mula kuiz", "OFF · children start the quiz directly"), "pinAnak", true));
        list.addView(stepper(T.t("Bilangan soalan", "Number of questions"), "soalan", () -> Prefs.numQuestions(this), v -> {
            int q = Math.max(5, Math.min(100, v));
            Prefs.putNum(this, "numQ", q);
            if (Prefs.num(this, "pass", 45) > q) Prefs.putNum(this, "pass", q);
            if (passPaint != null) passPaint.run();
        }, 5));
        list.addView(stepper(T.t("Perlu betul untuk lulus", "Correct answers needed to pass"), "betul", () -> Prefs.passMark(this), v -> {
            Prefs.putNum(this, "pass", Math.max(1, Math.min(Prefs.numQuestions(this), v)));
            rebuildLater();
        }, 1));
        list.addView(stepper(T.t("Masa tonton selepas lulus", "Watch time after passing"), "minit", () -> Prefs.rewardMinutes(this), v -> {
            Prefs.putNum(this, "reward", Math.max(5, Math.min(240, v)));
            rebuildLater();
        }, 5));

        section(T.t("Subjek kuiz", "Quiz subjects"));
        TextView sn = Ui.text(this, T.t("Soalan bergilir antara subjek yang dipilih, ikut umur anak (KSSR/KSSM). Soalan tidak berulang sehingga semua soalan habis.",
                "Questions rotate between the chosen subjects, by the child's age (KSSR/KSSM). Questions don't repeat until all have been used."), 13, Ui.PUDAR, false);
        list.addView(sn);
        for (String id : Soalan.SUBJEK) {
            list.addView(toggle(Soalan.nama(id), T.t("DIPILIH", "SELECTED"), T.t("TIDAK DIPILIH", "NOT SELECTED"), "subj_" + id, true));
        }

        LinearLayout pause = card();
        pause.addView(Ui.text(this, T.t("Matikan kuiz sementara (semua aplikasi)", "Pause the quiz temporarily (all apps)"), 16, Ui.TEKS, true));
        LinearLayout chips = Ui.hbox(this);
        chips.setPadding(0, dp(8), 0, dp(6));
        String[] lbl = {"1 jam", "3 jam", "Sehingga esok", "Batal"};
        for (String l : lbl) {
            Button bt = Ui.button(this, pauseLabel(l), false);
            bt.setTextSize(14);
            bt.setOnClickListener(v -> setPause(l));
            chips.addView(bt, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 0));
        }
        pause.addView(chips);
        pauseMsg = Ui.text(this, pauseText(), 13, Ui.PUDAR, false);
        pause.addView(pauseMsg);
        list.addView(pause);

        section(T.t("Profil anak", "Child profiles"));
        profiles = Ui.vbox(this);
        list.addView(profiles);
        Button add = Ui.button(this, T.t("+ Tambah anak", "+ Add child"), false);
        add.setOnClickListener(v -> startActivity(new Intent(this, AddChildActivity.class)));
        list.addView(add, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8, 0, 0));

        section(T.t("TV & azan", "TV & azan"));
        list.addView(toggle(T.t("TV tutup sendiri", "TV auto-off"), T.t("HIDUP · tutup jika tiada aplikasi dibuka selama 30 minit", "ON · turns off if no app is opened for 30 minutes"), T.t("DIMATIKAN · TV kekal hidup", "OFF · TV stays on"), "autoOff", true));
        list.addView(toggle(T.t("Azan masuk waktu", "Azan at prayer time"), T.t("HIDUP · azan dimainkan dan video dijeda", "ON · azan plays and video is paused"), "DIMATIKAN", "azanOn", true));
        list.addView(stepper(T.t("Kelantangan azan", "Azan volume"), "%", () -> Prefs.num(this, "azanVol", 60), v -> {
            Prefs.putNum(this, "azanVol", Math.max(10, Math.min(100, v)));
            rebuildLater();
        }, 10));
        LinearLayout servis = card();
        servis.addView(Ui.text(this, T.t("Servis Kunci Kuiz", "Quiz Lock service"), 16, Ui.TEKS, true));
        servisStatus = Ui.text(this, servisText(), 13, Ui.PUDAR, false);
        servis.addView(servisStatus);
        Button bukaServis = Ui.button(this, T.t("Buka tetapan Kebolehcapaian", "Open Accessibility settings"), false);
        bukaServis.setOnClickListener(v -> open(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        servis.addView(bukaServis, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8, 0, 0));
        list.addView(servis);

        section(T.t("Lain-lain", "Other"));
        LinearLayout acts = Ui.hbox(this);
        acts.addView(action(T.t("Tukar PIN", "Change PIN"), v -> startActivity(new Intent(this, PinActivity.class).putExtra(PinActivity.EXTRA_THEN, PinActivity.THEN_CREATE))));
        acts.addView(action(T.t("Tukar zon solat", "Change prayer zone"), v -> startActivity(new Intent(this, SetupActivity.class).putExtra(SetupActivity.EXTRA_ZONE_ONLY, true))));
        acts.addView(action(T.t("Wallpaper & azan", "Wallpaper & azan"), v -> startActivity(new Intent(this, WallpaperActivity.class))));
        acts.addView(action(T.t("Kawalan telefon", "Phone control"), v -> startActivity(new Intent(this, KawalanActivity.class))));
        acts.addView(action(T.t("Buang iklan", "Remove ads"), v -> startActivity(new Intent(this, BersihActivity.class))));
        acts.addView(action(T.t("Semak kemas kini", "Check for updates"), v -> startActivity(new Intent(this, UpdateActivity.class))));
        list.addView(acts);

        TextView hub = Ui.text(this, Ui.hubungi(), 13, 0xFFC9D2D0, false);
        hub.setPadding(0, dp(20), 0, dp(4));
        list.addView(hub);
        TextView hak = Ui.text(this, Ui.hakMilik() + T.t(" · Versi ", " · Version ") + BuildConfig.VERSION_NAME + T.t(" · Profil Ibu / Ayah sentiasa tanpa kuiz", " · Parent profile never gets the quiz"), 12, Ui.PUDAR, false);
        list.addView(hak);
        refreshProfiles();
    }

    private Runnable passPaint;

    /** Kemas kini nilai stepper tanpa hilang fokus. */
    private void rebuildLater() {
        // Nilai sudah dikemas kini oleh stepper sendiri.
    }

    private void section(String s) {
        TextView t = Ui.text(this, s.toUpperCase(), 12, Ui.KUNING, true);
        t.setLetterSpacing(0.12f);
        t.setPadding(0, dp(18), 0, dp(6));
        list.addView(t);
    }

    private LinearLayout card() {
        LinearLayout c = Ui.vbox(this);
        c.setBackground(Ui.round(this, Ui.KAD, 14));
        c.setPadding(dp(18), dp(12), dp(18), dp(12));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, dp(4), 0, dp(4));
        c.setLayoutParams(p);
        return c;
    }

    private View toggle(String name, String onSub, String offSub, String key, boolean def) {
        LinearLayout row = Ui.hbox(this);
        row.setBackground(Ui.focusable(this, Ui.KAD, Ui.KAD2, 14));
        row.setPadding(dp(18), dp(12), dp(18), dp(12));
        row.setFocusable(true);
        row.setClickable(true);
        LinearLayout txt = Ui.vbox(this);
        txt.addView(Ui.text(this, name, 16, Ui.TEKS, true));
        TextView sub = Ui.text(this, "", 13, Ui.HIJAU, false);
        txt.addView(sub);
        row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout track = Ui.hbox(this);
        track.setPadding(dp(3), dp(3), dp(3), dp(3));
        View knob = new View(this);
        knob.setBackground(Ui.round(this, 0xFFFFFFFF, 999));
        track.addView(knob, new LinearLayout.LayoutParams(dp(26), dp(26)));
        row.addView(track, new LinearLayout.LayoutParams(dp(58), dp(32)));
        Runnable paint = () -> {
            boolean on = Prefs.bool(this, key, def);
            sub.setText(on ? onSub : offSub);
            sub.setTextColor(on ? Ui.HIJAU : Ui.MERAH);
            track.setBackground(Ui.round(this, on ? Ui.HIJAU : 0xFF3A4F53, 999));
            track.setGravity(on ? Gravity.END | Gravity.CENTER_VERTICAL : Gravity.START | Gravity.CENTER_VERTICAL);
        };
        paint.run();
        row.setOnClickListener(v -> {
            if (key.startsWith("subj_") && Prefs.bool(this, key, def) && Soalan.aktif(this).size() <= 1) {
                android.widget.Toast.makeText(this, T.t("Pilih sekurang-kurangnya satu subjek", "Choose at least one subject"), android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            Prefs.putBool(this, key, !Prefs.bool(this, key, def));
            paint.run();
            if (key.equals("azanOn")) AzanScheduler.scheduleNext(this);
        });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, dp(4), 0, dp(4));
        row.setLayoutParams(p);
        return row;
    }

    private View stepper(String name, String unit, IntGetter get, IntSetter set, int step) {
        LinearLayout row = Ui.hbox(this);
        row.setBackground(Ui.round(this, Ui.KAD, 14));
        row.setPadding(dp(18), dp(8), dp(12), dp(8));
        row.addView(Ui.text(this, name, 16, Ui.TEKS, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView val = Ui.text(this, "", 18, Ui.TEKS, true);
        val.setGravity(Gravity.CENTER);
        Button minus = Ui.button(this, "−", false);
        Button plus = Ui.button(this, "+", false);
        minus.setTextSize(22);
        plus.setTextSize(22);
        Runnable paint = () -> {
            String extra = "";
            if (unit.equals("betul")) extra = " / " + Prefs.numQuestions(this) + " (" + Math.round(100f * Prefs.passMark(this) / Prefs.numQuestions(this)) + "%)";
            val.setText(get.get() + (unit.equals("%") ? "%" : " " + unitLabel(unit)) + extra);
        };
        paint.run();
        if (unit.equals("betul")) passPaint = paint;
        minus.setOnClickListener(v -> { set.set(get.get() - step); paint.run(); });
        plus.setOnClickListener(v -> { set.set(get.get() + step); paint.run(); });
        row.addView(minus, new LinearLayout.LayoutParams(dp(56), dp(44)));
        row.addView(val, new LinearLayout.LayoutParams(dp(190), ViewGroup.LayoutParams.WRAP_CONTENT));
        row.addView(plus, new LinearLayout.LayoutParams(dp(56), dp(44)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, dp(4), 0, dp(4));
        row.setLayoutParams(p);
        return row;
    }

    private Button action(String label, View.OnClickListener l) {
        Button b = Ui.button(this, label, false);
        b.setTextSize(14);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, 0, dp(10), 0);
        b.setLayoutParams(p);
        return b;
    }

    private void refreshProfiles() {
        if (profiles == null) return;
        profiles.removeAllViews();
        List<Prefs.Child> kids = Prefs.children(this);
        if (kids.isEmpty()) {
            profiles.addView(Ui.text(this, T.t("Belum ada profil anak.", "No child profiles yet."), 14, Ui.PUDAR, false));
        }
        for (Prefs.Child k : kids) {
            LinearLayout row = Ui.hbox(this);
            row.setBackground(Ui.round(this, Ui.KAD, 14));
            row.setPadding(dp(18), dp(8), dp(12), dp(8));
            row.addView(Ui.text(this, k.name + " · " + k.age + T.t(" tahun · ", " years old · ") + Prefs.level(k.age), 16, Ui.TEKS, true),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            Button del = Ui.button(this, T.t("Buang", "Remove"), false);
            del.setTextSize(14);
            del.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setMessage(T.t("Buang profil ", "Remove profile ") + k.name + "?")
                    .setPositiveButton(T.t("Buang", "Remove"), (d, w) -> { Prefs.removeChild(this, k.id); refreshProfiles(); })
                    .setNegativeButton("Batal", null).show());
            row.addView(del);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            p.setMargins(0, dp(4), 0, dp(4));
            profiles.addView(row, p);
        }
    }

    private void setPause(String l) {
        long now = System.currentTimeMillis();
        long until = 0;
        if (l.equals("1 jam")) until = now + 3_600_000L;
        else if (l.equals("3 jam")) until = now + 3 * 3_600_000L;
        else if (l.equals("Sehingga esok")) {
            java.util.Calendar c = Solat.now();
            c.add(java.util.Calendar.DAY_OF_MONTH, 1);
            c.set(java.util.Calendar.HOUR_OF_DAY, 6);
            c.set(java.util.Calendar.MINUTE, 0);
            until = c.getTimeInMillis();
        }
        Prefs.putLng(this, "pauseUntil", until);
        pauseMsg.setText(pauseText());
    }

    private static String pauseLabel(String key) {
        switch (key) {
            case "1 jam": return T.t("1 jam", "1 hour");
            case "3 jam": return T.t("3 jam", "3 hours");
            case "Sehingga esok": return T.t("Sehingga esok", "Until tomorrow");
            default: return T.t("Batal", "Cancel");
        }
    }

    private static String unitLabel(String unit) {
        switch (unit) {
            case "soalan": return T.t("soalan", "questions");
            case "betul": return T.t("betul", "correct");
            case "minit": return T.t("minit", "minutes");
            default: return unit;
        }
    }

    private String pauseText() {
        long until = Prefs.lng(this, "pauseUntil", 0);
        if (until <= System.currentTimeMillis()) return T.t("Contoh: untuk tonton bersama keluarga tanpa diganggu soalan.", "Example: to watch together as a family without quiz interruptions.");
        return T.t("Kuiz dimatikan sehingga ", "Quiz paused until ") + Solat.hm(until) + T.t(". Ia hidup semula secara automatik.", ". It turns back on automatically.");
    }

    private String servisText() {
        return KunciService.running()
                ? T.t("HIDUP · YouTube/Netflix dikunci walau dibuka dari mana-mana", "ON · YouTube/Netflix are locked wherever they are opened from")
                : T.t("BELUM HIDUP · hidupkan \"Launcher TV Keluarga: Kunci Kuiz\" dalam Kebolehcapaian supaya kunci tidak boleh dielak", "NOT ON · turn on \"Launcher TV Keluarga: Kunci Kuiz\" in Accessibility so the lock cannot be bypassed");
    }

    private void open(String action) {
        try {
            startActivity(new Intent(action));
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }
}
