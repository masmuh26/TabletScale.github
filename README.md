# TabletScale (Android 10+)

Aplikasi utilitas Android (Kotlin + Material 3) untuk mengubah ukuran tampilan layar HP menjadi layar tablet dengan mengubah **Smallest Width / DPI** dan opsional **Resolusi Layar**.

## Dukungan Versi
- **Minimum**: Android 10 (API 29)
- **Target / Compile**: Android 15 (API 35)

## Fitur Utama
- **5 Profil Siap Pakai**: HP Asli, Tablet Mini 7" (sw600dp), Tablet 8" (sw680dp), Tablet Lebar 10" (sw800dp), Desktop/Pro 12" (sw960dp).
- **Mode Kustom**: Slider Smallest Width (360–1080 dp) dengan kalkulasi DPI otomatis berdasarkan resolusi asli layar.
- **Resolusi Kustom (Opsional)**: Mengubah `wm size WxH` (tersedia via Shizuku atau Root).
- **Safety Watchdog 15 Detik**: Jika tidak menekan *Pertahankan*, layar otomatis kembali normal dalam 15 detik.
- **Quick Settings Tile**: Tombol cepat toggle Mode HP ↔ Mode Tablet di panel notifikasi Android 10+.
- **Deteksi Backend Otomatis**: Mendukung Shizuku (tanpa root), Root (`su`), atau ADB `WRITE_SECURE_SETTINGS`.

## Cara Mengaktifkan Akses (Pilih Salah Satu)

### 1. Shizuku (Paling Direkomendasikan, Tanpa Root)
1. Pasang aplikasi **Shizuku** dari Play Store / GitHub.
2. Pada Android 11+, aktifkan **Wireless Debugging** di *Opsi Pengembang* dan jalankan Shizuku. (Pada Android 10, aktifkan sekali lewat PC dengan perintah Shizuku ADB.)
3. Buka **TabletScale** lalu tekan **Aktifkan Shizuku**.

### 2. ADB `WRITE_SECURE_SETTINGS` (Tanpa Root, Hanya DPI)
Hubungkan HP ke PC lalu jalankan:
```bash
adb shell pm grant com.tabletscale.app android.permission.WRITE_SECURE_SETTINGS
```

### 3. Root (`su`)
Jika perangkat sudah di-root, berikan izin root saat diminta pertama kali.

## Cara Build APK di Android Studio
1. Ekstrak file ZIP ini.
2. Buka folder `TabletScale` di **Android Studio** (Koala / Ladybug atau lebih baru).
3. Tunggu proses *Gradle Sync* selesai.
4. Pilih menu **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
5. File APK akan tersedia di `app/build/outputs/apk/debug/app-debug.apk`.

## Reset Darurat via ADB
Jika suatu saat layar tidak nyaman digunakan, hubungkan ke PC dan jalankan:
```bash
adb shell wm size reset && adb shell wm density reset
```
