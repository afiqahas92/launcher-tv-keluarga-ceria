package com.poknik910.kuizanak;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** PIN ibu bapa: untuk Tetapan ibu bapa, atau untuk membuka Tetapan telefon bila dilindungi. */
public class PinActivity extends Activity {
    static final String EXTRA_MODE = "mode";
    static final int MODE_ADMIN = 0;
    static final int MODE_SETTINGS = 1;
    private static final int MAX_CUBA = 5;

    private int mode;
    private boolean pulih;
    private EditText input;
    private TextView title, sub, err, lupa;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        mode = getIntent().getIntExtra(EXTRA_MODE, MODE_ADMIN);
        int dp24 = Ui.dp(this, 24);
        LinearLayout root = Ui.screen(this);
        root.setPadding(dp24, Ui.dp(this, 64), dp24, dp24);

        title = Ui.text(this, "", 26, Ui.TEKS, true);
        root.addView(title);
        sub = Ui.text(this, "", 15, 0xFFC9D2D0, false);
        sub.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 22));
        sub.setLineSpacing(0, 1.2f);
        root.addView(sub);

        input = new EditText(this);
        input.setTextSize(26);
        input.setTextColor(Ui.TEKS);
        input.setHintTextColor(0xFF5E7377);
        input.setGravity(Gravity.CENTER);
        input.setLetterSpacing(0.3f);
        input.setBackground(Ui.outline(this, Ui.KAD, Ui.KAD2, 2, 16));
        input.setPadding(dp24, Ui.dp(this, 14), dp24, Ui.dp(this, 14));
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        input.setOnEditorActionListener((v, id, e) -> { submit(); return true; });
        root.addView(input, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        err = Ui.text(this, "", 14, Ui.MERAH, true);
        err.setPadding(0, Ui.dp(this, 10), 0, 0);
        root.addView(err);

        Button ok = Ui.button(this, "OK", true);
        ok.setOnClickListener(v -> submit());
        root.addView(ok, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 18, 0, 0));

        Button batal = Ui.button(this, T.t("Batal", "Cancel"), false);
        batal.setOnClickListener(v -> onBackPressed());
        root.addView(batal, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 10, 0, 0));

        lupa = Ui.text(this, "", 14, Ui.PUDAR, true);
        lupa.setGravity(Gravity.CENTER);
        lupa.setPadding(0, Ui.dp(this, 20), 0, 0);
        lupa.setOnClickListener(v -> { pulih = !pulih; render(); });
        root.addView(lupa, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(root);
        render();
    }

    private void render() {
        input.setText("");
        err.setText("");
        if (pulih) {
            title.setText(T.t("Lupa PIN?", "Forgot PIN?"));
            sub.setText(T.t("Masukkan kod pemulihan 8 huruf yang ditunjukkan semasa persediaan (contoh ABCD-2345).",
                    "Enter the 8-character recovery code shown during setup (e.g. ABCD-2345)."));
            input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            input.setHint("XXXX-XXXX");
            lupa.setText(T.t("Kembali ke PIN", "Back to PIN"));
        } else {
            title.setText(mode == MODE_SETTINGS ? T.t("Tetapan dikunci", "Settings are locked") : T.t("PIN ibu bapa", "Parent PIN"));
            sub.setText(mode == MODE_SETTINGS
                    ? T.t("Hanya ibu bapa boleh membuka Tetapan dan memadam aplikasi. Masukkan PIN untuk buka selama 10 minit.",
                    "Only parents can open Settings and remove apps. Enter the PIN to open for 10 minutes.")
                    : T.t("Masukkan PIN admin untuk membuka Tetapan ibu bapa.", "Enter the admin PIN to open parent settings."));
            input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
            input.setHint("••••");
            lupa.setText(T.t("Lupa PIN?", "Forgot PIN?"));
        }
        input.requestFocus();
    }

    private void submit() {
        long now = System.currentTimeMillis();
        long kunci = Prefs.lng(this, "pinLockUntil", 0);
        if (kunci > now) {
            err.setText(T.t("Terlalu banyak cubaan. Cuba lagi dalam ", "Too many attempts. Try again in ") + Apps.minit(kunci - now));
            return;
        }
        String v = input.getText().toString().trim();
        boolean ok = pulih ? Prefs.checkRecovery(this, v) : Prefs.checkPin(this, v);
        if (!ok) {
            int cuba = Prefs.num(this, "pinFails", 0) + 1;
            if (cuba >= MAX_CUBA) {
                Prefs.putNum(this, "pinFails", 0);
                Prefs.putLng(this, "pinLockUntil", now + 5 * 60_000L);
                err.setText(T.t("Salah 5 kali. Dikunci 5 minit.", "Wrong 5 times. Locked for 5 minutes."));
            } else {
                Prefs.putNum(this, "pinFails", cuba);
                err.setText(pulih ? T.t("Kod pemulihan salah", "Wrong recovery code") : T.t("PIN salah", "Wrong PIN"));
            }
            input.setText("");
            return;
        }
        Prefs.putNum(this, "pinFails", 0);
        Prefs.adminGrace(this);
        KunciService.recheck();
        if (pulih) {
            startActivity(new Intent(this, AdminActivity.class).putExtra(AdminActivity.EXTRA_RESET_PIN, true));
        } else if (mode == MODE_ADMIN) {
            startActivity(new Intent(this, AdminActivity.class));
        }
        finish();
    }

    @Override
    public void onBackPressed() {
        if (mode == MODE_SETTINGS) Apps.home(this);
        finish();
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
