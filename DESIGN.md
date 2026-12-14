# Bluex — Build & Design Spec (for Codex)

> A native Android music player that plays the user's **own** song files, styled as a
> premium "hi-fi you carry." Local-first now; can grow into streaming a personal
> collection later. This document is the complete spec — implement it as written.

---

## 1. Context & goal

The user wants to stop paying Spotify/Amazon and instead listen to music they already
own, in a beautiful app. This is **not** a tool to pirate the paid catalog — it plays
files the user already has on the device, and (later, optionally) streams the user's own
self-hosted library. Decisions locked in:

- **Platform:** Android only → **native Kotlin** (no cross-platform framework, no iOS).
- **Music source:** the user's **own files on the phone** (fully legal, no subscription).
- **Phasing:** **Phase 1 = local phone player** (no server, no internet, no accounts).
  **Phase 2 = optional self-hosted streaming**, added later without a rewrite.
- **Visual direction:** "**The Audiophile**" — deep walnut + gold, serif headings, a
  spinning-record Now Playing screen. Premium, calm, nostalgic-but-modern.

Interactive mockups are the visual source of truth (see `design/` folder):
- `design/bluex-audiophile.html` ← the chosen full screen set; **match it exactly**.
- `design/bluex-designs.html` ← the original 5-direction pitch (reference only).

---

## 2. Tech stack

| Concern | Choice |
|---|---|
| Language | **Kotlin** |
| UI | **Jetpack Compose** + Material 3 (custom dark theme below) |
| Audio engine | **Media3 / ExoPlayer** (`androidx.media3:media3-exoplayer`) |
| Background playback + controls | **Media3 MediaSession** (`media3-session`) in a foreground `MediaSessionService` |
| On-device song discovery | **MediaStore** (`READ_MEDIA_AUDIO`) |
| Local library DB | **Room** |
| DI | **Hilt** |
| Async | **Coroutines + Flow** |
| Images / album art | **Coil** (`coil-compose`) |
| Nav | Small in-app back stack (`AppNavigator` in `ui/BluexApp.kt`) with `BackHandler` + saveable state per screen |
| Min / target SDK | minSdk 26, target latest stable |

> Use **Media3**, not the deprecated `com.google.android.exoplayer2`.

---

## 3. The key architectural decision (makes Phase 2 cheap)

All library data flows through **one interface** so a remote source can be added later
without touching the UI or player:

```kotlin
// data/source/MusicSource.kt
enum class SourceId { LOCAL, SUBSONIC }

interface MusicSource {
    val id: SourceId
    fun songs(): Flow<List<Track>>
    fun albums(): Flow<List<Album>>
    fun artists(): Flow<List<Artist>>
    suspend fun search(query: String): SearchResult
    fun mediaItem(track: Track): MediaItem   // ExoPlayer item: local Uri or https; no DB lookup
}
```

- **Phase 1:** ship `LocalSource` (MediaStore + Room).
- **Phase 2:** add `SubsonicSource` (Retrofit → Navidrome / OpenSubsonic). UI unchanged.

---

## 4. Visual design system (The Audiophile)

Commit to a **single dark theme** — it's a deliberate hi-fi world, not an omission.
(A future light "cream paper" theme is optional; not in scope for v1.)

### Color tokens
| Token | Hex | Use |
|---|---|---|
| `ink` | `#120d09` | app background (deepest) |
| `bg2` | `#1c1611` | background gradient top |
| `surface` | `#241b13` | cards, mini-player, search bar |
| `surface2` | `#2e2318` | pressed/hover surface |
| `wood` | `#8a5a34` | secondary accent / dividers |
| `gold` | `#e6b25f` | primary accent (play, active tab, progress) |
| `gold-d` | `#c99a53` | muted gold (artist text, timestamps) |
| `cream` | `#efe6d6` | primary text |
| `dim` | `#a8916f` | secondary text / inactive icons |
| `line` | `#3a2c1d` | hairline borders |

Semantic (separate from accent): success `#43d17a`, warning `#ffb100`, error `#ff5a5a`.

