package com.poknik910.launchertv;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Tetapan › Kawalan telefon: kod QR, nombor WhatsApp admin dan senarai telefon yang diluluskan. */
public class KawalanActivity extends Activity {
    private LinearLayout phones;
    private TextView waVal;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        if (!Lesen.aktif(this)) {
            showActivation();
            return;
        }
        ControlServer.ensure(this);
        Jauh.mula(this);
        String ip = WallpaperActivity.ip();
        String url = ip == null ? null : "http://" + ip + ":" + ControlServer.PORT + "/";

        LinearLayout root = Ui.screen(this);
        root.setPadding(Ui.dp(this, 44), Ui.dp(this, 28), Ui.dp(this, 44), Ui.dp(this, 18));
        LinearLayout head = Ui.hbox(this);
        head.addView(Ui.text(this, T.t("Kawalan telefon (ibu bapa)", "Phone control (parents)"), 24, Ui.TEKS, true));
        head.addView(Ui.grow(this));
        head.addView(Ui.text(this, Ui.hakMilik(), 12, Ui.PUDAR, false));
        root.addView(head);

        LinearLayout cols = Ui.hbox(this);
        cols.setGravity(Gravity.TOP);
        cols.setPadding(0, Ui.dp(this, 16), 0, 0);
        root.addView(cols, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout qr = Ui.vbox(this);
        qr.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView img = new ImageView(this);
        img.setBackground(Ui.round(this, 0xFFFFFFFF, 18));
        img.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        if (url != null) img.setImageBitmap(WallpaperActivity.qr(url, 600));
        qr.addView(img, new LinearLayout.LayoutParams(Ui.dp(this, 200), Ui.dp(this, 200)));
        qr.addView(Ui.text(this, url == null ? T.t("TV tidak bersambung ke Wi-Fi", "TV is not connected to Wi-Fi")
                : T.t("Atau taip di pelayar telefon:", "Or type in your phone's browser:"), 12, Ui.PUDAR, false));
        if (ip != null) qr.addView(Ui.text(this, ip + ":" + ControlServer.PORT, 17, Ui.TEKS, true));
        cols.addView(qr, new LinearLayout.LayoutParams(Ui.dp(this, 250), ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout right = Ui.vbox(this);
        TextView how = Ui.text(this, T.t(
                "1. Imbas kod QR dengan kamera telefon (Wi-Fi yang sama)\n2. Taip nama telefon dan tekan Hantar permintaan\n3. Luluskan di TV dengan PIN admin\n4. Di telefon: menu pelayar › \"Tambah ke skrin utama\"",
                "1. Scan the QR code with your phone camera (same Wi-Fi)\n2. Type a phone name and press Send request\n3. Approve on the TV with the admin PIN\n4. On the phone: browser menu › \"Add to Home screen\""), 14, Ui.TEKS, false);
        how.setLineSpacing(0, 1.25f);
        right.addView(how);

        LinearLayout waRow = Ui.hbox(this);
        waRow.setBackground(Ui.round(this, Ui.KAD, 12));
        waRow.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        LinearLayout waTxt = Ui.vbox(this);
        waTxt.addView(Ui.text(this, T.t("Nombor WhatsApp admin", "Admin WhatsApp number"), 14, Ui.TEKS, true));
        waVal = Ui.text(this, "", 12, Ui.PUDAR, false);
        waTxt.addView(waVal);
        waRow.addView(waTxt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button waBtn = Ui.button(this, T.t("Tukar", "Change"), false);
        waBtn.setTextSize(13);
        waBtn.setOnClickListener(v -> editWa());
        waRow.addView(waBtn);
        right.addView(waRow, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 14, 0, 6));

        TextView ph = Ui.text(this, T.t("TELEFON YANG DILULUSKAN", "APPROVED PHONES"), 12, Ui.KUNING, true);
        ph.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 4));
        right.addView(ph);
        phones = Ui.vbox(this);
        right.addView(phones);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rp.setMargins(Ui.dp(this, 28), 0, 0, 0);
        cols.addView(right, rp);

        LinearLayout foot = Ui.hbox(this);
        TextView note = Ui.text(this, T.t("Telefon yang diluluskan boleh membuka \"Kawalan dari jauh\" untuk mesej, walkie-talkie dan pantau dari luar rumah.",
                "Approved phones can open \"Remote control\" for messages, walkie-talkie and monitoring from outside the home."), 12, Ui.PUDAR, false);
        foot.addView(note, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button tukar = Ui.button(this, T.t("Tukar kunci jauh", "Reset remote key"), false);
        tukar.setTextSize(12);
        tukar.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setMessage(T.t("Semua telefon akan terputus dari kawalan jauh dan perlu membuka pautan baru dari halaman kawalan di rumah. Teruskan?",
                        "All phones will lose remote control and must open the new link from the home control page. Continue?"))
                .setPositiveButton(T.t("Tukar", "Reset"), (d, w) -> Jauh.tukarKunci(this))
                .setNegativeButton(T.t("Batal", "Cancel"), null).show());
        foot.addView(tukar);
        root.addView(foot);
        setContentView(root);
        waBtn.requestFocus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (waVal != null) refresh();
    }

