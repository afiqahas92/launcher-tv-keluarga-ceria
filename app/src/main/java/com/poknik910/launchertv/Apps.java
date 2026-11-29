package com.poknik910.launchertv;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Senarai aplikasi yang dipasang dan cara membukanya (dengan semakan kunci kuiz). */
final class Apps {
    static final class Entry {
        String pkg;
        String label;
        Drawable banner;
        Drawable icon;
        Intent intent;
    }

    /** Aplikasi popular yang diletak dahulu di deretan utama jika dipasang. */
    private static final String[] UTAMA = {
            "com.google.android.youtube.tv", "com.netflix.ninja", "com.google.android.youtube.tvkids",
            "com.vuclip.viu.tv", "in.startv.hotstar.dplus.tv", "com.amazon.amazonvideo.livingroom",
            "com.spotify.tv.android", "org.smarttube.stable", "com.github.tvbox.osc"};

    private Apps() {}

    static List<Entry> all(Context c) {
        PackageManager pm = c.getPackageManager();
        List<Entry> apps = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String cat : new String[]{Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
            Intent q = new Intent(Intent.ACTION_MAIN).addCategory(cat);
            for (ResolveInfo ri : pm.queryIntentActivities(q, 0)) {
                String pkg = ri.activityInfo.packageName;
                if (pkg.equals(c.getPackageName()) || !seen.add(pkg)) continue;
                Entry e = new Entry();
                e.pkg = pkg;
                e.label = String.valueOf(ri.loadLabel(pm));
                e.banner = ri.activityInfo.loadBanner(pm);
                if (e.banner == null) e.banner = ri.activityInfo.applicationInfo.loadBanner(pm);
                e.icon = ri.loadIcon(pm);
                e.intent = new Intent(Intent.ACTION_MAIN).addCategory(cat)
                        .setComponent(new ComponentName(pkg, ri.activityInfo.name))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                apps.add(e);
            }
        }
        java.util.Collections.sort(apps, (a, b) -> a.label.toLowerCase(Locale.ROOT).compareTo(b.label.toLowerCase(Locale.ROOT)));
        return apps;
    }

    /** Beberapa aplikasi untuk deretan utama home screen. */
    static List<Entry> favourites(Context c, int max) {
        List<Entry> susun = SusunApp.kegemaran(c, max);
        if (susun != null) return susun;
        List<Entry> all = all(c);
        List<Entry> out = new ArrayList<>();
        for (String p : UTAMA) {
            for (Entry e : all) if (e.pkg.equals(p) && out.size() < max) out.add(e);
        }
        for (Entry e : all) {
            if (out.size() >= max) break;
            if (!out.contains(e) && !e.pkg.startsWith("com.android") && !e.pkg.contains("settings")) out.add(e);
        }
        return out;
    }

    /** Buka aplikasi. Jika dikunci dan belum lulus kuiz, tunjuk skrin "Siapa yang menonton?". */
    static void open(Activity a, Entry e) {
        if (Prefs.isLocked(a, e.pkg) && !Prefs.watchAllowed(a, e.pkg)) {
            a.startActivity(new Intent(a, ProfileActivity.class)
                    .putExtra(ProfileActivity.EXTRA_PKG, e.pkg)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return;
        }
        launch(a, e.pkg);
    }

    static void launch(Context c, String pkg) {
        PackageManager pm = c.getPackageManager();
        Intent i = pm.getLeanbackLaunchIntentForPackage(pkg);
        if (i == null) i = pm.getLaunchIntentForPackage(pkg);
        if (i == null) {
            Toast.makeText(c, T.t("Aplikasi tidak dijumpai", "App not found"), Toast.LENGTH_SHORT).show();
            return;
        }
        c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
    }
}
