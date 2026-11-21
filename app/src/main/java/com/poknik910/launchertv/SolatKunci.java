package com.poknik910.launchertv;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Kunci TV semasa masuk waktu solat. Tetapan dikawal oleh admin. */
final class SolatKunci {
    static final String ON = "skOn";        // hidup / mati
    static final String MINIT = "skMinit";  // tempoh kunci (minit)
    static final String SAMPAI = "skSampai"; // kunci tamat pada (ms)
    static final String MULA = "skMula";    // waktu solat bermula (ms)
    static final String INDEX = "skIndex";  // waktu solat mana
    static final String TUNGGU = "skTunggu"; // tunggu azan habis dulu
    private static final long MAKS_AZAN = 6 * 60000L;
    private static long lastLaunch;

    private SolatKunci() {}

    static boolean hidup(Context c) { return Prefs.bool(c, ON, true); }

    static int minit(Context c) { return Prefs.num(c, MINIT, 15); }

    /** Kunci sedang berkuat kuasa? */
    static boolean aktif(Context c) {
        if (c == null || !hidup(c) || !Prefs.setupDone(c)) return false;
        long now = System.currentTimeMillis();
        long sampai = Prefs.lng(c, SAMPAI, 0L);
        if (now >= sampai) return false;
        if (Prefs.bool(c, TUNGGU, false) && now < Prefs.lng(c, MULA, 0L) + MAKS_AZAN) return false;
        return true;
    }

    static long bakiMs(Context c) {
        return Math.max(0L, Prefs.lng(c, SAMPAI, 0L) - System.currentTimeMillis());
    }

    static void batal(Context c) {
        Prefs.putLng(c, SAMPAI, 0L);
        Prefs.putBool(c, TUNGGU, false);
    }

