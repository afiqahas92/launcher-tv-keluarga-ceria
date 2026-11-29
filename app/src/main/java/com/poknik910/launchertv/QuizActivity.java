package com.poknik910.launchertv;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Kuiz sebelum menonton: N soalan, perlu P betul. Soalan ikut umur, subjek bergilir. */
public class QuizActivity extends Activity {
    static final String EXTRA_CHILD = "child";
    static final String EXTRA_PKG = "pkg";
    private static final long GAGAL_TUNGGU_MS = 15 * 60_000L;

    private final Handler h = new Handler(Looper.getMainLooper());
    private Prefs.Child child;
    private String pkg;
    private Soalan bank;
    private Soalan.Q cur;
    private int total, pass, maxWrong;
    private int n = 1, betul, salah;
    private boolean busy, selesai;

    private TextView chipNo, chipBetul, chipSalah, tag, soalan, msg;
    private View fill;
    private FrameLayout bar;
    private LinearLayout subjekRow;
    private GridLayout grid;
    private final Button[] btn = new Button[4];
    private Button home;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        child = Prefs.child(this, getIntent().getStringExtra(EXTRA_CHILD));
        pkg = getIntent().getStringExtra(EXTRA_PKG);
        if (child == null) { finish(); return; }
        total = Prefs.numQuestions(this);
        pass = Prefs.passMark(this);
        maxWrong = total - pass;
        bank = new Soalan(this, child.age);
        setContentView(build());
        show();
    }

    private int dp(float v) { return Ui.dp(this, v); }

    private View build() {
        LinearLayout root = Ui.screen(this);
        root.setPadding(dp(64), dp(26), dp(64), dp(20));

        LinearLayout head = Ui.hbox(this);
        String group = Prefs.lockGroup(this, pkg);
        head.addView(Ui.text(this, T.t("Dapatkan ", "Get ") + pass + T.t(" betul daripada ", " correct out of ") + total + T.t(" untuk buka ", " to open ") + (group == null ? "aplikasi" : group), 17, Ui.TEKS, true));
        head.addView(Ui.grow(this));
        head.addView(pill(child.name + " · " + child.age + T.t(" tahun · ", " years old · ") + Prefs.level(child.age), Ui.KAD, Ui.TEKS));
        root.addView(head);

        bar = new FrameLayout(this);
        bar.setBackground(Ui.round(this, Ui.KAD2, 999));
        fill = new View(this);
        fill.setBackground(Ui.round(this, Ui.HIJAU, 999));
        bar.addView(fill, new FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(bar, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, dp(8), 0, 14, 0, 8));

        LinearLayout chips = Ui.hbox(this);
        chipNo = pill("", Ui.KAD, Ui.TEKS);
        chipBetul = pill("", 0xFF173A2A, 0xFF8FE3B0);
        chipSalah = pill("", Ui.KAD, Ui.TEKS);
        chips.addView(chipNo);
        chips.addView(chipBetul, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0, 0, 0));
        chips.addView(chipSalah, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0, 0, 0));
        chips.addView(pill(T.t("Lulus: ", "Pass: ") + pass + T.t(" betul", " correct"), Ui.KAD, Ui.PUDAR), Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0, 0, 0));
        root.addView(chips);

        subjekRow = Ui.hbox(this);
        subjekRow.setPadding(0, dp(10), 0, 0);
        root.addView(subjekRow);

        tag = Ui.text(this, "", 13, Ui.KUNING, true);
        tag.setPadding(0, dp(12), 0, dp(2));
        root.addView(tag);
        soalan = Ui.text(this, "", 30, Ui.TEKS, true);
        soalan.setLineSpacing(0, 1.15f);
        soalan.setMinHeight(dp(84));
        root.addView(soalan);

        grid = new GridLayout(this);
        grid.setColumnCount(2);
        for (int i = 0; i < 4; i++) {
            final int k = i;
            Button bt = Ui.button(this, "", false);
            bt.setTextSize(20);
            bt.setBackground(Ui.focusable(this, Ui.KAD, Ui.KAD2, 16));
            GridLayout.LayoutParams p = new GridLayout.LayoutParams(GridLayout.spec(i / 2, 1f), GridLayout.spec(i % 2, 1f));
            p.width = 0;
            p.height = dp(58);
            p.setMargins(dp(5), dp(5), dp(5), dp(5));
            bt.setLayoutParams(p);
            bt.setOnClickListener(v -> pick(k));
            btn[i] = bt;
            grid.addView(bt);
        }
        root.addView(grid, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, -5, 6, -5, 0));

        msg = Ui.text(this, T.t("Pilih jawapan dengan remote, tekan OK", "Choose an answer with the remote, press OK"), 15, Ui.PUDAR, true);
        msg.setPadding(0, dp(10), 0, 0);
        root.addView(msg);

        home = Ui.button(this, T.t("Kembali ke home", "Back to home"), false);
        home.setVisibility(View.GONE);
        home.setOnClickListener(v -> goHome());
        root.addView(home, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 12, 0, 0));
        return root;
    }

    private TextView pill(String s, int bg, int fg) {
        TextView t = Ui.text(this, s, 12, fg, true);
        t.setBackground(Ui.round(this, bg, 999));
        t.setPadding(dp(12), dp(5), dp(12), dp(5));
        return t;
    }

    private void show() {
        cur = bank.get(n);
        busy = false;
        chipNo.setText(T.t("Soalan ", "Question ") + n + " / " + total);
        chipBetul.setText(T.t("Betul ", "Correct ") + betul);
        chipSalah.setText(T.t("Salah ", "Wrong ") + salah + " / " + maxWrong + T.t(" dibenarkan", " allowed"));
        chipSalah.setBackground(Ui.round(this, salah >= maxWrong - 1 && maxWrong > 0 ? 0xFF4A2420 : Ui.KAD, 999));
        bar.post(() -> {
            FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) fill.getLayoutParams();
            p.width = bar.getWidth() * (betul + salah) / Math.max(1, total);
            fill.setLayoutParams(p);
        });
        subjekRow.removeAllViews();
        String now = bank.subjekKe(n);
        TextView lbl = Ui.text(this, T.t("Subjek bergilir:", "Rotating subjects:"), 11, Ui.PUDAR, false);
        lbl.setPadding(0, 0, dp(6), 0);
        subjekRow.addView(lbl);
        for (String id : bank.subjek()) {
            boolean on = id.equals(now);
            TextView t = Ui.text(this, Soalan.nama(id), 11, on ? Ui.GELAP : Ui.PUDAR, true);
            t.setBackground(on ? Ui.round(this, Ui.KUNING, 999) : Ui.outline(this, 0, Ui.GARIS, 1, 999));
            t.setPadding(dp(10), dp(4), dp(10), dp(4));
            subjekRow.addView(t, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 6, 0));
        }
        tag.setText(Soalan.nama(now) + " · " + Prefs.level(child.age));
        soalan.setText(cur.teks);
        for (int i = 0; i < 4; i++) {
            btn[i].setText(i < cur.pilihan.length ? cur.pilihan[i] : "");
            btn[i].setVisibility(i < cur.pilihan.length ? View.VISIBLE : View.INVISIBLE);
            btn[i].setBackground(Ui.focusable(this, Ui.KAD, Ui.KAD2, 16));
            btn[i].setTextColor(Ui.TEKS);
        }
        msg.setText(T.t("Pilih jawapan dengan remote, tekan OK", "Choose an answer with the remote, press OK"));
        msg.setTextColor(Ui.PUDAR);
        btn[0].requestFocus();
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
            btn[k].setBackground(Ui.outline(this, Ui.KAD, 0xFFE86A5C, 3, 16));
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
        // App tambahan dibuka berasingan; YouTube/Netflix kekal seperti biasa.
        Prefs.putLng(this, KunciAppLain.ada(this, pkg) ? KunciAppLain.kunciMasa(pkg) : "unlockUntil", System.currentTimeMillis() + min * 60_000L);
        Prefs.putStr(this, "lastPassName", child.name);
        Prefs.putLng(this, "lastPassAt", System.currentTimeMillis());
        soalan.setText(T.t("Tahniah, ", "Congratulations, ") + child.name + T.t("! Lulus ", "! Passed ") + betul + "/" + total);
        msg.setText(T.t("Boleh menonton selama ", "You can watch for ") + min + T.t(" minit.", " minutes."));
        msg.setTextColor(Ui.HIJAU);
        grid.setVisibility(View.GONE);
        h.postDelayed(() -> {
            if (pkg != null) Apps.launch(this, pkg);
            finish();
        }, 2500);
    }

    private void gagal() {
        selesai = true;
        child.failUntil = System.currentTimeMillis() + GAGAL_TUNGGU_MS;
        Prefs.updateChild(this, child);
        soalan.setText(T.t("Belum lulus kali ini (", "Not passed this time (") + betul + T.t(" betul)", " correct)"));
        msg.setText(T.t("Jangan putus asa! Cuba lagi selepas 15 minit.", "Don't give up! Try again in 15 minutes."));
        msg.setTextColor(Ui.MERAH);
        grid.setVisibility(View.GONE);
        home.setVisibility(View.VISIBLE);
        home.requestFocus();
    }

    private void goHome() {
        startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        finish();
    }

    @Override
    public void onBackPressed() {
        goHome();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        h.removeCallbacksAndMessages(null);
    }
}
