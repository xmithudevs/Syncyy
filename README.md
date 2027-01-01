# Syncyy

**Word-Level TTML Lyrics Studio for Android** — crafted by **xMithu16** ([xmithudevs](https://github.com/xmithudevs)).

Syncyy turns any audio track and plain or `.lrc` lyrics into valid, Apple Music–style word-level **TTML** (`<span begin="..." end="...">`) with an anti-jump timing balancer, live karaoke preview, and optional Gemini AI synchronization.

---

## Download

**[⬇ Download the latest Syncyy APK](https://github.com/xmithudevs/Syncyy/releases/latest/download/syncyy.apk)** · [All releases](https://github.com/xmithudevs/Syncyy/releases)

- Needs Android 8.0 or newer. Open the file on your phone and allow **Install unknown apps** if asked.
- If Android says the package **conflicts**, you have an older build signed with a different key. Back up first (**Settings → Auto backup**), uninstall, then install.

## Screenshots

![Syncyy: sync, preview, export and themes](docs/showcase.jpg)

![More inside: word styles, saved sessions, about and word cards](docs/features.jpg)

_Song lyrics are blurred on purpose._

---

## In beta: 1.3.0

- **Link Fetch:** paste a YouTube, YT Music or SoundCloud link, or search by name. Needs [your own cobalt server](docs/LINK_FETCH.md).

## New in 1.2.0

- **Find lyrics online** from LRCLIB, Unison and LyricsPlus.
- **Line by line** or **word by word** syncing.
- Set the start and end of a single word.
- 0.25x speed, pitch control, back and forward buttons, wavy song bar.
- Themes, Material Glass, duets and LRC export.

---

## Features

### 1. Audio & Lyrics Ingestion
- **Audio Formats:** Import `MP3`, `WAV`, `FLAC`, `OGG`, and `M4A` via Android's Storage Access Framework (SAF).
- **Frame-Accurate Playback:** Powered by **Media3 ExoPlayer** with a ~60fps coroutine position ticker, play/pause, seekable wavy slider, millisecond tabular monospace readout (`MM:SS.mmm`), and speed control (`0.25x` – `2x`) with pitch.
- **Find Lyrics Online:** Search by song name and artist, preview the words, and tap to paste. Lyrics come from [LRCLIB](https://lrclib.net), [Unison](https://unison.boidu.dev) and [LyricsPlus](https://github.com/ibratabian17/lyricsplus).
- **Line or Word:** Choose one tap per line or one tap per word.
- **Smart Lyrics Import:** Paste raw lyrics or open `.lrc` files. Syncyy automatically detects existing LRC/enhanced-LRC timestamps, strips them so you can stamp cleanly, extracts `[ti:]` / `[ar:]` metadata, preserves `[Instrumental]` / `♪` markers, and notifies you with a non-blocking snackbar.

### 2. Word-Level Card Grid & Inline Editing
- Every lyric line is tokenized into tappable word cards arranged in flowing rows.
- **Tap** any word card to select it or seek playback to its timestamp.
- **Long-press** any word card (or tap the line menu `•••`) to:
  - Edit word text
  - Split or merge words
  - Add or delete words
  - Reorder words left/right
  - Clear timestamps
  - Tag lines as **Main Vocal**, **Backing (`x-bg`)**, or **Instrumental**

### 3. Live Time-Marking & Anti-Jump Balancing
- **Dynamic Frosted Dock:** A floating, Haze-blurred (`RenderEffect`) dock that adapts to **Studio**, **Preview**, and **Export** modes.
- **Thumb-Friendly Stamping:** Tap the large **STAMP** pill (with haptic feedback) to stamp the current word and auto-advance, or use **Back**, **Forward**, **Re-stamp**, and **Play/Pause**.
- **Hardware & Keyboard Shortcuts:**
  - **Volume Down:** Stamp current word
  - **Volume Up:** Play / Pause
  - **Bluetooth Keyboard:** `Space` = Play/Pause, `Enter` = Stamp, `Backspace` = Undo, `Left`/`Right` = Move selection
- **Anti-Jump Timing Balancer (`Balanced` vs `Strict`):**
  - Clamps overlapping or out-of-order timestamps.
  - Auto-fills missing end times using the next word's start time or sensible defaults.
  - Enforces a minimum word duration (`120ms`) and bridges tiny inter-word gaps (`< 85ms`) to prevent highlight flicker.

### 4. AI Synchronize (`BETA`)
- Tap **AI Sync (BETA)** below the waveform and enter your **Gemini API key** (saved locally in DataStore).
- Syncyy sends the audio and tokenized lyric lines to `gemini-2.5-flash` to automatically generate word-level millisecond timestamps.
- Supports full **Undo** if you want to revert or fine-tune manually.

### 5. Sessions, Drafts & Lifecycle
- **Sessions Drawer:** Swipe from the left edge or tap the menu icon to view **Saved** sessions and **Drafts** (with date, line count, and `%` stamped). Tap to resume, swipe to delete.
- **Unsaved-Changes Prompt:** Tapping `+` (New Session) or pressing **Back** with unsaved changes opens a modal with **Yes** (Save), **Save as draft**, **Discard**, and **No**.
- **Recent Tasks Cleanup:** Swiping Syncyy away from Android's Recent Tasks clears the active temporary session while keeping your **Saved** and **Drafts** intact.

### 6. Karaoke Preview & TTML Export
- **Karaoke Preview:** Full-screen Apple Music–style word-by-word preview to verify anti-jump flow before exporting.
- **TTML Export:** Edit track metadata (`title`, `artist`, `language`), inspect the live XML preview, save `.ttml` via SAF, or share directly via the Android Share sheet.
- **JSON Projects:** Save and load `.json` project files anytime.

---

## How It Works (Quick Start)

1. **Load Audio:** Tap the audio pill in the waveform card and select an `MP3`, `FLAC`, `WAV`, `OGG`, or `M4A` file.
2. **Add Lyrics:** Tap **Import Lyrics**, paste your lyrics or open an `.lrc` file, and tap **Add lyrics**.
3. **Sync Words:**
   - **Manual:** Press Play and tap **STAMP** (or **Volume Down**) as each word is sung.
   - **AI Sync (Beta):** Tap **AI Sync**, enter your Gemini API key, and let Gemini align the words automatically.
4. **Preview:** Switch to the **Preview** tab in the floating dock to test the karaoke flow.
5. **Export:** Switch to the **Export** tab, fill in Title/Artist/Language, and tap **Save .ttml** or **Share**.

---

## Permissions

Syncyy is **local-first and offline by default**, with zero tracking or analytics:

| Permission / Access | Purpose |
| :--- | :--- |
| `android.permission.INTERNET` | Used **only** for **Find lyrics online** and **AI Sync (Beta)**, when you tap them. |
| **Storage Access Framework (SAF)** | Grants access only to the specific audio, `.lrc`, `.json`, and `.ttml` files you pick—no broad storage permission required. |

---

## Tech Stack

- **Language:** Kotlin 2.0
- **UI:** Jetpack Compose + Material 3 Expressive + [Haze](https://github.com/chrisbanes/haze) (`RenderEffect` frosted blur)
- **Audio:** AndroidX Media3 (`ExoPlayer`) + `MediaExtractor` / `MediaCodec` waveform extraction
- **Persistence:** Jetpack DataStore Preferences + Kotlinx Serialization JSON
- **Architecture:** Clean MVVM (`StateFlow`, Coroutines, `AndroidViewModel`)

---

## Build from Source

```bash
git clone https://github.com/xmithudevs/Syncyy.git
cd Syncyy
./gradlew assembleDebug
```

The debug APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

---

## Credits

- Glass effect adapted from [Rahkeen/MaterialGlass](https://github.com/Rahkeen/MaterialGlass) (MIT).
- Lyrics from Unison (https://unison.boidu.dev), LRCLIB and LyricsPlus.

## License & Legal

Copyright © 2026 **xMithu16** ([xmithudevs](https://github.com/xmithudevs)). All rights reserved.

- **Privacy:** Syncyy runs 100% offline on your device (except when you search for lyrics online or use optional Gemini AI Sync with your own API key).
- **Content:** Imported audio and lyrics remain the property of their respective copyright holders.
