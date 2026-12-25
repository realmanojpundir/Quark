<div align="center">

  <img src="Assets/logo.png" alt="Quark Logo" width="112" height="112">

  <h1>Quark</h1>

  <h3>An all-in-one YouTube, Music, Shorts &amp; DJ Studio app for Android — built with Jetpack Compose and Material 3.</h3>

  <p>
    <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white">
    <img alt="Version 1.0.0" src="https://img.shields.io/badge/Version-1.0.0-6750A4?style=for-the-badge">
    <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.5-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white">
    <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white">
    <img alt="Media3 ExoPlayer" src="https://img.shields.io/badge/Media3-ExoPlayer-FF0000?style=for-the-badge&logo=youtube&logoColor=white">
    <a href="License"><img alt="License: GPL-3.0" src="https://img.shields.io/badge/License-GPL%20v3-blue?style=for-the-badge"></a>
  </p>

  <p>
    Privacy-respecting video &amp; music playback with on-device recommendations, offline downloads,<br>
    inline Home autoplay previews, and a full dual-deck <b>DJ Studio</b> — no ads, no tracking, no account required.
  </p>

  <p>
    <a href="#-highlights"><b>Highlights</b></a> ·
    <a href="#-dj-studio"><b>DJ Studio</b></a> ·
    <a href="#-screenshots"><b>Screenshots</b></a> ·
    <a href="#-tech-stack"><b>Tech Stack</b></a> ·
    <a href="#-build-from-source"><b>Build</b></a> ·
    <a href="#-support-development"><b>Support (UPI)</b></a> ·
    <a href="#-license"><b>License</b></a>
  </p>

  <p>
    <a href="https://github.com/realmanojpundir">
      <img alt="Developer: Manoj Pundir" src="https://img.shields.io/badge/Developer-Manoj%20Pundir-181717?style=flat-square&logo=github">
    </a>
  </p>

</div>

---

## ✨ Highlights

| Area | What Quark Brings |
| :--- | :--- |
| **Smart Home Feed** | On-device recommendations with category chips, Grid &amp; List layouts, Continue Watching, and **Autoplay on Home enabled by default** (muted inline preview with captions, scrubbing &amp; seamless watch-page handoff). |
| **Clean Video Player** | Smooth Media3 playback with classic YouTube-style **white circular buffering spinner** &amp; **circular Home pull-to-refresh**, clean top bar (Sleep Timer tucked cleanly inside player Settings), Background Play, PiP, and Audio-only mode. |
| **Ad-Free &amp; Cleaner Viewing** | Built-in **SponsorBlock**, **DeArrow**, and **Return YouTube Dislike** support, plus interactive chapters, transcripts, comments, saved comments, notes, and live chat. |
| **DJ Studio** | Built-in dual-deck turntable mixer with Crossfader, Automix, Auto-Fade, BPM sync, EQ &amp; trending audio presets, Sound FX, and YouTube + local `.mp3`/`.m4a` mixing. |
| **Music &amp; Audio** | Dedicated Music tab with synced lyrics, crossfade, equalizer, local media playback, lock screen controls, song recognition, and Last.fm / Libre.fm / ListenBrainz scrobbling. |
| **Privacy &amp; Control** | **Deep Quark Mode** (pause learning &amp; search history), **Quark Recap**, multiple profiles, device sync, Play on remote control, app lock, digital wellbeing limits, and full backup/restore. |
| **Android TV &amp; Widgets** | Material 3 Android TV experience and customizable home screen widgets. |

---

## 🎛 DJ Studio

Quark ships with a dedicated **DJ Studio** right inside the app:

