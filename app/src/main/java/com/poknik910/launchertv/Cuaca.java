package com.poknik910.launchertv;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;

/** Cuaca dan kualiti udara dari Open-Meteo (percuma, tanpa kunci API). */
final class Cuaca {
    static final class Data {
        int suhu;
        int kod;
        int aqi = -1;
    }

    private Cuaca() {}

    /** Cari koordinat daerah zon (contoh "Klang") sekali sahaja. */
    static void ensureLocation(Context c, String daerah) {
        if (Prefs.str(c, "lat", null) != null) return;
        try {
            String nama = daerah;
            int comma = nama.indexOf(',');
            if (comma > 0) nama = nama.substring(0, comma);
            nama = nama.replace("Daerah", "").replace("Bandaraya", "").trim();
            String url = "https://geocoding-api.open-meteo.com/v1/search?count=1&language=ms&countryCode=MY&name="
                    + URLEncoder.encode(nama, "UTF-8");
            JSONArray r = new JSONObject(Net.get(url)).optJSONArray("results");
            if (r != null && r.length() > 0) {
                JSONObject o = r.getJSONObject(0);
                Prefs.putStr(c, "lat", String.valueOf(o.getDouble("latitude")));
                Prefs.putStr(c, "lon", String.valueOf(o.getDouble("longitude")));
            }
        } catch (Exception ignored) {
        }
    }

    static Data fetch(Context c) {
        String lat = Prefs.str(c, "lat", "3.139");
        String lon = Prefs.str(c, "lon", "101.6869");
        Data d = new Data();
        try {
            JSONObject cur = new JSONObject(Net.get("https://api.open-meteo.com/v1/forecast?latitude=" + lat
                    + "&longitude=" + lon + "&current=temperature_2m,weather_code&timezone=Asia%2FKuala_Lumpur"))
                    .getJSONObject("current");
            d.suhu = (int) Math.round(cur.getDouble("temperature_2m"));
            d.kod = cur.getInt("weather_code");
        } catch (Exception e) {
            return null;
        }
        try {
            JSONObject aq = new JSONObject(Net.get("https://air-quality-api.open-meteo.com/v1/air-quality?latitude="
                    + lat + "&longitude=" + lon + "&current=us_aqi")).getJSONObject("current");
            d.aqi = aq.getInt("us_aqi");
        } catch (Exception ignored) {
        }
        return d;
    }

    static boolean hujan(int kod) {
        return (kod >= 51 && kod <= 67) || (kod >= 80 && kod <= 82) || kod >= 95;
    }

    static String keterangan(int kod) {
        if (kod == 0) return "Cerah";
        if (kod <= 2) return "Sedikit berawan";
        if (kod == 3) return "Mendung";
        if (kod == 45 || kod == 48) return "Berkabus";
        if (kod >= 51 && kod <= 57) return "Hujan renyai";
        if (kod >= 61 && kod <= 63) return "Hujan";
        if (kod >= 64 && kod <= 67) return "Hujan lebat";
        if (kod >= 80 && kod <= 82) return "Hujan lebat";
        if (kod >= 95) return "Ribut petir";
        return "Berawan";
    }

    static String aqiLabel(int aqi) {
        if (aqi < 0) return "";
        if (aqi <= 50) return "Baik";
        if (aqi <= 100) return "Sederhana";
        if (aqi <= 150) return "Tidak sihat (sensitif)";
        if (aqi <= 200) return "Tidak sihat";
        return "Sangat tidak sihat";
    }

    static int aqiColor(int aqi) {
        if (aqi <= 50) return Ui.HIJAU;
        if (aqi <= 100) return Ui.KUNING;
        return Ui.MERAH;
    }
}
