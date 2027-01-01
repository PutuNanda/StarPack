# StarPack 📦✨

<img src="res/drawable-nodpi/icon_art.png" width="128" alt="StarPack icon">

An Android app that packs hundreds of timelapse photos into a single **.lvf** (Lossless Video Format) file without altering the photos.

**Download:** [apps/StarPack-1.2.0.apk](apps/StarPack-1.2.0.apk) (Android 8.0+)

## Features
- Create from JPG, PNG, DNG, HEIC, WebP, BMP or AVIF photos (decoding depends on your Android version), with custom FPS and sorting by name or date
- Choose a whole folder for large photo sets, with a free space check
- Add photos and folders several times without duplicates, then cancel or clear with the trash button (originals are never deleted)
- Import, export, create and convert keep running in the background with a notification (some phones may still stop apps removed from recents)
- Every new, imported or exported file is verified automatically
- Video player with slider, play/pause, double-tap to skip 10 seconds, and fullscreen
- **Play original:** plays the original files without the preview cache (uncompressed 16-bit DNG is processed on the GPU)
- Unreadable photos (trashed or unfinished files) are skipped
- Convert to MP4: parallel photo decoding, GPU scaling and color conversion, hardware encoding; the video fits the widest and tallest photo, with black bars around the others
- Edit video: extract the original images, or change the FPS without copying the file
- Rename, export and import
- In-app updates from this repository (on launch or from Settings), checked with SHA-256
- Library folders: My LVF, My MP4, My Audios and My Projects 
- Video editor (first version): projects saved as .spe, add, move, trim and speed up clips, export to MP4 (no audio yet)
- Optional file name when creating
- Settings: optional home screen rotation
- In-app updates from this repository (the app connects to GitHub to check `apk/version.json`)

## The .lvf format
A standard ZIP archive containing:
- `Data/`: the original photos, byte for byte
- `metadata.json`: `fps` and the list of `frames` (`index`, `file`, `next`, `sha256`)

## Limitations
- MP4 output is lossy, and is scaled down if your phone's encoder cannot handle the original resolution.
- DNG previews and MP4 conversion depend on Android's RAW decoder.
- Original playback may not reach full speed with large files. It was around 6 FPS with ~24 MB frames on a Redmi Note 14 Pro 5G.
- Uninstalling the app deletes the videos stored inside it. Export them first.

## Build
On Ubuntu 24.04, see the comments at the top of `build.sh`.

## License
MIT, see [LICENSE](LICENSE). Icons by [Lucide](https://lucide.dev), see [LICENSE-lucide](LICENSE-lucide).
