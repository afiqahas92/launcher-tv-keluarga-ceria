package com.poknik910.launchertv;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Persediaan pertama: zon solat → cipta PIN admin sendiri → kod pemulihan → anak → servis kunci. */
public class SetupActivity extends Activity {
    static final String EXTRA_ZONE_ONLY = "zoneOnly";
    private static final String[][] NEGERI = {
            {"JHR", "Johor", "4"}, {"KDH", "Kedah", "7"}, {"KTN", "Kelantan", "2"}, {"MLK", "Melaka", "1"},
            {"NGS", "Negeri Sembilan", "3"}, {"PHG", "Pahang", "6"}, {"PLS", "Perlis", "1"}, {"PNG", "Pulau Pinang", "1"},
            {"PRK", "Perak", "7"}, {"SBH", "Sabah", "9"}, {"SGR", "Selangor", "3"}, {"SWK", "Sarawak", "9"},
            {"TRG", "Terengganu", "4"}, {"WLY", "Wilayah Persekutuan", "2"}};

    private final Handler ui = new Handler(Looper.getMainLooper());
    private LinearLayout steps, body;
    private TextView title, sub;
    private int step;
    private int zonPeringkat; // 0 negara, 1 zon/provinsi, 2 kota
    private String zonProvinsi;
    private String tzPilihan;
    private boolean zoneOnly;
    private String firstPin;
    private PinPad pad;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        zoneOnly = getIntent().getBooleanExtra(EXTRA_ZONE_ONLY, false);
        LinearLayout root = Ui.hbox(this);
        root.setBackgroundColor(Ui.LATAR);
        root.setGravity(android.view.Gravity.TOP);
        root.setPadding(dp(48), dp(36), dp(48), dp(24));

