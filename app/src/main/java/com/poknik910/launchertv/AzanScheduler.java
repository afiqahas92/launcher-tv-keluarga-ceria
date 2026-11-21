package com.poknik910.launchertv;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** Jadualkan azan untuk solat seterusnya (Syuruk tiada azan). */
final class AzanScheduler {
    static final String EXTRA_INDEX = "index";

    private AzanScheduler() {}

    static void scheduleNext(Context c) {
        SolatKunci.jadual(c);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(c, AzanReceiver.class);
        PendingIntent old = PendingIntent.getBroadcast(c, 1, i, PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (old != null) am.cancel(old);
        if (!Prefs.bool(c, "azanOn", true)) return;
        Solat.Seterusnya n = Solat.next(c, System.currentTimeMillis() + 1000);
        if (n == null) return;
        i.putExtra(EXTRA_INDEX, n.index);
        PendingIntent pi = PendingIntent.getBroadcast(c, 1, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, n.at, pi);
            } else if (Build.VERSION.SDK_INT >= 23) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, n.at, pi);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, n.at, pi);
            }
        } catch (SecurityException e) {
            am.set(AlarmManager.RTC_WAKEUP, n.at, pi);
        }
    }
}
