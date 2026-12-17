# ProfilGoogle (Android)

Aplikasi Android untuk menyimpan banyak akun Google dan membukanya di **browser tertanam di dalam aplikasi**, satu area per akun, tiap akun punya sesi login terpisah. Versi HP dari aplikasi Windows ProfilGoogle.

## Fitur
- Daftar akun (tanpa batas), tiap akun bisa diberi nama, email, password (opsional), dan **halaman awal (URL)** sendiri.
- Ketuk akun → browser akun itu terbuka di dalam aplikasi ke URL-nya (kosong = login Google).
- Isi email & password otomatis di halaman login Google (berhenti sebelum tombol terakhir; verifikasi/2FA oleh pengguna).
- Pemisahan sesi per akun lewat multi-profil WebView (bila WebView perangkat mendukung; kalau tidak, sesi dibagi).
- Password disimpan terenkripsi di perangkat (Android Keystore / EncryptedSharedPreferences).

## Cara dapat file .apk
APK dibangun otomatis oleh **GitHub Actions** (lihat `.github/workflows/build-apk.yml`). Setelah push ke `main`, buka tab **Actions**, pilih run terbaru, dan unduh artifact **ProfilGoogle-apk**. Itu APK debug yang bisa langsung dipasang (aktifkan "Install unknown apps" di HP).

## Build lokal (opsional, perlu Android SDK)
```
./gradlew assembleDebug
# hasil: app/build/outputs/apk/debug/app-debug.apk
```

## Catatan
- Google kadang menolak login di dalam webview ("browser mungkin tidak aman"). Bila itu terjadi, login manual sekali di jendelanya; sesi tetap tersimpan.
- APK debug ini belum ditandatangani untuk Play Store; untuk distribusi resmi perlu signing release.