    /** Jadualkan penggera untuk waktu solat seterusnya. Dipanggil bersama AzanScheduler. */
    static void jadual(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            Intent i = new Intent(c, SolatKunciReceiver.class);
            PendingIntent lama = PendingIntent.getBroadcast(c, 7, i, PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
            if (lama != null) am.cancel(lama);
            if (!hidup(c)) return;
            Solat.Seterusnya n = Solat.next(c, System.currentTimeMillis() + 1000);
            if (n == null) return;
            i.putExtra("index", n.index).putExtra("at", n.at);
            PendingIntent pi = PendingIntent.getBroadcast(c, 7, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            try {
                if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, n.at, pi);
                } else if (Build.VERSION.SDK_INT >= 23) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, n.at, pi);
                } else {
                    am.setExact(AlarmManager.RTC_WAKEUP, n.at, pi);
                }
            } catch (SecurityException e) {
                am.set(AlarmManager.RTC_WAKEUP, n.at, pi);
            }
        } catch (Exception ignored) {
        }
    }

    /** Masuk waktu solat: mulakan kunci. */
    static void masukWaktu(Context c, int index, long at) {
        if (!hidup(c) || !Prefs.setupDone(c)) return;
        if (at <= 0) at = System.currentTimeMillis();
        boolean azan = Prefs.bool(c, "azanOn", true);
        Prefs.putLng(c, MULA, at);
        Prefs.putLng(c, SAMPAI, at + minit(c) * 60000L);
        Prefs.putNum(c, INDEX, index);
        Prefs.putBool(c, TUNGGU, azan);
        if (!azan) tunjuk(c);
    }

    /** Dipanggil apabila skrin azan ditutup. */
    static void selepasAzan(Context c) {
        try {
            Prefs.putBool(c, TUNGGU, false);
            if (aktif(c)) tunjuk(c);
        } catch (Exception ignored) {
        }
    }

    /** Dipanggil oleh KunciService setiap kali aplikasi bertukar. true = sudah dikunci. */
    static boolean semakServis(Context c) {
        try {
            if (!aktif(c) || SolatKunciActivity.dipapar) return false;
            tunjuk(c);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Dipanggil apabila skrin utama launcher dibuka. */
    static void semakSkrinUtama(Activity a) {
        try {
            if (aktif(a) && !SolatKunciActivity.dipapar) tunjuk(a);
        } catch (Exception ignored) {
        }
    }

    static void tunjuk(Context c) {
        long now = System.currentTimeMillis();
        if (now - lastLaunch < 1500) return;
        lastLaunch = now;
        Intent i = new Intent(c, SolatKunciActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (!KunciService.startFromService(i)) {
            try { c.startActivity(i); } catch (Exception ignored) {}
        }
    }

    // ---------- Tetapan dalam Panel Admin ----------

    static void tambahTetapan(final Activity a, LinearLayout list) {
        try {
            TextView tajuk = Ui.text(a, T.t("Kunci waktu solat", "Prayer time lock"), 13.0f, Ui.KUNING, true);
            tajuk.setPadding(0, Ui.dp(a, 18.0f), 0, Ui.dp(a, 8.0f));
            list.addView(tajuk);

            LinearLayout kad = Ui.vbox(a);
            kad.setBackground(Ui.round(a, Ui.KAD, 14.0f));
            kad.setPadding(Ui.dp(a, 20.0f), Ui.dp(a, 16.0f), Ui.dp(a, 20.0f), Ui.dp(a, 16.0f));
            list.addView(kad, Ui.lpm(a, -1, -2, 0f, 0f, 0f, 10f));

            LinearLayout b1 = Ui.hbox(a);
            LinearLayout teks = Ui.vbox(a);
            teks.addView(Ui.text(a, T.t("Kunci TV bila masuk waktu solat", "Lock the TV at prayer time"), 16.0f, Ui.TEKS, true));
            final TextView status = Ui.text(a, "", 13.0f, Ui.PUDAR, false);
            teks.addView(status);
            b1.addView(teks, new LinearLayout.LayoutParams(0, -2, 1.0f));
            final Button suis = Ui.button(a, "", false);
            suis.setTextSize(14.0f);
            b1.addView(suis);
            kad.addView(b1);

            LinearLayout b2 = Ui.hbox(a);
            b2.setPadding(0, Ui.dp(a, 12.0f), 0, 0);
            b2.addView(Ui.text(a, T.t("Tempoh kunci", "Lock duration"), 16.0f, Ui.TEKS, true), new LinearLayout.LayoutParams(0, -2, 1.0f));
            Button tolak = Ui.button(a, "−", false);
            tolak.setTextSize(20.0f);
            final TextView nilai = Ui.text(a, "", 18.0f, Ui.TEKS, true);
            nilai.setGravity(17);
            Button tambah = Ui.button(a, "+", false);
            tambah.setTextSize(20.0f);
            b2.addView(tolak, Ui.lpm(a, Ui.dp(a, 56f), -2, 0f, 0f, 0f, 0f));
            b2.addView(nilai, Ui.lpm(a, Ui.dp(a, 110f), -2, 0f, 0f, 0f, 0f));
            b2.addView(tambah, Ui.lpm(a, Ui.dp(a, 56f), -2, 0f, 0f, 0f, 0f));
            kad.addView(b2);

            final Runnable lukis = () -> {
                {
                    boolean on = hidup(a);
                    int m = minit(a);
                    suis.setText(on ? T.t("HIDUP", "ON") : T.t("MATI", "OFF"));
                    suis.setTextColor(on ? Ui.HIJAU : Ui.MERAH);
                    status.setText(on
                            ? T.t("HIDUP · TV dikunci " + m + " minit setiap kali masuk waktu Subuh, Zohor, Asar, Maghrib dan Isyak",
                                  "ON · TV locks for " + m + " minutes at every Fajr, Dhuhr, Asr, Maghrib and Isha")
                            : T.t("DIMATIKAN · TV tidak dikunci semasa waktu solat", "OFF · TV is not locked at prayer time"));
                    nilai.setText(m + T.t(" minit", " min"));
                }
            };
            suis.setOnClickListener(v -> {
                boolean on = !hidup(a);
                Prefs.putBool(a, ON, on);
                if (!on) batal(a);
                jadual(a);
                lukis.run();
            });
            tolak.setOnClickListener(v -> {
                Prefs.putNum(a, MINIT, Math.max(5, minit(a) - 5));
                lukis.run();
            });
            tambah.setOnClickListener(v -> {
                Prefs.putNum(a, MINIT, Math.min(60, minit(a) + 5));
                lukis.run();
            });
            lukis.run();

            TextView t2 = Ui.text(a, T.t("Skrin utama", "Home screen"), 13.0f, Ui.KUNING, true);
            t2.setPadding(0, Ui.dp(a, 18.0f), 0, Ui.dp(a, 8.0f));
            list.addView(t2);
            LinearLayout kad2 = Ui.hbox(a);
            kad2.setBackground(Ui.round(a, Ui.KAD, 14.0f));
            kad2.setPadding(Ui.dp(a, 20.0f), Ui.dp(a, 16.0f), Ui.dp(a, 20.0f), Ui.dp(a, 16.0f));
            LinearLayout tk = Ui.vbox(a);
            tk.addView(Ui.text(a, T.t("Susun app di baris bawah", "Arrange the bottom app row"), 16.0f, Ui.TEKS, true));
            tk.addView(Ui.text(a, T.t("Pilih app kegemaran dan alih kedudukannya. Boleh juga tekan lama pada app di skrin utama.", "Pick favourite apps and move them. You can also long-press an app on the home screen."), 13.0f, Ui.PUDAR, false));
            kad2.addView(tk, new LinearLayout.LayoutParams(0, -2, 1.0f));
            Button susun = Ui.button(a, T.t("Susun", "Arrange"), false);
            susun.setTextSize(14.0f);
            susun.setOnClickListener(v -> SusunApp.buka(a));
            kad2.addView(susun);
            list.addView(kad2, Ui.lpm(a, -1, -2, 0f, 0f, 0f, 10f));
        } catch (Exception ignored) {
        }
    }
}
