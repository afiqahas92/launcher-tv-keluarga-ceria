package com.poknik910.launchertv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Masukkan PIN admin (atau cipta PIN baru). */
public class PinActivity extends Activity {
    static final String EXTRA_THEN = "then";
    static final String EXTRA_PKG = "pkg";
    static final String THEN_ADMIN = "admin";
    static final String THEN_WATCH = "watch";
    static final String THEN_ADD_CHILD = "addChild";
    static final String THEN_CREATE = "create";
    static final String THEN_RESULT = "result";
    static final String THEN_KAWALAN = "kawalan";
    static final String THEN_QUIZ = "quiz";
    static final String EXTRA_CHILD = "child";

    private PinPad pad;
    private TextView title, sub;
    private String then;
    private boolean creating;
    private String firstPin;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        then = getIntent().getStringExtra(EXTRA_THEN);
        if (then == null) then = THEN_RESULT;
        creating = THEN_CREATE.equals(then);

        LinearLayout root = Ui.screen(this);
        root.setPadding(Ui.dp(this, 64), Ui.dp(this, 48), Ui.dp(this, 64), Ui.dp(this, 32));
        title = Ui.text(this, creating ? T.t("Cipta PIN admin baru", "Create a new admin PIN") : T.t("Masukkan PIN admin", "Enter admin PIN"), 28, Ui.TEKS, true);
        root.addView(title);
        sub = Ui.text(this, creating ? T.t("Pilih 4 hingga 6 nombor yang anak-anak tidak tahu.", "Choose 4 to 6 digits your children don't know.") : T.t("Untuk Ibu / Ayah sahaja.", "For parents only."), 15, 0xFFC9D2D0, false);
        sub.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 24));
        if (THEN_QUIZ.equals(then)) {
            Prefs.Child k = Prefs.child(this, getIntent().getStringExtra(EXTRA_CHILD));
            String nama = k == null ? "" : k.name;
            title.setText(T.t("Kuiz untuk ", "Quiz for ") + nama);
            sub.setText(T.t("Ibu / Ayah, masukkan PIN admin untuk sahkan profil ini.", "Parent, enter the admin PIN to confirm this profile."));
        }
        root.addView(sub);
        pad = new PinPad(this);
        pad.setListener(this::onPin);
        root.addView(pad);
        if (!creating) {
            Button lupa = Ui.button(this, T.t("Lupa PIN?", "Forgot PIN?"), false);
            lupa.setOnClickListener(v -> recover());
            root.addView(lupa, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 24, 0, 0));
        }
        setContentView(root);
        pad.focusFirst();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode >= KeyEvent.KEYCODE_0 && keyCode <= KeyEvent.KEYCODE_9) {
            return pad.onDigit(keyCode - KeyEvent.KEYCODE_0);
        }
        return super.onKeyDown(keyCode, event);
    }

    private void onPin(String pin) {
        if (creating) {
            if (firstPin == null) {
                firstPin = pin;
                pad.clear();
                title.setText(T.t("Masukkan PIN sekali lagi", "Enter the PIN again"));
                pad.setHint(T.t("Untuk pastikan PIN betul", "To make sure the PIN is correct"), false);
                return;
            }
            if (!firstPin.equals(pin)) {
                firstPin = null;
                pad.clear();
                title.setText(T.t("Cipta PIN admin baru", "Create a new admin PIN"));
                pad.setHint(T.t("PIN tidak sepadan. Sila cipta semula.", "PINs don't match. Please create it again."), true);
                return;
            }
            Prefs.setPin(this, pin);
            String code = Prefs.newRecoveryCode(this);
            new AlertDialog.Builder(this)
                    .setTitle(T.t("PIN baru disimpan", "New PIN saved"))
                    .setMessage(T.t("Kod pemulihan baru anda:\n\n", "Your new recovery code:\n\n") + code + T.t("\n\nTulis dan simpan di tempat selamat.", "\n\nWrite it down and keep it somewhere safe."))
                    .setPositiveButton(T.t("Saya sudah simpan", "I've saved it"), (d, w) -> { setResult(RESULT_OK); finish(); })
                    .setCancelable(false)
                    .show();
            return;
        }
        if (!Prefs.checkPin(this, pin)) {
            pad.clear();
            pad.setHint(T.t("PIN salah. Cuba lagi.", "Wrong PIN. Try again."), true);
            return;
        }
        switch (then) {
            case THEN_ADMIN:
                startActivity(new Intent(this, AdminActivity.class));
                break;
            case THEN_QUIZ:
                startActivity(new Intent(this, QuizActivity.class)
                        .putExtra(QuizActivity.EXTRA_CHILD, getIntent().getStringExtra(EXTRA_CHILD))
                        .putExtra(QuizActivity.EXTRA_PKG, getIntent().getStringExtra(EXTRA_PKG)));
                break;
            case THEN_KAWALAN:
                startActivity(new Intent(this, KawalanActivity.class));
                break;
            case THEN_ADD_CHILD:
                startActivity(new Intent(this, AddChildActivity.class));
                break;
            case THEN_WATCH:
                Prefs.putBool(this, "adminSession", true);
                Prefs.putLng(this, "adminSessionAt", System.currentTimeMillis());
                String pkg = getIntent().getStringExtra(EXTRA_PKG);
                if (pkg != null) Apps.launch(this, pkg);
                setResult(RESULT_OK);
                break;
            default:
                setResult(RESULT_OK);
        }
        finish();
    }

    private void recover() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        input.setHint(T.t("Contoh: 7K2M-9QXA", "Example: 7K2M-9QXA"));
        new AlertDialog.Builder(this)
                .setTitle(T.t("Masukkan kod pemulihan", "Enter recovery code"))
                .setView(input)
                .setPositiveButton(T.t("Sahkan", "Confirm"), (d, w) -> {
                    if (Prefs.checkRecovery(this, input.getText().toString())) {
                        startActivity(new Intent(this, PinActivity.class).putExtra(EXTRA_THEN, THEN_CREATE));
                        finish();
                    } else {
                        pad.setHint(T.t("Kod pemulihan salah.", "Wrong recovery code."), true);
                    }
                })
                .setNegativeButton(T.t("Batal", "Cancel"), null)
                .show();
    }
}
