# HANDOFF — Absen dulu ah!

**Nama aplikasi:** Absen dulu ah!  
**Application ID / package:** `com.i3arc.absen`  
**Developer:** `wr4ma`  
**Platform:** Android  
**Status:** Implementasi awal selesai dan dikemas dalam `first.zip` (menunggu eksekusi GitHub Actions)  
**Aturan proyek:** Setiap perubahan kode, konfigurasi, atau workflow wajib disertai pembaruan `HANDOFF.md`.

## 1. Tujuan

Bangun aplikasi Android internal yang sederhana untuk:
- Mengingatkan karyawan melakukan clock-in dan clock-out.
- Mengelola target jam kerja harian.
- Mengingatkan pengisian resume harian sampai pengguna menandainya selesai.
- Membuka halaman MyRobin, BPOID, dan Report di dalam aplikasi, bukan melempar pengguna ke browser eksternal.

Aplikasi adalah pengingat dan launcher halaman web. Jangan mengklaim telah melakukan absensi atau mengirim report otomatis.

## 2. Teknologi dan prinsip implementasi

- Kotlin, Android Studio project, Gradle Kotlin DSL (AGP 8.7.2, Kotlin 2.0.21, Gradle 8.9).
- UI native Android dengan Jetpack Compose & Material 3.
- **Minimum SDK: API 26 (Android 8.0 Oreo)** — dipilih karena mendukung `NotificationChannel` dan `java.time` secara native tanpa desugaring tambahan serta mencakup perangkat Android modern; Target SDK: API 35.
- Menggunakan `WebView` untuk tiga tautan internal dengan Safe Browsing dan TLS penuh (`usesCleartextTraffic="false"`).
- Menggunakan `Preferences DataStore` untuk menyimpan pengaturan jam kerja, hari aktif, dan tanggal status resume.
- Menggunakan `AlarmManager` (`setExactAndAllowWhileIdle`) untuk pengingat terjadwal, dengan pemeriksaan `canScheduleExactAlarms()` pada Android 12+ dan fallback terdokumentasi ke `setAndAllowWhileIdle()` bila izin belum diberikan.
- Menggunakan `NotificationChannel` (`IMPORTANCE_HIGH`) dan `POST_NOTIFICATIONS` pada Android 13+.
- Menjadwalkan ulang alarm setelah reboot (`BOOT_COMPLETED`, `LOCKED_BOOT_COMPLETED`), perubahan zona waktu (`TIMEZONE_CHANGED`), perubahan jam (`TIME_SET`), pergantian tanggal (`DATE_CHANGED`), dan pembaruan aplikasi (`MY_PACKAGE_REPLACED`).
- Tidak meminta permission kontak, lokasi, SMS, atau penyimpanan.
- Tidak menyimpan kredensial MyRobin/BPOID/Report dan tidak menonaktifkan TLS WebView.

## 3. Pengaturan jam kerja

Halaman utama menyediakan:
1. Pengaturan **Clock-in**.
2. Pengaturan **Clock-out**.
3. Switch **Atur clock-out manual**.

Perilaku:
- Default clock-out dihitung otomatis: `clock-in + 9 jam 30 menit`.
- Jika toggle manual tidak aktif, perubahan clock-in otomatis memperbarui clock-out.
- Jika toggle manual aktif, pengguna dapat menentukan clock-out sendiri dan perubahan clock-in tidak menimpa nilai manual.
- Jam kerja yang berlaku beserta pengingat berikutnya ditampilkan jelas di kartu ringkasan.
- Pengguna dapat mengaktifkan/menonaktifkan hari aktif (Senin–Minggu, default semua aktif).

## 4. Pengingat clock-in

- Setiap hari aktif, dijadwalkan pengingat **10 menit sebelum** jam clock-in.
- Notifikasi menampilkan pesan pengingat clock-in dengan aksi membuka halaman utama aplikasi (`absen://home`).
- Menggunakan notifikasi heads-up sesuai izin/prioritas tanpa memaksa background activity launch.
- Jika waktu pengingat hari ini sudah lewat saat jadwal disimpan atau perangkat reboot, kalkulator langsung menghitung jadwal hari aktif berikutnya.

