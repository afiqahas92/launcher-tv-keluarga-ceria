package com.poknik910.launchertv;

import android.app.Activity;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Telefon minta kawalan: admin luluskan dengan PIN di TV. */
public class ApproveActivity extends Activity {
    static final String EXTRA_ID = "id";
    private String id;
    private PinPad pad;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        id = getIntent().getStringExtra(EXTRA_ID);
        ControlServer.Request r = ControlServer.request(id);
        if (r == null) { finish(); return; }

        LinearLayout root = Ui.screen(this);
        root.setPadding(Ui.dp(this, 64), Ui.dp(this, 40), Ui.dp(this, 64), Ui.dp(this, 24));
        TextView top = Ui.text(this, T.t("PERMINTAAN KAWALAN TELEFON", "PHONE CONTROL REQUEST"), 13, Ui.KUNING, true);
        top.setLetterSpacing(0.15f);
        root.addView(top);
        root.addView(Ui.text(this, T.t("\"" + r.name + "\" minta untuk mengawal TV ini", "\"" + r.name + "\" is asking to control this TV"), 26, Ui.TEKS, true));
        TextView code = Ui.text(this, T.t("Kod: ", "Code: ") + r.code, 30, Ui.KUNING, true);
        code.setPadding(0, Ui.dp(this, 8), 0, 0);
        root.addView(code);
        TextView sub = Ui.text(this, T.t("Pastikan kod ini sama dengan kod di telefon. Masukkan PIN admin untuk meluluskan.",
                "Make sure this code matches the one on the phone. Enter the admin PIN to approve."), 15, 0xFFC9D2D0, false);
        sub.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 18));
        root.addView(sub);
        pad = new PinPad(this);
        pad.setListener(pin -> {
            if (!Prefs.checkPin(this, pin)) {
                pad.clear();
                pad.setHint(T.t("PIN salah. Cuba lagi.", "Wrong PIN. Try again."), true);
                return;
            }
            ControlServer.approve(this, id);
            Toast.makeText(this, T.t("Telefon diluluskan", "Phone approved"), Toast.LENGTH_SHORT).show();
            finish();
        });
        root.addView(pad);
        Button tolak = Ui.button(this, T.t("Tolak", "Reject"), false);
        tolak.setOnClickListener(v -> {
            ControlServer.reject(id);
            finish();
        });
        root.addView(tolak, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 20, 0, 0));
        setContentView(root);
        pad.focusFirst();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (pad != null && keyCode >= KeyEvent.KEYCODE_0 && keyCode <= KeyEvent.KEYCODE_9) {
            return pad.onDigit(keyCode - KeyEvent.KEYCODE_0);
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public void onBackPressed() {
        ControlServer.reject(id);
        super.onBackPressed();
    }
}
