package com.poknik910.launchertv;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Soalan kuiz mengikut umur (tahap KSSR/KSSM). Subjek bergilir mengikut pilihan ibu bapa.
 * Matematik dijana secara rawak; subjek lain dari assets/soalan.json.
 * Soalan yang sudah keluar diingat supaya tidak berulang sehingga semua soalan dalam subjek itu habis.
 */
final class Soalan {
    static final String[] SUBJEK = {"bm", "english", "math", "sains", "arab", "jawi", "pi"};
    private static final String[] NAMA_MS = {"Bahasa Melayu", "Bahasa Inggeris", "Matematik", "Sains", "Bahasa Arab", "Jawi", "Pendidikan Islam"};
    private static final String[] NAMA_EN = {"Malay Language", "English", "Mathematics", "Science", "Arabic", "Jawi", "Islamic Studies"};

    static String nama(String id) {
        for (int i = 0; i < SUBJEK.length; i++) if (SUBJEK[i].equals(id)) return (T.en() ? NAMA_EN : NAMA_MS)[i];
        return id;
    }

    /** Subjek yang dipilih oleh ibu bapa (sekurang-kurangnya satu). */
    static List<String> aktif(Context c) {
        List<String> out = new ArrayList<>();
        for (String s : SUBJEK) if (Prefs.bool(c, "subj_" + s, true)) out.add(s);
        if (out.isEmpty()) out.add("math");
        return out;
    }

    static final class Q {
        String subjek;
        String teks;
        String[] pilihan;
        int jawapan;
    }

    private final Random r = new Random();
    private final Context ctx;
    private final String band;
    private final List<String> subjek;
    private final Map<String, List<Q>> deck = new HashMap<>();
    private final Map<String, Integer> pos = new HashMap<>();
    private final Set<String> mathUsed = new HashSet<>();

    Soalan(Context c, int age) {
        ctx = c.getApplicationContext();
        band = age <= 6 ? "a" : (age <= 9 ? "b" : (age <= 12 ? "c" : (age <= 15 ? "d" : "e")));
        subjek = aktif(c);
        try {
            JSONObject b = new JSONObject(Harian.asset(c, "soalan.json")).getJSONObject(band);
            for (String s : subjek) {
                if (s.equals("math")) continue;
                JSONArray a = b.optJSONArray(s);
                if (a == null) continue;
                Set<String> seen = seen(s);
                List<Q> baru = new ArrayList<>(), lama = new ArrayList<>();
                for (int i = 0; i < a.length(); i++) {
                    JSONObject o = a.getJSONObject(i);
                    JSONArray op = o.getJSONArray("o");
                    String[] opts = new String[op.length()];
                    for (int k = 0; k < op.length(); k++) opts[k] = op.getString(k);
                    Q q = make(s, o.getString("q"), opts, o.optInt("a", 0));
                    (seen.contains(id(q)) ? lama : baru).add(q);
                }
                // Semua soalan sudah keluar: mula pusingan baharu.
                if (baru.isEmpty()) {
                    baru.addAll(lama);
                    lama.clear();
                    Prefs.p(c).edit().remove(seenKey(s)).apply();
                }
                Collections.shuffle(baru, r);
                Collections.shuffle(lama, r);
                baru.addAll(lama);
                deck.put(s, baru);
                pos.put(s, 0);
            }
        } catch (Exception ignored) {
        }
    }

    List<String> subjek() {
        return subjek;
    }

    /** Subjek bagi soalan ke-n (bermula 1). */
    String subjekKe(int n) {
        return subjek.get((n - 1) % subjek.size());
    }

    /** Soalan ke-n (bermula 1). */
    Q get(int n) {
        String s = subjekKe(n);
        if (s.equals("math")) return mathUnik();
        List<Q> list = deck.get(s);
        if (list == null || list.isEmpty()) return mathUnik();
        int p = pos.get(s);
        if (p >= list.size()) {
            Collections.shuffle(list, r);
            p = 0;
        }
        pos.put(s, p + 1);
        Q q = list.get(p);
        tandaSudahKeluar(q);
        return shuffled(q);
    }

    private Q mathUnik() {
        Q q = math();
        for (int i = 0; i < 30 && mathUsed.contains(q.teks); i++) q = math();
        mathUsed.add(q.teks);
        return q;
    }

    private String seenKey(String s) {
        return "seen_" + band + "_" + s;
    }

    private Set<String> seen(String s) {
        return new HashSet<>(Prefs.p(ctx).getStringSet(seenKey(s), new HashSet<>()));
    }

    private void tandaSudahKeluar(Q q) {
        Set<String> set = seen(q.subjek);
        set.add(id(q));
        Prefs.p(ctx).edit().putStringSet(seenKey(q.subjek), set).apply();
    }

    private static String id(Q q) {
        return Integer.toHexString((q.teks + "|" + q.pilihan[q.jawapan]).hashCode());
    }

    private Q make(String subjek, String teks, String[] opts, int ans) {
        Q q = new Q();
        q.subjek = subjek;
        q.teks = teks;
        q.pilihan = opts;
        q.jawapan = ans;
        return q;
    }