## 5. Resume harian

Di halaman utama ditampilkan checkbox **Resume harian sudah diisi**.

Perilaku:
- Status checkbox disimpan berdasarkan tanggal lokal (`LocalDate` zona waktu perangkat).
- Status otomatis kembali belum dicentang pada pergantian hari lokal.
- Jika belum dicentang, dijadwalkan notifikasi pengingat setiap 2 jam dimulai pada `clock-in + 2 jam` selama jam kerja dan tidak melewati jam clock-out (`slot <= clockOut`).
- Jika checkbox dicentang, seluruh pengingat resume terjadwal untuk tanggal tersebut dibatalkan.
- Jika checkbox dicentang lalu dibatalkan sebelum clock-out, pengingat dilanjutkan hanya pada slot 2-jam berikutnya yang masih berada dalam jam kerja (`> now` dan `<= clockOut`), tanpa notifikasi susulan untuk slot yang sudah lewat.
- Setelah clock-out, tidak ada lagi notifikasi resume untuk hari tersebut.

## 6. Halaman dan tautan WebView

Tiga tombol layanan pada beranda membuka `ServiceWebViewScreen` di dalam aplikasi:

| Nama menu | URL |
|---|---|
| Absen MyRobin | `https://mitra.myrobin.id/` |
| Absensi BPOID (jika ada roster, khusus CF) | `https://script.google.com/macros/s/AKfycbzlBbOplElx4FrqJJXQwKJBmvMhZpYCssoZuNFwkpvDUhjvZTHyRzFrXbiyVLMG2J8/exec` |
| Report | `https://script.google.com/a/macros/myrobin.id/s/AKfycbxse4Sc9gY-7AHbQQBjj821bJMoPInAj_Sq435u5cTmRIB-_IGXZM7C4UhFo38MjVPY/exec` |

## 7. Desain UX

- Nama tampilan: **Absen dulu ah!**
- Beranda menampilkan tanggal lokal, jam clock-in, jam clock-out, status resume harian, status izin notifikasi & exact alarm, dan tombol tiga layanan.
- Dialog konfirmasi ditampilkan sebelum mereset seluruh pengaturan.
- Menggunakan Bahasa Indonesia dan komponen Material 3 dengan ukuran sentuh minimal `48dp`.

## 8. Pengujian wajib

Unit dan Robolectric test tersedia di `app/src/test/java/com/i3arc/absen/`:
- `WorkScheduleCalculatorTest.kt`
- `SchedulePersistenceAndAlarmTest.kt`
- `WebViewPolicyAndUiTest.kt`

## 9. GitHub Actions dan distribusi ZIP

Workflow tersedia di `.github/workflows/`:
- `push-first-zip.yml`
- `apply-update-zip.yml`
- `android-build.yml`

## 10. Prosedur handoff untuk setiap perubahan

Pada setiap perubahan:
1. Perbarui bagian status/perubahan di bagian bawah dokumen ini.
2. Catat file yang diubah dan alasan perubahan.
3. Catat keputusan teknis, permission baru, dan dampaknya.
4. Catat hasil build/test yang benar-benar dijalankan. Jangan mengklaim test lulus jika belum dijalankan.
5. Jika perubahan akan dikirim sebagai ZIP update, pastikan ZIP berisi `HANDOFF.md` terbaru.
6. Pastikan workflow GitHub Actions berhasil dan commit yang dihasilkan dapat ditelusuri.

## 11. Catatan perubahan

### 2026-12-04 — Spesifikasi awal
- Dibuat spesifikasi aplikasi, perilaku pengingat, WebView, pengujian, dan alur GitHub Actions.
- Belum ada source code Android yang dibuat atau diuji.

