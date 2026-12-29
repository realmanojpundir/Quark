# Quark v1.0.3

**Release date:** 2026-12-29
**Status:** Stable

Enjoying Quark? Support development via **UPI**: realmanojpundir@okhdfcbank (Manoj Kumar) — also available with a built-in scannable QR code in **Settings → Support & Donations**.

## Highlights

- **Upstream Engine & Playback Sync** — Integrated the latest stability, streaming, music, search, playlist, and recommendation engine updates (`2026-12-23` through `2026-12-29` / Run 3757) while preserving all Quark custom features, branding, DataStore names, and library versions
- **14 New Quark Atom-Play Art App Icons** — Added `Clapper`, `Clapper Dark`, `Neon`, `Aurora`, `Mallow`, `Wafer`, `Baklava`, `Gummy`, `Donut`, `Candy Cane`, `Telly`, `Mixtape`, `Bauhaus`, and `Tide` redesigned with the **Quark atom-play logo** (adaptive, monochrome themed icons, and circular splash icons; **31 launcher icons total**, default remains `IconQuarkRed`)
- **Playlists & Queue Upgrades** — **Merge Playlists** (with duplicate skipping and Undo delete), **Save Video Queue**, **Open Queue from Feed** (`View` snackbar action + optional mini player Queue button), and full playlist/queue restore from **History / Continue Watching**
- **Music & Artwork Upgrades** — **Song Credits**, per-song **Animated Artwork Picker & Search**, **Music Keep Screen On**, **Endless Radio Filters**, 2-song mix radio, **Artist Top 20 Popular Songs**, play counts, and **Music Search `See all`**
- **Quark Experience Preserved** — Restored the classic **YouTube-style circular loading spinner** by default, kept the video player top bar clean (**Sleep Timer** stays in Player Settings), and kept all Quark DataStore/backup filenames intact so existing user data upgrades safely

## New Features

- **Merge Playlists** — Select multiple playlists to merge into a new one, skipping duplicates, copying long playlists in full, with optional delete-originals and Undo
- **Save Video Queue** — Save the active video queue to a new playlist, an existing playlist, or Watch Later right from the queue header
- **Open Queue from Feed & Mini Player** — Adding a video to the queue shows a **View** action to open the queue right over the current page; optional Queue button added to mini player settings (**Settings → Player Appearance**)
- **History Restores Playlist/Queue** — Opening a video from History or Continue Watching brings back its last playlist or queue (even after closing the mini player)
- **Video Audio Quality** — Choose **High** (default), **Medium**, **Low**, or **Auto** (Medium on mobile data) in **Settings → Quality**
- **Fullscreen Picture Size** — Choose how videos start in fullscreen: **Fit**, **Fill**, **Zoom**, or **Last used**
- **Song Credits** — View performers, writers, and producers from any song's menu
- **Animated Artwork Picker & Search** — Pick a source, keep the still cover, or search animated artwork by title, artist, and album (including official YouTube music videos and podcast-listed episodes)
- **Music Keep Screen On** — Keeps the screen awake while the music player is open and playing (toggle in **Settings → Player Appearance**)
- **Endless Radio Filters** — Filter endless radio right inside the queue (Popular, Deep cuts, moods, decades, genres), or select two songs in a playlist/album to start a mixed radio
- **Artist Top 20 & Music Search** — Artist pages show up to 20 popular songs with play counts; Music Search adds **See all** for songs, albums, artists, podcasts, episodes, and profiles
- **Cross-Profile Actions** — Open a video in another profile or save it to another profile's Watch Later from the video menu
- **Your Taste (Recommendations)** — Title-based interest learning (toggle in Diagnostics), **All interests** page to boost/remove/block topics, and **Stay close to my interests** switch
- **14 Quark Atom-Play Art Icons** — Choose from 14 new themed vector launcher icons carrying the Quark atom-play emblem (existing 17 Quark icons remain untouched)

## Improved

- Synced lyrics from YouTube use significantly less data
- Searching inside long YouTube Music playlists searches every song immediately
- Albums and playlists show descriptions, and albums display song play counts
- Genre pages show songs and music videos, with **See all** on mood shelves
- Diagnostics reports now include video stall/buffer timing logs
- On Android TV, **Stream client** is now the first option in **Settings → Network**
- Local release builds now output APKs and mapping files directly to `app/build/outputs/` without creating a duplicate `app/Release/` folder

## Fixed

- **Playlist Search Keyboard** — The keyboard opens right away when searching inside a playlist
- **Status Bar Color Match** — Status bar area matches the page color on music playlists and albums
- **Streaming & Server Fallback** — Videos and Shorts try another YouTube server if the first is unreachable, fall back to a web session when blocked, preserve audio language/quality on SABR stream reloads, and show a clear Retry error instead of spinning forever
- **Downloads (Android 11 & older)** — Fixed downloads failing at completion on Android 11 and older devices
- **Playlists & Albums** — Fixed saved playlists with fewer than 100 songs showing 0 tracks, atomic one-step playlist saving, older YouTube playlist formats opening empty, and albums with 200+ songs loading, playing, and downloading in full
- **Shorts** — Stuck/failed reels on weak connections now auto-advance; fixed loading additional replies
- **History & Dates** — Fixed upload dates on videos saved from queues, links, History, or Liked videos, plus queue dates and Shorts view counts in History
- **Music Search** — Fixed suggestions when typing over results, Back navigation (phone and TV), failed searches keeping old results, spelling correction notice, missing podcasts/profiles on the All tab, and episode subtitles
- **Artwork & UI** — Fixed frozen held frame when tapping animated artwork, notification close action, blank Home screen after a failed load, tablet side pane comments, and TV jump-back when opening a new link
- **Subscriptions** — Startup refresh now covers every channel (not just the active group) and refreshes when returning to Quark

## Also Included in Quark

- **DJ Studio** — Dual-deck Material 3 turntable mixer matching your light/dark theme, crossfader, Automix, Auto-Fade, BPM sync, Cue A/B, beat jumps, EQ & trending presets, Sound FX pads with custom uploads, and YouTube + local `.mp3`/`.m4a` mixing
- **Real-Time Audio Effects** — 9 live presets (`Club`, `Open-Air`, `Folk`, `Lounge`, `Lo-fi`, `Slow + Reverb`, `Wash Out`, `Flanger`, `Echo`) in **Player Settings → Effects** across both video and music playback
- **In-App Updater** — GitHub flavor release checks, Material 3 Expressive Update Available dialog, ABI-matched APK selection, in-place download/verify/install, Skip, and changelog view
- **Core Features** — Smart Home Feed with on-device recommendations & Autoplay on Home, SponsorBlock, DeArrow, Return YouTube Dislike, chapters, transcripts, comments, live chat, notes, Sleep Timer (in Player Settings), synced lyrics, crossfade, equalizer, local media, song recognition, scrobbling, Deep Quark Mode, Quark Recap, profiles, device sync, Play on, app lock, digital wellbeing limits, Home widgets, and Android TV support

## Downloads

- **Recommended (most phones):** Quark-release-arm64-v8a.apk
- **Older 32-bit Android:** Quark-release-armeabi-v7a.apk
- **Universal (all devices):** Quark-release-universal.apk
- **Emulators / x86 devices:** Quark-release-x86_64.apk or Quark-release-x86.apk
