package com.poknik910.kuizanak;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Kuiz ikut umur sebelum membuka aplikasi. N soalan, perlu P betul; subjek bergilir. */
public class KuizActivity extends Activity {
    static final String EXTRA_GROUP = "group";
    static final String EXTRA_PKG = "pkg";
    private static final long GAGAL_TUNGGU_MS = 15 * 60_000L;

    private final Handler h = new Handler(Looper.getMainLooper());
    private String group, pkg;
    private int age;
    private Soalan bank;
    private Soalan.Q cur;
    private int total, pass, maxWrong;
    private int n = 1, betul, salah;
    private boolean busy, selesai;

    private TextView kiraan, markah, tag, soalan, msg;
    private View fill;
    private FrameLayout bar;
    private LinearLayout subjekRow, pilihan;
    private final Button[] btn = new Button[4];
    private Button tutup;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        group = getIntent().getStringExtra(EXTRA_GROUP);
        pkg = getIntent().getStringExtra(EXTRA_PKG);
        if (group == null) group = "youtube";
        age = Prefs.childAge(this);
        total = Prefs.numQuestions(this);
        pass = Prefs.passMark(this);
        maxWrong = total - pass;
        bank = new Soalan(this, age);
        setContentView(build());
        show();
    }

    private int dp(float v) { return Ui.dp(this, v); }

    private View build() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(Ui.LATAR);
        LinearLayout root = Ui.screen(this);
        sv.addView(root);

        LinearLayout head = Ui.hbox(this);
        head.addView(Ui.text(this, Prefs.childName(this) + " · " + age + T.t(" tahun · ", " yrs · ") + Prefs.level(age), 15, Ui.TEKS, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(Ui.text(this, T.t("untuk ", "for ") + Apps.name(this, group), 13, Ui.KUNING, true));
        root.addView(head);

        LinearLayout counts = Ui.hbox(this);
        counts.setPadding(0, dp(16), 0, dp(8));
        kiraan = Ui.text(this, "", 14, 0xFFC9D2D0, false);
        markah = Ui.text(this, "", 14, 0xFFC9D2D0, false);
        counts.addView(kiraan, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        counts.addView(markah);
        root.addView(counts);

        bar = new FrameLayout(this);
        bar.setBackground(Ui.round(this, Ui.KAD2, 999));
        fill = new View(this);
        fill.setBackground(Ui.round(this, Ui.KUNING, 999));
        bar.addView(fill, new FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(8)));

        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        subjekRow = Ui.hbox(this);
        hs.addView(subjekRow);
        root.addView(hs, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 14, 0, 0));

        LinearLayout card = Ui.vbox(this);
        card.setBackground(Ui.round(this, Ui.KAD, 20));
        card.setPadding(dp(18), dp(20), dp(18), dp(20));
        card.setMinimumHeight(dp(130));
        tag = Ui.text(this, "", 13, Ui.KUNING, true);
        tag.setLetterSpacing(0.1f);
        card.addView(tag);
        soalan = Ui.text(this, "", 23, Ui.TEKS, true);
        soalan.setLineSpacing(0, 1.2f);
        soalan.setPadding(0, dp(8), 0, 0);
        card.addView(soalan);
        root.addView(card, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 14, 0, 0));

        pilihan = Ui.vbox(this);
        for (int i = 0; i < 4; i++) {
            final int k = i;
            Button bt = Ui.button(this, "", false);
            bt.setTextSize(17);
            bt.setGravity(android.view.Gravity.CENTER_VERTICAL | android.view.Gravity.START);
            bt.setMinHeight(dp(58));
            bt.setOnClickListener(v -> pick(k));
            btn[i] = bt;
            pilihan.addView(bt, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 10, 0, 0));
        }
        root.addView(pilihan, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 6, 0, 0));

        msg = Ui.text(this, "", 14, Ui.PUDAR, true);
        msg.setGravity(android.view.Gravity.CENTER);
        msg.setPadding(0, dp(16), 0, 0);
        root.addView(msg, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        tutup = Ui.button(this, T.t("Tutup", "Close"), false);
        tutup.setVisibility(View.GONE);
        tutup.setOnClickListener(v -> keluar());
        root.addView(tutup, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 16, 0, 0));
        return sv;
    }

    private void show() {
        cur = bank.get(n);
        busy = false;
        kiraan.setText(T.t("Soalan ", "Question ") + n + " / " + total);
        markah.setText(T.t("Betul ", "Correct ") + betul + T.t(" · Salah ", " · Wrong ") + salah + "/" + maxWrong);
        markah.setTextColor(salah >= maxWrong - 1 && maxWrong > 0 ? Ui.MERAH : 0xFFC9D2D0);
        bar.post(() -> {
            FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) fill.getLayoutParams();
            p.width = bar.getWidth() * (betul + salah) / Math.max(1, total);
            fill.setLayoutParams(p);
        });
        subjekRow.removeAllViews();
        String now = bank.subjekKe(n);
        for (String id : bank.subjek()) {
            boolean on = id.equals(now);
            TextView t = Ui.text(this, Soalan.nama(id), 12, on ? Ui.GELAP : Ui.PUDAR, true);
            t.setBackground(on ? Ui.round(this, Ui.KUNING, 999) : Ui.outline(this, 0, Ui.GARIS, 1, 999));
            t.setPadding(dp(11), dp(5), dp(11), dp(5));
            subjekRow.addView(t, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 6, 0));
        }
        tag.setText((Soalan.nama(now) + " · " + Prefs.level(age)).toUpperCase());
        soalan.setText(cur.teks);
        for (int i = 0; i < 4; i++) {
            btn[i].setText(i < cur.pilihan.length ? cur.pilihan[i] : "");
            btn[i].setVisibility(i < cur.pilihan.length ? View.VISIBLE : View.GONE);
            btn[i].setBackground(Ui.outline(this, Ui.KAD, Ui.KAD2, 2, 16));
            btn[i].setTextColor(Ui.TEKS);
        }
        msg.setText(T.t("Tekan jawapan yang betul", "Tap the correct answer"));
        msg.setTextColor(Ui.PUDAR);
    }

    private void pick(int k) {
        if (busy || selesai) return;
        busy = true;
        boolean right = k == cur.jawapan;
        btn[cur.jawapan].setBackground(Ui.round(this, Ui.HIJAU, 16));
        btn[cur.jawapan].setTextColor(Ui.GELAP);
        if (right) {
            betul++;
            msg.setText(T.t("Betul!", "Correct!"));
            msg.setTextColor(Ui.HIJAU);
        } else {
            salah++;
            btn[k].setBackground(Ui.outline(this, Ui.KAD, 0xFFE86A5C, 2, 16));
            msg.setText(T.t("Salah. Jawapan betul ditanda hijau.", "Wrong. The correct answer is marked green."));
            msg.setTextColor(Ui.MERAH);
        }
        h.postDelayed(() -> {
            if (salah > maxWrong) { gagal(); return; }
            if (n >= total) {
                if (betul >= pass) lulus(); else gagal();
                return;
            }
            n++;
            show();
        }, right ? 650 : 1300);
    }

    private void lulus() {
        selesai = true;
        int min = Prefs.rewardMinutes(this);
        Prefs.putLng(this, "until_" + group, System.currentTimeMillis() + min * 60_000L);
        tag.setText(T.t("LULUS", "PASSED"));
        tag.setTextColor(Ui.HIJAU);
        soalan.setText(T.t("Tahniah, ", "Well done, ") + Prefs.childName(this) + "! " + betul + " / " + total);
        msg.setText(Apps.name(this, group) + T.t(" dibuka selama " + min + " minit. Masa ini untuk " + Apps.name(this, group) + " sahaja.",
                " is open for " + min + " minutes. This time is for " + Apps.name(this, group) + " only."));
        msg.setTextColor(Ui.HIJAU);
        pilihan.setVisibility(View.GONE);
        h.postDelayed(() -> {
            Apps.launch(this, pkg != null ? pkg : Apps.installed(this, group));
            finish();
        }, 2200);
    }

    private void gagal() {
        selesai = true;
        Prefs.putLng(this, "failUntil", System.currentTimeMillis() + GAGAL_TUNGGU_MS);
        tag.setText(T.t("BELUM LULUS", "NOT PASSED"));
        tag.setTextColor(Ui.MERAH);
        soalan.setText(T.t("Belum lulus kali ini (", "Not passed this time (") + betul + T.t(" betul)", " correct)"));
        msg.setText(T.t("Jangan putus asa! Cuba lagi selepas 15 minit.", "Don't give up! Try again in 15 minutes."));
        msg.setTextColor(Ui.MERAH);
        pilihan.setVisibility(View.GONE);
        tutup.setVisibility(View.VISIBLE);
    }

    private void keluar() {
        Apps.home(this);
        finish();
    }

    @Override
    public void onBackPressed() {
        keluar();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        h.removeCallbacksAndMessages(null);
    }

    @Override
    protected void onStart() {
        super.onStart();
        KunciService.skrinKami++;
    }

    @Override
    protected void onStop() {
        super.onStop();
        KunciService.skrinKami = Math.max(0, KunciService.skrinKami - 1);
        KunciService.recheckLater();
    }
}
