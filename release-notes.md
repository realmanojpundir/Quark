# Quark v1.0.1

**Release date:** 2026-12-26
**Status:** Stable

Enjoying Quark? Support development via **UPI**: realmanojpundir@okhdfcbank (Manoj Kumar) — also available with a built-in scannable QR code in **Settings → Support & Donations**.

## Highlights

- Added **9 live Real-Time Audio Effects** in Player Settings → Effects that work seamlessly across both video and music playback
- Wired up the **in-app GitHub updater** for the GitHub flavor so Quark detects new releases and matches the right APK for your device automatically
- Added a new Material 3 Expressive **Update Available dialog** on launch with direct Upgrade (download, verify, and install in-place), Skip, and full changelog view
- Fixed release tag and APK matching for v- prefixed tags (such as v-1.0.0 and v-1.0.1) and Quark split/universal APK filenames

## Real-Time Audio Effects

Open **Player Settings → Effects** to audition presets live without closing the sheet. Transitions glide smoothly to avoid clicks, and effects work even when the Equalizer is turned off.

- **Club** — Tight sub-bass and kick punch with a clean mid-range
- **Open-Air** — Controls low-mid boom and lifts vocals and highs for open spaces
- **Folk** — Brings vocals and instruments forward while cutting boom and harsh highs
- **Lounge** — Full and warm even at low volume without harsh treble, with gentle loudness leveling
- **Lo-fi** — Warm vintage tone with soft highs, gentle wow/flutter tape wobble, and vinyl texture
- **Slow + Reverb** — Slower tempo (0.85x) and lowered pitch (0.94x) with a long, deep stereo reverb; turning it off restores your original speed and pitch automatically
- **Wash Out** — DJ-style rising reverb and high-pass sweep; turning it off triggers a clean bass-drop release
- **Flanger** — Jet-plane swooshing stereo quadrature modulation
- **Echo** — Warm stereo ping-pong echo repeats

## In-App Updater

- Connected the GitHub flavor updater to the Quark GitHub Releases API (latest stable and nightly channels) and repository link for issue references in release notes
- Added a compact **Update Available dialog** shown on launch when a newer version is available, featuring in-place download progress, verification, install, and Skip controls
- Added overflow actions for **Not now**, **View full details**, **Open on GitHub**, and **Don't open at launch**
- Fixed APK asset selection to pick the matching GitHub split APK for your device ABI (arm64-v8a, armeabi-v7a, x86_64, x86) or universal APK while always excluding FOSS and nightly builds
- Improved version normalization so tags like v-1.0.1 compare cleanly with dotted versions like 1.0.1

## Also Included in Quark

- **DJ Studio** — Dual-deck turntable mixer with crossfader, Automix, Auto-Fade, BPM sync, Cue A/B, beat jumps, EQ & trending presets, Sound FX pads with custom uploads, and YouTube + local .mp3/.m4a mixing
- **Smart Home Feed** — On-device recommendations, category chips, Grid/List layouts, Continue Watching, and Autoplay on Home enabled by default with safety checks
- **Video Player** — Smooth Media3 playback with background play, PiP, audio-only mode, SponsorBlock, DeArrow, Return YouTube Dislike, chapters, transcripts, comments, live chat, notes, and Sleep Timer in player Settings
- **Music & Audio** — Synced lyrics, crossfade, equalizer, local media playback, lock screen controls, song recognition, and Last.fm / Libre.fm / ListenBrainz scrobbling
- **Downloads, Privacy & UI** — Offline downloads, Library, Playlists, Watch History, Quark Recap, Deep Quark Mode, multiple profiles, device sync, Play on remote control, backup/restore, app lock, digital wellbeing limits, Home screen widgets, and Android TV support

## Downloads

- **Recommended (most phones):** app-github-arm64-v8a-release.apk
- **Older 32-bit Android:** app-github-armeabi-v7a-release.apk
- **Universal (all devices):** app-github-universal-release.apk
- **Emulators / x86 devices:** app-github-x86_64-release.apk or app-github-x86-release.apk
