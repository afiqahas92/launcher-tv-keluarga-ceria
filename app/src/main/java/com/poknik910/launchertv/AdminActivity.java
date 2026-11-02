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
        LinearLayout root = Ui.screen(this);
        root.setPadding(Ui.dp(this, 56), Ui.dp(this, 28), Ui.dp(this, 56), Ui.dp(this, 16));
        LinearLayout head = Ui.hbox(this);
        head.addView(Ui.text(this, "Panel Admin", 28, Ui.TEKS, true));
        head.addView(Ui.grow(this));
        head.addView(Ui.text(this, "Ibu / Ayah · PIN disahkan", 13, Ui.PUDAR, false));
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
        section("Mod Kuiz");
        list.addView(toggle("Kuiz untuk YouTube", "HIDUP · anak perlu lulus kuiz dulu", "DIMATIKAN · semua boleh tonton terus", "kuizYt", true));
        list.addView(toggle("Kuiz untuk Netflix", "HIDUP · anak perlu lulus kuiz dulu", "DIMATIKAN · semua boleh tonton terus", "kuizNf", true));
        list.addView(stepper("Bilangan soalan", "soalan", () -> Prefs.numQuestions(this), v -> {
            int q = Math.max(5, Math.min(100, v));
            Prefs.putNum(this, "numQ", q);
            if (Prefs.num(this, "pass", 45) > q) Prefs.putNum(this, "pass", q);
            if (passPaint != null) passPaint.run();
        }, 5));
        list.addView(stepper("Perlu betul untuk lulus", "betul", () -> Prefs.passMark(this), v -> {
            Prefs.putNum(this, "pass", Math.max(1, Math.min(Prefs.numQuestions(this), v)));
            rebuildLater();
        }, 1));
        list.addView(stepper("Masa tonton selepas lulus", "minit", () -> Prefs.rewardMinutes(this), v -> {
            Prefs.putNum(this, "reward", Math.max(5, Math.min(240, v)));
            rebuildLater();
        }, 5));

        LinearLayout pause = card();
        pause.addView(Ui.text(this, "Matikan kuiz sementara (semua aplikasi)", 16, Ui.TEKS, true));
        LinearLayout chips = Ui.hbox(this);
        chips.setPadding(0, dp(8), 0, dp(6));
        String[] lbl = {"1 jam", "3 jam", "Sehingga esok", "Batal"};
        for (String l : lbl) {
            Button bt = Ui.button(this, l, false);
            bt.setTextSize(14);
            bt.setOnClickListener(v -> setPause(l));
            chips.addView(bt, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 0));
        }
        pause.addView(chips);
        pauseMsg = Ui.text(this, pauseText(), 13, Ui.PUDAR, false);
        pause.addView(pauseMsg);
        list.addView(pause);

        section("Profil anak");
        profiles = Ui.vbox(this);
        list.addView(profiles);
        Button add = Ui.button(this, "+ Tambah anak", false);
        add.setOnClickListener(v -> startActivity(new Intent(this, AddChildActivity.class)));
        list.addView(add, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8, 0, 0));

        section("TV & azan");
        list.addView(toggle("TV tutup sendiri", "HIDUP · tutup jika tiada aplikasi dibuka selama 30 minit", "DIMATIKAN · TV kekal hidup", "autoOff", true));
        list.addView(toggle("Azan masuk waktu", "HIDUP · azan dimainkan dan video dijeda", "DIMATIKAN", "azanOn", true));
        list.addView(stepper("Kelantangan azan", "%", () -> Prefs.num(this, "azanVol", 60), v -> {
            Prefs.putNum(this, "azanVol", Math.max(10, Math.min(100, v)));
            rebuildLater();
        }, 10));
        LinearLayout servis = card();
        servis.addView(Ui.text(this, "Servis Kunci Kuiz", 16, Ui.TEKS, true));
        servisStatus = Ui.text(this, servisText(), 13, Ui.PUDAR, false);
        servis.addView(servisStatus);
        Button bukaServis = Ui.button(this, "Buka tetapan Kebolehcapaian", false);
        bukaServis.setOnClickListener(v -> open(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        servis.addView(bukaServis, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8, 0, 0));
        list.addView(servis);

        section("Lain-lain");
        LinearLayout acts = Ui.hbox(this);
        acts.addView(action("Tukar PIN", v -> startActivity(new Intent(this, PinActivity.class).putExtra(PinActivity.EXTRA_THEN, PinActivity.THEN_CREATE))));
        acts.addView(action("Tukar zon solat", v -> startActivity(new Intent(this, SetupActivity.class).putExtra(SetupActivity.EXTRA_ZONE_ONLY, true))));
        acts.addView(action("Wallpaper & azan", v -> startActivity(new Intent(this, WallpaperActivity.class))));
        acts.addView(action("Buang iklan", v -> startActivity(new Intent(this, BersihActivity.class))));
        acts.addView(action("Semak kemas kini", v -> startActivity(new Intent(this, UpdateActivity.class))));
        list.addView(acts);

        TextView hub = Ui.text(this, Ui.HUBUNGI, 13, 0xFFC9D2D0, false);
        hub.setPadding(0, dp(20), 0, dp(4));
        list.addView(hub);
        TextView hak = Ui.text(this, Ui.HAK_MILIK + " · Versi " + BuildConfig.VERSION_NAME + " · Profil Ibu / Ayah sentiasa tanpa kuiz", 12, Ui.PUDAR, false);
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
            val.setText(get.get() + (unit.equals("%") ? "%" : " " + unit) + extra);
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
            profiles.addView(Ui.text(this, "Belum ada profil anak.", 14, Ui.PUDAR, false));
        }
        for (Prefs.Child k : kids) {
            LinearLayout row = Ui.hbox(this);
            row.setBackground(Ui.round(this, Ui.KAD, 14));
            row.setPadding(dp(18), dp(8), dp(12), dp(8));
            row.addView(Ui.text(this, k.name + " · " + k.age + " tahun · " + Prefs.level(k.age), 16, Ui.TEKS, true),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            Button del = Ui.button(this, "Buang", false);
            del.setTextSize(14);
            del.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setMessage("Buang profil " + k.name + "?")
                    .setPositiveButton("Buang", (d, w) -> { Prefs.removeChild(this, k.id); refreshProfiles(); })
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

    private String pauseText() {
        long until = Prefs.lng(this, "pauseUntil", 0);
        if (until <= System.currentTimeMillis()) return "Contoh: untuk tonton bersama keluarga tanpa diganggu soalan.";
        return "Kuiz dimatikan sehingga " + Solat.hm(until) + ". Ia hidup semula secara automatik.";
    }

    private String servisText() {
        return KunciService.running()
                ? "HIDUP · YouTube/Netflix dikunci walau dibuka dari mana-mana"
                : "BELUM HIDUP · hidupkan \"Launcher TV Keluarga: Kunci Kuiz\" dalam Kebolehcapaian supaya kunci tidak boleh dielak";
    }

    private void open(String action) {
        try {
            startActivity(new Intent(action));
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }
}