- **Dual-Deck Mixing** — Independent **Deck 1** and **Deck 2** with separate queues, master volume/mute, and a smooth **Crossfader**.
- **Smart Transitions** — Toggle **Automix** or trigger one-tap **Auto-Fade** between decks.
- **Turntable Precision** — **BPM** display with **SYNC**, **Cue A / Cue B** markers, **-4B / +4B** beat jumps, and **Pitch Spin Up / Down**.
- **Per-Deck Audio Shaping** — Dedicated controls for **Volume, Bass, Vocal, Treble, Filter, and Pitch**.
- **EQ &amp; Trending Presets** — `Flat`, `Bass Boost`, `Vocal Cut`, `Bass Kill`, `Club Mix`, `Treble Boost`, plus `Flanger / Phaser`, `Slowed + Reverb`, `Nightcore`, `Lo-Fi`, `8D Audio`, `Echo`, `Delay`, and `Reverb`.
- **Sound FX &amp; Custom Samples** — Built-in FX pads plus custom `.mp3` / `.wav` FX uploads with adjustable FX volume.
- **Hybrid Track Picker &amp; Save** — Mix songs from **YouTube search** and **local `.mp3` / `.m4a` files**, reorder or send tracks between deck queues, and save **128kbps M4A** audio with cover art to `Music/Quark`.

---

## 📱 Features Overview

### Home &amp; Discovery
- Personalized Home feed with on-device learning — your taste profile never leaves your device.
- **Autoplay on Home** enabled by default (`Always`, `Wi-Fi only`, or `Off` in Settings) with automatic safety gates for **Battery Saver**, **low-RAM devices**, **high temperature**, **TalkBack**, **casting**, and **active playback**.
- **Deep Quark Mode** — long-press the Quark logo or title on Home to pause recommendation learning and search history.
- **Subscriptions** feed with channel pinning, custom groups, sorting, and Shorts/Live/Upcoming filters.
- Dedicated **Search**, **Categories**, **Channel pages**, **Community posts**, and **Shorts** feed.

### Video Player
- Media3/ExoPlayer playback with resolution &amp; track selection, queue management, and swipe gestures.
- Clean **classic circular spinner** on both the player overlay and Home pull-to-refresh (toggleable anytime in **Settings → Appearance → Style**).
- Streamlined top bar on normal and fullscreen modes; **Sleep Timer** remains accessible inside the player Settings sheet and audio control card.
- Offline downloads with audio track choice, dedicated **Library**, **Playlists**, and **Watch History** screens.

### Appearance, Sync &amp; Wellbeing
- Material 3 dynamic theming, light/dark modes, custom themes, fonts, and haptics.
- Multi-profile support, device sync, remote playback (**Play on**), and backup/restore (including NewPipe subscription/history/playlist formats).
- App lock and digital wellbeing tools (daily watch time limits &amp; break reminders).
- **Quark Recap** for monthly, yearly, and all-time watching and listening insights.

---

## 📸 Screenshots

| Home | Video Player | Music |
| :---: | :---: | :---: |
| <img src="Assets/Home.jpeg" alt="Home Screen" width="240"> | <img src="Assets/VideoPlayer.jpeg" alt="Video Player" width="240"> | <img src="Assets/Music.jpeg" alt="Music Screen" width="240"> |

| Music Player | Lyrics | Shorts |
| :---: | :---: | :---: |
| <img src="Assets/MusicPlayer.jpeg" alt="Music Player" width="240"> | <img src="Assets/Lyrics.jpeg" alt="Synced Lyrics" width="240"> | <img src="Assets/Shorts.jpeg" alt="Shorts Feed" width="240"> |

<details>
<summary><b>View more screenshots</b></summary>
<br>

| Subscriptions | Channel | Library |
| :---: | :---: | :---: |
| <img src="Assets/Subscriptions.jpeg" alt="Subscriptions" width="240"> | <img src="Assets/Channel.jpeg" alt="Channel Page" width="240"> | <img src="Assets/Library.jpeg" alt="Library" width="240"> |

| Playlist | Album | Artist | Your Taste |
| :---: | :---: | :---: | :---: |
| <img src="Assets/Playlist.jpeg" alt="Playlist" width="200"> | <img src="Assets/Album.jpeg" alt="Album" width="200"> | <img src="Assets/Artist.jpeg" alt="Artist" width="200"> | <img src="Assets/YourTaste.jpeg" alt="Your Taste" width="200"> |

</details>

---

