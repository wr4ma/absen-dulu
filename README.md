# Absen dulu ah! 🔔

Aplikasi Android internal yang mengingatkan kamu untuk **clock-in**, **clock-out**, dan mengisi **resume harian**. Halaman **MyRobin**, **BPOID**, dan **Report** juga bisa dibuka langsung di dalam aplikasi.

> ℹ️ Aplikasi ini hanya **pengingat dan pembuka halaman web**. Aplikasi **tidak** menyimpan password dan **tidak** melakukan absen atau kirim report otomatis.

## Apa yang bisa dilakukan?

| Fitur | Penjelasan |
|---|---|
| ⏰ **Atur jam kerja** | Jam clock-out otomatis dihitung 9 jam 30 menit setelah clock-in. Bisa diatur manual, dan kamu bisa memilih hari mana saja pengingat aktif. |
| 🔔 **Pengingat clock-in** | Notifikasi muncul 10 menit sebelum jam clock-in. Ketuk notifikasi untuk membuka aplikasi. |
| 📝 **Pengingat resume** | Jika resume belum dicentang, kamu diingatkan tiap 2 jam selama jam kerja (mulai clock-in + 2 jam, berhenti di clock-out). Centang akan reset otomatis setiap hari. |
| 🌐 **Buka web di aplikasi** | Absen MyRobin, Absensi BPOID, dan Report terbuka di dalam aplikasi. Ada tombol *Kembali*, indikator loading, dan tombol *Coba Lagi* jika error atau offline. |

## Izin yang dibutuhkan

- **Notifikasi** (Android 13+): agar pengingat bisa tampil.
- **Alarm & pengingat** (Android 12+): agar pengingat tepat waktu. Jika belum diizinkan, pengingat tetap jalan tapi waktunya bisa kurang presisi.
- **Jalan otomatis setelah restart**: alarm dijadwalkan ulang saat HP menyala, zona waktu atau jam berubah.

**Perlu diketahui:**
- Android tidak mengizinkan aplikasi membuka layar sendiri dari background, jadi pengingat selalu berupa notifikasi.
- Login MyRobin dan Google bergantung pada pengaturan cookie dan keamanan akun kamu.

---

## 🛠️ Untuk Developer

**Build APK debug**

Butuh Android Studio Ladybug (2024.2+) atau JDK 17 + Android SDK API 35 + Gradle 8.9.

```bash
gradle assembleDebug
```
Hasil: `app/build/outputs/apk/debug/app-debug.apk`

**Jalankan test**

```bash
gradle testDebugUnitTest
```
Laporan: `app/build/reports/tests/testDebugUnitTest/index.html`

**GitHub Actions**

1. Taruh file ZIP di folder `packages/` (mis. `first.zip` atau `update.zip`), lalu commit dan push.
2. Di tab **Actions**, jalankan:
   - **Push First ZIP to Repository Root**: untuk setup awal.
   - **Apply Update ZIP Overlay**: untuk update tanpa menghapus file lama.
3. **Android Debug Build & Unit Tests** jalan otomatis di setiap push/PR dan menghasilkan APK debug.