    private PinPad pad;

    /** Ciri berbayar: minta kata laluan pengaktifan daripada pembuat. */
    private void showActivation() {
        LinearLayout root = Ui.screen(this);
        root.setPadding(Ui.dp(this, 48), Ui.dp(this, 30), Ui.dp(this, 48), Ui.dp(this, 18));
        TextView tag = Ui.text(this, T.t("CIRI BERBAYAR · ", "PAID FEATURE · ") + Lesen.HARGA, 13, Ui.KUNING, true);
        tag.setLetterSpacing(0.15f);
        root.addView(tag);
        root.addView(Ui.text(this, T.t("Aktifkan Kawalan telefon", "Activate Phone control"), 26, Ui.TEKS, true));
        TextView sub = Ui.text(this, T.t("Kawal TV dari telefon ibu bapa: buka YouTube/Netflix tanpa kuiz, jeda kuiz, kunci serta-merta, tutup TV dan lihat status.",
                "Control the TV from a parent's phone: unlock YouTube/Netflix without the quiz, pause the quiz, lock instantly, turn off the TV and see the status."), 14, 0xFFC9D2D0, false);
        sub.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 14));
        root.addView(sub);

        LinearLayout cols = Ui.hbox(this);
        cols.setGravity(Gravity.TOP);
        LinearLayout left = Ui.vbox(this);
        left.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView qr = new ImageView(this);
        qr.setBackground(Ui.round(this, 0xFFFFFFFF, 16));
        qr.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        qr.setImageBitmap(WallpaperActivity.qr("https://wa.me/" + Lesen.WA_PEMBUAT + "?text=" + android.net.Uri.encode(Lesen.mesejWhatsApp()), 500));
        left.addView(qr, new LinearLayout.LayoutParams(Ui.dp(this, 170), Ui.dp(this, 170)));
        TextView how = Ui.text(this, T.t("1. Imbas untuk WhatsApp pembuat\n2. Bayar " + Lesen.HARGA + "\n3. Masukkan kata laluan yang diberi",
                "1. Scan to WhatsApp the creator\n2. Pay " + Lesen.HARGA + "\n3. Enter the password you receive"), 13, Ui.TEKS, false);
        how.setPadding(0, Ui.dp(this, 10), 0, 0);
        left.addView(how);
        left.addView(Ui.text(this, "WhatsApp: +" + Lesen.WA_PEMBUAT, 12, Ui.PUDAR, false));
        cols.addView(left, new LinearLayout.LayoutParams(Ui.dp(this, 250), ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout right = Ui.vbox(this);
        right.addView(Ui.text(this, T.t("Kata laluan pengaktifan", "Activation password"), 16, Ui.TEKS, true));
        pad = new PinPad(this);
        pad.setMax(12);
        long kunci = Lesen.minitDikunci(this);
        pad.setHint(kunci > 0 ? T.t("Terlalu banyak cubaan. Cuba lagi dalam ", "Too many attempts. Try again in ") + kunci + T.t(" minit.", " minutes.")
                : T.t("Masukkan kata laluan", "Enter the password"), kunci > 0);
        pad.setListener(kod -> {
            int r = Lesen.cuba(this, kod);
            pad.clear();
            if (r == Lesen.OK) {
                android.widget.Toast.makeText(this, T.t("Kawalan telefon diaktifkan. Terima kasih!", "Phone control activated. Thank you!"), android.widget.Toast.LENGTH_LONG).show();
                recreate();
            } else if (r == Lesen.DIKUNCI) {
                pad.setHint(T.t("Terlalu banyak cubaan. Cuba lagi dalam ", "Too many attempts. Try again in ") + Lesen.minitDikunci(this) + T.t(" minit.", " minutes."), true);
            } else {
                pad.setHint(T.t("Kata laluan salah.", "Wrong password."), true);
            }
        });
        right.addView(pad, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 10, 0, 0));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rp.setMargins(Ui.dp(this, 28), 0, 0, 0);
        cols.addView(right, rp);
        root.addView(cols);
        TextView foot = Ui.text(this, Ui.hakMilik(), 12, Ui.PUDAR, false);
        foot.setPadding(0, Ui.dp(this, 14), 0, 0);
        root.addView(foot);
        setContentView(root);
        pad.focusFirst();
    }

    @Override
    public boolean onKeyDown(int keyCode, android.view.KeyEvent event) {
        if (pad != null && keyCode >= android.view.KeyEvent.KEYCODE_0 && keyCode <= android.view.KeyEvent.KEYCODE_9) {
            return pad.onDigit(keyCode - android.view.KeyEvent.KEYCODE_0);
        }
        return super.onKeyDown(keyCode, event);
    }

    private void refresh() {
        String wa = Prefs.str(this, "waAdmin", "");
        waVal.setText(wa.isEmpty() ? T.t("Belum ditetapkan (butang WhatsApp tidak dipaparkan)", "Not set (the WhatsApp button is hidden)") : "+" + wa);
        phones.removeAllViews();
        try {
            JSONArray a = new JSONArray(Prefs.str(this, "phones", "[]"));
            if (a.length() == 0) phones.addView(Ui.text(this, T.t("Belum ada telefon diluluskan.", "No phones approved yet."), 13, Ui.PUDAR, false));
            for (int i = 0; i < a.length(); i++) {
                final int idx = i;
                JSONObject o = a.getJSONObject(i);
                LinearLayout row = Ui.hbox(this);
                row.setBackground(Ui.round(this, Ui.KAD, 12));
                row.setPadding(Ui.dp(this, 14), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6));
                row.addView(Ui.text(this, o.optString("name"), 15, Ui.TEKS, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                Button del = Ui.button(this, T.t("Buang", "Remove"), false);
                del.setTextSize(13);
                del.setOnClickListener(v -> remove(idx));
                row.addView(del);
                phones.addView(row, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 3, 0, 3));
            }
        } catch (Exception ignored) {
        }
    }

    private void remove(int idx) {
        try {
            JSONArray a = new JSONArray(Prefs.str(this, "phones", "[]"));
            JSONArray out = new JSONArray();
            for (int i = 0; i < a.length(); i++) if (i != idx) out.put(a.get(i));
            Prefs.putStr(this, "phones", out.toString());
        } catch (Exception ignored) {
        }
        refresh();
    }

    private void editWa() {
        EditText in = new EditText(this);
        in.setInputType(InputType.TYPE_CLASS_PHONE);
        in.setHint("0123456789");
        in.setText(Prefs.str(this, "waAdmin", ""));
        new AlertDialog.Builder(this)
                .setTitle(T.t("Nombor WhatsApp admin", "Admin WhatsApp number"))
                .setView(in)
                .setPositiveButton(T.t("Simpan", "Save"), (d, w) -> {
                    Prefs.putStr(this, "waAdmin", ControlServer.cleanPhone(in.getText().toString()));
                    refresh();
                })
                .setNegativeButton(T.t("Batal", "Cancel"), null)
                .show();
    }
}