### Type
- **Headings / titles / brand:** a **serif** — bundle a font in `res/font`
  (recommend *Playfair Display* or *Fraunces*), fallback `serif`. Weights 600/700.
- **UI, labels, data:** the platform sans (Roboto) or a clean grotesque; use
  `tabular-nums` (`FontFeature`) for all timestamps/durations.
- Uppercase section labels get ~0.16em letter-spacing.

### Shape, elevation, motion
- Cards / cover art: 10–12dp radius. Album cover on detail: 12dp.
- Buttons: pill (Play/Shuffle); 62dp circular gold Play on Now Playing (gold glow only here).
- Turntable **disc rotates** while playing (5s/rev linear), pauses when paused.
- Respect the system "reduce motion" setting (stop the spin). Keep other motion subtle.

---

## 5. Screens (v1 scope — match `design/bluex-audiophile.html`)

Bottom tab bar on all top-level screens: **Home · Search · Library · Playlists**.
A **mini-player** docks directly above the tab bar whenever something is loaded, and
expands to Now Playing on tap.

1. **Home** — `Recently played` horizontal rail of album cards; `Your albums` 2-col grid.
2. **Library** — segmented: **Songs · Albums · Artists · Folders**. Artists as round
   avatars; songs as rows (art + title + artist + duration).
3. **Album detail** — large cover, serif title + artist, `2015 · 13 songs · 51 min`,
   **Play** (gold) + **Shuffle** (outline) buttons, numbered track list; playing row
   highlighted in gold.
4. **Search** — search field; `Browse your library` chips (Recently added, Artists,
   Albums, Genres, Folders, Most played); recent searches with clear (×).
5. **Playlists** — list of user playlists + **Liked Songs**; `+` to create; row = cover +
   name + count. Playlist detail reuses the album-detail layout.
6. **Now Playing** — spinning record + tonearm, serif title, artist · album, scrubber
   with elapsed/remaining, transport row: **shuffle · prev · play(gold) · next · repeat**.
   Swipe-down / chevron collapses to the mini-player.

---

## 6. Data model (Room)

```
TrackEntity(id, uri, title, artist, album, albumArtist, trackNo, discNo,
            durationMs, year, genre, artworkUri, dateAdded, size, source=LOCAL)
PlaylistEntity(id, name, createdAt, updatedAt)
PlaylistTrackCrossRef(playlistId, trackId, position)
PlayHistoryEntity(trackId, playedAt)          // powers "Recently played" / "Most played"
LikedEntity(trackId, likedAt)                  // "Liked Songs"
```
Albums & Artists are **derived** via DAO group-by queries over `TrackEntity` (no separate
tables needed). Cache album/artist artwork Uris on the track rows.

---

## 7. Phase 1 — features (build this)

- **First-run:** request `READ_MEDIA_AUDIO` (API 33+) / `READ_EXTERNAL_STORAGE` (below);
  scan MediaStore → populate Room. Manual **Rescan** action; observe MediaStore changes.
- **Playback:** ExoPlayer in a foreground `MediaSessionService`:
  - play/pause, next/prev, seek, queue, **shuffle**, **repeat (off/all/one)**.
  - **Background playback** + media notification + lock-screen controls +
    bluetooth/headset transport + audio-focus handling (pause on call, duck, resume).
- **Library:** browse Songs/Albums/Artists/Folders; **Album** and **Artist** detail.
- **Playlists:** create, rename, delete, add/remove, **reorder**; **Liked Songs**.
- **Search** across title/artist/album.
- **Now Playing** with the turntable, plus a queue view.
- Nice-to-have (only if time): sleep timer, gapless (ExoPlayer supports), equalizer hook.

### Manifest essentials
```xml
<uses-permission android:name="android.permission.READ_MEDIA_AUDIO"/>   <!-- API 33+ -->
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE"
    android:maxSdkVersion="32"/>
<uses-permission android:name="android.permission.FOREGROUND_SERVICE"/>
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK"/>
<uses-permission android:name="android.permission.WAKE_LOCK"/>
<!-- MediaSessionService declared with foregroundServiceType="mediaPlayback" -->
```

