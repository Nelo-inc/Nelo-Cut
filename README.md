# Nelo Cut

Editor video Android nativ, **100% offline**, construit cu **Kotlin**, **Jetpack Compose**, **Google Material You (Pixel Style)**, **AndroidX Media3** și **ML Kit Face Detection (bundled)**.

- Fără cont · Fără reclame · Fără watermark · Fără permisiune `INTERNET`

## Funcții implementate

1. **Export MB (Media3 Transformer offline)**
   - Preset-uri rapide: `10 MB Discord`, `25 MB Email`, `50 MB` și Slider M3 (`2 MB` – `500 MB`).
   - Calcul automat bitrate video optim: `((Dimensiune_țintă_KB × 8) / Durată_secunde) - Audio_bitrate` cu marjă de siguranță **5%**.
   - Preset-uri Anti-Bloat: `WhatsApp Status`, `Instagram Reels 1080p 60fps`, `Archive H.265 (HEVC)`.
   - **Clean Export (Privacy)**: Switch M3 activat implicit („Șterge metadatele EXIF / GPS / Dispozitiv”) cu remuxing lossless `MediaExtractor` + `MediaMuxer` și salvare în Galerie (`Movies/NeloCut` via `MediaStore`).

2. **Clean Cut (Smart Silence Cut 100% local)**
   - Decodare audio nativă cu `MediaExtractor` + `MediaCodec` în PCM 16-bit și calcul RMS (dBFS) pe ferestre de **50 ms**.
   - Slidere M3 pentru prag liniște (`-50 dB` – `-20 dB`, implicit `-35 dB`) și durată minimă pauză (`0.2s` – `2.0s`, implicit `0.5s`).
   - Evidențiere vizuală a pauzelor pe timeline și aplicare jump-cut într-un singur tap cu previzualizare live în ExoPlayer.

3. **Auto-Blur Offline (ML Kit bundled)**
   - `com.google.mlkit:face-detection:16.1.7` inclus direct în APK (zero descărcări).
   - Detectare coordonate fețe cadru cu cadru (`MediaMetadataRetriever`), urmărire și mascare live peste ExoPlayer și randare în fișierul exportat (`OverlayEffect`).

4. **Auto-Reframe 16:9 → 9:16 (Urmărire subiect)**
   - Decupare dinamică pentru TikTok / Reels cu interpolare și netezire exponențială a centrului feței detectate de ML Kit (fără tremur), atât în previzualizarea live, cât și la export (`MatrixTransformation` + `Presentation`).

## Compilare automată APK pe GitHub

Workflow-ul `.github/workflows/build-apk.yml` compilează `./gradlew assembleDebug` cu JDK 17 și Android SDK 35 la fiecare `push` și încarcă `.apk` în **GitHub Actions → Artifacts**.
