package com.poknik910.launchertv;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import java.io.File;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.security.SecureRandom;
import java.util.Collections;
import java.util.List;

/** Tetapan › Tukar wallpaper: imbas QR dengan telefon untuk hantar gambar (dan fail azan). */
public class WallpaperActivity extends Activity {
    private PhoneServer server;
    private String pin;
    private GridLayout thumbs;
    private TextView received, azanStatus, slaidVal;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        pin = String.valueOf(1000 + new SecureRandom().nextInt(9000));
        String ralat = mulaPelayan();
        String ip = ip();
        String url = ip == null || port == 0 ? null : "http://" + ip + ":" + port + "/?pin=" + pin;

        LinearLayout root = Ui.screen(this);
        root.setPadding(dp(44), dp(28), dp(44), dp(18));
        LinearLayout head = Ui.hbox(this);
        head.addView(Ui.text(this, T.t("Tetapan / ", "Settings / "), 15, Ui.PUDAR, false));
        head.addView(Ui.text(this, T.t("Tukar wallpaper & azan", "Change wallpaper & azan"), 24, Ui.TEKS, true));
        head.addView(Ui.grow(this));
        head.addView(Ui.text(this, Ui.hakMilik(), 12, Ui.PUDAR, false));
        root.addView(head);

        LinearLayout cols = Ui.hbox(this);
        cols.setGravity(Gravity.TOP);
        cols.setPadding(0, dp(18), 0, 0);
        root.addView(cols, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Langkah
        LinearLayout steps = Ui.vbox(this);
        steps.addView(stepRow("1", T.t("Pastikan telefon guna Wi-Fi yang sama dengan TV", "Make sure your phone is on the same Wi-Fi as the TV")));
        steps.addView(stepRow("2", T.t("Buka kamera telefon dan imbas kod QR ini", "Open your phone camera and scan this QR code")));
        steps.addView(stepRow("3", T.t("Pilih gambar dari galeri dan tekan Hantar ke TV", "Choose photos from the gallery and press Send to TV")));
        TextView priv = Ui.text(this, T.t("Gambar hanya dihantar terus ke TV dalam rumah anda. Tiada apa dimuat naik ke internet.", "Photos are sent directly to the TV in your home. Nothing is uploaded to the internet."), 12, 0xFFC4CDD6, false);
        priv.setBackground(Ui.round(this, 0xFF1B2630, 12));
        priv.setPadding(dp(14), dp(10), dp(14), dp(10));
        steps.addView(priv, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 14, 0, 8));
        TextView hub = Ui.text(this, Ui.hubungi(), 12, 0xFFC4CDD6, false);
        hub.setBackground(Ui.outline(this, 0, 0xFF2E3C49, 1, 12));
        hub.setPadding(dp(14), dp(10), dp(14), dp(10));
        steps.addView(hub);
        cols.addView(steps, new LinearLayout.LayoutParams(dp(250), ViewGroup.LayoutParams.WRAP_CONTENT));

