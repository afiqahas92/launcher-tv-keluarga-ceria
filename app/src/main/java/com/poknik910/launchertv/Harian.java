package com.poknik910.launchertv;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Calendar;

/** Hadis dan ayat harian dari fail assets (boleh ditambah tanpa ubah kod). */
final class Harian {
    private Harian() {}

    static String asset(Context c, String name) {
        try (InputStream in = c.getAssets().open(name)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toString(StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            return "[]";
        }
    }

    private static JSONObject pick(Context c, String file) {
        try {
            JSONArray a = new JSONArray(asset(c, file));
            if (a.length() == 0) return null;
            int day = Solat.now().get(Calendar.DAY_OF_YEAR);
            return a.getJSONObject(day % a.length());
        } catch (Exception e) {
            return null;
        }
    }

    static JSONObject hadis(Context c) {
        return pick(c, "hadis.json");
    }

    static JSONObject ayat(Context c) {
        return pick(c, "ayat.json");
    }
}
