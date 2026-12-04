package com.poknik910.launchertv;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.DisplayMetrics;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Gambar wallpaper yang dihantar dari telefon, disimpan dalam TV. */
final class Wallpaper {
    private Wallpaper() {}

    static File dir(Context c) {
        File d = new File(c.getFilesDir(), "wallpaper");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    static List<File> all(Context c) {
        File[] f = dir(c).listFiles((dir, name) -> !name.startsWith("."));
        List<File> out = new ArrayList<>();
        if (f != null) {
            Arrays.sort(f, (a, b) -> Long.compare(a.lastModified(), b.lastModified()));
            out.addAll(Arrays.asList(f));
        }
        return out;
    }

    /** Pilihan tempoh tukar gambar (minit). 0 = mati. */
    static final int[] SLAID_PILIHAN = {15, 30, 60, 120, 0};

    /** Tempoh tukar gambar semasa (minit). 0 = mati. */
    static long slaidMin(Context c) {
        long v = Prefs.lng(c, "slaidMin", -1);
        if (v >= 0) return v;
        return Prefs.bool(c, "slaid", true) ? 60 : 0;
    }

    /** Gambar yang patut dipaparkan sekarang (tayangan slaid ikut tempoh yang dipilih). */
    static File current(Context c) {
        List<File> all = all(c);
        if (all.isEmpty()) return null;
        long min = slaidMin(c);
        if (min > 0 && all.size() > 1) {
            long slot = System.currentTimeMillis() / (min * 60_000L);
            return all.get((int) (slot % all.size()));
        }
        String chosen = Prefs.str(c, "wallpaper", null);
        if (chosen != null) {
            File f = new File(chosen);
            if (f.exists()) return f;
        }
        return all.get(all.size() - 1);
    }

    static Bitmap load(Context c, File f) {
        if (f == null) return null;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            DisplayMetrics dm = c.getResources().getDisplayMetrics();
            int target = Math.max(dm.widthPixels, dm.heightPixels);
            int sample = 1;
            while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= target) sample *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            return BitmapFactory.decodeFile(f.getAbsolutePath(), o2);
        } catch (Throwable t) {
            return null;
        }
    }
}
