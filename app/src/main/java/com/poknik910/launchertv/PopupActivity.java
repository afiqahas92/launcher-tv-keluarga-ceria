package com.poknik910.launchertv;

import android.app.Activity;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import java.io.File;

/** Popup mesej (cara ganti bila servis Kunci Kuiz belum dihidupkan). */
public class PopupActivity extends Activity {
    private final Handler h = new Handler(Looper.getMainLooper());
    private MediaPlayer player;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.load(this);
        int dur = getIntent().getIntExtra("dur", 30);
        String audio = getIntent().getStringExtra("audio");
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0x99000000);
        View card = Popup.card(this, getIntent().getStringExtra("title"), getIntent().getStringExtra("text"),
                T.t("OK untuk tutup", "Press OK to close"));
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        root.addView(card, p);
        root.setOnClickListener(v -> finish());
        setContentView(root);
        if (audio != null) {
            try {
                player = MediaPlayer.create(this, Uri.fromFile(new File(audio)));
                player.setOnCompletionListener(mp -> h.postDelayed(this::finish, 3000));
                player.start();
            } catch (Exception ignored) {
                h.postDelayed(this::finish, 8000);
            }
        } else if (dur > 0) {
            h.postDelayed(this::finish, dur * 1000L);
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
            finish();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        h.removeCallbacksAndMessages(null);
        if (player != null) player.release();
    }
}