        LinearLayout left = Ui.vbox(this);
        TextView k = Ui.text(this, T.t("PERSEDIAAN PERTAMA", "FIRST-TIME SETUP"), 12, Ui.PUDAR, true);
        k.setLetterSpacing(0.15f);
        left.addView(k);
        TextView w = Ui.text(this, T.t("Selamat datang ke Launcher TV Keluarga", "Welcome to Launcher TV Keluarga"), 24, Ui.TEKS, true);
        w.setPadding(0, dp(6), 0, dp(18));
        left.addView(w);
        steps = Ui.vbox(this);
        left.addView(steps);
        LinearLayout lang = Ui.hbox(this);
        lang.setPadding(0, dp(22), 0, 0);
        Button bm = Ui.button(this, "Bahasa Malaysia", !T.en());
        bm.setTextSize(13);
        bm.setOnClickListener(v -> { T.set(this, "ms"); recreate(); });
        Button eng = Ui.button(this, "English", T.en());
        eng.setTextSize(13);
        eng.setOnClickListener(v -> { T.set(this, "en"); recreate(); });
        lang.addView(bm);
        lang.addView(eng, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0, 0, 0));
        left.addView(lang);
        TextView hak = Ui.text(this, Ui.hakMilik(), 11, Ui.PUDAR, false);
        hak.setPadding(0, dp(24), 0, 0);
        left.addView(hak);
        root.addView(left, new LinearLayout.LayoutParams(dp(250), ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout right = Ui.vbox(this);
        right.setBackground(Ui.round(this, Ui.KAD, 22));
        right.setPadding(dp(32), dp(26), dp(32), dp(20));
        title = Ui.text(this, "", 24, Ui.TEKS, true);
        right.addView(title);
        sub = Ui.text(this, "", 14, 0xFFC9D2D0, false);
        sub.setPadding(0, dp(6), 0, dp(14));
        right.addView(sub);
        body = Ui.vbox(this);
        right.addView(body, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        rp.setMargins(dp(32), 0, 0, 0);
        root.addView(right, rp);
        setContentView(root);
        showZone();
    }

    private int dp(float v) { return Ui.dp(this, v); }

    private void renderSteps() {
        steps.removeAllViews();
        String[] s = {T.t("Pilih zon waktu solat", "Choose prayer time zone"), T.t("Cipta PIN admin", "Create admin PIN"), T.t("Tambah profil anak", "Add child profile"), T.t("Hidupkan Kunci Kuiz", "Turn on Quiz Lock")};
        for (int i = 0; i < s.length; i++) {
            LinearLayout row = Ui.hbox(this);
            row.setPadding(0, dp(7), 0, dp(7));
            boolean past = i < step, now = i == step;
            TextView dot = Ui.text(this, past ? "✓" : String.valueOf(i + 1), 13, past || now ? Ui.GELAP : Ui.PUDAR, true);
            dot.setGravity(android.view.Gravity.CENTER);
            dot.setBackground(Ui.round(this, past ? Ui.HIJAU : (now ? Ui.KUNING : Ui.KAD2), 999));
            row.addView(dot, new LinearLayout.LayoutParams(dp(28), dp(28)));
            TextView t = Ui.text(this, s[i], 15, now ? Ui.TEKS : Ui.PUDAR, now);
            t.setPadding(dp(12), 0, 0, 0);
            row.addView(t);
            steps.addView(row);
        }
    }

    // ---------------------------------------------------------------- 1. zon

    private void showZone() {
        step = 0;
        zonPeringkat = 0;
        renderSteps();
        title.setText(T.t("Pilih zon waktu solat anda", "Choose your prayer time zone"));
        sub.setText(T.t("Pilih negara anda dahulu.", "Choose your country first."));
        body.removeAllViews();
        LinearLayout l = Ui.vbox(this);
        body.addView(l);
        View my = zoneRowView("Malaysia", T.t("Waktu solat rasmi JAKIM e-Solat", "Official JAKIM e-Solat prayer times"), v -> showZoneMalaysia());
        l.addView(my);
        l.addView(zoneRowView("Indonesia", T.t("Jadwal sholat Kementerian Agama RI (Kemenag)", "Ministry of Religious Affairs (Kemenag) prayer schedule"), v -> showProvinsi()));
        my.requestFocus();
    }

    private void showProvinsi() {
        zonPeringkat = 1;
        title.setText(T.t("Pilih provinsi", "Choose your province"));
        sub.setText(T.t("Indonesia · jadwal Kementerian Agama RI.", "Indonesia · Ministry of Religious Affairs schedule."));
        JSONArray z = Solat.zonIndonesia(this);
        java.util.LinkedHashMap<String, Integer> prov = new java.util.LinkedHashMap<>();
        for (int i = 0; i < z.length(); i++) {
            String p = z.optJSONObject(i).optString("p");
            prov.put(p, prov.containsKey(p) ? prov.get(p) + 1 : 1);
        }
        LinearLayout l = senaraiBaru();
        View first = null;
        for (java.util.Map.Entry<String, Integer> e : prov.entrySet()) {
            final String p = e.getKey();
            View row = zoneRowView(p, e.getValue() + T.t(" kabupaten/kota", " regencies/cities"), v -> showKota(p));
            if (first == null || p.equals(zonProvinsi)) first = row;
            l.addView(row);
        }
        if (first != null) first.requestFocus();
    }

    private void showKota(String provinsi) {
        zonPeringkat = 2;
        zonProvinsi = provinsi;
        title.setText(provinsi);
        sub.setText(T.t("Pilih kabupaten atau kota tempat tinggal anda.", "Choose the regency or city where you live."));
        JSONArray z = Solat.zonIndonesia(this);
        LinearLayout l = senaraiBaru();
        View first = null;
        for (int i = 0; i < z.length(); i++) {
            JSONObject o = z.optJSONObject(i);
            if (!provinsi.equals(o.optString("p"))) continue;
            final String id = o.optString("id"), nama = o.optString("n"), tz = o.optString("tz");
            String w = tz.endsWith("Jayapura") ? "WIT" : (tz.endsWith("Makassar") ? "WITA" : "WIB");
            View row = zoneRowView(nama, provinsi + " · " + w, v -> { tzPilihan = tz; chooseZone("ID" + id, nama + ", " + provinsi); });
            if (first == null) first = row;
            l.addView(row);
        }
        if (first != null) first.requestFocus();
    }

    private LinearLayout senaraiBaru() {
        body.removeAllViews();
        ScrollView sv = new ScrollView(this);
        LinearLayout l = Ui.vbox(this);
        sv.addView(l);
        body.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return l;
    }

    private View zoneRowView(String tajuk, String keterangan, View.OnClickListener klik) {
        LinearLayout row = Ui.vbox(this);
        row.setFocusable(true);
        row.setClickable(true);
        row.setBackground(Ui.focusable(this, Ui.LATAR, Ui.KAD2, 12));
        row.setPadding(dp(14), dp(8), dp(14), dp(8));
        row.addView(Ui.text(this, tajuk, 15, Ui.TEKS, true));
        TextView d = Ui.text(this, keterangan, 12, Ui.PUDAR, false);
        d.setMaxLines(2);
        row.addView(d);
        row.setOnClickListener(klik);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, dp(2), 0, dp(2));
        row.setLayoutParams(p);
        return row;
    }

    private void showZoneMalaysia() {
        zonPeringkat = 1;
        title.setText(T.t("Pilih zon waktu solat anda", "Choose your prayer time zone"));
        sub.setText(T.t("Waktu solat rasmi JAKIM e-Solat. Memuatkan senarai zon…", "Official JAKIM e-Solat prayer times. Loading zone list…"));
        body.removeAllViews();
        new Thread(() -> {
            JSONArray z = Solat.zones(this);
            ui.post(() -> fillZones(z));
        }).start();
    }

    private void fillZones(JSONArray z) {
        body.removeAllViews();
        ScrollView sv = new ScrollView(this);
        LinearLayout l = Ui.vbox(this);
        sv.addView(l);
        body.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        View first = null;
        if (z != null) {
            sub.setText(T.t("Pilih kawasan tempat tinggal anda.", "Choose the area where you live."));
            for (int i = 0; i < z.length(); i++) {
                JSONObject o = z.optJSONObject(i);
                if (o == null) continue;
                String code = o.optString("jakimCode", o.optString("code"));
                String negeri = o.optString("negeri", "");
                String daerah = o.optString("daerah", "");
                View row = zoneRow(code, negeri, daerah);
                if (first == null) first = row;
                l.addView(row);
            }
        } else {
            sub.setText(T.t("Tiada internet. Pilih zon secara kasar (boleh ditukar kemudian di Panel Admin).", "No internet. Choose an approximate zone (you can change it later in the Admin Panel)."));
            for (String[] n : NEGERI) {
                int count = Integer.parseInt(n[2]);
                for (int i = 1; i <= count; i++) {
                    String code = n[0] + (i < 10 ? "0" : "") + i;
                    View row = zoneRow(code, n[1], T.t("Zon ", "Zone ") + i);
                    if (first == null) first = row;
                    l.addView(row);
                }
            }
        }
        if (first != null) first.requestFocus();
    }

    private View zoneRow(String code, String negeri, String daerah) {
        LinearLayout row = Ui.vbox(this);
        row.setFocusable(true);
        row.setClickable(true);
        row.setBackground(Ui.focusable(this, Ui.LATAR, Ui.KAD2, 12));
        row.setPadding(dp(14), dp(8), dp(14), dp(8));
        row.addView(Ui.text(this, code + " · " + negeri, 15, Ui.TEKS, true));
        TextView d = Ui.text(this, daerah, 12, Ui.PUDAR, false);
        d.setMaxLines(2);
        row.addView(d);
        row.setOnClickListener(v -> chooseZone(code, daerah));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, dp(2), 0, dp(2));
        row.setLayoutParams(p);
        return row;
    }

    private void chooseZone(String code, String daerah) {
        String pendek = daerah;
        int comma = pendek.indexOf(',');
        if (comma > 0) pendek = pendek.substring(0, comma);
        Prefs.putStr(this, "zone", code);
        Prefs.putStr(this, "zoneTz", code.startsWith("ID") ? tzPilihan : null);
        Prefs.putStr(this, "daerah", daerah);
        Prefs.putStr(this, "zoneShort", pendek.trim());
        Prefs.putStr(this, "lat", null);
        Prefs.putStr(this, "lon", null);
        Solat.clear(this);
        new Thread(() -> {
            Solat.ensure(this);
            AzanScheduler.scheduleNext(this);
        }).start();
        if (zoneOnly || Prefs.hasPin(this)) {
            if (!zoneOnly) Prefs.putBool(this, "setupDone", true);
            finish();
            return;
        }
        showPin();
    }

    // ---------------------------------------------------------------- 2. PIN

    private void showPin() {
        step = 1;
        renderSteps();
        firstPin = null;
        title.setText(T.t("Cipta PIN admin anda sendiri", "Create your own admin PIN"));
        sub.setText(T.t("PIN ini untuk Ibu / Ayah: buka Panel Admin, matikan kuiz dan tonton tanpa soalan. Pilih 4 hingga 6 nombor yang anak-anak tidak tahu.", "This PIN is for parents: open the Admin Panel, turn off the quiz and watch without questions. Choose 4 to 6 digits your children don't know."));
        body.removeAllViews();
        pad = new PinPad(this);
        pad.setHint(T.t("Masukkan sekurang-kurangnya 4 nombor", "Enter at least 4 digits"), false);
        pad.setListener(this::onPin);
        body.addView(pad);
        TextView note = Ui.text(this, T.t("PIN disimpan dalam TV ini sahaja. Pembuat launcher dan orang lain yang memasangnya tidak tahu PIN anda.", "The PIN is stored on this TV only. The launcher's creator and other people who install it don't know your PIN."), 12, Ui.PUDAR, false);
        note.setPadding(0, dp(20), 0, 0);
        body.addView(note);
        pad.focusFirst();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (pad != null && step == 1 && keyCode >= KeyEvent.KEYCODE_0 && keyCode <= KeyEvent.KEYCODE_9) {
            return pad.onDigit(keyCode - KeyEvent.KEYCODE_0);
        }
        return super.onKeyDown(keyCode, event);
    }

    private void onPin(String pin) {
        if (firstPin == null) {
            firstPin = pin;
            pad.clear();
            title.setText(T.t("Masukkan PIN sekali lagi", "Enter the PIN again"));
            sub.setText(T.t("Untuk pastikan PIN yang anda taip betul.", "To make sure you typed the PIN correctly."));
            pad.setHint(T.t("Taip PIN yang sama", "Type the same PIN"), false);
            return;
        }
        if (!firstPin.equals(pin)) {
            firstPin = null;
            pad.clear();
            title.setText(T.t("Cipta PIN admin anda sendiri", "Create your own admin PIN"));
            pad.setHint(T.t("PIN tidak sepadan. Sila cipta semula.", "PINs don't match. Please create it again."), true);
            return;
        }
        Prefs.setPin(this, pin);
        showRecovery(Prefs.newRecoveryCode(this));
    }

    private void showRecovery(String code) {
        title.setText(T.t("PIN admin berjaya dicipta", "Admin PIN created"));
        sub.setText(T.t("Anda boleh tukar PIN bila-bila masa di Panel Admin › Tukar PIN.", "You can change the PIN anytime in Admin Panel › Change PIN."));
        body.removeAllViews();
        LinearLayout box = Ui.vbox(this);
        box.setBackground(Ui.outline(this, Ui.LATAR, Ui.KUNING, 1.5f, 16));
        box.setPadding(dp(22), dp(16), dp(22), dp(16));
        box.addView(Ui.text(this, T.t("KOD PEMULIHAN (jika lupa PIN)", "RECOVERY CODE (if you forget the PIN)"), 12, Ui.KUNING, true));
        TextView c = Ui.text(this, code, 38, Ui.TEKS, true);
        c.setLetterSpacing(0.12f);
        box.addView(c);
        box.addView(Ui.text(this, T.t("Tulis dan simpan di tempat selamat. Kod ini hanya dipaparkan sekali.", "Write it down and keep it safe. This code is shown only once."), 13, 0xFFC9D2D0, false));
        body.addView(box);
        Button ok = Ui.button(this, T.t("Saya sudah simpan, teruskan", "I've saved it, continue"), true);
        ok.setOnClickListener(v -> showChild());
        body.addView(ok, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 18, 0, 0));
        ok.requestFocus();
    }

    // ---------------------------------------------------------------- 3. anak

    private void showChild() {
        step = 2;
        renderSteps();
        title.setText(T.t("Tambah profil anak", "Add child profile"));
        sub.setText(T.t("Setiap anak dapat soalan kuiz ikut umur (5 hingga 17 tahun). Boleh ditambah kemudian di Panel Admin.", "Each child gets quiz questions for their age (5 to 17 years). You can add more later in the Admin Panel."));
        body.removeAllViews();
        TextView list = Ui.text(this, kidsText(), 15, Ui.TEKS, false);
        body.addView(list);
        LinearLayout btns = Ui.hbox(this);
        btns.setPadding(0, dp(18), 0, 0);
        Button add = Ui.button(this, T.t("+ Tambah anak", "+ Add child"), true);
        add.setOnClickListener(v -> startActivity(new Intent(this, AddChildActivity.class)));
        Button next = Ui.button(this, T.t("Teruskan", "Continue"), false);
        next.setOnClickListener(v -> showService());
        btns.addView(add);
        btns.addView(next, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0, 0, 0));
        body.addView(btns);
        add.requestFocus();
    }

    private String kidsText() {
        StringBuilder b = new StringBuilder();
        for (Prefs.Child k : Prefs.children(this)) b.append("• ").append(k.name).append(" · ").append(k.age).append(T.t(" tahun\n", " years old\n"));
        return b.length() == 0 ? T.t("Belum ada profil anak.", "No child profiles yet.") : b.toString();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (step == 2) showChild();
        if (step == 3) showService();
    }

    // ---------------------------------------------------------------- 4. servis

    private void showService() {
        step = 3;
        renderSteps();
        title.setText(T.t("Hidupkan Kunci Kuiz", "Turn on Quiz Lock"));
        boolean on = KunciService.running();
        sub.setText(on ? T.t("Servis sudah HIDUP. Semuanya siap!", "The service is ON. All done!")
                : T.t("Supaya anak tidak boleh mengelak kuiz (contohnya buka YouTube dengan suara atau butang remote), hidupkan servis ini. Ia juga membolehkan butang Home dan TV tutup sendiri berfungsi.", "So children can't skip the quiz (for example by opening YouTube with voice or a remote button), turn on this service. It also makes the Home button and TV auto-off work."));
        body.removeAllViews();
        if (!on) {
            TextView how = Ui.text(this, T.t("1. Tekan \"Buka Kebolehcapaian\" di bawah\n2. Pilih \"Launcher TV Keluarga: Kunci Kuiz\"\n3. Hidupkan, kemudian tekan Back untuk kembali ke sini\n\nJika TV anda tidak menunjukkan pilihan ini, lihat panduan di GitHub (arahan ADB).", "1. Press \"Open Accessibility\" below\n2. Choose \"Launcher TV Keluarga: Kunci Kuiz\"\n3. Turn it on, then press Back to return here\n\nIf your TV doesn't show this option, see the guide on GitHub (ADB instructions)."), 14, Ui.TEKS, false);
            how.setLineSpacing(0, 1.2f);
            body.addView(how);
        }
        LinearLayout btns = Ui.hbox(this);
        btns.setPadding(0, dp(18), 0, 0);
        Button open = Ui.button(this, T.t("Buka Kebolehcapaian", "Open Accessibility"), !on);
        open.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            }
        });
        Button done = Ui.button(this, on ? T.t("Siap, ke home screen", "Done, go to home screen") : T.t("Langkau buat masa ini", "Skip for now"), on);
        done.setOnClickListener(v -> {
            Prefs.putBool(this, "setupDone", true);
            finish();
        });
        if (!on) btns.addView(open);
        btns.addView(done, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, on ? 0 : 12, 0, 0, 0));
        body.addView(btns);
        (on ? done : open).requestFocus();
    }

    @Override
    public void onBackPressed() {
        if (step == 0 && zonPeringkat == 2) { showProvinsi(); return; }
        if (step == 0 && zonPeringkat == 1) { showZone(); return; }
        if (zoneOnly || Prefs.setupDone(this)) super.onBackPressed();
        else if (step == 1) showZone();
    }
}