## 🛠 Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language &amp; UI** | Kotlin 2.5 · Jetpack Compose · Material 3 Expressive |
| **Architecture &amp; DI** | Hilt · Coroutines / Flow · Navigation Compose · Paging 3 |
| **Media &amp; Audio** | AndroidX Media3 / ExoPlayer 1.11.2 · HLS / DASH · Audio Effects |
| **Networking &amp; Data** | OkHttp 5.5.1 · Ktor 3.6.3 · Room 2.8.5 · DataStore 1.3.0 · `kotlinx.serialization` |
| **Images, QR &amp; Widgets** | Coil 3.7.0 · ZXing 3.6.0 (native styled UPI QR &amp; sync QR) · CameraX · Glance 1.2.0 |
| **Background &amp; Compatibility** | WorkManager 2.12.0 · Core Library Desugaring (`minSdk 26`, `targetSdk 36`, `compileSdk 37`) |

---

## 🚀 Build from Source

Quark defines two product flavors:
- **`github`** *(default)* — includes in-app updater support.
- **`foss`** — without the in-app updater.

Always use flavor-prefixed Gradle tasks:

```bash
# Build debug APK (GitHub flavor)
./gradlew :app:assembleGithubDebug

# Build debug APK (FOSS flavor)
./gradlew :app:assembleFossDebug

# Run unit tests
./gradlew :app:testGithubDebugUnitTest
```

On Windows PowerShell, use `.\gradlew.bat` instead of `./gradlew`.

**Requirements:**
- Android Studio (latest stable / Canary with JDK 21)
- Android SDK 37 (`compileSdk = 37`, `targetSdk = 36`, `minSdk = 26`)

---

## 💛 Support Development

Quark is free, ad-free, and open source. If you enjoy using it and would like to support development, you can contribute directly via **UPI**:

| Method | Payee Name | UPI ID |
| :--- | :--- | :--- |
| **UPI** *(GPay, PhonePe, Paytm, BHIM)* | **Manoj Kumar** | `realmanojpundir@okhdfcbank` |

> You can also open **Settings → Support &amp; Donations** inside Quark to scan the built-in styled **UPI QR code**, launch your UPI app directly, or copy the UPI ID in one tap.

---

## 🙏 Credits &amp; Acknowledgments

Quark builds on the shoulders of incredible open-source projects:

- **[Flow](https://github.com/Flow-Tube/Flow)** (`Copyright (C) 2025-2026 A-EDev`) — The upstream GPLv3 foundation this project is built upon and customized from.
- **[NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor)** — Where extraction architecture began, and source of relative-date word lists.
- **[PipePipe](https://codeberg.org/NullPointerException/PipePipe)** — Reference for SABR and InnerTube streaming concepts.
- **[MetroList](https://github.com/MetrolistGroup/Metrolist)** — Inspiration for hybrid music fetching and lyrics handling.
- **[LibreTube](https://github.com/LibreTube/LibreTube)** — Inspiration for SponsorBlock and DeArrow workflows.
- **[Media3 / ExoPlayer](https://developer.android.com/media/media3)**, **[Jetpack Compose](https://developer.android.com/jetpack/compose)**, **[Material Design 3](https://m3.material.io/)**, and **[ZXing](https://github.com/zxing/zxing)**.

See `app/src/main/assets/licenses/notices.txt` for bundled third-party data licenses (Snowball, stopwords-iso, FrequencyWords, OpenCC).

---

## 📄 License

**Quark** is free and open-source software distributed under the **GNU General Public License v3.0 (GPL-3.0)**. See the [License](License) file for the full text.

- **Quark Developer &amp; Maintainer:** [Manoj Pundir](https://github.com/realmanojpundir)
- **Upstream Base Project:** Flow — Copyright © 2025–2026 A-EDev (GPL-3.0)

> Any redistribution or derivative work built from this source code must also remain open source under **GPL-3.0** and preserve the original copyright and license notices.

---

<div align="center">
  <sub>Built and maintained with ❤️ by <a href="https://github.com/realmanojpundir"><b>Manoj Pundir</b></a></sub>
</div>