---

## 8. Phase 2 — streaming (do NOT build yet; design only)

When the user wants friends/family to stream one shared collection:
- **Server:** self-host **Navidrome** (single binary / Docker) — indexes the owner's
  music, multi-user, transcoding, exposes the **OpenSubsonic API**. No server code to write.
- **App:** add `SubsonicSource` implementing the same `MusicSource`:
  - Retrofit + OkHttp + kotlinx.serialization.
  - Auth: server URL + username + salted-token (`t`/`s`).
  - Endpoints: `ping`, `getAlbumList2`, `getArtists`, `getAlbum`, `search3`, `stream`,
    `getCoverArt`, `getPlaylists`, `scrobble`.
  - ExoPlayer streams the `stream` URL directly.
  - **Offline:** Media3 `DownloadManager` caches remote tracks; mark `cached=true`;
    playback prefers cache.
- **Settings:** add/switch/merge sources. Everything else unchanged.

---

## 9. Suggested project structure

```
app/src/main/java/com/bluex/
  BluexApp.kt                 # @HiltAndroidApp
  MainActivity.kt             # single-activity, Compose host
  di/                         # Hilt modules (db, player, sources)
  data/
    model/                    # Track, Album, Artist, SearchResult
    source/                   # MusicSource, LocalSource
    db/                       # BluexDatabase, entities, DAOs
    scan/                     # MediaStoreScanner -> Room sync
    repo/                     # LibraryRepository, PlaylistRepository
  player/                     # PlaybackService (MediaSessionService), PlayerController, queue
  ui/
    theme/                    # Color.kt (tokens above), Type.kt (serif+sans), Shape.kt
    components/               # CoverArt, TrackRow, MiniPlayer, TabBar, PillButton
    home/  library/  album/  artist/  search/  playlists/  nowplaying/
    Navigation.kt
res/font/                     # bundled serif (Playfair/Fraunces) + weights
```

---

## 10. Setup steps

1. New Android Studio project, Empty **Compose** Activity, package `com.bluex`, Kotlin.
2. Add deps: Compose BOM + Material3, `media3-exoplayer` / `media3-session` / `media3-ui`,
   Room (+ KSP), Hilt, Navigation-Compose, Coil-compose. (Phase 2 only: Retrofit/OkHttp.)
3. Implement theme tokens (§4) in `ui/theme`; bundle the serif font in `res/font`.
4. Manifest permissions + `MediaSessionService` (§7).
5. Build data layer: Room + `MediaStoreScanner` → `LocalSource` → repositories.
6. Build `PlaybackService` (ExoPlayer + MediaSession) and `PlayerController` (state via Flow).
7. Build screens in order: **Now Playing → mini-player → Home → Library → Album → Search
   → Playlists**, matching `design/bluex-audiophile.html`.
8. Wire audio-focus, notification, bluetooth/headset controls.

---

## 11. Verification (run it on a device — don't just compile)

**Phase 1:**
1. `./gradlew installDebug` to a device/emulator; grant the audio permission.
2. Put a few `.mp3` / `.m4a` / `.flac` files on the device → **Rescan** → confirm they
   appear under Songs/Albums/Artists with correct titles + embedded art.
3. Play a track → audio, scrubber, next/prev, shuffle, repeat all work.
4. Lock the phone / switch apps → playback continues; notification + lock-screen controls
   work; test bluetooth/headset play-pause; incoming call pauses then resumes.
5. Create a playlist, add tracks, reorder, like a song → persists across app restart.
6. Toggle "reduce motion" → the record stops spinning.

**Phase 2 (later):** run Navidrome in Docker against a test folder → add server in app →
browse/search/stream works → download a track → airplane mode → still plays from cache.

---

## 12. Guardrails / non-goals
- **No** ripping, scraping, or downloading of Spotify/Amazon/YouTube copyrighted tracks.
  The app plays files the user already owns and (Phase 2) streams the user's own library.
- Phase 1 works fully offline — no accounts, no server.
- Android only; iOS out of scope.
- Single dark theme for v1.
