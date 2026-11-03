package com.poknik910.kuizanak;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Aplikasi yang dikunci: 6 kumpulan asal, ditambah aplikasi lain yang dipilih oleh ibu bapa.
 * Kumpulan aplikasi tambahan dinamakan "app:<nama pakej>".
 */
final class Apps {
    static final String[] GROUPS = {"youtube", "tiktok", "facebook", "roblox", "playstore", "shopee"};
    static final String[] NAMES = {"YouTube", "TikTok", "Facebook", "Roblox", "Play Store", "Shopee"};
    static final int[] COLORS = {0xFFE8443B, 0xFF20D5EC, 0xFF3B6FE0, 0xFF9AA5B1, 0xFF01875F, 0xFFEE4D2D};
    static final String[] LETTERS = {"Y", "T", "f", "R", "P", "S"};
    private static final int[] WARNA_LAIN = {0xFF8E7CC3, 0xFFC27BA0, 0xFF6FA8DC, 0xFF93C47D, 0xFFE69138, 0xFF76A5AF};
    private static final String CUSTOM = "customApps";
    static final String PREFIX = "app:";

    private static final String[][] PKGS = {
            {"com.google.android.youtube", "app.revanced.android.youtube", "com.vanced.android.youtube"},
            {"com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go", "com.ss.android.ugc.tiktok.lite"},
            {"com.facebook.katana", "com.facebook.lite"},
            {"com.roblox.client"},
            {"com.android.vending"},
            {"com.shopee.my", "com.shopee.id", "com.shopee.sg", "com.shopee.ph", "com.shopee.th", "com.shopee.vn", "com.shopee.tw", "com.shopee.br"}
    };

    /** Tetapan dan skrin nyahpasang/pasang aplikasi: perlu PIN bila "Lindungi Tetapan" hidup. */
    private static final String[] PROTECTED = {
            "com.android.settings", "com.google.android.packageinstaller", "com.android.packageinstaller",
            "com.samsung.android.packageinstaller"
    };

    private Apps() {}

    private static int index(String group) {
        for (int i = 0; i < GROUPS.length; i++) if (GROUPS[i].equals(group)) return i;
        return -1;
    }

    static boolean custom(String group) {
        return group != null && group.startsWith(PREFIX);
    }

    // ---------------------------------------------------------------- aplikasi tambahan

    static List<String> customPkgs(Context c) {
        List<String> out = new ArrayList<>(Prefs.p(c).getStringSet(CUSTOM, new HashSet<>()));
        java.util.Collections.sort(out);
        return out;
    }

    static void addCustom(Context c, String pkg) {
        Set<String> s = new HashSet<>(Prefs.p(c).getStringSet(CUSTOM, new HashSet<>()));
        s.add(pkg);
        Prefs.p(c).edit().putStringSet(CUSTOM, s).apply();
    }

    static void removeCustom(Context c, String pkg) {
        Set<String> s = new HashSet<>(Prefs.p(c).getStringSet(CUSTOM, new HashSet<>()));
        s.remove(pkg);
        Prefs.p(c).edit().putStringSet(CUSTOM, s).remove("lock_" + PREFIX + pkg).remove("until_" + PREFIX + pkg).apply();
    }

    /** Pakej yang sudah dikunci (kumpulan asal atau tambahan). */
    static boolean alreadyLocked(Context c, String pkg) {
        for (String[] g : PKGS) for (String p : g) if (p.equals(pkg)) return true;
        return customPkgs(c).contains(pkg);
    }

    // ---------------------------------------------------------------- semua kumpulan

    /** Kumpulan asal diikuti aplikasi tambahan. */
    static List<String> all(Context c) {
        List<String> out = new ArrayList<>();
        for (String g : GROUPS) out.add(g);
        for (String p : customPkgs(c)) out.add(PREFIX + p);
        return out;
    }

    static String name(Context c, String group) {
        int i = index(group);
        if (i >= 0) return NAMES[i];
        if (custom(group)) return label(c, group.substring(PREFIX.length()));
        return group;
    }

    static String letter(Context c, String group) {
        int i = index(group);
        if (i >= 0) return LETTERS[i];
        String n = name(c, group);
        return n.isEmpty() ? "?" : n.substring(0, 1).toUpperCase();
    }

    static int color(String group) {
        int i = index(group);
        if (i >= 0) return COLORS[i];
        return WARNA_LAIN[Math.abs(group.hashCode()) % WARNA_LAIN.length];
    }

    static String label(Context c, String pkg) {
        try {
            PackageManager pm = c.getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            return String.valueOf(pm.getApplicationLabel(ai));
        } catch (Exception e) {
            return pkg;
        }
    }

    /** "YouTube, TikTok, ..." termasuk aplikasi tambahan. */
    static String senarai(Context c) {
        StringBuilder b = new StringBuilder();
        for (String g : all(c)) {
            if (b.length() > 0) b.append(", ");
            b.append(name(c, g));
        }
        return b.toString();
    }

    /** Kumpulan bagi pakej, atau null jika tidak dikunci. */
    static String group(Context c, String pkg) {
        if (pkg == null) return null;
        for (int i = 0; i < PKGS.length; i++) for (String p : PKGS[i]) if (p.equals(pkg)) return GROUPS[i];
        if (customPkgs(c).contains(pkg)) return PREFIX + pkg;
        return null;
    }

    static boolean isProtected(String pkg) {
        for (String p : PROTECTED) if (p.equals(pkg)) return true;
        return false;
    }

    /** Pakej yang dipasang untuk kumpulan ini (yang pertama dijumpai), atau null. */
    static String installed(Context c, String group) {
        PackageManager pm = c.getPackageManager();
        String[] list = custom(group) ? new String[]{group.substring(PREFIX.length())} : PKGS[Math.max(0, index(group))];
        for (String p : list) {
            try {
                pm.getPackageInfo(p, 0);
                return p;
            } catch (PackageManager.NameNotFoundException ignored) {
            }
        }
        return null;
    }

    static void launch(Context c, String pkg) {
        if (pkg == null) return;
        Intent i = c.getPackageManager().getLaunchIntentForPackage(pkg);
        if (i != null) c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    static void home(Context c) {
        c.startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    static String minit(long ms) {
        long m = Math.max(1, (ms + 59_999) / 60_000);
        return m + T.t(" minit", " min");
    }
}
