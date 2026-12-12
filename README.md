# HuTao Runner

Aplikasi Android lokal (ARM64) untuk menjalankan bot WhatsApp **HuTao-MD** langsung di perangkat tanpa Termux, tanpa `npm install`, dan tanpa panel.

## Fitur Utama
- Runtime Node.js v18.20.4 (`nodejs-mobile`) dan binary FFmpeg ARM64 tertanam di dalam APK.
- Layanan latar belakang (`ForegroundService` di proses `:bot`) dengan `WakeLock` dan tombol izin optimasi baterai.
- Tautan WhatsApp lewat Pairing Code 8 digit langsung di layar utama.
- Catatan aktivitas real-time dengan filter (`Semua`, `Perintah`, `Error`) dan kolom kirim perintah langsung.
- Pengaturan visual `settings.js`, pemilih tema (`Terang`, `Gelap`, `Sistem`), pembaruan SC dari GitHub, dan cadangan sesi WA.
- Build otomatis APK + arsip `hutao-deps-android-arm64.tar.gz` melalui GitHub Actions.
