# Quark v1.0.2

**Release date:** 2026-12-27
**Status:** Stable

Enjoying Quark? Support development via **UPI**: realmanojpundir@okhdfcbank (Manoj Kumar) — also available with a built-in scannable QR code in **Settings → Support & Donations**.

## Highlights

- Refreshed **DJ Studio** with full **Material 3** styling so it now follows your active light and dark app theme instead of forcing dark mode
- Improved **edge-to-edge bottom spacing** in DJ Studio so console controls and snackbars stay clear of the navigation bar and bottom chrome
- Improved **contrast and readability** across deck tabs, beat indicators, BPM badges, queue rows, and track picker buttons
- Replaced decorative gradients and the standalone exit dialog with consistent Material 3 surfaces, shapes, typography tokens, and the shared app alert dialog
- Moved turntable rotation and downloading-row alpha animations to `graphicsLayer` so they update in the draw phase instead of layout/composition

## DJ Studio Improvements

- **Theme & Surface Consistency** — Removed the forced dark color scheme so DJ Studio matches your chosen light or dark Quark theme, with cards, chips, meters, sliders, and bottom sheets updated to standard Material 3 surface containers, neutral borders, shapes, and typography
- **Edge-to-Edge & Layout** — Added proper bottom inset spacing for the DJ console and snackbar host, plus a slightly taller header bar for cleaner vertical alignment
- **Readability & Contrast** — Selected deck tabs and active beat indicators now automatically pick high-contrast light or dark text based on the deck accent color; muted master state, queue rows, and track picker buttons now use theme-aware colors
- **Consistent Exit Confirmation** — Switched the exit confirmation prompt to the shared Quark alert dialog with standard destructive button styling
- **Cleaner Rendering** — Removed unused decorative gradients and unused color tokens, and updated turntable spin and downloading-track pulse effects to animate via `graphicsLayer`

## Build & Tooling

- Tuned local Gradle and Kotlin compiler daemon settings (increased heap with G1GC and capped workers to 1) to reduce memory contention during builds

## Also Included in Quark

- **Real-Time Audio Effects** — 9 live presets (Club, Open-Air, Folk, Lounge, Lo-fi, Slow + Reverb, Wash Out, Flanger, Echo) in Player Settings → Effects across both video and music playback
- **In-App Updater** — GitHub flavor release checks, Material 3 Expressive Update Available dialog, ABI-matched APK selection, in-place download/verify/install, Skip, and changelog view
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
