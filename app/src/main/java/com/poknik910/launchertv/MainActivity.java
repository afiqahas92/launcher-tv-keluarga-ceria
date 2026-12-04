package com.poknik910.launchertv;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.File;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Home screen: gaya "Gelap moden" (Pilihan 1). */
public class MainActivity extends Activity {
    private static final String[] HARI_EN = {"Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"};
    private static final String[] BULAN_EN = {"January", "February", "March", "April", "May", "June", "July",
            "August", "September", "October", "November", "December"};
    private static final String[] HARI = {"Ahad", "Isnin", "Selasa", "Rabu", "Khamis", "Jumaat", "Sabtu"};
    private static final String[] BULAN = {"Januari", "Februari", "Mac", "April", "Mei", "Jun", "Julai",
            "Ogos", "September", "Oktober", "November", "Disember"};
    private static final long AUTO_OFF_MS = 30L * 60_000L;
    private static final long CUACA_MS = 30L * 60_000L;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService bg = Executors.newSingleThreadExecutor();

    private ImageView wallpaperView;
    private View scrim;
    private View mood;
    private HujanView hujan;
    private TextView jam, ampm, tarikh, hijriZon, cuacaChip, aqiChip;
    private View aqiDot;
    private LinearLayout aqiBox;
    private LinearLayout solatRow, appRow;
    private TextView hadisAr, hadisMs, hadisRujukan, hadisStatus, ayatTajuk, ayatTeks;
    private Button updateBanner;
    private FrameLayout offOverlay;
    private TextView offCount;

