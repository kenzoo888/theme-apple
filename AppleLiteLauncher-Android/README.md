# Apple Lite Launcher (Tema Apple Ringan untuk Android)

Proyek Android Launcher minimalis bergaya iOS yang sangat ringan (tanpa library pihak ketiga berat — ukuran APK hasil build sekitar < 1 MB dan hemat RAM).

## Fitur Utama
- **Dynamic Pill** (ala Dynamic Island) di bagian atas menampilkan jam & baterai (ketuk untuk membuka Control Center).
- **Widget Kaca (Frosted Glass)**: Jam/Tanggal & Baterai real-time ala iOS.
- **Grid Ikon Squircle 4 Kolom**: Menampilkan semua aplikasi terpasang (tanpa app drawer berbelit-belit).
- **Spotlight Search Pill**: Cari aplikasi langsung dari layar beranda.
- **Dock Frosted Glass Bawah**: Otomatis memilih 4 aplikasi utama (Telepon, WhatsApp/Pesan, Browser/Chrome, Kamera).
- **Control Center Ringan**: Pintasan cepat ke Wi-Fi, Bluetooth, Layar, Suara, Wallpaper, dan Pengaturan.
- **Izin Minimalis**: Hanya menggunakan `<queries>` untuk membaca daftar aplikasi, tanpa akses internet atau iklan.

## Cara Build Menjadi File .APK (Pilih Salah Satu)

### Opsi 1: Otomatis via GitHub Actions (Tanpa Laptop / Android Studio!)
1. Buat repository baru di GitHub.
2. Ekstrak file `.zip` ini dan unggah **semua isi foldernya** (termasuk folder `.github/workflows/build-apk.yml`) ke repository tersebut.
3. Buka tab **Actions** di GitHub, tunggu sekitar 2 menit hingga selesai.
4. Unduh artifact `AppleLiteLauncher-APK`, ekstrak, lalu pasang file `app-debug.apk` di HP Android Anda.

### Opsi 2: Android Studio (PC / Laptop)
1. Ekstrak file `.zip` ini.
2. Buka folder `AppleLiteLauncher` di **Android Studio**.
3. Tunggu Gradle sync selesai.
4. Klik menu **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. Salin file `app/build/outputs/apk/debug/app-debug.apk` ke HP Android Anda.
