package com.poknik910.launchertv;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Tambah profil anak: nama dan umur (5–17 tahun). */
public class AddChildActivity extends Activity {
    private int age = 0;
    private final Button[] ages = new Button[13];
    private TextView hint;
    private EditText name;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        LinearLayout root = Ui.screen(this);
        root.setPadding(Ui.dp(this, 64), Ui.dp(this, 40), Ui.dp(this, 64), Ui.dp(this, 24));
        root.addView(Ui.text(this, T.t("Tambah profil anak", "Add child profile"), 28, Ui.TEKS, true));

        root.addView(label(T.t("Nama panggilan", "Nickname")));
        name = new EditText(this);
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        name.setTextColor(Ui.TEKS);
        name.setHintTextColor(Ui.PUDAR);
        name.setHint(T.t("Contoh: Adik, Angah, Along", "Example: Adam, Sara, Ali"));
        name.setTextSize(20);
        name.setBackground(Ui.focusable(this, Ui.KAD, Ui.KAD2, 12));
        name.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
        name.setSingleLine(true);
        root.addView(name, new LinearLayout.LayoutParams(Ui.dp(this, 420), ViewGroup.LayoutParams.WRAP_CONTENT));

        root.addView(label(T.t("Umur (soalan kuiz ikut umur ini)", "Age (quiz questions follow this age)")));
        GridLayout g = new GridLayout(this);
        g.setColumnCount(13);
        for (int i = 0; i < 13; i++) {
            final int a = i + 5;
            Button bt = Ui.button(this, String.valueOf(a), false);
            bt.setPadding(0, 0, 0, 0);
            GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.width = Ui.dp(this, 50);
            p.height = Ui.dp(this, 46);
            p.setMargins(Ui.dp(this, 3), Ui.dp(this, 3), Ui.dp(this, 3), Ui.dp(this, 3));
            bt.setLayoutParams(p);
            bt.setOnClickListener(v -> setAge(a));
            ages[i] = bt;
            g.addView(bt);
        }
        root.addView(g);
        hint = Ui.text(this, T.t("Pilih umur anak", "Choose the child's age"), 14, Ui.PUDAR, false);
        hint.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 20));
        root.addView(hint);

        LinearLayout btns = Ui.hbox(this);
        Button save = Ui.button(this, T.t("Simpan", "Save"), true);
        save.setOnClickListener(v -> save());
        Button cancel = Ui.button(this, T.t("Batal", "Cancel"), false);
        cancel.setOnClickListener(v -> finish());
        btns.addView(save);
        btns.addView(cancel, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0, 0, 0));
        root.addView(btns);
        setContentView(root);
        name.requestFocus();
    }

    private TextView label(String s) {
        TextView t = Ui.text(this, s, 14, Ui.PUDAR, true);
        t.setPadding(0, Ui.dp(this, 22), 0, Ui.dp(this, 8));
        return t;
    }

    private void setAge(int a) {
        age = a;
        for (int i = 0; i < 13; i++) {
            boolean on = i + 5 == a;
            ages[i].setBackground(Ui.focusable(this, on ? Ui.KUNING : Ui.KAD2, on ? 0xFFFFCB73 : 0xFF33504F, 12));
            ages[i].setTextColor(on ? Ui.GELAP : Ui.TEKS);
        }
        hint.setText(a + T.t(" tahun · soalan tahap ", " years old · question level ") + Prefs.level(a));
        hint.setTextColor(Ui.PUDAR);
    }

    private void save() {
        String n = name.getText().toString().trim();
        if (n.isEmpty()) {
            hint.setText(T.t("Sila isi nama anak", "Please enter the child's name"));
            hint.setTextColor(Ui.MERAH);
            name.requestFocus();
            return;
        }
        if (age == 0) {
            hint.setText(T.t("Sila pilih umur anak", "Please choose the child's age"));
            hint.setTextColor(Ui.MERAH);
            return;
        }
        Prefs.addChild(this, n, age);
        finish();
    }
}
