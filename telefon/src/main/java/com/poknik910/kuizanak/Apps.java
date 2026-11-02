package com.poknik910.kuizanak;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;

/** Kumpulan aplikasi yang dikunci, dan aplikasi sistem yang dilindungi dengan PIN. */
final class Apps {
    static final String[] GROUPS = {"youtube", "tiktok", "facebook", "roblox", "playstore", "shopee"};
    static final String[] NAMES = {"YouTube", "TikTok", "Facebook", "Roblox", "Play Store", "Shopee"};
    static final int[] COLORS = {0xFFE8443B, 0xFF20D5EC, 0xFF3B6FE0, 0xFF9AA5B1, 0xFF01875F, 0xFFEE4D2D};
    static final String[] LETTERS = {"Y", "T", "f", "R", "P", "S"};

    private static final String[][] PKGS = {
            {"com.google.android.youtube", "app.revanced.android.youtube", "com.vanced.android.youtube"},
            {"com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go", "com.ss.android.ugc.tiktok.lite"},
            {"com.facebook.katana", "com.facebook.lite"},
            {"com.roblox.client"},
            {"com.android.vending"},
            {"com.shopee.my", "com.shopee.id", "com.shopee.sg", "com.shopee.ph", "com.shopee.th", "com.shopee.vn", "com.shopee.tw", "com.shopee.br"}
    };

    /** "YouTube, TikTok, Facebook, Roblox, Play Store, Shopee" */
    static String senarai() {
        return String.join(", ", NAMES);
    }

    /** Tetapan dan skrin nyahpasang/pasang aplikasi: perlu PIN bila "Lindungi Tetapan" hidup. */
    private static final String[] PROTECTED = {
            "com.android.settings", "com.google.android.packageinstaller", "com.android.packageinstaller",
            "com.samsung.android.packageinstaller"
    };

    private Apps() {}

    static int index(String group) {
        for (int i = 0; i < GROUPS.length; i++) if (GROUPS[i].equals(group)) return i;
        return 0;
    }

    static String name(String group) { return NAMES[index(group)]; }

    /** Kumpulan bagi pakej, atau null jika tidak dikunci. */
    static String group(String pkg) {
        if (pkg == null) return null;
        for (int i = 0; i < PKGS.length; i++) for (String p : PKGS[i]) if (p.equals(pkg)) return GROUPS[i];
        return null;
    }

    static boolean isProtected(String pkg) {
        for (String p : PROTECTED) if (p.equals(pkg)) return true;
        return false;
    }

    /** Pakej yang dipasang untuk kumpulan ini (yang pertama dijumpai), atau null. */
    static String installed(Context c, String group) {
        PackageManager pm = c.getPackageManager();
        for (String p : PKGS[index(group)]) {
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
