# Absen dulu ah! (`com.i3arc.absen`)

Aplikasi Android internal untuk mengingatkan karyawan melakukan **clock-in**, **clock-out**, pengisian **resume harian**, serta membuka halaman **MyRobin**, **BPOID**, dan **Report** langsung di dalam aplikasi menggunakan `WebView` yang aman.

> **Catatan Penting:** Aplikasi ini adalah pengingat dan launcher halaman web. Aplikasi **tidak** menyimpan kredensial dan **tidak** melakukan absensi atau pengiriman report secara otomatis.

## Fitur Utama

1. **Pengaturan Jam Kerja**
   - Default clock-out dihitung otomatis (`clock-in + 9 jam 30 menit`).
   - Mode **Atur clock-out manual** agar perubahan clock-in tidak menimpa jam clock-out kustom.
   - Pemilihan hari aktif pengingat (Senin–Minggu, default semua aktif).
2. **Pengingat Clock-in**
   - Notifikasi prioritas tinggi **10 menit sebelum** jam clock-in pada setiap hari aktif.
   - Mengetuk notifikasi membuka beranda aplikasi.
3. **Pengingat Resume Harian**
   - Checkbox status **Resume harian sudah diisi** yang tersimpan per tanggal lokal dan otomatis reset saat pergantian hari lokal.
   - Jika belum dicentang, notifikasi muncul setiap **2 jam** mulai `clock-in + 2 jam` selama jam kerja dan tidak melewati `clock-out`.
   - Jika dicentang lalu dibatalkan sebelum `clock-out`, pengingat hanya menjadwalkan slot 2-jam berikutnya yang masih tersisa (tanpa notifikasi susulan untuk slot yang sudah lewat).
4. **WebView Terintegrasi**
   - Membuka **Absen MyRobin**, **Absensi BPOID**, dan **Report** di dalam aplikasi (termasuk redirect HTTPS Google Apps Script).
   - Mendukung tombol *Back* ke riwayat halaman sebelumnya, indikator loading, status offline, dan halaman error dengan tombol *Coba Lagi*.

## Cara Build Lokal

Prasyarat:
- Android Studio Ladybug (2024.2+) atau JDK 17 + Android SDK API 35 + Gradle 8.9.

Langkah build:
```bash
gradle assembleDebug
```
Output APK debug tersedia di `app/build/outputs/apk/debug/app-debug.apk`.

## Cara Menjalankan Test

Jalankan seluruh unit test dan Robolectric UI/WebView test dengan perintah:
```bash
gradle testDebugUnitTest
```
Laporan hasil pengujian dapat dilihat di `app/build/reports/tests/testDebugUnitTest/index.html`.

## Permission & Keterbatasan Eksekusi Background Android

- `POST_NOTIFICATIONS` (Android 13+): Diperlukan agar notifikasi pengingat clock-in dan resume harian dapat tampil.
- `SCHEDULE_EXACT_ALARM` (Android 12+): Digunakan agar alarm pengingat berbunyi tepat waktu. Jika pengguna belum memberikan izin *Alarms & reminders*, aplikasi tetap menjadwalkan pengingat menggunakan fallback `AlarmManager.setAndAllowWhileIdle()` dan menampilkan panduan di layar utama.
- `RECEIVE_BOOT_COMPLETED`: Menjadwalkan ulang alarm secara otomatis setelah perangkat menyala ulang (*reboot*), perubahan zona waktu, perubahan jam sistem, atau pergantian tanggal.
- **Keterbatasan Background Activity Launch:** Sesuai kebijakan keamanan Android 10+, aplikasi tidak memaksa membuka layar (`Activity`) dari background. Pengingat dikirim sebagai notifikasi *heads-up* dengan deep link `absen://home`.
- **Login & Cookie WebView:** Sesi login MyRobin dan Google Apps Script bergantung pada dukungan cookie pihak ketiga dan kebijakan keamanan akun Google/MyRobin.

## Alur Build & Update via GitHub Actions

1. Unggah arsip ZIP ke folder `packages/` (misalnya `packages/first.zip` atau `packages/update.zip`), lalu commit & push.
2. Buka tab **Actions** di GitHub:
   - Jalankan **Push First ZIP to Repository Root** untuk inisialisasi awal.
   - Jalankan **Apply Update ZIP Overlay** untuk menerapkan pembaruan tanpa menghapus file lama.
   - Workflow **Android Debug Build & Unit Tests** akan otomatis berjalan pada setiap push/PR untuk menjalankan test dan menghasilkan artifact APK debug.
