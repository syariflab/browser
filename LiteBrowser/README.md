# Lite Browser

Browser WebView ringan: Kotlin, tanpa library pihak ketiga di APK, min Android 6 (API 23).

## Struktur
- `app/src/main/java/.../MainActivity.kt`: UI, tab (maks. 5), riwayat (100), beranda
- `app/src/main/java/.../UrlUtil.kt`: URL atau pencarian Google
- `.github/workflows/build.yml`: lint, test, build APK

## Build (dari HP lewat Termux)
Buat repository kosong di GitHub dan token dengan izin `repo` + `workflow`. Lalu:

    pkg install git unzip
    termux-setup-storage
    unzip ~/storage/downloads/LiteBrowser.zip -d ~
    cd ~/LiteBrowser
    git init -b main
    git add .
    git -c user.name=me -c user.email=me@example.com commit -m "Lite Browser"
    git remote add origin https://github.com/USERNAME/REPO.git
    git push -u origin main

Saat diminta password, tempel token.

## Unduh dan instal
Tab **Actions** → run terbaru → **Artifacts** → `LiteBrowser-debug`. Ekstrak ZIP, buka APK, izinkan instal dari sumber tidak dikenal.
Kunci debug berbeda di tiap run CI, jadi hapus versi lama sebelum memasang build baru.

## Release (opsional)
    keytool -genkeypair -keystore release.jks -alias lite -keyalg RSA -keysize 2048 -validity 10000
    base64 -w0 release.jks

Simpan sebagai secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Simpan file keystore baik-baik.

## Belum didukung
Unduhan file, upload file, video layar penuh, izin kamera/lokasi.

## Uji manual
URL, pencarian, kembali/maju, refresh, beranda, buat/pindah/tutup tab, riwayat, ubah beranda, rotasi, tema gelap.
