package com.poknik910.launchertv;

import android.content.Context;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Semak kemas kini dari folder Google Drive awam "Launcher TV Keluarga - Kemas Kini"
 * (menggantikan GitHub). Setiap versi baru ialah fail bernama launcher-tv-keluarga-X.Y.Z.apk.
 */
final class DriveUpdater {
    static final String FOLDER = "16rpTCB5PkLYgK-ijtkUFH_iMIGYfV54i";
    static final String SENARAI = "https://drive.google.com/embeddedfolderview?id=" + FOLDER;
    private static final long SELANG = 12L * 60 * 60 * 1000;
    private static final Pattern ENTRI = Pattern.compile(
            "file/d/([A-Za-z0-9_-]+)/view[^>]*>(?:(?!file/d/).)*?flip-entry-title\">launcher[ _-]*tv[ _-]*keluarga[ _-]*v?(\\d+\\.\\d+\\.\\d+)[^<]*\\.apk<",
            Pattern.DOTALL | Pattern.CASE_INSENSITIVE);

    private DriveUpdater() {}

    static Updater.Release check(Context c, boolean paksa) {
        long now = System.currentTimeMillis();
        if (!paksa && now - Prefs.lng(c, "updateCheckedAt", 0L) < SELANG) {
            return Updater.cached(c);
        }
        try {
            String html = Net.get(SENARAI);
            Prefs.putLng(c, "updateCheckedAt", now);
            String terbaik = null, id = null;
            Matcher m = ENTRI.matcher(html);
            while (m.find()) {
                String v = m.group(2);
                if (terbaik == null || Updater.newer(v, terbaik)) { terbaik = v; id = m.group(1); }
            }
            String kini = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
            if (terbaik != null && Updater.newer(terbaik, kini)) {
                Prefs.putStr(c, "updVersion", terbaik);
                Prefs.putStr(c, "updNotes", T.t("Versi baru Launcher TV Keluarga " + terbaik + " sudah tersedia.",
                        "Launcher TV Keluarga " + terbaik + " is available."));
                Prefs.putStr(c, "updUrl", "https://drive.usercontent.google.com/download?id=" + id + "&export=download&confirm=t");
            } else {
                Prefs.putStr(c, "updVersion", null);
            }
        } catch (Throwable ignored) {
        }
        return Updater.cached(c);
    }
}
