# Launcher TV Keluarga

Home screen untuk Android TV / Google TV dengan waktu solat JAKIM, hadis harian, cuaca, wallpaper gambar keluarga dan **Mod Kuiz** untuk anak-anak.

## Muat turun

**[⬇ Muat turun APK terkini](https://github.com/poknik910-cyber/launcher-tv-keluarga-ceria/releases/latest/download/launcher-tv-keluarga.apk)**

Alamat pendek untuk aplikasi Downloader di TV:

```
https://github.com/poknik910-cyber/launcher-tv-keluarga-ceria/releases/latest/download/launcher-tv-keluarga.apk
```

## Cara pasang di TV (tanpa komputer)

Sesuai untuk Android TV / Google TV / TV box **Android 5.1 ke atas**.


1. Di TV, buka aplikasi **Downloader** (pasang dari Play Store jika belum ada).
2. Taip alamat di atas, tekan **Go**. APK akan dimuat turun.
3. Jika diminta, benarkan **"Pasang aplikasi tidak dikenali"** untuk Downloader, kemudian tekan **Install**.
4. Tekan **Open**. Ikut langkah **Persediaan pertama**:
   - pilih zon waktu solat
   - **cipta PIN admin anda sendiri** dan simpan kod pemulihan
   - tambah profil anak (nama dan umur)
   - hidupkan **Kunci Kuiz**
5. Tekan butang **Home** pada remote. Jika TV bertanya launcher mana, pilih **Launcher TV Keluarga** → **Sentiasa / Always**.

### Hidupkan Kunci Kuiz (penting)

Tetapan TV › Sistem › **Kebolehcapaian (Accessibility)** › **Launcher TV Keluarga: Kunci Kuiz** › Hidupkan.

Servis ini membolehkan:
- butang Home sentiasa ke launcher ini (Google TV tidak membenarkan tukar launcher biasa)
- YouTube & Netflix dikunci walaupun dibuka dengan suara atau butang remote
- TV tutup sendiri selepas 30 minit

Jika TV anda tidak menunjukkan pilihan ini, sambungkan komputer dengan ADB dan jalankan:

```
adb shell settings put secure enabled_accessibility_services com.poknik910.launchertv/com.poknik910.launchertv.KunciService
adb shell settings put secure accessibility_enabled 1
```

## Tukar wallpaper dan azan

Tetapan (ikon gear) › **Tukar wallpaper & azan** › imbas kod QR dengan kamera telefon (Wi-Fi sama). Pilih gambar dan tekan **Hantar ke TV**. Fail MP3 azan juga dihantar dari halaman yang sama. Semuanya dihantar terus ke TV, tidak melalui internet.

## Mod Kuiz

- Soalan ikut umur anak (5–17 tahun): Prasekolah, Tahun 1–6, Tingkatan 1–5
- 7 subjek bergilir (Bahasa Melayu, Bahasa Inggeris, Matematik, Sains, Bahasa Arab, Jawi, Pendidikan Islam). Admin boleh pilih subjek. Kira-kira 860 soalan ikut tahap KSSR/KSSM, tidak berulang sehingga semua habis
- Tetapan asal: 50 soalan, perlu 45 betul, tonton 30 minit. Semua boleh diubah dalam **Panel Admin**
- Admin boleh matikan kuiz untuk YouTube atau Netflix, atau matikan sementara (1 jam, 3 jam, sehingga esok)
- Bank soalan ada dalam `app/src/main/assets/soalan.json` dan boleh ditambah

## Kawalan telefon (ciri berbayar RM15)

Kawal TV dari telefon ibu bapa melalui Wi-Fi rumah, tanpa memasang apa-apa aplikasi: buka YouTube/Netflix tanpa kuiz, jeda kuiz, kunci serta-merta, tutup TV dan lihat status.

Untuk mengaktifkan: di TV, buka **Tetapan › Kawalan telefon**, imbas kod QR untuk WhatsApp **+60199409950**, bayar **RM15**, dan masukkan kata laluan yang diberi. Setiap telefon baru mesti diluluskan oleh admin di TV dengan PIN.

## Aplikasi telefon anak: Kuiz Anak

Aplikasi berasingan untuk **telefon Android anak**. YouTube, TikTok, Facebook, Roblox, Play Store dan Shopee dikunci sehingga anak lulus kuiz ikut umur. Ibu bapa juga boleh menambah aplikasi lain sendiri di Tetapan ibu bapa › + Tambah aplikasi lain. Ada 7 subjek yang boleh dipilih oleh ibu bapa: Bahasa Melayu, Bahasa Inggeris, Matematik, Sains, Bahasa Arab, Jawi dan Pendidikan Islam. Soalan disusun ikut tahap KSSR/KSSM dan tidak berulang. Tetapannya sama seperti di TV: 50 soalan, lulus 45, dan masa main 30 minit. Semua ini boleh diubah oleh ibu bapa.

**[⬇ Muat turun Kuiz Anak untuk telefon](https://github.com/poknik910-cyber/launcher-tv-keluarga-ceria/releases/download/telefon-v1.3.0/kuiz-anak-telefon.apk)** (versi terbaru disenaraikan di [halaman Releases](https://github.com/poknik910-cyber/launcher-tv-keluarga-ceria/releases))

Cara pasang:

1. Buka pautan di atas **di telefon anak**, muat turun dan pasang. Jika diminta, benarkan "Pasang aplikasi tidak dikenali" untuk Chrome.
2. Buka **Kuiz Anak**. Pilih bahasa, kemudian isi nama dan umur anak serta cipta PIN admin. Simpan kod pemulihan.
3. Tekan **Buka Tetapan Kebolehcapaian**, kemudian hidupkan **Kunci Kuiz Anak**.
   - Jika suis kelabu ("Tetapan terhad"): buka **Maklumat aplikasi › ⋮ › Benarkan tetapan terhad**, kemudian cuba lagi.
4. Siap. Tetapan telefon dan skrin nyahpasang kini memerlukan PIN, supaya anak tidak boleh mematikan kunci.

Tip: gunakan bersama **Google Family Link** supaya aplikasi ini tidak boleh dipadam melalui Play Store.

## Kemas kini

Launcher menyemak GitHub setiap hari. Bila ada versi baru, home screen memaparkan butang **"Versi baru tersedia"**. Tekan dan sahkan **Pasang**. Semua tetapan, PIN dan profil kekal.

Untuk pembuat: tukar kod, tulis perubahan dalam `CHANGELOG.md`, dan naikkan nombor dalam fail `VERSION` (contoh `1.0.1`). Bila ditolak ke `main`, GitHub Actions akan membina APK dan menerbitkan Release baru secara automatik. Untuk aplikasi telefon, guna `telefon/CHANGELOG.md` dan `telefon/VERSION`, yang diterbitkan sebagai `telefon-vX.Y.Z`.

## Sumber data

- Waktu solat: JAKIM e-Solat melalui [waktusolat.app](https://waktusolat.app)
- Cuaca dan kualiti udara (AQI): [Open-Meteo](https://open-meteo.com)
- Hadis: senarai dalam `app/src/main/assets/hadis.json` (Sahih al-Bukhari / Sahih Muslim). Disyorkan disemak oleh ustaz sebelum menambah hadis baru.

---

Ada cadangan penambahbaikan? Email **poknik910@gmail.com** atau WhatsApp **+60199409950**

Hak milik poknik910@gmail.com
