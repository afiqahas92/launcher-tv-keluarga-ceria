package com.poknik910.launchertv;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** "Siapa yang menonton?" — dipaparkan bila YouTube/Netflix dibuka dan dikunci. */
public class ProfileActivity extends Activity {
    static final String EXTRA_PKG = "pkg";
    private static final int[] WARNA = {0xFF7BD389, 0xFF6CCFE0, 0xFFB9A3FF, 0xFFFF8A6B, 0xFFFFC93C, 0xFF8FB3FF};

    private String pkg;
    private LinearLayout row;
    private TextView msg;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        pkg = getIntent().getStringExtra(EXTRA_PKG);
        LinearLayout root = Ui.screen(this);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(Ui.dp(this, 48), Ui.dp(this, 48), Ui.dp(this, 48), Ui.dp(this, 24));
        String group = Prefs.lockGroup(this, pkg);
        TextView top = Ui.text(this, T.t("MEMBUKA ", "OPENING ") + (group == null ? "APLIKASI" : group.toUpperCase()), 13, Ui.PUDAR, true);
        top.setLetterSpacing(0.15f);
        root.addView(top);
        root.addView(Ui.text(this, T.t("Siapa yang menonton?", "Who's watching?"), 34, Ui.TEKS, true));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setPadding(0, Ui.dp(this, 32), 0, Ui.dp(this, 16));
        hs.setClipToPadding(false);
        row = Ui.hbox(this);
        row.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        hs.addView(row);
        root.addView(hs);
        msg = Ui.text(this, "", 15, Ui.KUNING, false);
        msg.setGravity(Gravity.CENTER);
        root.addView(msg);
        setContentView(root);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        pkg = intent.getStringExtra(EXTRA_PKG);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pkg != null && Prefs.watchAllowed(this, pkg)) {
            // Sudah lulus kuiz atau Admin membenarkan.
            Apps.launch(this, pkg);
            finish();
            return;
        }
        build();
    }

    private void build() {
        row.removeAllViews();
        List<Prefs.Child> kids = Prefs.children(this);
        View first = null;
        int i = 0;
        for (Prefs.Child k : kids) {
            int warna = WARNA[i++ % WARNA.length];
            View t = tile(k.name.substring(0, 1).toUpperCase(), k.name, k.age + T.t(" tahun · ", " years old · ") + Prefs.level(k.age), warna, v -> pickChild(k));
            if (first == null) first = t;
            row.addView(t);
        }
        row.addView(tile("+", T.t("Tambah", "Add"), T.t("Anak baru", "New child"), Ui.KAD2, v -> startActivity(new Intent(this, PinActivity.class)
                .putExtra(PinActivity.EXTRA_THEN, PinActivity.THEN_ADD_CHILD))));
        View admin = tile("I", T.t("Ibu / Ayah", "Parent"), T.t("Admin · tanpa kuiz", "Admin · no quiz"), Ui.KUNING, v -> {
            startActivity(new Intent(this, PinActivity.class)
                    .putExtra(PinActivity.EXTRA_THEN, PinActivity.THEN_WATCH)
                    .putExtra(PinActivity.EXTRA_PKG, pkg));
            finish();
        });
        row.addView(admin);
        (first != null ? first : admin).requestFocus();
        msg.setText(kids.isEmpty() ? T.t("Belum ada profil anak. Tekan \"Tambah\" untuk menambah anak (perlu PIN admin).", "No child profiles yet. Press \"Add\" to add a child (admin PIN required).") : "");
    }

    private void pickChild(Prefs.Child k) {
        long now = System.currentTimeMillis();
        if (k.failUntil > now) {
            long min = (k.failUntil - now) / 60000L + 1;
            msg.setText(k.name + T.t(" boleh cuba kuiz lagi dalam ", " can try the quiz again in ") + min + T.t(" minit.", " minutes."));
            return;
        }
        if (Prefs.bool(this, "pinAnak", true)) {
            startActivity(new Intent(this, PinActivity.class)
                    .putExtra(PinActivity.EXTRA_THEN, PinActivity.THEN_QUIZ)
                    .putExtra(PinActivity.EXTRA_CHILD, k.id)
                    .putExtra(PinActivity.EXTRA_PKG, pkg));
        } else {
            startActivity(new Intent(this, QuizActivity.class)
                    .putExtra(QuizActivity.EXTRA_CHILD, k.id)
                    .putExtra(QuizActivity.EXTRA_PKG, pkg));
        }
        finish();
    }

    private View tile(String initial, String name, String sub, int color, View.OnClickListener l) {
        LinearLayout t = Ui.vbox(this);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.setFocusable(true);
        t.setClickable(true);
        t.setOnClickListener(l);
        t.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        t.setBackground(Ui.focusable(this, 0, Ui.KAD, 20));
        TextView av = Ui.text(this, initial, 44, color == Ui.KAD2 ? Ui.TEKS : Ui.GELAP, true);
        av.setGravity(Gravity.CENTER);
        av.setBackground(Ui.round(this, color, 26));
        t.addView(av, new LinearLayout.LayoutParams(Ui.dp(this, 110), Ui.dp(this, 110)));
        TextView n = Ui.text(this, name, 18, Ui.TEKS, true);
        n.setPadding(0, Ui.dp(this, 10), 0, 0);
        t.addView(n);
        t.addView(Ui.text(this, sub, 12, Ui.PUDAR, false));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Ui.dp(this, 150), ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        t.setLayoutParams(p);
        return t;
    }

    @Override
    public void onBackPressed() {
        startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        finish();
    }
}
