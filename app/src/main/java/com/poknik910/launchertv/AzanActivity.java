package com.poknik910.launchertv;

import android.app.Activity;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;

/** Skrin "Telah masuk waktu" dengan bunyi azan. Video lain dijeda melalui audio focus. */
public class AzanActivity extends Activity {
    private MediaPlayer player;
    private AudioManager audio;
    private AudioFocusRequest focus;
    private final AudioManager.OnAudioFocusChangeListener focusListener = f -> { };
    private TextView status;
    private Button stop;
    private final Handler h = new Handler(Looper.getMainLooper());

    static File dir(android.content.Context c) {
        File d = new File(c.getFilesDir(), "azan");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    static File file(android.content.Context c, boolean subuh) {
        return new File(dir(c), subuh ? "azan_subuh.mp3" : "azan.mp3");
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        int index = getIntent().getIntExtra(AzanScheduler.EXTRA_INDEX, 2);
        String nama = Solat.nama(index);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xF2050A12);
        LinearLayout box = Ui.vbox(this);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setBackground(Ui.outline(this, 0xFF0F1620, 0x38FFFFFF, 1, 24));
        box.setPadding(Ui.dp(this, 40), Ui.dp(this, 30), Ui.dp(this, 40), Ui.dp(this, 30));
        TextView t1 = Ui.text(this, T.t("TELAH MASUK WAKTU", "IT IS NOW TIME FOR"), 14, 0xFFFFD27A, true);
        t1.setLetterSpacing(0.2f);
        box.addView(t1);
        box.addView(Ui.text(this, nama, 72, Ui.TEKS, true));
        Solat.Hari hari = Solat.today(this);
        String masa = hari != null ? Solat.hm(hari.masa[Math.max(0, Math.min(5, index))]) : "";
        box.addView(Ui.text(this, masa + T.t(" · Zon ", " · Zone ") + (Prefs.zone(this).startsWith("ID") ? Prefs.str(this, "zoneShort", "") : Prefs.zone(this)), 17, Ui.TEKS, false));
        status = Ui.text(this, T.t("Azan sedang berkumandang…", "Azan is playing…"), 14, 0xFFD5DDE6, false);
        status.setPadding(0, Ui.dp(this, 16), 0, 0);
        box.addView(status);
        stop = Ui.button(this, T.t("Hentikan azan", "Stop azan"), true);
        stop.setOnClickListener(v -> finish());
        box.addView(stop, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 18, 0, 0));
        root.addView(box, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        setContentView(root);
        stop.requestFocus();

        play(index == 0);
    }

    private void play(boolean subuh) {
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(attrs).setOnAudioFocusChangeListener(focusListener).build();
            if (audio != null) audio.requestAudioFocus(focus);
        } else if (audio != null) {
            audio.requestAudioFocus(focusListener, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT);
        }

        File f = file(this, subuh);
        if (!f.exists()) f = file(this, false);
        Uri uri;
        if (f.exists()) {
            uri = Uri.fromFile(f);
        } else {
            uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            status.setText(T.t("Tiada fail azan lagi. Muat naik MP3 azan di Tetapan › Tukar wallpaper & azan.", "No azan file yet. Upload an azan MP3 in Settings › Change wallpaper & azan."));
        }
        try {
            player = new MediaPlayer();
            player.setAudioAttributes(attrs);
            player.setDataSource(this, uri);
            float vol = Prefs.num(this, "azanVol", 60) / 100f;
            player.setVolume(vol, vol);
            player.setOnCompletionListener(mp -> {
                status.setText(T.t("Azan selesai.", "Azan finished."));
                h.postDelayed(this::finish, 5000);
            });
            player.prepare();
            player.start();
        } catch (Exception e) {
            status.setText(T.t("Fail azan tidak dapat dimainkan.", "The azan file could not be played."));
            h.postDelayed(this::finish, 15000);
        }
        // Tutup sendiri selepas 10 minit walau apa pun.
        h.postDelayed(this::finish, 10 * 60_000L);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        SolatKunci.selepasAzan(this);
        h.removeCallbacksAndMessages(null);
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) { }
            player.release();
        }
        if (audio != null) {
            if (android.os.Build.VERSION.SDK_INT >= 26 && focus != null) audio.abandonAudioFocusRequest(focus);
            else audio.abandonAudioFocus(focusListener);
        }
    }
}
