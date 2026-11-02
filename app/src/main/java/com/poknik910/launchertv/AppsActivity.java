package com.poknik910.launchertv;

import android.app.Activity;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** Semua aplikasi yang dipasang. YouTube/Netflix masih melalui kunci kuiz. */
public class AppsActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        LinearLayout root = Ui.screen(this);
        root.addView(Ui.text(this, T.t("Semua aplikasi", "All apps"), 26, Ui.TEKS, true));
        ScrollView sv = new ScrollView(this);
        GridLayout g = new GridLayout(this);
        g.setColumnCount(6);
        g.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 14));
        sv.addView(g);
        root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        List<Apps.Entry> all = Apps.all(this);
        View first = null;
        for (Apps.Entry e : all) {
            LinearLayout t = Ui.vbox(this);
            t.setGravity(Gravity.CENTER);
            t.setFocusable(true);
            t.setClickable(true);
            t.setBackground(Ui.focusable(this, Ui.KAD, Ui.KAD2, 14));
            t.setPadding(Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 8));
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(e.icon);
            t.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));
            TextView n = Ui.text(this, e.label, 12, Ui.TEKS, true);
            n.setGravity(Gravity.CENTER);
            n.setSingleLine(true);
            n.setEllipsize(TextUtils.TruncateAt.END);
            n.setPadding(0, Ui.dp(this, 6), 0, 0);
            t.addView(n);
            if (Prefs.isLocked(this, e.pkg)) t.addView(Ui.text(this, T.t("Kunci kuiz", "Quiz lock"), 9, Ui.KUNING, true));
            t.setOnClickListener(v -> Apps.open(this, e));
            GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.width = Ui.dp(this, 128);
            p.height = Ui.dp(this, 104);
            p.setMargins(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
            g.addView(t, p);
            if (first == null) first = t;
        }
        if (first != null) first.requestFocus();
    }
}
