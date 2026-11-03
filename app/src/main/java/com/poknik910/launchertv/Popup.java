package com.poknik910.launchertv;

import android.content.Context;
import android.graphics.PixelFormat;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;

/**
 * Popup mesej di atas apa sahaja yang sedang dipaparkan di TV (termasuk YouTube).
 * Menggunakan tetingkap servis Kunci Kuiz supaya video tidak terhenti.
 */
final class Popup {
    private static final Handler ui = new Handler(Looper.getMainLooper());
    private static View shown;
    private static WindowManager wm;
    private static MediaPlayer player;

    private Popup() {}

    static boolean isShowing() {
        return shown != null;
    }

    /** durSec 0 = kekal sehingga OK ditekan. audio boleh null. */
    static void show(Context c, String title, String text, int durSec, File audio) {
        ui.post(() -> {
            dismiss();
            Context svc = KunciService.context();
            if (svc == null) {
                // Tiada servis: guna skrin popup biasa.
                android.content.Intent i = new android.content.Intent(c, PopupActivity.class)
                        .putExtra("title", title).putExtra("text", text).putExtra("dur", durSec)
                        .putExtra("audio", audio == null ? null : audio.getAbsolutePath())
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(i);
                return;
            }
            View card = card(svc, title, text, durSec == 0 ? T.t("OK untuk tutup", "Press OK to close")
                    : T.t("Hilang selepas " + durSec + " saat · OK untuk tutup", "Disappears in " + durSec + "s · OK to close"));
            WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                    PixelFormat.TRANSLUCENT);
            p.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            p.y = Ui.dp(svc, 36);
            try {
                wm = (WindowManager) svc.getSystemService(android.content.Context.WINDOW_SERVICE);
                wm.addView(card, p);
                shown = card;
            } catch (Exception e) {
                return;
            }
            if (audio != null) {
                play(svc, audio, durSec);
            } else {
                chime();
                if (durSec > 0) ui.postDelayed(Popup::dismiss, durSec * 1000L);
            }
        });
    }

    static void dismiss() {
        ui.removeCallbacksAndMessages(null);
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) { }
            player.release();
            player = null;
        }
        if (shown != null && wm != null) {
            try { wm.removeView(shown); } catch (Exception ignored) { }
        }
        shown = null;
    }

    static View card(Context c, String title, String text, String foot) {
        LinearLayout box = Ui.vbox(c);
        box.setBackground(Ui.outline(c, 0xF21B2533, 0xFF3D4F6B, 1.5f, 18));
        box.setPadding(Ui.dp(c, 26), Ui.dp(c, 18), Ui.dp(c, 26), Ui.dp(c, 16));
        box.setMinimumWidth(Ui.dp(c, 420));
        TextView t = Ui.text(c, title.toUpperCase(), 12, 0xFF8FB3FF, true);
        t.setLetterSpacing(0.12f);
        box.addView(t);
        TextView m = Ui.text(c, text, 24, Ui.TEKS, true);
        m.setPadding(0, Ui.dp(c, 6), 0, Ui.dp(c, 8));
        m.setMaxWidth(Ui.dp(c, 640));
        box.addView(m);
        box.addView(Ui.text(c, foot, 12, Ui.PUDAR, false));
        return box;
    }

    private static void chime() {
        try {
            ToneGenerator tg = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80);
            tg.startTone(ToneGenerator.TONE_PROP_ACK, 400);
            ui.postDelayed(tg::release, 800);
        } catch (Exception ignored) {
        }
    }

    private static void play(Context c, File audio, int durSec) {
        try {
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_INSTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
            player.setDataSource(c, Uri.fromFile(audio));
            player.setOnCompletionListener(mp -> ui.postDelayed(Popup::dismiss, 3000));
            player.prepare();
            player.start();
            ui.postDelayed(Popup::dismiss, Math.max(120, durSec) * 1000L);
        } catch (Exception e) {
            ui.postDelayed(Popup::dismiss, 8000);
        }
    }
}
