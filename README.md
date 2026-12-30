# StarPack 📦✨

<img src="res/drawable-nodpi/icon_art.png" width="128" alt="StarPack icon">

Aplikasi Android untuk mengemas ratusan foto timelapse menjadi satu file **.lvf** tanpa mengubah isi fotonya.

**Unduh APK:** [apk/StarPack-v2.1.apk](apk/StarPack-v2.1.apk) (Android 8.0+)

## Fitur
- Impor JPG, PNG, DNG; atur FPS dan urutan (nama atau tanggal)
- File .lvf dicek otomatis dengan SHA-256 setelah dibuat
- Player dengan buffer dan cache preview (cache dihapus saat aplikasi ditutup)
- Play RAW (GPU): DNG 16-bit tanpa kompresi, buffer di RAM (eksperimen, belum mencapai 30 FPS)
- Export dan import (dicek otomatis), rename
- Player: slider, play/pause, ketuk 2x untuk lompat 10 detik, fullscreen
- Edit video: ekstrak foto asli, ubah FPS tanpa menyalin file
- Settings: rotasi layar utama (default mati)
- Konversi ke MP4 secara paralel

## Format .lvf
ZIP biasa berisi:
- `Data/` : foto asli, byte per byte
- `metadata.json` : `fps` dan daftar `frames` (`index`, `file`, `next`, `sha256`)

## Batasan
- MP4 bersifat lossy, dan diperkecil kalau encoder HP tidak sanggup ukuran aslinya.
- Preview dan MP4 dari DNG bergantung pada decoder Android.
- Uninstall menghapus video di dalam aplikasi. Export dulu.

## Build
Lihat komentar di `build.sh`.

## Lisensi
Ikon dari [Lucide](https://lucide.dev) (lisensi ISC, lihat `LICENSE-lucide`).

MIT, lihat [LICENSE](LICENSE).
