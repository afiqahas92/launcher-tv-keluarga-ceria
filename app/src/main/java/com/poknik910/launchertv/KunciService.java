package com.poknik910.launchertv;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

/**
 * Servis kebolehcapaian "Kunci Kuiz":
 * - butang Home sentiasa ke Launcher TV Keluarga (Google TV tidak membenarkan tukar launcher)
 * - YouTube/Netflix dikunci walau dibuka dari mana-mana (suara, butang remote, home asal)
 * - amaran 5 minit sebelum masa tonton tamat, kemudian kunci semula
 * - menutup paparan TV (auto-off)
 * - selepas TV dihidupkan semula dari tidur, kembali ke launcher ini jika home asal yang muncul
 */
public class KunciService extends AccessibilityService {
    private static final String[] HOME_ASAL = {"com.google.android.apps.tv.launcherx", "com.google.android.tvlauncher",
            "com.google.android.leanbacklauncher"};
    private static final long BOOT_GRACE_MS = 3 * 60_000L;

    private static KunciService instance;
    private final Handler h = new Handler(Looper.getMainLooper());
    private String fgPkg;
    private long fgSince;
    private boolean warned;
    private long lastBounce;
    private int tick;
    private String lastWinPkg;

    /** Bila skrin hidup semula, Google TV biasanya memaparkan home asalnya. Semak dan kembali ke launcher ini. */
    private final BroadcastReceiver skrinHidup = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            h.removeCallbacks(semakBangun);
            h.postDelayed(semakBangun, 1500);
            h.postDelayed(semakBangun, 4000);
            h.postDelayed(semakBangun, 8000);
        }
    };

    private final Runnable semakBangun = () -> {
        if (lastWinPkg != null && isHome(lastWinPkg)) goHome();
    };

    /** Pakej aplikasi yang sedang dibuka di TV (untuk status kawalan telefon). */
    static String currentApp() {
        return instance == null ? null : instance.fgPkg;
    }

    /** Kunci serta-merta: jika YouTube/Netflix sedang dibuka, terus tunjuk skrin kuiz. */
    static void lockNow() {
        if (instance != null) instance.h.post(() -> {
            instance.lastBounce = 0;
            instance.checkLock();
        });
    }

    static long appSince() {
        return instance == null ? 0 : instance.fgSince;
    }

    static android.content.Context context() {
        return instance;
    }

    static boolean running() {
        return instance != null;
    }

    /** Tutup paparan TV. Perlu Android 9 ke atas. */
    static boolean sleep() {
        if (instance == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false;
        return instance.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
    }

    /** Buka aktiviti dari latar (servis kebolehcapaian dibenarkan berbuat begini). */
    static boolean startFromService(Intent i) {
        if (instance == null) return false;
        try {
            instance.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    protected void onServiceConnected() {
        instance = this;
        T.load(this);
        if (SystemClock.elapsedRealtime() < BOOT_GRACE_MS) goHome();
        h.post(timer);
        try {
            IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_ON);
            f.addAction(Intent.ACTION_USER_PRESENT);
            registerReceiver(skrinHidup, f);
        } catch (Exception ignored) {
        }
        ControlServer.ensure(this);
    }

    @Override
    public void onDestroy() {
        if (instance == this) instance = null;
        h.removeCallbacksAndMessages(null);
        try {
            unregisterReceiver(skrinHidup);
        } catch (Exception ignored) {
        }
        super.onDestroy();
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        if (Popup.isShowing() && (event.getKeyCode() == KeyEvent.KEYCODE_DPAD_CENTER
                || event.getKeyCode() == KeyEvent.KEYCODE_ENTER || event.getKeyCode() == KeyEvent.KEYCODE_BACK)) {
            if (event.getAction() == KeyEvent.ACTION_UP) Popup.dismiss();
            return true;
        }
        if (event.getKeyCode() != KeyEvent.KEYCODE_HOME) return false;
        if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled()) goHome();
        return true;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        CharSequence pkg = event.getPackageName();
        CharSequence cls = event.getClassName();
        if (pkg == null || cls == null) return;
        String p = pkg.toString();
        String c = cls.toString();
        lastWinPkg = p;

        if (isHome(p)) {
            // Sesetengah TV tidak membenarkan semakan aktiviti home asal, jadi terima juga nama kelas "...Activity".
            if (Prefs.setupDone(this) && (isActivity(p, c) || c.endsWith("Activity"))) goHome();
            return;
        }
        if (!isActivity(p, c)) return;
        if (!p.equals(fgPkg)) {
            warned = false;
            fgSince = System.currentTimeMillis();
            fgPkg = p;
        }
        checkLock();
    }

    private void checkLock() {
        if (SolatKunci.semakServis(this)) return;
        if (fgPkg == null || !Prefs.setupDone(this)) return;
        if (Prefs.isLocked(this, fgPkg) && !Prefs.watchAllowed(this, fgPkg)) {
            long now = System.currentTimeMillis();
            if (now - lastBounce < 1500) return;
            lastBounce = now;
            startActivity(new Intent(this, ProfileActivity.class)
                    .putExtra(ProfileActivity.EXTRA_PKG, fgPkg)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
        }
    }

    /** Semak setiap 20 saat: amaran 5 minit, kemudian kunci bila masa tonton tamat. */
    private final Runnable timer = new Runnable() {
        @Override
        public void run() {
            try {
                if (fgPkg != null && Prefs.isLocked(KunciService.this, fgPkg)
                        && !Prefs.bool(KunciService.this, "adminSession", false)
                        && Prefs.lng(KunciService.this, "pauseUntil", 0) < System.currentTimeMillis()) {
                    long left = Prefs.lng(KunciService.this, KunciAppLain.ada(KunciService.this, fgPkg) ? KunciAppLain.kunciMasa(fgPkg) : "unlockUntil", 0) - System.currentTimeMillis();
                    if (left > 0 && left <= 5 * 60_000L && !warned) {
                        warned = true;
                        Toast.makeText(KunciService.this, T.t("Masa tonton tinggal 5 minit", "5 minutes of watch time left"), Toast.LENGTH_LONG).show();
                    }
                    if (left <= 0) checkLock();
                }
            } catch (Exception ignored) {
            }
            h.postDelayed(this, 20_000);
        }
    };

    private static boolean isHome(String pkg) {
        for (String home : HOME_ASAL) if (home.equals(pkg)) return true;
        return false;
    }

    private boolean isActivity(String pkg, String cls) {
        try {
            getPackageManager().getActivityInfo(new ComponentName(pkg, cls), 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private long lastHome;

    private void goHome() {
        long now = SystemClock.elapsedRealtime();
        if (now - lastHome < 800) return;
        lastHome = now;
        startActivity(new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
    }

    @Override
    public void onInterrupt() {
    }
}
