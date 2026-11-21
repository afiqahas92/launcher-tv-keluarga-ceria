package com.poknik910.launchertv;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Skrin kunci semasa waktu solat. */
public class SolatKunciActivity extends Activity {
    static volatile boolean dipapar;
    private final Handler h = new Handler(Looper.getMainLooper());
    private TextView kiraan;
    private LinearLayout utama;
    private LinearLayout pinBox;
    private PinPad pad;
    private Button buka;

    private final Runnable detik = this::detikJalan;

    private void detikJalan() {
        if (!SolatKunci.aktif(this)) { tamat(); return; }
        long s = SolatKunci.bakiMs(this) / 1000;
        kiraan.setText(String.format("%02d:%02d", s / 60, s % 60));
        h.postDelayed(detik, 1000);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        getWindow().addFlags(2097280); // keep screen on + show when locked
        int index = Prefs.num(this, SolatKunci.INDEX, 2);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF0B1416);

        utama = Ui.vbox(this);
        utama.setGravity(17);

        TextView ikon = Ui.text(this, "🕌", 64.0f, Ui.TEKS, false);
        ikon.setGravity(17);
        utama.addView(ikon);

        TextView kecil = Ui.text(this, T.t("TELAH MASUK WAKTU SOLAT", "IT IS NOW PRAYER TIME"), 15.0f, Ui.KUNING, true);
        kecil.setLetterSpacing(0.18f);
        kecil.setGravity(17);
        kecil.setPadding(0, Ui.dp(this, 10f), 0, 0);
        utama.addView(kecil);

        TextView waktu = Ui.text(this, T.t("Waktu ", "") + Solat.nama(index), 44.0f, Ui.TEKS, true);
        waktu.setGravity(17);
        utama.addView(waktu);

        TextView besar = Ui.text(this, T.t("“Solatlah kamu sebelum kamu disolatkan.”", "“Pray before prayers are performed over you.”"), 24.0f, Ui.KUNING, false);
        besar.setGravity(17);
        besar.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.ITALIC));
        besar.setPadding(0, Ui.dp(this, 6f), 0, Ui.dp(this, 18f));
        utama.addView(besar);

        TextView label = Ui.text(this, T.t("TV boleh digunakan semula dalam", "The TV unlocks in"), 14.0f, Ui.PUDAR, false);
        label.setGravity(17);
        utama.addView(label);

        kiraan = Ui.text(this, "15:00", 64.0f, Ui.HIJAU, true);
        kiraan.setGravity(17);
        kiraan.setTypeface(android.graphics.Typeface.create("sans-serif-light", android.graphics.Typeface.NORMAL));
        utama.addView(kiraan);

        buka = Ui.button(this, T.t("Buka kunci (PIN admin)", "Unlock (admin PIN)"), false);
        buka.setTextSize(14.0f);
        buka.setOnClickListener(v -> tunjukPin());
        utama.addView(buka, Ui.lpm(this, -2, -2, 0f, 18f, 0f, 0f));

        pinBox = Ui.vbox(this);
        pinBox.setGravity(17);
        pinBox.setVisibility(View.GONE);
        TextView pt = Ui.text(this, T.t("Masukkan PIN admin untuk buka kunci", "Enter the admin PIN to unlock"), 18.0f, Ui.TEKS, true);
        pt.setPadding(0, 0, 0, Ui.dp(this, 14f));
        pinBox.addView(pt);
        pad = new PinPad(this);
        pad.setListener(pin -> {
            if (Prefs.checkPin(this, pin)) {
                SolatKunci.batal(this);
                tamat();
            } else {
                pad.clear();
                pad.setHint(T.t("PIN salah", "Wrong PIN"), true);
            }
        });
        pinBox.addView(pad);
        Button balik = Ui.button(this, T.t("Kembali", "Back"), false);
        balik.setTextSize(14.0f);
        balik.setOnClickListener(v -> tutupPin());
        pinBox.addView(balik, Ui.lpm(this, -2, -2, 0f, 12f, 0f, 0f));

        root.addView(utama, new FrameLayout.LayoutParams(-1, -1));
        root.addView(pinBox, new FrameLayout.LayoutParams(-1, -1));

        TextView hak = Ui.text(this, "© 2026 poknik910", 12.0f, Ui.PUDAR, false);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, 81);
        lp.bottomMargin = Ui.dp(this, 16f);
        root.addView(hak, lp);

        setContentView(root);
    }

    private void tunjukPin() {
        utama.setVisibility(View.GONE);
        pinBox.setVisibility(View.VISIBLE);
        pad.clear();
        pad.setHint("", false);
        pad.focusFirst();
    }

    private void tutupPin() {
        pinBox.setVisibility(View.GONE);
        utama.setVisibility(View.VISIBLE);
        buka.requestFocus();
    }

    private void tamat() {
        h.removeCallbacks(detik);
        dipapar = false;
        try {
            startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
        } catch (Exception ignored) {}
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        dipapar = true;
        if (!SolatKunci.aktif(this)) { tamat(); return; }
        h.post(detik);
        buka.requestFocus();
    }

    @Override
    protected void onPause() {
        super.onPause();
        dipapar = false;
        h.removeCallbacks(detik);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        if (k == KeyEvent.KEYCODE_BACK || k == KeyEvent.KEYCODE_ESCAPE) {
            if (e.getAction() == KeyEvent.ACTION_UP && pinBox.getVisibility() == View.VISIBLE) tutupPin();
            return true;
        }
        if (pinBox.getVisibility() == View.VISIBLE && e.getAction() == KeyEvent.ACTION_DOWN
                && k >= KeyEvent.KEYCODE_0 && k <= KeyEvent.KEYCODE_9) {
            return pad.onDigit(k - KeyEvent.KEYCODE_0);
        }
        return super.dispatchKeyEvent(e);
    }

    @Override
    public void onBackPressed() {
        // disekat semasa waktu solat
    }
}
