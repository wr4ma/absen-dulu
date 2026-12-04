# Absen dulu ah! 🔔

![Versi APK](https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fraw.githubusercontent.com%2Fwr4ma%2Fabsen-dulu%2Fmain%2Freleased%2Fversion.json&query=%24.versionName&label=versi%20APK&color=3DDC84&logo=android&logoColor=white)
![Last Commit](https://img.shields.io/github/last-commit/wr4ma/absen-dulu?label=last%20update&logo=github)
![Platform](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white)
![Bahasa](https://img.shields.io/github/languages/top/wr4ma/absen-dulu?logo=kotlin&logoColor=white)
![Min SDK](https://img.shields.io/badge/min%20SDK-26%20(Android%208.0)-3DDC84?logo=android&logoColor=white)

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

## ⬇️ Download

<p align="center">
  <a href="https://raw.githubusercontent.com/wr4ma/absen-dulu/main/released/app-debug.apk">
    <img src="https://img.shields.io/badge/Download-Apk%20Versi%20Terbaru-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Download Apk Versi Terbaru" width="360">
  </a>
</p>
