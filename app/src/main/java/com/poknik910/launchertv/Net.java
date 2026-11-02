package com.poknik910.launchertv;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Muat turun ringkas. Panggil di luar thread utama. */
final class Net {
    private Net() {}

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setConnectTimeout(15000);
        con.setReadTimeout(30000);
        con.setInstanceFollowRedirects(true);
        con.setRequestProperty("User-Agent", "LauncherTVKeluarga");
        return con;
    }

    static String get(String url) throws IOException {
        HttpURLConnection con = open(url);
        con.setRequestProperty("Accept", "application/json");
        try {
            int code = con.getResponseCode();
            if (code != 200) throw new IOException("HTTP " + code);
            try (InputStream in = con.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                return out.toString(StandardCharsets.UTF_8.name());
            }
        } finally {
            con.disconnect();
        }
    }

    /** POST teks (untuk menghantar status ke saluran kawalan jauh). */
    static void post(String url, String body) throws IOException {
        HttpURLConnection con = open(url);
        con.setRequestMethod("POST");
        con.setDoOutput(true);
        try (OutputStream out = con.getOutputStream()) {
            out.write(body.getBytes(StandardCharsets.UTF_8));
        }
        int code = con.getResponseCode();
        con.disconnect();
        if (code >= 300) throw new IOException("HTTP " + code);
    }

    static byte[] bytes(String url) throws IOException {
        HttpURLConnection con = open(url);
        try {
            if (con.getResponseCode() != 200) throw new IOException("HTTP " + con.getResponseCode());
            try (InputStream in = con.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                return out.toByteArray();
            }
        } finally {
            con.disconnect();
        }
    }

    interface Progress {
        void on(long done, long total);
    }

    static void download(String url, File dest, Progress progress) throws IOException {
        HttpURLConnection con = open(url);
        try {
            int code = con.getResponseCode();
            if (code != 200) throw new IOException("HTTP " + code);
            long total = con.getContentLengthLong();
            try (InputStream in = con.getInputStream(); OutputStream out = new FileOutputStream(dest)) {
                byte[] buf = new byte[16384];
                long done = 0;
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    done += n;
                    if (progress != null) progress.on(done, total);
                }
            }
        } finally {
            con.disconnect();
        }
    }
}
