package com.poknik910.kuizanak;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Warna dan pembantu kecil untuk membina skrin telefon tanpa fail layout XML. */
final class Ui {
    static final int LATAR = 0xFF0F1B1E;
    static final int KAD = 0xFF172629;
    static final int KAD2 = 0xFF23383C;
    static final int GARIS = 0xFF2E4448;
    static final int TEKS = 0xFFF4F1EA;
    static final int PUDAR = 0xFFA9B6B3;
    static final int KUNING = 0xFFF2B450;
    static final int HIJAU = 0xFF5FCB8A;
    static final int MERAH = 0xFFF2A097;
    static final int GELAP = 0xFF12191B;

    static String hakMilik() {
        return T.t("Hak milik poknik910@gmail.com", "Owned by poknik910@gmail.com");
    }

    static String hubungi() {
        return T.t("Ada cadangan penambahbaikan? Email poknik910@gmail.com atau WhatsApp +60199409950",
                "Suggestions for improvement? Email poknik910@gmail.com or WhatsApp +60199409950");
    }

    private Ui() {}

    static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        t.setIncludeFontPadding(true);
        return t;
    }

    static GradientDrawable round(Context c, int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    static GradientDrawable outline(Context c, int fill, int stroke, float strokeDp, float radiusDp) {
        GradientDrawable g = round(c, fill, radiusDp);
        g.setStroke(dp(c, strokeDp), stroke);
        return g;
    }

    /** Latar yang bertukar bila butang difokus dengan remote. */
    static Drawable focusable(Context c, int normal, int focused, float radiusDp) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused}, outline(c, focused, TEKS, 3, radiusDp));
        s.addState(new int[]{android.R.attr.state_pressed}, outline(c, focused, TEKS, 3, radiusDp));
        s.addState(new int[]{}, round(c, normal, radiusDp));
        return s;
    }

    static Button button(Context c, String label, boolean primary) {
        Button b = new Button(c);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        b.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        b.setTextColor(primary ? GELAP : TEKS);
        b.setBackground(focusable(c, primary ? KUNING : KAD2, primary ? 0xFFFFCB73 : 0xFF33504F, 999));
        b.setPadding(dp(c, 24), dp(c, 12), dp(c, 24), dp(c, 12));
        b.setFocusable(true);
        b.setStateListAnimator(null);
        return b;
    }

    static LinearLayout vbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout hbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    static LinearLayout.LayoutParams lpm(Context c, int w, int h, float l, float t, float r, float b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        return p;
    }

    static View space(Context c, float wDp, float hDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, wDp), dp(c, hDp)));
        return v;
    }

    static View grow(Context c) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        return v;
    }

    /** Skrin penuh dengan padding standard untuk aktiviti tetapan. */
    static LinearLayout screen(Activity a) {
        LinearLayout root = vbox(a);
        root.setBackgroundColor(LATAR);
        root.setPadding(dp(a, 20), dp(a, 40), dp(a, 20), dp(a, 20));
        return root;
    }

    static int alpha(int color, float a) {
        return Color.argb(Math.round(a * 255), Color.red(color), Color.green(color), Color.blue(color));
    }

    static ColorStateList tint(int color) {
        return ColorStateList.valueOf(color);
    }

    static ViewGroup.LayoutParams match() {
        return new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }
}
