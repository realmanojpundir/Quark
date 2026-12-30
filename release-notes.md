# Quark v1.0.4

**Release date:** 2026-12-30
**Status:** Stable

Enjoying Quark? Support development via **UPI**: realmanojpundir@okhdfcbank (Manoj Kumar) — also available with a built-in scannable QR code in **Settings → Support & Donations**.

## Highlights

- **Optional YouTube Sign-In Flavor (`auth`)** — Ships as a separate side-by-side build (`com.manojpundir.quark.auth`) linking `:auth:core` and `:auth:android`. Standard `github` and `foss` builds stay completely sign-in free
- **Premium Audio & Playlist Retention (`auth`)** — Signed in with YouTube Premium, music plays and downloads at **256 kbps** when quality is High; choose to keep YouTube playlists, Watch Later, and saved Shorts in Quark after signing out
- **5 New Lyrics Animations + Cadence Polish** — Added **Fermata**, **Vibrato**, **Marcato**, **Legato**, and **Pizzicato**, plus smoother and more accurate **Cadence** lyric timing and fills
- **Music Podcasts, Explore Tabs & Live Chat Catch-Up** — New **Podcasts** chip in Music with unfinished episodes, saved podcasts, episode progress/checkmarks, and automatic resume; **Podcasts, Shopping, Originals, and Courses** tabs in Explore; **Keep live chat loading** option; and a **Save Frame** camera button on the video player
- **Smarter Notifications & Navigation** — Turn off **Shorts** or **Live** alerts per channel, mute **scheduled streams and premieres** until they start, keep the active tab lit across its pages, and configure whether tapping the open tab pops back to root
- **Quark Brand & Features Preserved** — DJ Studio, all 9 real-time Audio Effects, Quark's 31 launcher icons, classic circular spinner, in-app GitHub updater, UPI QR donations, and DataStore/backup names remain untouched

## New Features

- **Separate YouTube Sign-In Flavor (`auth`)** — Adds `:auth:core` and `:auth:android` modules under `com.manojpundir.quark.auth`, installing beside `github` and `foss` with APKs prefixed `Quark-auth-release-<abi>.apk`
- **256 kbps Premium Audio (`auth`)** — Plays and downloads music at 256 kbps on High quality when signed in with YouTube Premium
- **Keep Playlists After Sign-Out (`auth`)** — Toggle on the YouTube account page to retain YouTube playlists, Watch Later, and saved Shorts in Quark after signing out
- **5 New Lyrics Animations** — Choose from **Fermata**, **Vibrato**, **Marcato**, **Legato**, and **Pizzicato**
- **Music Podcasts Hub** — Browse shows and episodes from the **Podcasts** chip, see unfinished episodes and saved podcasts first, track listening progress with checkmarks, continue from a podcast's page, and jump to a show via **Go to podcast**
- **Explore Tabs** — Added **Podcasts**, **Shopping**, **Originals**, and **Courses** tabs (regional availability depends on YouTube); Explore shelves built from a playlist now open that playlist directly
- **Live Chat Catch-Up** — Optional **Keep live chat loading** setting (off by default to save data) keeps loading messages while chat is closed and displays missed messages immediately on reopen
- **Save Frame Button** — Optional camera button on the video player to save the current video frame in one tap (enable under **Settings → Player buttons**)
- **Per-Channel Shorts & Live Alerts** — Turn off Shorts or live stream notifications individually for each channel from the menu next to the bell icon
- **Scheduled Streams & Premieres Switch** — Turn off alerts for scheduled streams/premieres and get notified when they actually start instead
- **Navigation Tab Tap Setting** — Choose whether tapping the currently open tab returns you to its root screen (**Settings → Appearance → Navigation bar**)

## Improved

- **Cadence Lyrics** — Held notes rise higher and stay elevated until they end, and sung runs climb smoothly
- **Podcast Resume Behavior** — Podcast episodes always resume where you left off; *Resume long tracks* now covers all other audio over 10 minutes
- **Local Audio Track Names** — Audio tracks inside local device files show their language and clearly mark unsupported codecs
- **Active Tab Highlighting** — The current tab stays highlighted while browsing its nested pages

## Fixed

- **Folder, File & Photo Picker Crashes** — Choosing a backup folder or any other file/photo picker no longer crashes on phones without a document/folder picker
- **Song Download Playback Glitch** — Playing songs no longer pause for a few seconds when their background download completes
- **Song & Video Details** — Song details now show the actual playing stream with its itag and bitrate; song and video details no longer disappear when one request fails
- **Stalled Song Restart Position** — Restarting a paused or stalled song immediately resets the seek bar and lyrics to the start
- **Localized Channel Views & Dates** — Fixed wrong view counts and dates when Quark is used in non-English languages
- **Shorts View Counts** — Restored view counts on channels, search results, and related videos
- **Undated Shorts** — Shorts without an upload date no longer display as uploaded "now"
- **Side Rail Tab Labels** — Landscape and tablet side rail labels now follow your tab label setting
- **Premiere Reminders** — Premiere reminders still arrive when Screen Time Reminders are turned off
- **Cadence Early Words** — Cadence words no longer rise before being sung, and now start unlit and finish fully lit

## Also Included from v1.0.3 & Quark Core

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
