# 🎬 Nelo Cut

**Nelo Cut** is an anti-bloat, privacy-first Android video editor built natively in **Kotlin & Jetpack Compose** with **Google Material You (Material 3 + Dynamic Color)**.

No accounts. No watermarks. No forced subscriptions.

---

## ✨ Key Features

### 🔒 100% On-Device Privacy & Smart Tools
* **Privacy & Redact (Auto-Blur):** Offline AI face tracking powered by **Google ML Kit** that automatically detects and blurs faces frame-by-frame.
* **Clean Export:** Strips hidden EXIF, GPS location, and device metadata before sharing online.
* **Exact MB Target Compression:** Export videos under a strict file size limit (e.g., `10 MB` for Discord, `25 MB` for Email, `50 MB`, or custom size) with optimal bitrate calculation.
* **Smart Silence Cut:** Local audio waveform analysis (`MediaCodec` RMS dB) that detects and removes silent pauses automatically.
* **Auto-Reframe (16:9 → 9:16):** Automatically tracks the speaker using ML Kit to keep them centered for TikTok & Reels.

### 🎞️ Full Multi-Track Video Editing
* **CapCut-Style Multi-Track Timeline:** Synchronized **Video**, **Overlay / Picture-in-Picture (PiP)**, **Audio**, and **Text & Stickers** tracks with smooth two-finger pinch-to-zoom.
* **Per-Segment Speed & Transitions:** Split clips accurately at the playhead, delete segments, adjust speed (`0.25x` – `4.0x`) per clip, and apply smooth transitions (*Crossfade, Slide, Zoom, Whip, Flash*).
* **On-Device AI Auto-Edit (AI Director):** One-tap local AI engine that cuts silences, syncs cuts to audio beats, and adds dynamic zooms.
* **Infinite Scroll Free Templates:** Ready-to-use templates (*TikTok Viral, Beat Sync, Photo Dump, Travel, Tech Review*) — pick your photos/clips and auto-assemble instantly.

### 🌐 Optional Online Asset Library (With Full Offline Support)
* **Trending Music:** Stream a 10-second preview of royalty-free trending tracks or download full audio locally.
* **Stickers & Live GIPHY:** Visual 4-column sticker grid, meme packs, custom PNG imports, and live GIPHY GIF search.
* **Google Fonts:** Download free fonts on demand with local caching.

---

## 📲 Download & Install

1. Go to the [**Releases**](https://github.com) page.
2. Download the latest **`app-debug.apk`** (v5.0.0+).
3. Open the file on your Android device and tap **Install** *(Android 8.0+ required; Android 12+ recommended for full Material You Dynamic Color)*.

---

## 🛠️ Tech Stack

* **Language & UI:** Kotlin, Jetpack Compose, Material 3 (`dynamicDarkColorScheme` / `dynamicLightColorScheme`)
* **Video & Audio Engine:** AndroidX Media3 (`ExoPlayer`, `Transformer`, `Media3 Effect`), `MediaCodec`
* **On-Device AI:** Google ML Kit Face Detection (Bundled Offline)
* **CI/CD:** GitHub Actions automated APK builds

---

## 📱 Follow & Contact

* **TikTok:** https://www.tiktok.com/@nelo.browser?_r=1&_t=ZN-9CZiXNzTbXy
* **Support & Privacy Inquiries:** `nelobrower@gmail.com`

---
*Built by **Nelo inc.***