    private boolean builtLang;
    private int builtHadis;
    private JSONObject hadisHari, ayatHari;
    private boolean giliranHadis;
    private long lastInteraction;
    private long lastCuaca;
    private File shownWallpaper;
    private boolean resumed;
    private int offSeconds = -1;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        builtLang = T.en();
        builtHadis = hadisMode();
        setContentView(build());
    }

    // ------------------------------------------------------------------ binaan skrin

    private int dp(float v) { return Ui.dp(this, v); }

    private View build() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.LATAR);

        wallpaperView = new ImageView(this);
        wallpaperView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(wallpaperView, Ui.match());
        scrim = new View(this);
        scrim.setBackgroundColor(0x99000000);
        scrim.setVisibility(View.GONE);
        root.addView(scrim, Ui.match());
        mood = new View(this);
        root.addView(mood, Ui.match());
        hujan = new HujanView(this);
        hujan.setVisibility(View.GONE);
        root.addView(hujan, Ui.match());

        LinearLayout content = Ui.vbox(this);
        content.setPadding(dp(42), dp(30), dp(42), dp(26));
        root.addView(content, Ui.match());

        // ---- baris atas
        LinearLayout top = Ui.hbox(this);
        top.setGravity(Gravity.TOP);
        content.addView(top, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0));
        ((LinearLayout.LayoutParams) top.getLayoutParams()).weight = 1;

        LinearLayout kiri = Ui.vbox(this);
        top.addView(kiri, Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        kiri.addView(Ui.text(this, T.t("Selamat datang", "Welcome"), 16, Ui.KUNING, true));
        LinearLayout jamRow = Ui.hbox(this);
        jamRow.setGravity(Gravity.BOTTOM);
        jam = Ui.text(this, "--:--", 70, Ui.TEKS, true);
        jam.setIncludeFontPadding(false);
        jam.setLetterSpacing(-0.03f);
        ampm = Ui.text(this, "", 16, Ui.PUDAR, true);
        ampm.setPadding(dp(10), 0, 0, dp(10));
        jamRow.addView(jam);
        jamRow.addView(ampm);
        kiri.addView(jamRow);
        tarikh = Ui.text(this, "", 15, Ui.TEKS, true);
        kiri.addView(tarikh);
        hijriZon = Ui.text(this, "", 12, Ui.PUDAR, false);
        hijriZon.setPadding(0, dp(2), 0, 0);
        kiri.addView(hijriZon);
        LinearLayout chips = Ui.hbox(this);
        chips.setPadding(0, dp(8), 0, 0);
        cuacaChip = chip(T.t("Cuaca …", "Weather …"));
        chips.addView(cuacaChip);
        aqiBox = Ui.hbox(this);
        aqiBox.setBackground(Ui.round(this, Ui.KAD, 999));
        aqiBox.setPadding(dp(10), dp(6), dp(12), dp(6));
        aqiDot = new View(this);
        aqiDot.setBackground(Ui.round(this, Ui.HIJAU, 999));
        aqiBox.addView(aqiDot, Ui.lpm(this, dp(8), dp(8), 0, 0, 6, 0));
        aqiChip = Ui.text(this, "", 11, Ui.TEKS, true);
        aqiBox.addView(aqiChip);
        aqiBox.setVisibility(View.GONE);
        chips.addView(aqiBox, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0, 0, 0));
        kiri.addView(chips);

        top.addView(Ui.grow(this));

        LinearLayout kanan = Ui.vbox(this);
        kanan.setGravity(Gravity.END);
        top.addView(kanan, Ui.lp(dp(360), ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout ikon = Ui.hbox(this);
        ikon.setGravity(Gravity.END);
        ikon.addView(iconButton(R.drawable.ic_input, "Input", v -> openSettings(Settings.ACTION_SETTINGS)));
        ikon.addView(iconButton(R.drawable.ic_wifi, T.t("Rangkaian", "Network"), v -> openSettings(Settings.ACTION_WIFI_SETTINGS)));
        ikon.addView(iconButton(R.drawable.ic_tetapan, T.t("Tetapan", "Settings"), v -> startActivity(new Intent(this, MenuActivity.class))));
        kanan.addView(ikon);
        TextView hak = Ui.text(this, Ui.hakMilik(), 9, Ui.PUDAR, false);
        hak.setPadding(0, dp(6), dp(4), 0);
        kanan.addView(hak);
        View kadHadis = buildHadis();
        if (hadisMode() == 2) kanan.addView(kadHadis, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 10, 0, 0));

        // ---- kemas kini tersedia
        updateBanner = Ui.button(this, "", true);
        updateBanner.setVisibility(View.GONE);
        updateBanner.setOnClickListener(v -> startActivity(new Intent(this, UpdateActivity.class)));
        LinearLayout.LayoutParams ulp = Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8);
        content.addView(updateBanner, ulp);

        // ---- waktu solat + ayat
        LinearLayout solatAyat = Ui.hbox(this);
        solatRow = Ui.hbox(this);
        solatAyat.addView(solatRow, new LinearLayout.LayoutParams(0, dp(66), 1f));
        LinearLayout ayat = Ui.vbox(this);
        ayat.setBackground(Ui.round(this, Ui.KAD, 12));
        ayat.setPadding(dp(14), dp(8), dp(14), dp(8));
        ayat.setGravity(Gravity.CENTER_VERTICAL);
        ayatTajuk = Ui.text(this, T.t("AYAT HARIAN", "VERSE OF THE DAY"), 9, Ui.PUDAR, true);
        ayatTajuk.setLetterSpacing(0.12f);
        ayatTeks = Ui.text(this, "", 12, Ui.TEKS, false);
        ayatTeks.setMaxLines(3);
        ayat.addView(ayatTajuk);
        ayat.addView(ayatTeks);
        solatAyat.addView(ayat, Ui.lpm(this, dp(380), ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0, 0, 0));
        content.addView(solatAyat, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---- aplikasi
        appRow = Ui.hbox(this);
        appRow.setClipChildren(false);
        appRow.setPadding(dp(4), dp(14), dp(4), dp(4));
        content.addView(appRow, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---- amaran TV tutup sendiri
        offOverlay = buildOffOverlay();
        offOverlay.setVisibility(View.GONE);
        root.addView(offOverlay, Ui.match());
        return root;
    }

    private TextView chip(String s) {
        TextView t = Ui.text(this, s, 11, Ui.TEKS, true);
        t.setBackground(Ui.round(this, Ui.KAD, 999));
        t.setPadding(dp(12), dp(6), dp(12), dp(6));
        return t;
    }

    private ImageButton iconButton(int res, String desc, View.OnClickListener l) {
        ImageButton b = new ImageButton(this);
        b.setImageResource(res);
        b.setContentDescription(desc);
        b.setBackground(Ui.focusable(this, Ui.KAD, Ui.KAD2, 999));
        b.setScaleType(ImageView.ScaleType.CENTER);
        b.setFocusable(true);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(40), dp(40));
        p.setMargins(dp(8), 0, 0, 0);
        b.setLayoutParams(p);
        return b;
    }

    private View buildHadis() {
        LinearLayout card = Ui.vbox(this);
        card.setBackground(Ui.round(this, Ui.alpha(Ui.KAD, 0.94f), 14));
        card.setPadding(dp(18), dp(14), dp(18), dp(14));
        LinearLayout head = Ui.hbox(this);
        TextView t = Ui.text(this, T.t("HADIS HARIAN", "HADITH OF THE DAY"), 9, Ui.PUDAR, true);
        t.setLetterSpacing(0.12f);
        head.addView(t);
        head.addView(Ui.grow(this));
        hadisStatus = Ui.text(this, "SAHIH", 9, 0xFF8FE3B0, true);
        hadisStatus.setBackground(Ui.round(this, 0xFF1F4A35, 999));
        hadisStatus.setPadding(dp(8), dp(2), dp(8), dp(2));
        head.addView(hadisStatus);
        card.addView(head);
        hadisAr = Ui.text(this, "", 19, Ui.TEKS, false);
        hadisAr.setGravity(Gravity.END);
        hadisAr.setTextDirection(View.TEXT_DIRECTION_RTL);
        hadisAr.setLineSpacing(0, 1.3f);
        hadisAr.setPadding(0, dp(8), 0, dp(4));
        card.addView(hadisAr, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        hadisMs = Ui.text(this, "", 12, Ui.TEKS, false);
        hadisMs.setLineSpacing(0, 1.15f);
        card.addView(hadisMs);
        hadisRujukan = Ui.text(this, "", 10, Ui.PUDAR, false);
        hadisRujukan.setPadding(0, dp(6), 0, 0);
        card.addView(hadisRujukan);
        return card;
    }

    private FrameLayout buildOffOverlay() {
        FrameLayout f = new FrameLayout(this);
        f.setBackgroundColor(0xB3050A0C);
        f.setClickable(true);
        LinearLayout box = Ui.vbox(this);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setBackground(Ui.outline(this, Ui.KAD, Ui.GARIS, 1, 22));
        box.setPadding(dp(36), dp(28), dp(36), dp(28));
        box.addView(Ui.text(this, T.t("TV akan ditutup dalam", "TV will turn off in"), 22, Ui.TEKS, true));
        offCount = Ui.text(this, "1:00", 64, Ui.KUNING, true);
        box.addView(offCount);
        TextView sub = Ui.text(this, T.t("Tiada aplikasi dibuka selama 30 minit.\nTekan mana-mana butang remote untuk teruskan.", "No app has been opened for 30 minutes.\nPress any remote button to continue."), 14, 0xFFC9D2D0, false);
        sub.setGravity(Gravity.CENTER);
        box.addView(sub);
        LinearLayout btns = Ui.hbox(this);
        btns.setPadding(0, dp(18), 0, 0);
        Button keep = Ui.button(this, T.t("Teruskan menonton", "Keep watching"), true);
        keep.setOnClickListener(v -> cancelAutoOff());
        Button now = Ui.button(this, T.t("Tutup sekarang", "Turn off now"), false);
        now.setOnClickListener(v -> sleepNow());
        btns.addView(keep);
        btns.addView(now, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0, 0, 0));
        box.addView(btns);
        TextView note = Ui.text(this, T.t("Admin boleh matikan fungsi ini: Tetapan › Panel Admin › TV tutup sendiri", "Admin can turn this off: Settings › Admin Panel › TV auto-off"), 11, Ui.PUDAR, false);
        note.setPadding(0, dp(14), 0, 0);
        box.addView(note);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        f.addView(box, p);
        return f;
    }

    // ------------------------------------------------------------------ kitaran hidup

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        T.load(this);
        ControlServer.ensure(this);
        if (builtLang != T.en() || builtHadis != hadisMode()) {
            recreate();
            return;
        }
        if (!Prefs.setupDone(this)) {
            startActivity(new Intent(this, SetupActivity.class));
            return;
        }
        // Kembali ke home menamatkan sesi tontonan Admin.
        if (System.currentTimeMillis() - Prefs.lng(this, "adminSessionAt", 0) > 8000) {
            Prefs.putBool(this, "adminSession", false);
        }
        lastInteraction = System.currentTimeMillis();
        refreshWallpaper();
        refreshHadis();
        refreshApps();
        refreshSolat();
        ui.removeCallbacks(tick);
        ui.post(tick);
        ui.removeCallbacks(gilir);
        if (hadisMode() == 1 && hadisHari != null) ui.postDelayed(gilir, 15000);
        bg.execute(this::loadBackground);
        SolatKunci.semakSkrinUtama(this);
    }

    @Override
    protected void onPause() {
        super.onPause();
        resumed = false;
        ui.removeCallbacks(tick);
        ui.removeCallbacks(gilir);
        hideOffOverlay();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        bg.shutdownNow();
    }

    @Override
    public void onBackPressed() {
        // Launcher: butang Back tidak menutup home screen.
        if (offOverlay.getVisibility() == View.VISIBLE) cancelAutoOff();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        lastInteraction = System.currentTimeMillis();
        if (offOverlay != null && offOverlay.getVisibility() == View.VISIBLE && e.getAction() == KeyEvent.ACTION_DOWN
                && e.getKeyCode() != KeyEvent.KEYCODE_DPAD_CENTER && e.getKeyCode() != KeyEvent.KEYCODE_ENTER
                && e.getKeyCode() != KeyEvent.KEYCODE_DPAD_LEFT && e.getKeyCode() != KeyEvent.KEYCODE_DPAD_RIGHT) {
            cancelAutoOff();
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            updateClock();
            checkAutoOff();
            ui.postDelayed(this, 1000);
        }
    };

    private int lastMinute = -1;

    private void updateClock() {
        Calendar c = Solat.now();
        int h = c.get(Calendar.HOUR_OF_DAY), m = c.get(Calendar.MINUTE);
        int h12 = h % 12 == 0 ? 12 : h % 12;
        jam.setText(h12 + ":" + (m < 10 ? "0" : "") + m);
        ampm.setText(T.en() ? (h < 12 ? "AM" : "PM") : (h < 12 ? "PG" : (h < 19 ? "PTG" : "MLM")));
        tarikh.setText((T.en() ? HARI_EN : HARI)[c.get(Calendar.DAY_OF_WEEK) - 1] + ", " + c.get(Calendar.DAY_OF_MONTH) + " "
                + (T.en() ? BULAN_EN : BULAN)[c.get(Calendar.MONTH)] + " " + c.get(Calendar.YEAR));
        if (m != lastMinute) {
            lastMinute = m;
            refreshSolat();
            refreshWallpaper();
        }
    }

    // ------------------------------------------------------------------ data

    private void loadBackground() {
        boolean ok = Solat.ensure(this);
        if (ok) {
            AzanScheduler.scheduleNext(this);
            ui.post(this::refreshSolat);
        }
        long now = System.currentTimeMillis();
        if (now - lastCuaca > CUACA_MS) {
            Cuaca.ensureLocation(this, Prefs.str(this, "daerah", "Kuala Lumpur"));
            Cuaca.Data d = Cuaca.fetch(this);
            if (d != null) {
                lastCuaca = now;
                ui.post(() -> showCuaca(d));
            }
        }
        Updater.Release r = Updater.check(this, false);
        if (r != null) ui.post(() -> {
            updateBanner.setText(T.t("Versi baru ", "New version ") + r.version + T.t(" tersedia. Tekan untuk pasang", " available. Press to install"));
            updateBanner.setVisibility(View.VISIBLE);
        });
    }

    private void showCuaca(Cuaca.Data d) {
        cuacaChip.setText(d.suhu + "° " + Cuaca.keterangan(d.kod));
        hujan.setAktif(Cuaca.hujan(d.kod));
        int top = Cuaca.moodTop(d.kod, d.suhu);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{top, top & 0x00FFFFFF});
        mood.setBackground(g);
        if (d.aqi >= 0) {
            aqiChip.setText("AQI " + d.aqi + " · " + Cuaca.aqiLabel(d.aqi));
            aqiDot.setBackground(Ui.round(this, Cuaca.aqiColor(d.aqi), 999));
            aqiBox.setVisibility(View.VISIBLE);
        }
    }

    private void refreshSolat() {
        Solat.Hari h = Solat.today(this);
        String zon = Prefs.zone(this);
        String hijri = h != null ? Solat.hijriText(h.hijri) : "";
        hijriZon.setText((hijri.isEmpty() ? "" : hijri + " · ") + T.t("Zon ", "Zone ") + Prefs.str(this, "zoneShort", zon) + " (" + zon + ")");
        solatRow.removeAllViews();
        long now = System.currentTimeMillis();
        Solat.Seterusnya next = Solat.next(this, now);
        for (int i = 0; i < 6; i++) {
            boolean isNext = h != null && next != null && next.at == h.masa[i];
            LinearLayout cell = Ui.vbox(this);
            cell.setPadding(dp(10), dp(8), dp(8), dp(6));
            cell.setBackground(Ui.round(this, isNext ? Ui.KUNING : Ui.alpha(Ui.KAD, 0.94f), 12));
            int fg = isNext ? Ui.GELAP : Ui.TEKS;
            cell.addView(Ui.text(this, Solat.nama(i), 10, fg, true));
            TextView t = Ui.text(this, h == null ? "--:--" : Solat.hm(h.masa[i]), 19, fg, true);
            cell.addView(t);
            if (isNext) {
                long mins = Math.max(0, (next.at - now) / 60000L);
                String left = mins >= 60 ? (mins / 60) + "j " + (mins % 60) + "m" : mins + T.t(" minit", " min");
                cell.addView(Ui.text(this, T.t("Seterusnya · ", "Next · ") + left, 8, fg, true));
            }
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            p.setMargins(i == 0 ? 0 : dp(7), 0, 0, 0);
            solatRow.addView(cell, p);
        }
    }

    /** 0 = tidak dipaparkan, 1 = kecil berganti dengan ayat, 2 = besar di sebelah kanan. */
    private int hadisMode() {
        return Prefs.num(this, "hadisMode", 1);
    }

    /** Tukar antara ayat dan hadis setiap 15 saat (mod kecil sahaja). */
    private final Runnable gilir = new Runnable() {
        @Override
        public void run() {
            giliranHadis = !giliranHadis;
            paintAyat();
            ui.postDelayed(this, 15000);
        }
    };

    private void paintAyat() {
        if (hadisMode() == 1 && giliranHadis && hadisHari != null) {
            ayatTajuk.setText(T.t("HADIS HARIAN", "HADITH OF THE DAY"));
            ayatTeks.setText("“" + (T.en() ? hadisHari.optString("en", hadisHari.optString("ms")) : hadisHari.optString("ms")) + "”");
        } else if (ayatHari != null) {
            ayatTajuk.setText(T.t("AYAT HARIAN · ", "VERSE OF THE DAY · ") + ayatHari.optString("surah"));
            ayatTeks.setText(T.en() ? ayatHari.optString("en", ayatHari.optString("ms")) : ayatHari.optString("ms"));
        }
    }

    private void refreshHadis() {
        JSONObject hd = Harian.hadis(this);
        hadisHari = hd;
        if (hd != null) {
            hadisAr.setText(hd.optString("ar"));
            hadisMs.setText("“" + (T.en() ? hd.optString("en", hd.optString("ms")) : hd.optString("ms")) + "”");
            hadisRujukan.setText(T.en() ? hd.optString("rujukan_en", hd.optString("rujukan")) : hd.optString("rujukan"));
            hadisStatus.setText(hd.optString("status", "Sahih").toUpperCase(Locale.ROOT));
        }
        ayatHari = Harian.ayat(this);
        if (hadisMode() != 1) giliranHadis = false;
        paintAyat();
    }

    private void refreshWallpaper() {
        File f = Wallpaper.current(this);
        if (f != null && f.equals(shownWallpaper) && f.lastModified() == Prefs.lng(this, "wpShownAt", -1)) return;
        shownWallpaper = f;
        if (f == null) {
            wallpaperView.setImageDrawable(null);
            scrim.setVisibility(View.GONE);
            return;
        }
        Prefs.putLng(this, "wpShownAt", f.lastModified());
        bg.execute(() -> {
            Bitmap bmp = Wallpaper.load(this, f);
            ui.post(() -> {
                wallpaperView.setImageBitmap(bmp);
                scrim.setVisibility(bmp == null ? View.GONE : View.VISIBLE);
            });
        });
    }

    private void refreshApps() {
        appRow.removeAllViews();
        List<Apps.Entry> fav = Apps.favourites(this, 4);
        View first = null;
        for (Apps.Entry e : fav) {
            String sub = Prefs.isLocked(this, e.pkg) ? (Prefs.watchAllowed(this, e.pkg) ? T.t("Dibuka", "Unlocked") : T.t("Kunci kuiz: ON", "Quiz lock: ON")) : "";
            View t = appTile(e.label, sub, e.banner != null ? e.banner : e.icon, e.banner != null, v -> Apps.open(this, e));
            if (first == null) first = t;
            appRow.addView(t);
        }
        appRow.addView(appTile(T.t("Mod Anak", "Kids Mode"), T.t("Kuiz BM · Arab · Math · Sains · P.Islam", "Quiz: BM · Arabic · Math · Science · Islamic"), null, false,
                v -> startActivity(new Intent(this, PinActivity.class).putExtra(PinActivity.EXTRA_THEN, PinActivity.THEN_ADMIN))));
        appRow.addView(appTile(T.t("Semua App", "All Apps"), "", null, false, v -> startActivity(new Intent(this, AppsActivity.class))));
        if (first != null) first.requestFocus();
        SusunApp.pasang(this, appRow);
    }

    private View appTile(String label, String sub, android.graphics.drawable.Drawable img, boolean isBanner, View.OnClickListener l) {
        FrameLayout tile = new FrameLayout(this);
        tile.setFocusable(true);
        tile.setClickable(true);
        tile.setBackground(Ui.focusable(this, Ui.alpha(Ui.KAD, 0.94f), Ui.KAD2, 14));
        tile.setPadding(dp(4), dp(4), dp(4), dp(4));
        tile.setOnClickListener(l);
        tile.setOnFocusChangeListener((v, f) -> {
            v.animate().scaleX(f ? 1.06f : 1f).scaleY(f ? 1.06f : 1f).setDuration(120).start();
        });
        if (img != null && isBanner) {
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(img);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            tile.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else if (img != null) {
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(img);
            FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(34), dp(34), Gravity.TOP | Gravity.START);
            ip.setMargins(dp(8), dp(6), 0, 0);
            tile.addView(iv, ip);
        }
        LinearLayout txt = Ui.vbox(this);
        txt.setPadding(dp(10), 0, dp(8), dp(6));
        TextView name = Ui.text(this, label, 13, Ui.TEKS, true);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        txt.addView(name);
        if (!sub.isEmpty()) {
            TextView s = Ui.text(this, sub, 8, Ui.KUNING, true);
            s.setSingleLine(true);
            s.setEllipsize(TextUtils.TruncateAt.END);
            txt.addView(s);
        }
        if (img != null && isBanner) {
            txt.setBackgroundColor(0x99000000);
            txt.setPadding(dp(8), dp(2), dp(8), dp(4));
        }
        tile.addView(txt, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(78), 1f);
        p.setMargins(dp(6), 0, dp(6), 0);
        tile.setLayoutParams(p);
        return tile;
    }

    private void openSettings(String action) {
        try {
            startActivity(new Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }
    }

    // ------------------------------------------------------------------ TV tutup sendiri

    private void checkAutoOff() {
        if (!resumed || !Prefs.bool(this, "autoOff", true)) return;
        if (offSeconds >= 0) {
            offSeconds--;
            offCount.setText("0:" + (offSeconds < 10 ? "0" : "") + Math.max(0, offSeconds));
            if (offSeconds <= 0) sleepNow();
            return;
        }
        if (System.currentTimeMillis() - lastInteraction >= AUTO_OFF_MS) {
            offSeconds = 60;
            offCount.setText("1:00");
            offOverlay.setVisibility(View.VISIBLE);
            offOverlay.findViewsWithText(new java.util.ArrayList<>(), T.t("Teruskan menonton", "Keep watching"), View.FIND_VIEWS_WITH_TEXT);
            View keep = findButton(offOverlay);
            if (keep != null) keep.requestFocus();
        }
    }

    private View findButton(ViewGroup g) {
        for (int i = 0; i < g.getChildCount(); i++) {
            View v = g.getChildAt(i);
            if (v instanceof Button) return v;
            if (v instanceof ViewGroup) {
                View r = findButton((ViewGroup) v);
                if (r != null) return r;
            }
        }
        return null;
    }

    private void cancelAutoOff() {
        hideOffOverlay();
        lastInteraction = System.currentTimeMillis();
        if (appRow.getChildCount() > 0) appRow.getChildAt(0).requestFocus();
    }

    private void hideOffOverlay() {
        offSeconds = -1;
        if (offOverlay != null) offOverlay.setVisibility(View.GONE);
    }

    private void sleepNow() {
        hideOffOverlay();
        lastInteraction = System.currentTimeMillis();
        if (!KunciService.sleep()) {
            android.widget.Toast.makeText(this, T.t("Hidupkan servis Kunci Kuiz untuk membolehkan TV tutup sendiri", "Turn on the Quiz Lock service so the TV can turn itself off"), android.widget.Toast.LENGTH_LONG).show();
        }
    }
}