### 2026-12-05 — Implementasi awal project Android & GitHub Actions (`first.zip`)
- **File yang dibuat:**
  - Konfigurasi Gradle Kotlin DSL: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/wrapper/gradle-wrapper.properties`, `gradlew`, `gradlew.bat`, `.gitignore`, `app/build.gradle.kts`, `app/proguard-rules.pro`.
  - Manifest & resource: `app/src/main/AndroidManifest.xml`, `strings.xml`, `themes.xml`, dan ikon adaptif `ic_launcher`.
  - Domain & logika jadwal: `WorkScheduleModels.kt`, `WorkScheduleCalculator.kt`.
  - Penyimpanan lokal: `SchedulePreferencesRepository.kt` (Preferences DataStore).
  - Notifikasi & penjadwalan alarm: `NotificationHelper.kt`, `ReminderScheduler.kt`, `ReminderReceiver.kt`, `SystemEventReceiver.kt`.
  - UI Compose & WebView: `AbsenApplication.kt`, `MainActivity.kt`, `MainViewModel.kt`, `HomeScreen.kt`, `Theme.kt`, `WebViewPolicy.kt`, `ServiceWebViewScreen.kt`.
  - Pengujian unit & Robolectric: `WorkScheduleCalculatorTest.kt`, `SchedulePersistenceAndAlarmTest.kt`, `WebViewPolicyAndUiTest.kt`.
  - Dokumentasi & CI/CD: `README.md`, `HANDOFF.md`, `.github/workflows/push-first-zip.yml`, `.github/workflows/apply-update-zip.yml`, `.github/workflows/android-build.yml`.
- **Keputusan teknis & permission:**
  - `minSdk = 26`, `targetSdk = 35`, Java 17, Jetpack Compose Material 3.
  - Permission hanya `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, dan `RECEIVE_BOOT_COMPLETED`.
  - Fallback ke `setAndAllowWhileIdle()` diterapkan apabila izin exact alarm belum diberikan pengguna.
- **Status build & test:**
  - Arsip `first.zip` telah dibuat dengan seluruh file berada di root arsip.
  - Build APK dan eksekusi `./gradlew testDebugUnitTest` **belum dijalankan** secara lokal di lingkungan pembuatan ZIP dan wajib diverifikasi melalui workflow GitHub Actions (`android-build.yml`).

### 2026-12-05 — Pengemasan ulang ke `update.zip` tanpa `.github/workflows/`
- **Perubahan:**
  - Seluruh source code project awal (`Absen dulu ah!`, `com.i3arc.absen`) dikemas ulang ke `update.zip` di root arsip agar dapat diekstrak otomatis oleh workflow `apply-update-zip.yml` dari root repository (`./update.zip`).
  - Folder `.github/workflows/` dihapus dari dalam arsip ZIP karena `GITHUB_TOKEN` pada GitHub Actions dibatasi dan menolak `git push` yang menyentuh file workflow.
  - Memperbarui `HANDOFF.md` sesuai prosedur handoff.
- **Status build & test:**
  - Arsip `update.zip` siap diunggah ke root repository (`update.zip`); build APK dan unit test menunggu eksekusi workflow GitHub Actions.
### 2026-12-05 — Perbaikan error kompilasi Kotlin (`SystemEventReceiver` & `ServiceWebViewScreen`)
- **File yang diubah:**
  - `app/src/main/java/com/i3arc/absen/alarm/SystemEventReceiver.kt`: mengganti konstanta `Intent.ACTION_TIME_SET` (tidak tersedia di Android SDK) menjadi `Intent.ACTION_TIME_CHANGED` (yang bernilai `"android.intent.action.TIME_SET"`).
  - `app/src/main/java/com/i3arc/absen/ui/webview/ServiceWebViewScreen.kt`: memperbaiki karakter newline mentah di dalam string literal dialog blokir tautan (`\n\n`).
  - `app/src/test/java/com/i3arc/absen/SchedulePersistenceAndAlarmTest.kt`: menyesuaikan konstanta `Intent.ACTION_TIME_CHANGED` pada unit test.
  - `HANDOFF.md`: memperbarui catatan perubahan.
- **Status build & test:**
  - Ditemukan kegagalan kompilasi `:app:compileDebugKotlin` pada run GitHub Actions sebelumnya; perbaikan dikemas dalam overlay `update.zip` untuk verifikasi ulang `gradle assembleDebug --no-daemon`.
