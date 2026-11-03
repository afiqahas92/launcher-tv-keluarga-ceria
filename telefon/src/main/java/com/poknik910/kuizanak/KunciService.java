package com.poknik910.kuizanak;

import android.accessibilityservice.AccessibilityService;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

/**
 * Servis kebolehcapaian "Kunci Kuiz Anak":
 * - YouTube, TikTok, Facebook, Roblox dikunci sehingga anak lulus kuiz
 * - masa main dikira untuk setiap aplikasi; amaran 5 minit sebelum tamat, kemudian dikunci semula
 * - Tetapan & skrin nyahpasang perlu PIN ibu bapa (jika dihidupkan)
 * Ia hanya membaca nama pakej aplikasi di hadapan; tiada kandungan skrin dibaca.
 */
public class KunciService extends AccessibilityService {
    private static final String CH = "masa";
    private static final int NOTI = 1;

    private static KunciService instance;
    private final Handler h = new Handler(Looper.getMainLooper());
    private String fgPkg;
    private String warnedGroup;
    private long lastBounce;

    /** Skrin kunci/kuiz/PIN aplikasi ini sedang dipaparkan: jangan ganggu (kuiz tidak boleh bermula semula). */
    static volatile int skrinKami;

    static boolean running() {
        return instance != null;
    }

    /** Semak serta-merta (contoh: selepas ibu bapa ubah tetapan). */
    static void recheck() {
        if (instance != null) instance.h.post(() -> {
            instance.lastBounce = 0;
            instance.check();
        });
    }

    /** Selepas skrin kami ditutup (contoh: anak tukar aplikasi melalui Terkini), semak semula aplikasi hadapan. */
    static void recheckLater() {
        if (instance != null) instance.h.postDelayed(() -> {
            if (instance == null) return;
            instance.lastBounce = 0;
            instance.check();
        }, 700);
    }

    @Override
    protected void onServiceConnected() {
        instance = this;
        T.load(this);
        h.post(timer);
    }

    @Override
    public void onDestroy() {
        if (instance == this) instance = null;
        h.removeCallbacksAndMessages(null);
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) nm.cancel(NOTI);
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        CharSequence pkg = event.getPackageName();
        if (pkg == null) return;
        String p = pkg.toString();
        if (p.equals(getPackageName())) {
            // Skrin aplikasi ini (kuiz, kunci, PIN) di hadapan: YouTube dan lain-lain bukan lagi aplikasi hadapan.
            fgPkg = p;
            return;
        }
        if (ignore(p)) return;
        if (!p.equals(fgPkg)) {
            fgPkg = p;
            lastBounce = 0;
        }
        check();
    }

    /** Papan kekunci, bar sistem dan aplikasi ini sendiri tidak dikira sebagai aplikasi hadapan. */
    private boolean ignore(String p) {
        return p.equals("com.android.systemui") || p.equals("android")
                || p.contains("inputmethod") || p.contains("keyboard") || p.contains("honeyboard")
                || p.contains("swiftkey");
    }

    private void check() {
        if (fgPkg == null || !Prefs.setupDone(this) || skrinKami > 0 || fgPkg.equals(getPackageName())) return;
        long now = System.currentTimeMillis();
        String g = Apps.group(this, fgPkg);
        if (g == null) {
            if (Prefs.protectSettings(this) && Apps.isProtected(fgPkg) && !Prefs.settingsOpen(this)) {
                bounce(new Intent(this, PinActivity.class).putExtra(PinActivity.EXTRA_MODE, PinActivity.MODE_SETTINGS));
            }
            return;
        }
        if (!Prefs.lockOn(this, g) || Prefs.paused(this)) return;
        if (Prefs.unlockedUntil(this, g) > now) return;
        bounce(new Intent(this, KunciActivity.class).putExtra(KunciActivity.EXTRA_GROUP, g)
                .putExtra(KunciActivity.EXTRA_PKG, fgPkg));
    }

    private void bounce(Intent i) {
        long now = System.currentTimeMillis();
        if (now - lastBounce < 1500) return;
        lastBounce = now;
        try {
            startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
        } catch (Exception ignored) {
        }
    }

    /** Setiap 15 saat: kemas kini pemberitahuan masa, amaran 5 minit, kunci bila masa tamat. */
    private final Runnable timer = new Runnable() {
        @Override
        public void run() {
            try {
                tick();
            } catch (Exception ignored) {
            }
            h.postDelayed(this, 15_000);
        }
    };

    private void tick() {
        long now = System.currentTimeMillis();
        String g = Apps.group(this, fgPkg);
        if (g != null && Prefs.lockOn(this, g) && !Prefs.paused(this)) {
            long left = Prefs.unlockedUntil(this, g) - now;
            if (left > 0 && left <= 5 * 60_000L && !g.equals(warnedGroup)) {
                warnedGroup = g;
                Toast.makeText(this, Apps.name(this, g) + T.t(": masa tinggal 5 minit", ": 5 minutes left"), Toast.LENGTH_LONG).show();
            }
            if (left <= 0) {
                warnedGroup = null;
                check();
            }
        }
        notifyTime(now);
    }

    private void notifyTime(long now) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm == null) return;
        StringBuilder b = new StringBuilder();
        long soonest = Long.MAX_VALUE;
        for (String g : Apps.all(this)) {
            long left = Prefs.unlockedUntil(this, g) - now;
            if (left > 0 && Prefs.lockOn(this, g)) {
                if (b.length() > 0) b.append(" · ");
                b.append(Apps.name(this, g)).append(T.t(" baki ", " ")).append(Apps.minit(left));
                soonest = Math.min(soonest, left);
            }
        }
        if (b.length() == 0) {
            nm.cancel(NOTI);
            return;
        }
        nm.createNotificationChannel(new NotificationChannel(CH, T.t("Masa main", "Play time"), NotificationManager.IMPORTANCE_LOW));
        PendingIntent pi = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(this, CH)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(T.t("Masa main tinggal ", "Play time left: ") + Apps.minit(soonest))
                .setContentText(b.toString())
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(pi)
                .build();
        try {
            nm.notify(NOTI, n);
        } catch (SecurityException ignored) {
        }
    }

    @Override
    public void onInterrupt() {
    }
}
