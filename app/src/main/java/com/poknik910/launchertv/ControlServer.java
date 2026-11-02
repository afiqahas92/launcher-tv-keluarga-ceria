package com.poknik910.launchertv;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import fi.iki.elonen.NanoHTTPD;

/**
 * Kawalan ibu bapa dari telefon melalui Wi-Fi rumah (port 8081), tanpa aplikasi di telefon.
 * Telefon baru mesti diluluskan oleh admin di TV dengan PIN sebelum boleh mengawal apa-apa.
 */
final class ControlServer extends NanoHTTPD {
    static final int PORT = 8081;
    private static ControlServer running;

    static final class Request {
        String id, name, code, token;
        boolean rejected;
        long at;
    }

    private static final Map<String, Request> pending = new HashMap<>();
    private final Context c;

    private ControlServer(Context c) {
        super(PORT);
        this.c = c.getApplicationContext();
    }

    /** Mulakan pelayan sekali sahaja (dipanggil dari servis Kunci Kuiz dan home screen). */
    static synchronized void ensure(Context c) {
        if (!Lesen.aktif(c)) return;
        if (running != null && running.isAlive()) return;
        try {
            ControlServer s = new ControlServer(c);
            s.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true);
            running = s;
        } catch (Exception ignored) {
        }
    }

    // ------------------------------------------------------------------ kelulusan

    static synchronized Request request(String id) {
        return pending.get(id);
    }

    /** Dipanggil oleh ApproveActivity selepas PIN admin betul. */
    static synchronized void approve(Context c, String id) {
        Request r = pending.get(id);
        if (r == null) return;
        r.token = Prefs.randomHex(16);
        try {
            JSONArray a = new JSONArray(Prefs.str(c, "phones", "[]"));
            JSONObject o = new JSONObject();
            o.put("name", r.name);
            o.put("hash", Prefs.sha("tok" + r.token));
            o.put("at", System.currentTimeMillis());
            a.put(o);
            Prefs.putStr(c, "phones", a.toString());
        } catch (Exception ignored) {
        }
    }

    static synchronized void reject(String id) {
        Request r = pending.get(id);
        if (r != null) r.rejected = true;
    }

    private static synchronized void expireOld() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<String, Request>> it = pending.entrySet().iterator();
        while (it.hasNext()) if (now - it.next().getValue().at > 15 * 60_000L) it.remove();
    }

    private boolean tokenOk(String token) {
        return phoneName(token) != null;
    }

    /** Nama telefon yang diluluskan untuk token ini, atau null. */
    private String phoneName(String token) {
        if (token == null || token.isEmpty()) return null;
        String h = Prefs.sha("tok" + token);
        try {
            JSONArray a = new JSONArray(Prefs.str(c, "phones", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                if (h.equals(o.optString("hash"))) return o.optString("name");
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private boolean tokenOkOld(String token) {
        if (token == null || token.isEmpty()) return false;
        String h = Prefs.sha("tok" + token);
        try {
            JSONArray a = new JSONArray(Prefs.str(c, "phones", "[]"));
            for (int i = 0; i < a.length(); i++) if (h.equals(a.getJSONObject(i).optString("hash"))) return true;
        } catch (Exception ignored) {
        }
        return false;
    }

    // ------------------------------------------------------------------ permintaan HTTP

    @Override
    public Response serve(IHTTPSession s) {
        T.load(c);
        Map<String, String> files = new HashMap<>();
        try {
            if (Method.POST.equals(s.getMethod())) s.parseBody(files);
        } catch (Exception ignored) {
        }
        Map<String, String> q = s.getParms();
        String uri = s.getUri();
        try {
            switch (uri) {
                case "/minta": return json(minta(q.get("name")));
                case "/semak": return json(semak(q.get("id")));
                case "/api/status": {
                    String nm = phoneName(q.get("t"));
                    if (nm == null) return unauthorized();
                    JSONObject st = status();
                    st.put("jauh", Jauh.pautan(c, nm));
                    return json(st);
                }
                case "/api/act":
                    if (!tokenOk(q.get("t"))) return unauthorized();
                    return json(act(q));
                case "/api/mesej": {
                    String from = phoneName(q.get("t"));
                    if (from == null) return unauthorized();
                    String text = q.get("text") == null ? "" : q.get("text").trim();
                    if (text.isEmpty()) throw new IllegalArgumentException(T.t("Mesej kosong", "Empty message"));
                    if (text.length() > 200) text = text.substring(0, 200);
                    Popup.show(c, T.t("Mesej daripada ", "Message from ") + from, text, parse(q.get("dur"), 30), null);
                    JSONObject o = new JSONObject();
                    o.put("ok", true);
                    return json(o);
                }
                case "/api/suara": {
                    String from = phoneName(q.get("t"));
                    if (from == null) return unauthorized();
                    String tmp = files.get("f");
                    if (tmp == null) throw new IllegalArgumentException(T.t("Tiada rakaman", "No recording"));
                    java.io.File dest = new java.io.File(c.getCacheDir(), "suara_" + System.currentTimeMillis());
                    try (java.io.InputStream in = new java.io.FileInputStream(tmp); java.io.OutputStream out = new java.io.FileOutputStream(dest)) {
                        byte[] buf = new byte[65536];
                        int n;
                        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    }
                    Popup.show(c, T.t("Mesej suara daripada ", "Voice message from ") + from, "🔊 " + T.t("Sedang dimainkan…", "Playing…"), 0, dest);
                    JSONObject o = new JSONObject();
                    o.put("ok", true);
                    return json(o);
                }
                case "/api/set":
                    if (!tokenOk(q.get("t"))) return unauthorized();
                    return json(set(q));
                default:
                    return newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", page());
            }
        } catch (Exception e) {
            return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", String.valueOf(e.getMessage()));
        }
    }

    private static Response json(JSONObject o) {
        return newFixedLengthResponse(Response.Status.OK, "application/json; charset=utf-8", o.toString());
    }

    private static Response unauthorized() {
        return newFixedLengthResponse(Response.Status.UNAUTHORIZED, "application/json", "{\"error\":\"unauthorized\"}");
    }

    private JSONObject minta(String name) throws Exception {
        expireOld();
        synchronized (ControlServer.class) {
            if (pending.size() >= 5) throw new IllegalStateException(T.t("Terlalu banyak permintaan. Cuba sebentar lagi.", "Too many requests. Try again shortly."));
        }
        Request r = new Request();
        r.id = Prefs.randomHex(8);
        r.name = name == null || name.trim().isEmpty() ? T.t("Telefon", "Phone") : name.trim();
        if (r.name.length() > 30) r.name = r.name.substring(0, 30);
        r.code = String.valueOf(1000 + new SecureRandom().nextInt(9000));
        r.at = System.currentTimeMillis();
        synchronized (ControlServer.class) {
            pending.put(r.id, r);
        }
        Intent i = new Intent(c, ApproveActivity.class).putExtra(ApproveActivity.EXTRA_ID, r.id);
        if (!KunciService.startFromService(i)) {
            try {
                c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Exception ignored) {
            }
        }
        JSONObject o = new JSONObject();
        o.put("id", r.id);
        o.put("code", r.code);
        return o;
    }

    private JSONObject semak(String id) throws Exception {
        Request r = request(id);
        JSONObject o = new JSONObject();
        if (r == null) {
            o.put("status", "expired");
        } else if (r.rejected) {
            o.put("status", "rejected");
        } else if (r.token != null) {
            o.put("status", "approved");
            o.put("token", r.token);
            synchronized (ControlServer.class) {
                pending.remove(id);
            }
        } else {
            o.put("status", "pending");
        }
        return o;
    }

    private JSONObject status() throws Exception {
        long now = System.currentTimeMillis();
        JSONObject o = new JSONObject();
        String pkg = KunciService.currentApp();
        o.put("app", label(pkg));
        o.put("appLocked", pkg != null && Prefs.isLocked(c, pkg));
        long unlock = Prefs.lng(c, "unlockUntil", 0);
        o.put("unlockLeft", unlock > now ? (unlock - now) / 60000L + 1 : 0);
        long pause = Prefs.lng(c, "pauseUntil", 0);
        o.put("pauseUntil", pause > now ? Solat.hm(pause) : "");
        o.put("admin", Prefs.bool(c, "adminSession", false));
        String last = Prefs.str(c, "lastPassName", "");
        long lastAt = Prefs.lng(c, "lastPassAt", 0);
        o.put("lastPass", last);
        o.put("lastPassAgo", lastAt > 0 ? (now - lastAt) / 60000L : -1);
        o.put("numQ", Prefs.numQuestions(c));
        o.put("pass", Prefs.passMark(c));
        o.put("reward", Prefs.rewardMinutes(c));
        o.put("kuizYt", Prefs.bool(c, "kuizYt", true));
        o.put("kuizNf", Prefs.bool(c, "kuizNf", true));
        o.put("autoOff", Prefs.bool(c, "autoOff", true));
        o.put("wa", Prefs.str(c, "waAdmin", ""));
        o.put("service", KunciService.running());
        return o;
    }

    private JSONObject act(Map<String, String> q) throws Exception {
        String a = q.get("a");
        long now = System.currentTimeMillis();
        boolean ok = true;
        if ("unlock".equals(a)) {
            int min = parse(q.get("min"), 30);
            Prefs.putLng(c, "unlockUntil", now + (min <= 0 ? 24L * 60 : min) * 60_000L);
        } else if ("pause".equals(a)) {
            String h = q.get("h");
            long until = 0;
            if ("1".equals(h)) until = now + 3_600_000L;
            else if ("3".equals(h)) until = now + 3 * 3_600_000L;
            else if ("esok".equals(h)) {
                java.util.Calendar cal = Solat.now();
                cal.add(java.util.Calendar.DAY_OF_MONTH, 1);
                cal.set(java.util.Calendar.HOUR_OF_DAY, 6);
                cal.set(java.util.Calendar.MINUTE, 0);
                until = cal.getTimeInMillis();
            }
            Prefs.putLng(c, "pauseUntil", until);
        } else if ("lock".equals(a)) {
            Prefs.putLng(c, "unlockUntil", 0);
            Prefs.putLng(c, "pauseUntil", 0);
            Prefs.putBool(c, "adminSession", false);
            KunciService.lockNow();
        } else if ("tvoff".equals(a)) {
            ok = KunciService.sleep();
        } else {
            ok = false;
        }
        JSONObject o = status();
        o.put("ok", ok);
        return o;
    }

    private JSONObject set(Map<String, String> q) throws Exception {
        if (q.containsKey("numQ")) {
            int n = Math.max(5, Math.min(100, parse(q.get("numQ"), 50)));
            Prefs.putNum(c, "numQ", n);
            if (Prefs.num(c, "pass", 45) > n) Prefs.putNum(c, "pass", n);
        }
        if (q.containsKey("pass")) Prefs.putNum(c, "pass", Math.max(1, Math.min(Prefs.numQuestions(c), parse(q.get("pass"), 45))));
        if (q.containsKey("reward")) Prefs.putNum(c, "reward", Math.max(5, Math.min(240, parse(q.get("reward"), 30))));
        if (q.containsKey("kuizYt")) Prefs.putBool(c, "kuizYt", "1".equals(q.get("kuizYt")));
        if (q.containsKey("kuizNf")) Prefs.putBool(c, "kuizNf", "1".equals(q.get("kuizNf")));
        if (q.containsKey("autoOff")) Prefs.putBool(c, "autoOff", "1".equals(q.get("autoOff")));
        if (q.containsKey("wa")) Prefs.putStr(c, "waAdmin", cleanPhone(q.get("wa")));
        JSONObject o = status();
        o.put("ok", true);
        return o;
    }

    static String cleanPhone(String s) {
        if (s == null) return "";
        String d = s.replaceAll("[^0-9]", "");
        if (d.startsWith("0")) d = "6" + d;
        return d;
    }

    private static int parse(String s, int def) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return def;
        }
    }

    private String label(String pkg) {
        if (pkg == null) return "";
        if (pkg.equals(c.getPackageName())) return T.t("Home screen", "Home screen");
        try {
            PackageManager pm = c.getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            return String.valueOf(pm.getApplicationLabel(ai));
        } catch (Exception e) {
            return pkg;
        }
    }

    // ------------------------------------------------------------------ halaman telefon

    private static String js(String s) {
        return s.replace("\\", "\\\\").replace("'", "\\'");
    }

    private String page() {
        String wa = Prefs.str(c, "waAdmin", "");
        return "<!doctype html><html lang=" + T.t("ms", "en") + "><head><meta charset=utf-8>"
                + "<meta name=viewport content='width=device-width,initial-scale=1'>"
                + "<meta name=theme-color content='#0F1B1E'><meta name=mobile-web-app-capable content=yes>"
                + "<title>" + T.t("Kawalan TV", "TV Control") + "</title><style>"
                + ":root{--bg:#0F1B1E;--card:#172629;--card2:#23383C;--tx:#F4F1EA;--mut:#A9B6B3;--y:#F2B450;--g:#5FCB8A;--r:#F2A097}"
                + "body{margin:0;font-family:system-ui,sans-serif;background:var(--bg);color:var(--tx)}"
                + ".w{max-width:480px;margin:0 auto;padding:20px 16px 48px}h1{font-size:24px;margin:6px 0 4px}"
                + ".mut{color:var(--mut);font-size:14px}.card{background:var(--card);border-radius:18px;padding:16px;margin:12px 0}"
                + "h2{font-size:13px;letter-spacing:1.5px;color:var(--y);margin:0 0 10px}"
                + "button{font:inherit;font-weight:700;border:0;border-radius:999px;padding:13px 16px;background:var(--card2);color:var(--tx);margin:4px 4px 4px 0}"
                + "button.p{background:var(--y);color:#12191B}button.d{background:#4A2420;color:#F7B4AA}"
                + "input{font:inherit;font-size:16px;width:100%;box-sizing:border-box;padding:12px;border-radius:12px;border:1px solid #2E4448;background:#0F1B1E;color:var(--tx);margin:6px 0}"
                + ".row{display:flex;justify-content:space-between;align-items:center;gap:8px;margin:8px 0}"
                + ".big{font-size:22px;font-weight:800}.code{font-size:40px;font-weight:800;letter-spacing:6px;color:var(--y)}"
                + "a.wa{display:block;text-align:center;text-decoration:none;background:#25D366;color:#06210F;font-weight:800;border-radius:999px;padding:14px;margin-top:12px}"
                + "#msg{min-height:20px;color:var(--g);font-weight:600}.sw{width:auto}small{color:var(--mut)}</style></head><body><div class=w>"
                + "<h1>" + T.t("Kawalan TV Keluarga", "Family TV Control") + "</h1><div class=mut>Launcher TV Keluarga</div>"
                + "<div id=app></div><div id=msg></div>"
                + "<small><br>" + T.t("Petua: tekan menu pelayar › \"Tambah ke skrin utama\" supaya halaman ini jadi macam aplikasi.", "Tip: open the browser menu › \"Add to Home screen\" so this page works like an app.")
                + "<br><br>" + Ui.hakMilik() + "</small></div><script>"
                + "var T={req:'" + js(T.t("Minta kawalan TV", "Request TV control")) + "',reqInfo:'" + js(T.t("Telefon ini belum diluluskan. Admin perlu meluluskannya di TV dengan PIN.", "This phone is not approved yet. The admin must approve it on the TV with the PIN.")) + "',"
                + "name:'" + js(T.t("Nama telefon (contoh: Telefon Ayah)", "Phone name (e.g. Dad's phone)")) + "',send:'" + js(T.t("Hantar permintaan", "Send request")) + "',"
                + "wait:'" + js(T.t("Menunggu kelulusan di TV… Pastikan kod di TV sama dengan kod ini.", "Waiting for approval on the TV… Make sure the code on the TV matches this one.")) + "',"
                + "waBtn:'" + js(T.t("Maklumkan admin melalui WhatsApp", "Notify the admin on WhatsApp")) + "',"
                + "waMsg:'" + js(T.t("Assalamualaikum. {n} minta kebenaran mengawal Launcher TV Keluarga. Kod: {c}. Sila luluskan di TV dengan PIN admin.", "Hi. {n} is asking for permission to control Launcher TV Keluarga. Code: {c}. Please approve it on the TV with the admin PIN.")) + "',"
                + "rej:'" + js(T.t("Permintaan ditolak oleh admin.", "The request was rejected by the admin.")) + "',exp:'" + js(T.t("Permintaan tamat tempoh. Cuba lagi.", "The request expired. Try again.")) + "',"
                + "status:'" + js(T.t("STATUS SEKARANG", "CURRENT STATUS")) + "',open:'" + js(T.t("Sedang dibuka", "Now open")) + "',none:'" + js(T.t("Tiada maklumat (hidupkan Kunci Kuiz)", "No info (turn on Quiz Lock)")) + "',"
                + "left:'" + js(T.t("Masa tonton tinggal", "Watch time left")) + "',min:'" + js(T.t("minit", "min")) + "',locked:'" + js(T.t("Dikunci (perlu kuiz)", "Locked (quiz needed)")) + "',"
                + "paused:'" + js(T.t("Kuiz dijeda sehingga", "Quiz paused until")) + "',last:'" + js(T.t("Terakhir lulus kuiz", "Last passed the quiz")) + "',ago:'" + js(T.t("minit lalu", "min ago")) + "',"
                + "watch:'" + js(T.t("BUKA YOUTUBE / NETFLIX SEKARANG", "UNLOCK YOUTUBE / NETFLIX NOW")) + "',untilLock:'" + js(T.t("Sehingga dikunci", "Until locked")) + "',"
                + "lockNow:'" + js(T.t("Kunci sekarang", "Lock now")) + "',pause:'" + js(T.t("JEDA KUIZ (SEMUA APLIKASI)", "PAUSE QUIZ (ALL APPS)")) + "',h1:'" + js(T.t("1 jam", "1 hour")) + "',h3:'" + js(T.t("3 jam", "3 hours")) + "',"
                + "esok:'" + js(T.t("Sehingga esok", "Until tomorrow")) + "',cancel:'" + js(T.t("Batal", "Cancel")) + "',tv:'" + js(T.t("TV", "TV")) + "',tvoff:'" + js(T.t("Tutup TV", "Turn off TV")) + "',"
                + "set:'" + js(T.t("TETAPAN KUIZ", "QUIZ SETTINGS")) + "',numQ:'" + js(T.t("Bilangan soalan", "Number of questions")) + "',pass:'" + js(T.t("Perlu betul", "Correct needed")) + "',reward:'" + js(T.t("Masa tonton (minit)", "Watch time (min)")) + "',"
                + "yt:'" + js(T.t("Kuiz untuk YouTube", "Quiz for YouTube")) + "',nf:'" + js(T.t("Kuiz untuk Netflix", "Quiz for Netflix")) + "',auto:'" + js(T.t("TV tutup sendiri (30 minit)", "TV auto-off (30 min)")) + "',"
                + "save:'" + js(T.t("Simpan", "Save")) + "',saved:'" + js(T.t("Disimpan ✓", "Saved ✓")) + "',done:'" + js(T.t("Siap ✓", "Done ✓")) + "',offFail:'" + js(T.t("TV tidak dapat ditutup. Hidupkan Kunci Kuiz di TV.", "Couldn't turn off the TV. Turn on Quiz Lock on the TV.")) + "',"
                + "waSet:'" + js(T.t("NOMBOR WHATSAPP ADMIN", "ADMIN WHATSAPP NUMBER")) + "',waInfo:'" + js(T.t("Telefon baru yang minta kawalan boleh terus WhatsApp nombor ini.", "New phones requesting control can WhatsApp this number directly.")) + "',"
                + "msgH:'" + js(T.t("MESEJ KE TV", "MESSAGE TO TV")) + "',msgPh:'" + js(T.t("Tulis mesej…", "Write a message…")) + "',msgSend:'" + js(T.t("Hantar ke TV", "Send to TV")) + "',"
                + "msgSent:'" + js(T.t("Mesej dipaparkan di TV ✓", "Message shown on TV ✓")) + "',voice:'" + js(T.t("🎤 Rakam mesej suara", "🎤 Record a voice message")) + "',"
                + "voiceInfo:'" + js(T.t("Perakam telefon dibuka. Selepas siap, suara terus dimainkan di TV.", "Your phone's recorder opens. When done, the voice plays on the TV.")) + "',"
                + "voiceSent:'" + js(T.t("Mesej suara dimainkan di TV ✓", "Voice message playing on TV ✓")) + "',sending:'" + js(T.t("Menghantar…", "Sending…")) + "',"
                + "s10:'" + js(T.t("10 saat", "10 sec")) + "',s30:'" + js(T.t("30 saat", "30 sec")) + "',sOk:'" + js(T.t("Sampai OK", "Until OK")) + "',"
                + "q:['" + js(T.t("Masa makan!", "Dinner time!")) + "','" + js(T.t("Tutup TV, tidur", "TV off, bedtime")) + "','" + js(T.t("Kerja sekolah dulu", "Homework first")) + "','" + js(T.t("Solat dulu", "Prayer time")) + "'],"
                + "jauhH:'" + js(T.t("KAWALAN DARI JAUH", "REMOTE CONTROL")) + "',jauhInfo:'" + js(T.t("Hantar mesej, walkie-talkie dan pantau TV walaupun di luar rumah. Buka pautan ini sekali di telefon ini, kemudian tambah ke skrin utama.", "Send messages, use the walkie-talkie and monitor the TV even when you're away. Open this link once on this phone, then add it to your home screen.")) + "',"
                + "jauhBtn:'" + js(T.t("Buka kawalan dari jauh", "Open remote control")) + "',"
                + "logout:'" + js(T.t("Log keluar telefon ini", "Log out this phone")) + "',on:'" + js(T.t("HIDUP", "ON")) + "',off:'" + js(T.t("MATI", "OFF")) + "'};"
                + "var WA='" + js(wa) + "';var tok=localStorage.getItem('tok')||'';var app=document.getElementById('app'),msg=document.getElementById('msg');"
                + "function say(t,bad){msg.style.color=bad?'#F2A097':'#5FCB8A';msg.textContent=t||'';}"
                + "async function call(u,p){var r=await fetch(u,{method:p?'POST':'GET',headers:{'Content-Type':'application/x-www-form-urlencoded'},body:p||undefined});"
                + "if(r.status==401){localStorage.removeItem('tok');tok='';showReq();throw 0;}return r.json();}"
                + "function enc(o){return Object.keys(o).map(function(k){return k+'='+encodeURIComponent(o[k]);}).join('&');}"
                + "function showReq(){app.innerHTML='<div class=card><h2>'+T.req.toUpperCase()+'</h2><div class=mut>'+T.reqInfo+'</div>"
                + "<input id=nm placeholder=\"'+T.name+'\"><button class=p onclick=minta()>'+T.send+'</button></div>';}"
                + "async function minta(){var n=document.getElementById('nm').value||'';say('');"
                + "try{var r=await call('/minta',enc({name:n}));}catch(e){say(String(e),true);return;}"
                + "var h='<div class=card><h2>'+T.req.toUpperCase()+'</h2><div class=code>'+r.code+'</div><div class=mut>'+T.wait+'</div>';"
                + "if(WA){var m=T.waMsg.replace('{n}',n||'Telefon').replace('{c}',r.code);h+='<a class=wa href=\"https://wa.me/'+WA+'?text='+encodeURIComponent(m)+'\">'+T.waBtn+'</a>';}"
                + "app.innerHTML=h+'</div>';poll(r.id);}"
                + "async function poll(id){var r=await call('/semak?id='+id);if(r.status=='approved'){tok=r.token;localStorage.setItem('tok',tok);load();return;}"
                + "if(r.status=='rejected'){say(T.rej,true);showReq();return;}if(r.status=='expired'){say(T.exp,true);showReq();return;}setTimeout(function(){poll(id);},2000);}"
                + "function sw(k,v){return '<div class=row><span>'+T[k]+'</span><button class=sw onclick=\"tog(\\''+k+'\\','+(v?0:1)+')\">'+(v?T.on:T.off)+'</button></div>';}"
                + "function render(s){var st='';if(s.app){st+='<div class=row><span class=mut>'+T.open+'</span><b>'+s.app+'</b></div>';}else{st+='<div class=mut>'+T.none+'</div>';}"
                + "if(s.unlockLeft>0)st+='<div class=row><span class=mut>'+T.left+'</span><span class=big>'+s.unlockLeft+' '+T.min+'</span></div>';"
                + "else if(s.pauseUntil)st+='<div class=row><span class=mut>'+T.paused+'</span><b>'+s.pauseUntil+'</b></div>';else st+='<div class=row><span class=mut>YouTube / Netflix</span><b style=color:#F2B450>'+T.locked+'</b></div>';"
                + "if(s.lastPass)st+='<div class=row><span class=mut>'+T.last+'</span><span>'+s.lastPass+' · '+s.lastPassAgo+' '+T.ago+'</span></div>';"
                + "var dur=window.DUR===undefined?30:window.DUR;var mq=T.q.map(function(x){return '<button onclick=\"document.getElementById(\\'mt\\').value=this.textContent\">'+x+'</button>';}).join('');"
                + "var db=[[10,T.s10],[30,T.s30],[0,T.sOk]].map(function(d){return '<button class='+(d[0]==dur?'p':'')+' onclick=\"window.DUR='+d[0]+';load()\">'+d[1]+'</button>';}).join('');"
                + "app.innerHTML='<div class=card><h2>'+T.msgH+'</h2>'+mq+'<textarea id=mt rows=3 maxlength=200 placeholder=\"'+T.msgPh+'\" style=\"font:inherit;font-size:16px;width:100%;box-sizing:border-box;padding:12px;border-radius:12px;border:1px solid #2E4448;background:#0F1B1E;color:#F4F1EA;margin:8px 0\">'+(window.MT||'')+'</textarea>'"
                + "+db+'<br><button class=p style=width:100% onclick=sendMsg()>'+T.msgSend+'</button>'"
                + "+'<label style=\"display:block;margin-top:12px\"><span class=mut>'+T.voiceInfo+'</span><input type=file accept=\"audio/*\" capture onchange=sendVoice(this) style=display:none id=vf></label>'"
                + "+'<button style=width:100% onclick=\"document.getElementById(\\'vf\\').click()\">'+T.voice+'</button></div>'"
                + "+'<div class=card><h2>'+T.status+'</h2>'+st+'</div>'"
                + "+'<div class=card><h2>'+T.watch+'</h2><button class=p onclick=\"act(\\'unlock\\',{min:30})\">30 '+T.min+'</button><button class=p onclick=\"act(\\'unlock\\',{min:60})\">60 '+T.min+'</button>"
                + "<button class=p onclick=\"act(\\'unlock\\',{min:0})\">'+T.untilLock+'</button><br><button class=d onclick=\"act(\\'lock\\',{})\">'+T.lockNow+'</button></div>'"
                + "+'<div class=card><h2>'+T.pause+'</h2><button onclick=\"act(\\'pause\\',{h:1})\">'+T.h1+'</button><button onclick=\"act(\\'pause\\',{h:3})\">'+T.h3+'</button>"
                + "<button onclick=\"act(\\'pause\\',{h:\\'esok\\'})\">'+T.esok+'</button><button onclick=\"act(\\'pause\\',{h:0})\">'+T.cancel+'</button></div>'"
                + "+'<div class=card><h2>'+T.tv.toUpperCase()+'</h2><button class=d onclick=\"act(\\'tvoff\\',{})\">'+T.tvoff+'</button>'+sw('auto',s.autoOff)+'</div>'"
                + "+'<div class=card><h2>'+T.set+'</h2>'+sw('yt',s.kuizYt)+sw('nf',s.kuizNf)"
                + "+'<div class=row><span>'+T.numQ+'</span><input class=sw style=width:90px id=numQ type=number value='+s.numQ+'></div>'"
                + "+'<div class=row><span>'+T.pass+'</span><input class=sw style=width:90px id=pass type=number value='+s.pass+'></div>'"
                + "+'<div class=row><span>'+T.reward+'</span><input class=sw style=width:90px id=reward type=number value='+s.reward+'></div>'"
                + "+'<button class=p onclick=saveQ()>'+T.save+'</button></div>'"
                + "+'<div class=card><h2>'+T.waSet+'</h2><div class=mut>'+T.waInfo+'</div><input id=wa type=tel placeholder=0123456789 value=\"'+(s.wa||'')+'\"><button onclick=saveWa()>'+T.save+'</button></div>'"
                + "+(s.jauh?'<div class=card><h2>'+T.jauhH+'</h2><div class=mut>'+T.jauhInfo+'</div><a class=wa style=\"background:#F2B450;color:#12191B\" href=\"'+s.jauh+'\">'+T.jauhBtn+'</a></div>':'')"
                + "+'<button onclick=logout()>'+T.logout+'</button>';}"
                + "async function load(){try{render(await call('/api/status?t='+tok));}catch(e){}}"
                + "async function act(a,o){o.t=tok;o.a=a;try{var s=await call('/api/act',enc(o));render(s);say(a=='tvoff'&&!s.ok?T.offFail:T.done,a=='tvoff'&&!s.ok);}catch(e){}}"
                + "async function tog(k,v){var m={yt:'kuizYt',nf:'kuizNf',auto:'autoOff'};var o={t:tok};o[m[k]]=v;try{render(await call('/api/set',enc(o)));say(T.saved);}catch(e){}}"
                + "async function saveQ(){var o={t:tok,numQ:document.getElementById('numQ').value,pass:document.getElementById('pass').value,reward:document.getElementById('reward').value};try{render(await call('/api/set',enc(o)));say(T.saved);}catch(e){}}"
                + "async function saveWa(){try{var s=await call('/api/set',enc({t:tok,wa:document.getElementById('wa').value}));WA=s.wa;render(s);say(T.saved);}catch(e){}}"
                + "async function sendMsg(){var t=document.getElementById('mt').value.trim();if(!t)return;window.MT='';say(T.sending);"
                + "try{var r=await call('/api/mesej',enc({t:tok,text:t,dur:(window.DUR===undefined?30:window.DUR)}));say(r.ok?T.msgSent:String(r.error||''),!r.ok);document.getElementById('mt').value='';}catch(e){}}"
                + "async function sendVoice(inp){if(!inp.files.length)return;say(T.sending);var d=new FormData();d.append('f',inp.files[0]);"
                + "try{var r=await fetch('/api/suara?t='+encodeURIComponent(tok),{method:'POST',body:d});say(r.ok?T.voiceSent:await r.text(),!r.ok);}catch(e){say(String(e),true);}inp.value='';}"
                + "function logout(){localStorage.removeItem('tok');tok='';showReq();}"
                + "setInterval(function(){if(tok&&!document.querySelector('input:focus,textarea:focus'))load();},8000);if(tok)load();else showReq();"
                + "</script></body></html>";
    }
}
