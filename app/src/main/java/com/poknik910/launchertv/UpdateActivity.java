package com.poknik910.launchertv;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;

/** Skrin "Versi baru tersedia". */
public class UpdateActivity extends Activity {
    private final Handler ui = new Handler(Looper.getMainLooper());
    private TextView title, status, notes;
    private Button pasang;
    private Updater.Release rel;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        LinearLayout root = Ui.screen(this);
        title = Ui.text(this, T.t("Menyemak versi baru…", "Checking for a new version…"), 26, Ui.TEKS, true);
        root.addView(title);
        status = Ui.text(this, T.t("Versi sekarang: ", "Current version: ") + BuildConfig.VERSION_NAME, 14, Ui.PUDAR, false);
        status.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 14));
        root.addView(status);
        ScrollView sv = new ScrollView(this);
        notes = Ui.text(this, "", 14, Ui.TEKS, false);
        sv.addView(notes);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout btns = Ui.hbox(this);
        pasang = Ui.button(this, T.t("Pasang", "Install"), true);
        pasang.setEnabled(false);
        pasang.setOnClickListener(v -> download());
        Button tutup = Ui.button(this, T.t("Tutup", "Close"), false);
        tutup.setOnClickListener(v -> finish());
        btns.addView(pasang);
        btns.addView(tutup, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0, 0, 0));
        root.addView(btns);
        TextView foot = Ui.text(this, T.t("Semua tetapan, PIN, profil anak dan wallpaper kekal selepas kemas kini.", "All settings, PIN, child profiles and wallpaper are kept after updating."), 12, Ui.PUDAR, false);
        foot.setPadding(0, Ui.dp(this, 12), 0, 0);
        root.addView(foot);
        setContentView(root);
        tutup.requestFocus();

        if ("pasang_selesai".equals(getIntent().getAction())) {
            handleResult(getIntent());
            return;
        }
        new Thread(() -> {
            Updater.Release r = Updater.check(this, true);
            ui.post(() -> show(r));
        }).start();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if ("pasang_selesai".equals(intent.getAction())) handleResult(intent);
    }

    private void handleResult(Intent intent) {
        int st = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -999);
        if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } else if (st == PackageInstaller.STATUS_SUCCESS) {
            title.setText(T.t("Kemas kini berjaya", "Update successful"));
        } else if (st != -999) {
            title.setText(T.t("Kemas kini tidak berjaya", "Update failed"));
            status.setText(String.valueOf(intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)));
        }
    }

    private void show(Updater.Release r) {
        rel = r;
        if (r == null) {
            title.setText(T.t("Anda sudah guna versi terkini", "You're on the latest version"));
            return;
        }
        title.setText(T.t("Versi baru ", "New version ") + r.version + T.t(" tersedia", " available"));
        notes.setText(r.notes == null || r.notes.isEmpty() ? T.t("Penambahbaikan dan pembaikan.", "Improvements and fixes.") : r.notes);
        pasang.setEnabled(true);
        pasang.requestFocus();
    }

    private void download() {
        if (rel == null) return;
        if (android.os.Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            status.setText(T.t("Benarkan \"Pasang aplikasi tidak dikenali\" untuk Launcher TV Keluarga, kemudian tekan Pasang sekali lagi.", "Allow \"Install unknown apps\" for Launcher TV Keluarga, then press Install again."));
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName())));
            } catch (Exception ignored) {
            }
            return;
        }
        pasang.setEnabled(false);
        File apk = new File(getCacheDir(), "kemaskini.apk");
        new Thread(() -> {
            try {
                Net.download(rel.apkUrl, apk, (done, total) -> {
                    if (total > 0) {
                        int pct = (int) (done * 100 / total);
                        ui.post(() -> status.setText(T.t("Memuat turun… ", "Downloading… ") + pct + "%"));
                    }
                });
                ui.post(() -> status.setText(T.t("Memasang… sila sahkan di skrin seterusnya.", "Installing… please confirm on the next screen.")));
                Updater.install(this, apk);
            } catch (Exception e) {
                ui.post(() -> {
                    status.setText(T.t("Gagal: ", "Failed: ") + e.getMessage());
                    pasang.setEnabled(true);
                });
            }
        }).start();
    }
}
