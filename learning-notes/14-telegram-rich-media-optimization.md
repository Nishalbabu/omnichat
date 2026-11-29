# Learning Note 14 — Rich Telegram Media, LRU Decoding & Optimistic Uploads

**Focus:** High-speed, memory-safe Telegram media viewing (`DownloadFile` + `UpdateFile`), downsampled bitmap LRU caching, `FileProvider` sharing, `MediaPlayer` voice playback, and Room `MIGRATION_2_3`.

---

## 1. Why Naively Decoding Images Crashes or Jitters Compose `LazyColumn`

Loading photos directly via `BitmapFactory.decodeFile(path)` on every composition causes two major bugs:
1. **Main-thread frame drops:** Decoding compressed 12 MP JPEGs takes ~50–150 ms, breaking 60 FPS scrolling.
2. **`OutOfMemoryError`:** A single `4000x3000` ARGB_8888 bitmap allocates ~48 MB of RAM.

### How `TelegramMediaDecoder` Solves This
- **Bounds check first (`inJustDecodeBounds = true`):** Reads width/height without allocating pixels.
- **Power-of-two downsampling (`inSampleSize`):** Scales to `160px` (avatars), `640px` (inline bubble photos), or `1600px` (full-screen zoom).
- **16 MiB `LruCache<String, ImageBitmap>`:** Keyed on `"$path@$maxDimPx"`, measured via `allocationByteCount`.
- **Synchronous frame-0 hit:** `rememberTelegramBitmap` seeds `produceState` from RAM synchronously so already-cached thumbnails appear with zero flicker, while uncached images decode on `Dispatchers.IO`.

---

## 2. Preventing Recomposition Storms on `TdApi.UpdateFile`

TDLib emits `UpdateFile` events continuously for every chunk of a downloading/uploading file. Pushing every byte chunk straight into Compose `StateFlow` would force dozens of unnecessary recompositions per second.

Inside `TelegramIntegrationManager.handleFileUpdate`:
- Emissions into `fileStates: StateFlow<Map<Int, TelegramFileState>>` are throttled (`>= 180 ms` AND `>= 4%` progress delta, plus immediate updates on download start or completion).
- When `isDownloadingCompleted` flips to `true`, the completed path persists straight into Room (`updateAvatarLocalPath`, `updateMediaLocalPath`, `updateMediaPreviewLocalPath`), enabling instant offline display on subsequent launches.

---

## 3. Optimistic Sends, `FileProvider` & Room `MIGRATION_2_3`

- **0 ms media feedback:** Picking a photo or document caches it under `filesDir/td_uploads/` and inserts the optimistic `MessageEntity` (`SENDING`) with `mediaLocalPath` already populated, so the photo thumbnail appears immediately while TDLib uploads in the background.
- **Safe External Opening (`FileProvider`):** Android blocks `file://` intents across apps; `<provider>` + `res/xml/file_paths.xml` exposes `tdlib/` and `td_uploads/` safely via `content://` URIs with `FLAG_GRANT_READ_URI_PERMISSION`.
- **Non-destructive `MIGRATION_2_3`:** Bumps `OmniChatDatabase` from `version = 2` to `version = 3` via explicit `ALTER TABLE` statements, preserving existing chats, saved bookmarks, and reminders on physical devices.
