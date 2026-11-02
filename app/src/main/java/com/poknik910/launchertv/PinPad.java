package com.poknik910.launchertv;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Papan nombor PIN untuk remote TV: titik PIN, pembayang dan butang 0–9, Padam, OK. */
final class PinPad extends LinearLayout {
    interface Listener {
        void onOk(String pin);
    }

    private final LinearLayout dots;
    private final TextView hint;
    private final StringBuilder pin = new StringBuilder();
    private Listener listener;
    private Button first;
    private int max = 6;

    PinPad(Context c) {
        super(c);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout left = Ui.vbox(c);
        dots = Ui.hbox(c);
        left.addView(dots);
        hint = Ui.text(c, "", 13, Ui.PUDAR, false);
        hint.setPadding(0, Ui.dp(c, 12), 0, 0);
        left.addView(hint);
        addView(left, new LayoutParams(Ui.dp(c, 230), LayoutParams.WRAP_CONTENT));

        GridLayout grid = new GridLayout(c);
        grid.setColumnCount(3);
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "Padam", "0", "OK"};
        for (String k : keys) {
            Button b = Ui.button(c, k.equals("Padam") ? T.t("Padam", "Delete") : k, k.equals("OK"));
            b.setTextSize(k.length() > 1 ? 14 : 20);
            b.setPadding(0, 0, 0, 0);
            GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.width = Ui.dp(c, 70);
            p.height = Ui.dp(c, 46);
            p.setMargins(Ui.dp(c, 4), Ui.dp(c, 4), Ui.dp(c, 4), Ui.dp(c, 4));
            b.setLayoutParams(p);
            b.setOnClickListener(v -> press(k));
            grid.addView(b);
            if (first == null) first = b;
        }
        addView(grid);
        render();
    }

    void setListener(Listener l) { listener = l; }

    /** Bilangan digit maksimum (asal 6). */
    void setMax(int m) {
        max = m;
        render();
    }

    void setHint(String s, boolean error) {
        hint.setText(s);
        hint.setTextColor(error ? Ui.MERAH : Ui.PUDAR);
    }

    void clear() {
        pin.setLength(0);
        render();
    }

    void focusFirst() {
        if (first != null) first.requestFocus();
    }

    private void press(String k) {
        if (k.equals("Padam")) {
            if (pin.length() > 0) pin.setLength(pin.length() - 1);
        } else if (k.equals("OK")) {
            if (pin.length() >= 4 && listener != null) listener.onOk(pin.toString());
            else setHint(T.t("Masukkan sekurang-kurangnya 4 nombor", "Enter at least 4 digits"), true);
            return;
        } else if (pin.length() < max) {
            pin.append(k);
        }
        render();
    }

    private void render() {
        Context c = getContext();
        dots.removeAllViews();
        for (int i = 0; i < Math.max(6, Math.min(max, Math.max(pin.length() + 1, 6))); i++) {
            View d = new View(c);
            if (i < pin.length()) d.setBackground(Ui.round(c, Ui.KUNING, 999));
            else d.setBackground(Ui.outline(c, 0, i < 4 ? 0xFF6A8286 : 0xFF3E5458, 2, 999));
            int size = max > 6 ? 13 : 18;
            LayoutParams p = new LayoutParams(Ui.dp(c, size), Ui.dp(c, size));
            p.setMargins(0, 0, Ui.dp(c, max > 6 ? 5 : 10), 0);
            dots.addView(d, p);
        }
    }

    /** Pemegang kunci fizikal: nombor pada remote juga berfungsi. */
    boolean onDigit(int digit) {
        if (pin.length() < max) {
            pin.append(digit);
            render();
        }
        return true;
    }
}
