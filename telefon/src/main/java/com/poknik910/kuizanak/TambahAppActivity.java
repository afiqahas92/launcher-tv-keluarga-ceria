package com.poknik910.kuizanak;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Ibu bapa memilih aplikasi lain di telefon untuk dikunci dengan kuiz. Dibuka dari Tetapan ibu bapa (selepas PIN). */
public class TambahAppActivity extends Activity {
    private static final class App {
        String pkg, label;
        Drawable icon;
    }

    private final List<App> apps = new ArrayList<>();
    private LinearLayout list;

    private int dp(float v) { return Ui.dp(this, v); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        LinearLayout root = Ui.screen(this);

        TextView tag = Ui.text(this, T.t("TETAPAN IBU BAPA", "PARENT SETTINGS"), 13, Ui.KUNING, true);
        tag.setLetterSpacing(0.12f);
        root.addView(tag);
        root.addView(Ui.text(this, T.t("Tambah aplikasi", "Add an app"), 26, Ui.TEKS, true));
        TextView sub = Ui.text(this, T.t("Pilih aplikasi yang perlu kuiz sebelum dibuka.", "Choose an app that needs the quiz before opening."), 14, 0xFFC9D2D0, false);
        sub.setPadding(0, dp(6), 0, dp(12));
        root.addView(sub);

        EditText cari = new EditText(this);
        cari.setHint(T.t("Cari aplikasi…", "Search apps…"));
        cari.setSingleLine(true);
        cari.setTextColor(Ui.TEKS);
        cari.setHintTextColor(0xFF5E7377);
        cari.setBackground(Ui.outline(this, Ui.KAD, Ui.KAD2, 2, 14));
        cari.setPadding(dp(16), dp(12), dp(16), dp(12));
        root.addView(cari, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView sv = new ScrollView(this);
        list = Ui.vbox(this);
        sv.addView(list);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        lp.topMargin = dp(10);
        root.addView(sv, lp);
        setContentView(root);

        muat();
        tunjuk("");
        cari.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b2, int c) { }
            public void onTextChanged(CharSequence s, int a, int b2, int c) { }
            public void afterTextChanged(Editable e) { tunjuk(e.toString()); }
        });
    }

    private void muat() {
        PackageManager pm = getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        Set<String> seen = new HashSet<>();
        for (ResolveInfo ri : pm.queryIntentActivities(i, 0)) {
            String p = ri.activityInfo.packageName;
            if (p.equals(getPackageName()) || Apps.isProtected(p) || Apps.alreadyLocked(this, p) || !seen.add(p)) continue;
            App a = new App();
            a.pkg = p;
            a.label = String.valueOf(ri.loadLabel(pm));
            try { a.icon = ri.loadIcon(pm); } catch (Exception ignored) { }
            apps.add(a);
        }
        Collections.sort(apps, (x, y) -> x.label.compareToIgnoreCase(y.label));
    }

    private void tunjuk(String q) {
        list.removeAllViews();
        String f = q.trim().toLowerCase(Locale.ROOT);
        int n = 0;
        for (App a : apps) {
            if (!f.isEmpty() && !a.label.toLowerCase(Locale.ROOT).contains(f)) continue;
            n++;
            LinearLayout r = Ui.hbox(this);
            r.setBackground(Ui.focusable(this, Ui.KAD, Ui.KAD2, 14));
            r.setPadding(dp(14), dp(10), dp(14), dp(10));
            r.setClickable(true);
            ImageView iv = new ImageView(this);
            if (a.icon != null) iv.setImageDrawable(a.icon);
            r.addView(iv, new LinearLayout.LayoutParams(dp(40), dp(40)));
            TextView t = Ui.text(this, a.label, 16, Ui.TEKS, true);
            t.setPadding(dp(14), 0, 0, 0);
            r.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            r.addView(Ui.text(this, T.t("+ Kunci", "+ Lock"), 14, Ui.KUNING, true));
            r.setOnClickListener(v -> {
                Apps.addCustom(this, a.pkg);
                KunciService.recheck();
                Toast.makeText(this, a.label + T.t(" kini perlu kuiz", " now needs the quiz"), Toast.LENGTH_SHORT).show();
                finish();
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            p.bottomMargin = dp(8);
            list.addView(r, p);
        }
        if (n == 0) {
            TextView e = Ui.text(this, T.t("Tiada aplikasi dijumpai", "No apps found"), 14, Ui.PUDAR, false);
            e.setGravity(Gravity.CENTER);
            e.setPadding(0, dp(24), 0, 0);
            list.addView(e, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }
}