    private Q shuffled(Q q) {
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < q.pilihan.length; i++) idx.add(i);
        Collections.shuffle(idx, r);
        Q out = make(q.subjek, q.teks, new String[q.pilihan.length], 0);
        for (int i = 0; i < idx.size(); i++) {
            out.pilihan[i] = q.pilihan[idx.get(i)];
            if (idx.get(i) == q.jawapan) out.jawapan = i;
        }
        return out;
    }

    // ---------------------------------------------------------------- Matematik

    private int rnd(int lo, int hi) {
        return lo + r.nextInt(hi - lo + 1);
    }

    private Q numeric(String teks, int ans, int spread) {
        LinkedHashSet<Integer> set = new LinkedHashSet<>();
        set.add(ans);
        int guard = 0;
        while (set.size() < 4 && guard++ < 100) {
            int d = rnd(1, Math.max(2, spread));
            int v = r.nextBoolean() ? ans + d : ans - d;
            if (v >= 0 || ans < 0) set.add(v);
        }
        int k = 1;
        while (set.size() < 4) set.add(ans + spread + k++);
        String[] opts = new String[4];
        int i = 0;
        for (Integer v : set) opts[i++] = String.valueOf(v);
        return shuffled(make("math", teks, opts, 0));
    }

    private Q math() {
        switch (band) {
            case "a": {
                if (r.nextBoolean()) {
                    int a = rnd(1, 5), b = rnd(1, 5);
                    return numeric(a + " + " + b + " = ?", a + b, 2);
                }
                int a = rnd(4, 10), b = rnd(1, a - 1);
                return numeric(a + " − " + b + " = ?", a - b, 2);
            }
            case "b": {
                int t = r.nextInt(3);
                if (t == 0) {
                    int a = rnd(2, 9), b = rnd(2, 9);
                    return numeric(a + " × " + b + " = ?", a * b, 6);
                } else if (t == 1) {
                    int a = rnd(12, 60), b = rnd(10, 39);
                    return numeric(a + " + " + b + " = ?", a + b, 10);
                }
                int b = rnd(2, 9), ans = rnd(2, 9);
                return numeric((b * ans) + " ÷ " + b + " = ?", ans, 3);
            }
            case "c": {
                int t = r.nextInt(4);
                if (t == 0) {
                    int den = new int[]{2, 4, 5, 10}[r.nextInt(4)];
                    int num = rnd(1, den - 1);
                    int m = rnd(2, 10) * den;
                    return numeric(num + "/" + den + T.t(" daripada ", " of ") + m + " = ?", m / den * num, 6);
                } else if (t == 1) {
                    int p = new int[]{10, 20, 25, 50, 75}[r.nextInt(5)];
                    int base = rnd(2, 9) * 100;
                    return numeric(p + T.t("% daripada ", "% of ") + base + " = ?", base * p / 100, 50);
                } else if (t == 2) {
                    int a = rnd(12, 49), b = rnd(3, 9);
                    return numeric(a + " × " + b + " = ?", a * b, 20);
                }
                int b = rnd(3, 12), ans = rnd(11, 40);
                return numeric((b * ans) + " ÷ " + b + " = ?", ans, 5);
            }
            case "d": {
                int t = r.nextInt(3);
                if (t == 0) {
                    int a = rnd(2, 6), x = rnd(1, 12), b = rnd(1, 20);
                    return numeric(T.t("Jika ", "If ") + a + "x + " + b + " = " + (a * x + b) + T.t(", berapakah x?", ", what is x?"), x, 4);
                } else if (t == 1) {
                    int a = rnd(-15, -2), b = rnd(3, 20);
                    return numeric("(" + a + ") + " + b + " = ?", a + b, 6);
                }
                int n = rnd(4, 15);
                return numeric(n + "² = ?", n * n, 15);
            }
            default: {
                int t = r.nextInt(3);
                if (t == 0) {
                    int k = rnd(2, 9);
                    String[] opts = {"x = ±" + k, "x = " + (k * k), "x = " + k + T.t(" sahaja", " only"), "x = ±" + (k * k)};
                    return shuffled(make("math", T.t("Selesaikan x² − ", "Solve x² − ") + (k * k) + " = 0", opts, 0));
                } else if (t == 1) {
                    int n = rnd(1, 6);
                    return numeric("log₁₀ " + pow10(n) + " = ?", n, 2);
                }
                int a = rnd(2, 6), n = rnd(2, 5);
                int coef = a * n;
                String[] opts = {coef + "x" + sup(n - 1), a + "x" + sup(n - 1), coef + "x" + sup(n), (a + n) + "x" + sup(n - 1)};
                return shuffled(make("math", T.t("Jika y = ", "If y = ") + a + "x" + sup(n) + ", dy/dx = ?", opts, 0));
            }
        }
    }

    private static String pow10(int n) {
        StringBuilder b = new StringBuilder("1");
        for (int i = 0; i < n; i++) b.append('0');
        return b.toString();
    }

    private static String sup(int n) {
        if (n == 1) return "";
        String[] s = {"⁰", "¹", "²", "³", "⁴", "⁵", "⁶", "⁷", "⁸", "⁹"};
        return n < 10 ? s[n] : "^" + n;
    }
}
