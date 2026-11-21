package com.poknik910.launchertv;

import android.app.Activity;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

/** Skrin untuk susun dan tukar app di baris bawah skrin utama. */
public class SusunAppActivity extends Activity {
    private final List<Apps.Entry> slot = new ArrayList<>();
    private List<Apps.Entry> semua = new ArrayList<>();
    private LinearLayout baris;
    private LinearLayout pemilih;
    private TextView arahan;
    private int dipegang = -1;   // petak yang sedang dialih
    private int fokus = 0;       // petak terakhir yang difokus
    private int tukarPetak = -1; // petak yang sedang ditukar app

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        semua = Apps.all(this);
        slot.addAll(Apps.favourites(this, SusunApp.SLOT));

        LinearLayout screen = Ui.screen(this);
        screen.addView(Ui.text(this, T.t("Susun app skrin utama", "Arrange home screen apps"), 28.0f, Ui.TEKS, true));
        arahan = Ui.text(this, "", 14.0f, Ui.PUDAR, false);
        arahan.setPadding(0, Ui.dp(this, 6f), 0, Ui.dp(this, 18f));
        screen.addView(arahan);

        baris = Ui.hbox(this);
        screen.addView(baris, Ui.lp(-1, -2));

        LinearLayout butang = Ui.hbox(this);
        butang.setPadding(0, Ui.dp(this, 22f), 0, 0);
        Button tukar = Ui.button(this, T.t("Tukar app di petak ini", "Change app in this slot"), false);
        tukar.setOnClickListener(v -> bukaPemilih(fokus));
        Button semula = Ui.button(this, T.t("Set semula", "Reset"), false);
        semula.setOnClickListener(v -> {
            SusunApp.setSemula(this);
            slot.clear();
            slot.addAll(Apps.favourites(this, SusunApp.SLOT));
            dipegang = -1;
            lukis(0);
        });
        Button siap = Ui.button(this, T.t("Siap", "Done"), true);
        siap.setOnClickListener(v -> finish());
        for (Button x : new Button[]{tukar, semula, siap}) {
            x.setTextSize(14.0f);
            butang.addView(x, Ui.lpm(this, -2, -2, 0f, 0f, 12f, 0f));
        }
        screen.addView(butang);

        TextView pt = Ui.text(this, "", 13.0f, Ui.KUNING, true);
        pemilih = Ui.vbox(this);
        pemilih.setVisibility(View.GONE);
        ScrollView sv = new ScrollView(this);
        sv.addView(pemilih);
        screen.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1.0f));

        screen.addView(Ui.grow(this));
        TextView hak = Ui.text(this, "© 2026 poknik910", 12.0f, Ui.PUDAR, false);
        hak.setGravity(17);
        screen.addView(hak, Ui.lp(-1, -2));

        setContentView(screen);
        lukis(0);
    }

    private void lukis(int fokusKe) {
        baris.removeAllViews();
        for (int i = 0; i < slot.size(); i++) {
            final int idx = i;
            Apps.Entry e = slot.get(i);
            Button t = Ui.button(this, (i + 1) + ". " + e.label, false);
            t.setTextSize(15.0f);
            t.setAllCaps(false);
            if (idx == dipegang) {
                t.setBackground(Ui.round(this, Ui.KUNING, 14f));
                t.setTextColor(Ui.GELAP);
                t.setText("◀  " + e.label + "  ▶");
            }
            t.setOnFocusChangeListener((v, f) -> { if (f) fokus = idx; });
            t.setOnClickListener(v -> {
                dipegang = (dipegang == idx) ? -1 : idx;
                lukis(idx);
            });
            t.setOnKeyListener((v, k, ev) -> {
                if (dipegang != idx || ev.getAction() != KeyEvent.ACTION_DOWN) return false;
                int ke = -1;
                if (k == KeyEvent.KEYCODE_DPAD_LEFT && idx > 0) ke = idx - 1;
                if (k == KeyEvent.KEYCODE_DPAD_RIGHT && idx < slot.size() - 1) ke = idx + 1;
                if (ke < 0) return k == KeyEvent.KEYCODE_DPAD_LEFT || k == KeyEvent.KEYCODE_DPAD_RIGHT;
                Apps.Entry tmp = slot.get(idx);
                slot.set(idx, slot.get(ke));
                slot.set(ke, tmp);
                dipegang = ke;
                simpan();
                lukis(ke);
                return true;
            });
            baris.addView(t, new LinearLayout.LayoutParams(0, Ui.dp(this, 64f), 1.0f));
            ((LinearLayout.LayoutParams) t.getLayoutParams()).setMargins(0, 0, Ui.dp(this, 10f), 0);
        }
        arahan.setText(dipegang >= 0
                ? T.t("Tekan ◀ ▶ untuk alih app. Tekan OK untuk letak.", "Press ◀ ▶ to move the app. Press OK to drop it.")
                : T.t("Pilih app dan tekan OK untuk pegang, kemudian alih dengan ◀ ▶. Boleh juga tukar app di petak itu.",
                      "Select an app and press OK to pick it up, then move it with ◀ ▶. You can also change the app in that slot."));
        if (fokusKe >= 0 && fokusKe < baris.getChildCount()) baris.getChildAt(fokusKe).requestFocus();
    }

    private void simpan() {
        List<String> p = new ArrayList<>();
        for (Apps.Entry e : slot) p.add(e.pkg);
        SusunApp.simpan(this, p);
    }

    private void bukaPemilih(int petak) {
        if (petak < 0 || petak >= slot.size()) return;
        tukarPetak = petak;
        dipegang = -1;
        pemilih.removeAllViews();
        TextView tajuk = Ui.text(this, T.t("Pilih app untuk petak " + (petak + 1), "Choose an app for slot " + (petak + 1)), 13.0f, Ui.KUNING, true);
        tajuk.setPadding(0, Ui.dp(this, 20f), 0, Ui.dp(this, 8f));
        pemilih.addView(tajuk);
        GridLayout g = new GridLayout(this);
        g.setColumnCount(4);
        Button pertama = null;
        for (final Apps.Entry e : semua) {
            Button x = Ui.button(this, e.label, false);
            x.setTextSize(13.0f);
            x.setAllCaps(false);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = Ui.dp(this, 200f);
            lp.height = Ui.dp(this, 48f);
            lp.setMargins(0, 0, Ui.dp(this, 8f), Ui.dp(this, 8f));
            x.setLayoutParams(lp);
            x.setOnClickListener(v -> pilih(e));
            g.addView(x);
            if (pertama == null) pertama = x;
        }
        pemilih.addView(g);
        pemilih.setVisibility(View.VISIBLE);
        if (pertama != null) pertama.requestFocus();
    }

    private void pilih(Apps.Entry e) {
        if (tukarPetak < 0) return;
        for (int i = 0; i < slot.size(); i++) {
            if (slot.get(i).pkg.equals(e.pkg)) { slot.set(i, slot.get(tukarPetak)); }
        }
        slot.set(tukarPetak, e);
        simpan();
        pemilih.setVisibility(View.GONE);
        int p = tukarPetak;
        tukarPetak = -1;
        lukis(p);
        Toast.makeText(this, T.t("Disimpan", "Saved"), Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onBackPressed() {
        if (pemilih.getVisibility() == View.VISIBLE) {
            pemilih.setVisibility(View.GONE);
            tukarPetak = -1;
            lukis(fokus);
            return;
        }
        if (dipegang >= 0) { dipegang = -1; lukis(fokus); return; }
        super.onBackPressed();
    }
}
