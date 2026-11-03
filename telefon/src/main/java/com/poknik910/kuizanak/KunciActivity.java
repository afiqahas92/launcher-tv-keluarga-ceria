package com.poknik910.kuizanak;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Skrin "TikTok dikunci — jawab kuiz dulu". */
public class KunciActivity extends Activity {
    static final String EXTRA_GROUP = "group";
    static final String EXTRA_PKG = "pkg";

    private String group, pkg;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        read(getIntent());
        build();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        read(intent);
        build();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Jika ibu bapa buka kunci atau jeda kuiz semasa skrin ini dibuka, terus ke aplikasi.
        if (group != null && (Prefs.unlockedUntil(this, group) > System.currentTimeMillis() || Prefs.paused(this)
                || !Prefs.lockOn(this, group))) {
            Apps.launch(this, pkg);
            finish();
        }
    }

    private void read(Intent i) {
        group = i.getStringExtra(EXTRA_GROUP);
        pkg = i.getStringExtra(EXTRA_PKG);
        if (group == null) group = "youtube";
        if (pkg == null) pkg = Apps.installed(this, group);
    }

    private int dp(float v) { return Ui.dp(this, v); }

    private void build() {
        String name = Apps.name(this, group);
        LinearLayout root = Ui.screen(this);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(24), dp(56), dp(24), dp(28));

        TextView lock = Ui.text(this, "🔒", 44, Ui.KUNING, false);
        lock.setGravity(Gravity.CENTER);
        lock.setBackground(Ui.outline(this, Ui.GELAP, Ui.KAD2, 2, 28));
        LinearLayout.LayoutParams lockLp = new LinearLayout.LayoutParams(dp(96), dp(96));
        lockLp.topMargin = dp(16);
        root.addView(lock, lockLp);

        TextView tag = Ui.text(this, (name + T.t(" dikunci", " is locked")).toUpperCase(), 13, Ui.KUNING, true);
        tag.setLetterSpacing(0.15f);
        tag.setPadding(0, dp(22), 0, dp(8));
        root.addView(tag);

        String child = Prefs.childName(this);
        TextView title = Ui.text(this, T.t("Jawab kuiz dulu, ", "Take the quiz first, ") + child + "!", 27, Ui.TEKS, true);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        int total = Prefs.numQuestions(this), pass = Prefs.passMark(this), min = Prefs.rewardMinutes(this);
        TextView sub = Ui.text(this, T.t("Dapatkan " + pass + " betul daripada " + total + " soalan untuk buka " + name + " selama " + min + " minit.",
                "Get " + pass + " correct out of " + total + " questions to open " + name + " for " + min + " minutes."), 16, 0xFFC9D2D0, false);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(10), 0, 0);
        sub.setLineSpacing(0, 1.2f);
        root.addView(sub);

        // Senarai aplikasi yang dikunci
        LinearLayout card = Ui.vbox(this);
        card.setBackground(Ui.round(this, Ui.KAD, 18));
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        TextView ct = Ui.text(this, T.t("APLIKASI YANG DIKUNCI", "LOCKED APPS"), 12, Ui.PUDAR, true);
        ct.setLetterSpacing(0.12f);
        card.addView(ct);
        GridLayout g = new GridLayout(this);
        g.setColumnCount(3);
        java.util.List<String> semua = Apps.all(this);
        for (int i = 0; i < semua.size(); i++) {
            String gi = semua.get(i);
            boolean on = Prefs.lockOn(this, gi);
            LinearLayout cell = Ui.vbox(this);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView ic = Ui.text(this, Apps.letter(this, gi), 21, 0xFFFFFFFF, true);
            ic.setGravity(Gravity.CENTER);
            ic.setBackground(Ui.round(this, on ? Apps.color(gi) : Ui.KAD2, 14));
            cell.addView(ic, new LinearLayout.LayoutParams(dp(50), dp(50)));
            TextView nm = Ui.text(this, Apps.name(this, gi), 11, on ? 0xFFC9D2D0 : Ui.PUDAR, false);
            nm.setPadding(0, dp(6), 0, 0);
            cell.addView(nm);
            GridLayout.LayoutParams p = new GridLayout.LayoutParams(GridLayout.spec(i / 3), GridLayout.spec(i % 3, 1f));
            p.width = 0;
            p.topMargin = dp(10);
            g.addView(cell, p);
        }
        card.addView(g);
        root.addView(card, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 26, 0, 0));

        root.addView(new android.view.View(this), new LinearLayout.LayoutParams(1, 0, 1f));

        long wait = Prefs.lng(this, "failUntil", 0) - System.currentTimeMillis();
        Button mula = Ui.button(this, T.t("Mula kuiz", "Start quiz"), true);
        mula.setTextSize(18);
        if (wait > 0) {
            mula.setEnabled(false);
            mula.setText(T.t("Cuba lagi dalam ", "Try again in ") + Apps.minit(wait));
            mula.setAlpha(0.6f);
        }
        mula.setOnClickListener(v -> {
            startActivity(new Intent(this, KuizActivity.class)
                    .putExtra(KuizActivity.EXTRA_GROUP, group).putExtra(KuizActivity.EXTRA_PKG, pkg));
            finish();
        });
        LinearLayout.LayoutParams mulaLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58));
        mulaLp.bottomMargin = dp(10);
        root.addView(mula, mulaLp);

        Button tutup = Ui.button(this, T.t("Tutup", "Close"), false);
        tutup.setOnClickListener(v -> close());
        root.addView(tutup, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));

        TextView ibu = Ui.text(this, T.t("Ibu bapa? Masukkan PIN", "Parent? Enter PIN"), 14, Ui.PUDAR, true);
        ibu.setGravity(Gravity.CENTER);
        ibu.setPadding(0, dp(16), 0, dp(4));
        ibu.setOnClickListener(v -> startActivity(new Intent(this, PinActivity.class)
                .putExtra(PinActivity.EXTRA_MODE, PinActivity.MODE_ADMIN)));
        root.addView(ibu, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(Ui.LATAR);
        sv.addView(root);
        setContentView(sv);
    }

    private void close() {
        Apps.home(this);
        finish();
    }

    @Override
    public void onBackPressed() {
        close();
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
