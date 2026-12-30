# Quark v1.0.5

**Release date:** 2026-12-30
**Status:** Stable

Enjoying Quark? Support development via **UPI**: realmanojpundir@okhdfcbank (Manoj Kumar) — also available with a built-in scannable QR code in **Settings → Support & Donations**.

## Highlights

- **Translate Lyrics** — Translate plain or synced lyrics directly from the lyrics actions sheet using your configured LibreTranslate/Lingva server (with a copyable dialog) or hand them off to your device's translator app
- **Lyrics Editing & Consistency** — Moved the lyrics editor into its dedicated dialog component using Compose's modern text field state, and unified plain/synced lyrics fallback so **Copy** and **Translate** always use the same cleaned text
- **SponsorBlock Serialization Upgrade** — Migrated `SponsorBlockSegment` parsing and storage from Gson to `kotlinx.serialization`, keeping full backward compatibility with legacy stored JSON (`UUID` and unknown fields) and safely returning `null` for malformed or `null` payloads
- **Metadata & Reference Alignment** — Verified relative-date timeago patterns against NewPipeExtractor `v0.27.2` (no pattern changes since `v0.26.5`) and aligned Robolectric version notes in `gradle/libs.versions.toml` with `4.18.1`
- **Quark Brand & Features Preserved** — DJ Studio, all 9 real-time Audio Effects, Quark's 31 launcher icons, classic circular spinner, optional `auth` flavor, in-app GitHub updater, UPI QR donations, and DataStore/backup names remain untouched

## New Features

- **Translate Lyrics Action** — Added a **Translate lyrics** row to the lyrics actions sheet when lyrics are available
- **In-Place Translation Dialog** — Displays a loading indicator while translating, credits the translation server host, scrolls cleanly for long songs, and offers a one-tap **Copy lyrics** button (with toast confirmation on Android < 13)

## Improved

- **Lyrics Edit Dialog** — Extracted `LyricsEditDialog` and `LyricsTranslationDialog` into `LyricsDialogs.kt` and migrated the editor field to `rememberTextFieldState` / `OutlinedTextField(state = ...)`
- **Unified Plain Lyrics Fallback** — Copy and Translate share one remembered `plainLyrics` value (plain lyrics when present, otherwise joined synced lyric lines)

## Fixed & Under the Hood

- **SponsorBlock JSON Migration** — Replaced Gson with `kotlinx.serialization` in `SponsorBlockSegment` and `SponsorBlockRepository.parseSegments` / `serializeSegments` with regression tests covering legacy stored payloads (`UUID`, unknown fields) and `null` input
- **Reference Documentation Accuracy** — Updated `RelativeDatePatterns.kt` attribution for NewPipeExtractor `v0.27.2` and `gradle/libs.versions.toml` comment for Robolectric `4.18.1`

## Also Included from v1.0.4, v1.0.3 & Quark Core

- **v1.0.4 Additions** — Optional separate YouTube Sign-In (`auth`) flavor (`com.manojpundir.quark.auth`) with 256 kbps Premium audio and keep-playlists-after-sign-out, 5 new lyrics animations (Fermata, Vibrato, Marcato, Legato, Pizzicato) + refined Cadence, Music Podcasts hub & episode resume, Explore tabs (Podcasts, Shopping, Originals, Courses), Live Chat catch-up, Save Frame camera button, per-channel Shorts & Live alerts, scheduled streams/premieres alert switch, navigation tab tap setting, and 10+ playback/localization/UI fixes
- **DJ Studio** — Dual-deck Material 3 turntable mixer with crossfader, Automix, Auto-Fade, BPM sync, Cue A/B, beat jumps, EQ & trending presets, Sound FX pads with custom uploads, and YouTube + local `.mp3`/`.m4a` mixing
- **Real-Time Audio Effects** — 9 live presets (`Club`, `Open-Air`, `Folk`, `Lounge`, `Lo-fi`, `Slow + Reverb`, `Wash Out`, `Flanger`, `Echo`) in **Player Settings → Effects**
- **v1.0.3 Additions** — Merge Playlists, Save Video Queue, Open Queue from Feed, History playlist/queue restore, Video Audio Quality, Fullscreen Picture Size, Song Credits, Animated Artwork Picker & Search, Music Keep Screen On, Endless Radio Filters, Artist Top 20 Popular Songs, Your Taste, 31 Quark launcher icons, and classic circular loading spinner
- **In-App Updater** — Release checks, Update Available dialog, ABI-matched APK selection, in-place download/verify/install, Skip, and changelog view (`github` and `auth` flavors)

## Downloads

- **Recommended (most phones):** `Quark-release-arm64-v8a.apk`
- **Older 32-bit Android:** `Quark-release-armeabi-v7a.apk`
- **Universal (all devices):** `Quark-release-universal.apk`
- **YouTube Sign-In Flavor (optional, installs side-by-side):** `Quark-auth-release-arm64-v8a.apk` or `Quark-auth-release-universal.apk`
- **Emulators / x86 devices:** `Quark-release-x86_64.apk` or `Quark-release-x86.apk`