        // QR
        LinearLayout qr = Ui.vbox(this);
        qr.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView qrImg = new ImageView(this);
        qrImg.setBackground(Ui.round(this, 0xFFFFFFFF, 18));
        qrImg.setPadding(dp(12), dp(12), dp(12), dp(12));
        if (url != null) qrImg.setImageBitmap(qr(url, 600));
        qr.addView(qrImg, new LinearLayout.LayoutParams(dp(210), dp(210)));
        qr.addView(Ui.text(this, url == null ? T.t("TV tidak bersambung ke Wi-Fi", "TV is not connected to Wi-Fi") : T.t("Atau taip di pelayar telefon:", "Or type in your phone's browser:"), 12, Ui.PUDAR, false));
        if (ip != null && port != 0) qr.addView(Ui.text(this, ip + ":" + port, 18, Ui.TEKS, true));
        TextView pinTv = Ui.text(this, T.t("Kod PIN: ", "PIN code: ") + pin, 16, Ui.KUNING, true);
        pinTv.setBackground(Ui.round(this, 0xFF1B2630, 999));
        pinTv.setPadding(dp(16), dp(6), dp(16), dp(6));
        qr.addView(pinTv, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8, 0, 0));
        LinearLayout.LayoutParams qp = new LinearLayout.LayoutParams(dp(270), ViewGroup.LayoutParams.WRAP_CONTENT);
        qp.setMargins(dp(24), 0, dp(24), 0);
        cols.addView(qr, qp);

        // Diterima
        LinearLayout right = Ui.vbox(this);
        received = Ui.text(this, "", 13, Ui.PUDAR, true);
        right.addView(received);
        thumbs = new GridLayout(this);
        thumbs.setColumnCount(3);
        right.addView(thumbs, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8, 0, 8));
        LinearLayout slaid = Ui.hbox(this);
        slaid.setBackground(Ui.focusable(this, 0xFF1B2630, Ui.KAD2, 12));
        slaid.setPadding(dp(14), dp(10), dp(14), dp(10));
        slaid.setFocusable(true);
        slaid.setClickable(true);
        slaid.addView(Ui.text(this, T.t("Tayangan slaid wallpaper", "Wallpaper slideshow"), 14, Ui.TEKS, false), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        slaidVal = Ui.text(this, "", 14, Ui.KUNING, true);
        slaid.addView(slaidVal);
        slaid.setOnClickListener(v -> {
            int[] pil = Wallpaper.SLAID_PILIHAN;
            long now = Wallpaper.slaidMin(this);
            int idx = 0;
            for (int i = 0; i < pil.length; i++) if (pil[i] == now) idx = i;
            Prefs.putLng(this, "slaidMin", pil[(idx + 1) % pil.length]);
            paintSlaid();
            refresh();
        });
        right.addView(slaid);
        azanStatus = Ui.text(this, "", 13, Ui.PUDAR, false);
        azanStatus.setPadding(0, dp(10), 0, dp(6));
        right.addView(azanStatus);
        Button clear = Ui.button(this, T.t("Padam semua gambar", "Delete all photos"), false);
        clear.setTextSize(14);
        clear.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setMessage(T.t("Padam semua gambar wallpaper dari TV ini?", "Delete all wallpaper photos from this TV?"))
                .setPositiveButton(T.t("Padam", "Delete"), (d, w) -> {
                    for (File f : Wallpaper.all(this)) f.delete();
                    refresh();
                })
                .setNegativeButton(T.t("Batal", "Cancel"), null).show());
        right.addView(clear, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4, 0, 0));
        cols.addView(right, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        setContentView(root);
        paintSlaid();
        refresh();
        slaid.requestFocus();

        if (ralat != null) received.setText(T.t("Pelayan tidak dapat dimulakan: ", "Server could not start: ") + ralat);
    }

    /** Pelayan yang sedang berjalan (dari skrin ini atau salinan lama yang belum ditutup). */
    private static PhoneServer berjalan;
    private int port;

    /** Hentikan pelayan lama, kemudian cuba beberapa port jika 8080 digunakan aplikasi lain. */
    private String mulaPelayan() {
        synchronized (WallpaperActivity.class) {
            if (berjalan != null) {
                try { berjalan.stop(); } catch (Exception ignored) { }
                berjalan = null;
            }
            String ralat = null;
            for (int p : new int[]{8080, 8088, 8090, 8180, 8280}) {
                PhoneServer s = new PhoneServer(this, pin, p, type -> runOnUiThread(this::refresh));
                try {
                    s.start();
                    server = s;
                    berjalan = s;
                    port = p;
                    return null;
                } catch (Exception e) {
                    ralat = e.getMessage();
                }
            }
            return ralat;
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Tutup skrin ini bila pengguna keluar (contohnya tekan Home), supaya port dilepaskan.
        if (!isChangingConfigurations()) finish();
    }

    private int dp(float v) { return Ui.dp(this, v); }

    private LinearLayout stepRow(String n, String s) {
        LinearLayout row = Ui.hbox(this);
        row.setGravity(Gravity.TOP);
        row.setPadding(0, dp(6), 0, dp(6));
        TextView d = Ui.text(this, n, 14, Ui.GELAP, true);
        d.setGravity(Gravity.CENTER);
        d.setBackground(Ui.round(this, Ui.KUNING, 999));
        row.addView(d, new LinearLayout.LayoutParams(dp(28), dp(28)));
        TextView t = Ui.text(this, s, 15, Ui.TEKS, false);
        t.setPadding(dp(12), dp(2), 0, 0);
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    private void paintSlaid() {
        long m = Wallpaper.slaidMin(this);
        String txt;
        if (m == 0) txt = T.t("Mati", "Off");
        else if (m % 60 == 0) txt = m == 60 ? T.t("Setiap 1 jam", "Every hour") : T.t("Setiap " + (m / 60) + " jam", "Every " + (m / 60) + " hours");
        else txt = T.t("Setiap " + m + " minit", "Every " + m + " minutes");
        slaidVal.setText(txt);
    }

    private void refresh() {
        List<File> all = Wallpaper.all(this);
        received.setText(T.t("GAMBAR DITERIMA (", "PHOTOS RECEIVED (") + all.size() + ")");
        thumbs.removeAllViews();
        File cur = Wallpaper.current(this);
        int start = Math.max(0, all.size() - 6);
        for (int i = all.size() - 1; i >= start; i--) {
            File f = all.get(i);
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setFocusable(true);
            iv.setBackground(f.equals(cur) ? Ui.outline(this, Ui.KAD, Ui.KUNING, 3, 10) : Ui.focusable(this, Ui.KAD, Ui.KAD2, 10));
            iv.setPadding(dp(3), dp(3), dp(3), dp(3));
            iv.setImageBitmap(thumb(f));
            iv.setOnClickListener(v -> {
                Prefs.putStr(this, "wallpaper", f.getAbsolutePath());
                Prefs.putLng(this, "slaidMin", 0);
                paintSlaid();
                refresh();
            });
            GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.width = dp(108);
            p.height = dp(64);
            p.setMargins(0, 0, dp(8), dp(8));
            thumbs.addView(iv, p);
        }
        if (all.isEmpty()) {
            TextView t = Ui.text(this, T.t("Menunggu gambar dari telefon…", "Waiting for photos from your phone…"), 13, Ui.PUDAR, false);
            t.setGravity(Gravity.CENTER);
            t.setBackground(Ui.outline(this, 0, 0xFF2E3C49, 2, 12));
            t.setPadding(dp(16), dp(26), dp(16), dp(26));
            thumbs.addView(t);
        }
        boolean a1 = AzanActivity.file(this, false).exists(), a2 = AzanActivity.file(this, true).exists();
        azanStatus.setText(T.t("Fail azan: ", "Azan file: ") + (a1 ? T.t("ada", "available") : T.t("belum ada", "not yet")) + T.t(" · Azan Subuh: ", " · Fajr azan: ") + (a2 ? T.t("ada", "available") : T.t("guna azan biasa", "uses normal azan"))
                + T.t("\n(Hantar fail MP3 azan dari halaman yang sama di telefon)", "\n(Send the azan MP3 from the same page on your phone)"));
    }

    private Bitmap thumb(File f) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inSampleSize = 8;
        return BitmapFactory.decodeFile(f.getAbsolutePath(), o);
    }

    static Bitmap qr(String text, int size) {
        try {
            BitMatrix m = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size);
            Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565);
            for (int x = 0; x < size; x++)
                for (int y = 0; y < size; y++)
                    bmp.setPixel(x, y, m.get(x, y) ? 0xFF121A22 : 0xFFFFFFFF);
            return bmp;
        } catch (Exception e) {
            return null;
        }
    }

    static String ip() {
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback()) continue;
                for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (a instanceof Inet4Address && a.isSiteLocalAddress()) return a.getHostAddress();
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        synchronized (WallpaperActivity.class) {
            if (server != null) server.stop();
            if (berjalan == server) berjalan = null;
        }
    }
}
