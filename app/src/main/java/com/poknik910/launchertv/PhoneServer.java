package com.poknik910.launchertv;

import android.content.Context;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;

import fi.iki.elonen.NanoHTTPD;

/**
 * Pelayan kecil dalam TV (port 8080) untuk menerima gambar wallpaper dan fail azan
 * dari telefon melalui Wi-Fi rumah. Tiada apa dihantar ke internet.
 */
final class PhoneServer extends NanoHTTPD {
    interface Listener {
        void onReceived(String type);
    }

    private final Context c;
    private final String pin;
    private final Listener listener;

    PhoneServer(Context c, String pin, int port, Listener l) {
        super(port);
        this.c = c.getApplicationContext();
        this.pin = pin;
        this.listener = l;
    }

    @Override
    public Response serve(IHTTPSession s) {
        Map<String, String> q = s.getParms();
        String uri = s.getUri();
        if (uri.equals("/upload") && Method.POST.equals(s.getMethod())) {
            if (!pin.equals(q.get("pin"))) return text(Response.Status.FORBIDDEN, T.t("PIN salah", "Wrong PIN"));
            try {
                Map<String, String> files = new HashMap<>();
                s.parseBody(files);
                String tmp = files.get("f");
                if (tmp == null) return text(Response.Status.BAD_REQUEST, T.t("Tiada fail", "No file"));
                String type = q.get("type");
                File dest;
                if ("azan".equals(type) || "azan_subuh".equals(type)) {
                    dest = AzanActivity.file(c, "azan_subuh".equals(type));
                } else {
                    type = "wp";
                    dest = new File(Wallpaper.dir(c), "wp_" + System.currentTimeMillis() + ".jpg");
                }
                copy(new File(tmp), dest);
                if (type.equals("wp") && "1".equals(q.get("set"))) {
                    Prefs.putStr(c, "wallpaper", dest.getAbsolutePath());
                }
                if (listener != null) listener.onReceived(type);
                return text(Response.Status.OK, "OK");
            } catch (Exception e) {
                return text(Response.Status.INTERNAL_ERROR, T.t("Gagal: ", "Failed: ") + e.getMessage());
            }
        }
        boolean ok = pin.equals(q.get("pin"));
        return newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", page(ok));
    }

    private static Response text(Response.Status st, String msg) {
        return newFixedLengthResponse(st, "text/plain; charset=utf-8", msg);
    }

    private static void copy(File from, File to) throws Exception {
        try (InputStream in = new FileInputStream(from); OutputStream out = new FileOutputStream(to)) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
    }

    private String page(boolean pinOk) {
        String pinField = pinOk ? "<input type=hidden id=pin value='" + pin + "'>"
                : T.t("<label>Kod PIN di skrin TV<input id=pin inputmode=numeric maxlength=4 placeholder='4 nombor'></label>", "<label>PIN code on the TV screen<input id=pin inputmode=numeric maxlength=4 placeholder='4 digits'></label>");
        return "<!doctype html><html lang=" + T.t("ms", "en") + "><head><meta charset=utf-8>"
                + "<meta name=viewport content='width=device-width,initial-scale=1'>"
                + "<title>" + T.t("Hantar ke TV", "Send to TV") + "</title><style>"
                + "body{margin:0;font-family:system-ui,sans-serif;background:#F6F4EF;color:#17202A}"
                + ".w{max-width:460px;margin:0 auto;padding:22px 18px 40px}"
                + "h1{font-size:26px;margin:8px 0 18px}h2{font-size:18px;margin:26px 0 10px}"
                + ".card{background:#fff;border-radius:18px;padding:16px;margin-bottom:12px}"
                + "label{display:block;font-weight:600;margin:10px 0}input[type=file],input#pin{display:block;width:100%;margin-top:8px;font-size:16px;padding:10px;box-sizing:border-box;border:1px solid #CFC9BD;border-radius:12px;background:#fff}"
                + "button{width:100%;height:54px;border:0;border-radius:999px;background:#17202A;color:#fff;font-size:18px;font-weight:700;margin-top:12px}"
                + ".chk{display:flex;gap:10px;align-items:center;font-weight:500}.chk input{width:22px;height:22px}"
                + "#msg,#msg2{margin-top:12px;font-weight:600;color:#1E7A45}small{color:#5B6470}</style></head><body><div class=w>"
                + T.t("<div class=card><b>Bersambung ke Launcher TV Keluarga</b><br><small>Gambar dihantar terus ke TV melalui Wi-Fi rumah.</small></div>", "<div class=card><b>Connected to Launcher TV Keluarga</b><br><small>Photos are sent directly to the TV over your home Wi-Fi.</small></div>")
                + pinField
                + T.t("<h1>Hantar gambar untuk wallpaper TV</h1>", "<h1>Send photos for the TV wallpaper</h1>") + "<div class=card>"
                + "<label>" + T.t("Pilih gambar dari galeri", "Choose photos from your gallery") + "<input type=file id=wp accept='image/*' multiple></label>"
                + "<label class=chk><input type=checkbox id=set checked> " + T.t("Terus jadikan wallpaper", "Set as wallpaper right away") + "</label>"
                + "<button onclick=\"send('wp','wp','msg')\">" + T.t("Hantar ke TV", "Send to TV") + "</button><div id=msg></div></div>"
                + "<h2>" + T.t("Fail azan (MP3)", "Azan file (MP3)") + "</h2><div class=card>"
                + "<label>" + T.t("Azan biasa", "Normal azan") + "<input type=file id=az accept='audio/*'></label>"
                + "<button onclick=\"send('az','azan','msg2')\">" + T.t("Hantar azan", "Send azan") + "</button>"
                + "<label style='margin-top:18px'>" + T.t("Azan Subuh (pilihan)", "Fajr azan (optional)") + "<input type=file id=azs accept='audio/*'></label>"
                + "<button onclick=\"send('azs','azan_subuh','msg2')\">" + T.t("Hantar azan Subuh", "Send Fajr azan") + "</button><div id=msg2></div></div>"
                + "<small>" + Ui.hubungi() + "<br>" + Ui.hakMilik() + "</small></div>"
                + "<script>async function send(id,type,out){var f=document.getElementById(id).files;var m=document.getElementById(out);"
                + "var pin=document.getElementById('pin').value;if(!f.length){m.style.color='#B3261E';m.textContent='" + T.t("Pilih fail dahulu", "Choose a file first") + "';return;}"
                + "var set=document.getElementById('set').checked?'1':'0';var ok=0;"
                + "for(var i=0;i<f.length;i++){m.style.color='#5B6470';m.textContent='" + T.t("Menghantar ", "Sending ") + "'+(i+1)+' / '+f.length+'…';"
                + "var d=new FormData();d.append('f',f[i]);"
                + "try{var r=await fetch('/upload?pin='+encodeURIComponent(pin)+'&type='+type+'&set='+(i==f.length-1?set:'0'),{method:'POST',body:d});"
                + "if(r.ok)ok++;else{m.style.color='#B3261E';m.textContent=await r.text();return;}}catch(e){m.style.color='#B3261E';m.textContent='" + T.t("Gagal menghantar. Pastikan telefon guna Wi-Fi yang sama.", "Sending failed. Make sure your phone is on the same Wi-Fi.") + "';return;}}"
                + "m.style.color='#1E7A45';m.textContent='" + T.t("Berjaya! ", "Done! ") + "'+ok+'" + T.t(" fail dihantar. Lihat TV anda sekarang.", " file(s) sent. Look at your TV now.") + "';}</script>"
                + "</body></html>";
    }
}
