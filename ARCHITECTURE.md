# Bluex — Architecture & Functional Spec

> Companion to `DESIGN.md`. `DESIGN.md` = what it looks like + high-level plan.
> **This file = how it's engineered + exactly what every feature must do.**
> Read both before writing code. Build **Phase 1** only; Phase 2 is designed, not built.

---

## 0. TL;DR for Codex

Build a **native Android** music player in **Kotlin + Jetpack Compose** that scans the
songs already on the phone (**MediaStore**), indexes them into **Room**, and plays them
with **Media3/ExoPlayer** running inside a foreground **MediaSessionService** (so audio
continues in the background with lock-screen/notification/bluetooth controls). Clean
layered architecture (UI → ViewModel → Repository → MusicSource → Room/MediaStore) with
one `MusicSource` interface so a streaming backend can be added later without a rewrite.
Visual language = "The Audiophile" (walnut + gold + serif + spinning vinyl), matching
`design/bluex-audiophile.html`.

---

## 1. Architectural style

**Single-activity, unidirectional-data-flow (UDF), layered / clean-ish MVVM.**

```
┌──────────────────────────────────────────────────────────────┐
│  UI  (Jetpack Compose)                                        │
│  Stateless composables render UiState; emit user intents      │
└───────────────▲───────────────────────────┬──────────────────┘
                │ StateFlow<UiState>         │ intents (fn calls)
┌───────────────┴───────────────────────────▼──────────────────┐
│  ViewModel  (per feature)                                     │
│  Holds UiState; maps domain data → UiState; calls repos       │
└───────────────▲───────────────────────────┬──────────────────┘
                │ Flow<domain models>        │ suspend calls
┌───────────────┴───────────────────────────▼──────────────────┐
│  Repository  (LibraryRepository, PlaylistRepository,          │
│               PlaybackRepository)                             │
│  Single source of truth; combines sources; caching policy     │
└──────▲─────────────────────▲───────────────────────▲─────────┘
       │                     │                        │
┌──────┴──────┐   ┌──────────┴─────────┐   ┌──────────┴─────────┐
│ MusicSource │   │ Room (BluexDatabase)│   │ PlayerController   │
│  LocalSource│   │  DAOs / entities    │   │  (wraps Media3)    │
│  (Phase 2:  │   └────────────────────┘   └──────────┬─────────┘
│  Subsonic)  │                                       │ binds to
└──────┬──────┘                              ┌────────▼─────────┐
       │ reads                               │ PlaybackService  │
┌──────▼──────┐                              │ (MediaSession-   │
│  MediaStore │                              │  Service +       │
│  (device)   │                              │  ExoPlayer)      │
└─────────────┘                              └──────────────────┘
```

**Rules**
- Dependencies point **inward/downward** only. UI never touches Room, MediaStore, or
  ExoPlayer directly — always through a ViewModel → Repository.
- Everything reactive is a **Kotlin `Flow`**; UI collects `StateFlow` with lifecycle
  awareness (`collectAsStateWithLifecycle`).
- **Hilt** provides singletons (DB, sources, repositories, PlayerController).
- Immutable domain models (`data class`); Room entities are separate from domain models
  (map at the DAO/repository boundary).

---

## 2. Modules / packages & responsibilities

Single Gradle module `:app` (split later if needed). Package root `com.bluex`.

| Package | Responsibility |
|---|---|
| `di/` | Hilt modules: `DatabaseModule`, `PlayerModule`, `SourceModule`, `RepositoryModule`. |
| `data/model/` | Domain models: `Track`, `Album`, `Artist`, `PlaylistInfo`, `SearchResult`, `RepeatMode`, `PlaybackState`. Pure Kotlin, no Android deps. |
| `data/db/` | `BluexDatabase` (Room), entities (`TrackEntity`…), DAOs (`TrackDao`, `PlaylistDao`, `HistoryDao`, `LikedDao`), type converters. |
| `data/scan/` | `MediaStoreScanner` — queries MediaStore, extracts tags/art, diffs against Room, upserts. |
| `data/source/` | `MusicSource` interface + `LocalSource`. (Phase 2: `SubsonicSource`, `SubsonicApi`.) |
| `data/repo/` | `LibraryRepository`, `PlaylistRepository`, `PlaybackRepository`. Combine sources, own caching, expose Flows. |
| `player/` | `PlaybackService` (MediaSessionService), `PlayerController` (Media3 `Player`/`MediaController` wrapper exposing `StateFlow<PlaybackState>`), `QueueManager`, notification setup. |
| `ui/theme/` | `Color.kt`, `Type.kt`, `Shape.kt`, `BluexTheme`. Tokens from `DESIGN.md §4`. |
| `ui/components/` | Reusable: `CoverArt`, `TrackRow`, `MiniPlayer`, `BluexTabBar`, `PillButton`, `SectionHeader`, `Turntable`. |
| `ui/<feature>/` | `home/`, `library/`, `album/`, `artist/`, `search/`, `playlists/`, `nowplaying/` — each has `XScreen.kt` (composable) + `XViewModel.kt` + `XUiState.kt`. |
| `ui/Navigation.kt` | NavHost + routes + bottom-bar wiring. |
| `MainActivity.kt` | Hosts `BluexTheme { BluexApp() }`. |
| `BluexApp.kt` | `@HiltAndroidApp`. |

---

## 3. Playback architecture (the heart of the app)

### Components
- **`PlaybackService : MediaSessionService`** — foreground service, owns the single
  `ExoPlayer` instance and a `MediaSession`. Runs `foregroundServiceType="mediaPlayback"`.
  Survives the app UI being backgrounded; produces the media notification.
- **`PlayerController`** — app-facing façade. Connects to the service via a Media3
  `MediaController` (`MediaController.Builder`). Exposes:
  ```kotlin
  val playbackState: StateFlow<PlaybackState>   // isPlaying, current Track, positionMs,
                                                 // durationMs, queue, index, shuffle, repeat
  fun play(tracks: List<Track>, startIndex: Int)
  fun playPause(); fun next(); fun previous(); fun seekTo(ms: Long)
  fun toggleShuffle(); fun cycleRepeat()          // OFF → ALL → ONE
  fun addToQueue(track: Track); fun setQueue(tracks: List<Track>, index: Int)
  ```
- **`QueueManager`** — builds `MediaItem`s from domain `Track`s via
  `MusicSource.mediaItem(id)`; handles shuffle order and repeat semantics.

### Behaviour requirements
- **Background playback:** audio continues when app is backgrounded / screen off.
- **Media notification & lock screen:** artwork, title, artist, play/pause/prev/next,
  seek; tapping the notification opens Now Playing.
- **External controls:** bluetooth/headset play-pause/next/prev; media buttons.
- **Audio focus:** on transient loss (call/notification) → pause or duck; resume on
  regain; on permanent loss (another app plays) → pause. Use ExoPlayer's
  `setAudioAttributes(..., handleAudioFocus = true)`.
- **Become-noisy:** pause when headphones unplugged (ExoPlayer `setHandleAudioBecomingNoisy(true)`).
- **Position updates:** UI observes position via a ticking Flow (~500ms) derived from the
  controller; do not poll from composables directly.
- **Gapless:** enabled by ExoPlayer default; keep it on.

### Playback state model
```kotlin
enum class RepeatMode { OFF, ALL, ONE }
data class PlaybackState(
  val current: Track? = null,
  val isPlaying: Boolean = false,
  val positionMs: Long = 0,
  val durationMs: Long = 0,
  val queue: List<Track> = emptyList(),
  val index: Int = 0,
  val shuffle: Boolean = false,
  val repeat: RepeatMode = RepeatMode.OFF,
)
```

---

## 4. Library / scanning pipeline

`MediaStoreScanner` runs off the main thread (Coroutine `Dispatchers.IO`):
1. Query `MediaStore.Audio.Media` (filter `IS_MUSIC != 0`) for id, uri, title, artist,
   album, albumArtist(if present), track, duration, year, mime, size, dateAdded, data/path
   (for folder grouping), `ALBUM_ID` (for album art via `content://media/external/audio/albumart`).
2. Map rows → `TrackEntity`; **diff** against existing Room rows (by MediaStore id) →
   insert new, update changed, delete removed.
3. Emit progress so UI can show a "Scanning… N songs" state on first run.
4. Trigger points: first launch (after permission granted), manual **Rescan**, and a
   `ContentObserver` on the audio collection for live updates.

Albums/Artists/Folders are **queries over `TrackEntity`** (group by album+albumArtist /
artist / parent folder path) — no separate tables. Expose as `Flow<List<Album>>` etc.

---

## 5. Data model

### Room entities
```kotlin
@Entity TrackEntity(
  @PrimaryKey val id: Long,        // MediaStore _ID
  val uri: String, val title: String, val artist: String, val album: String,
  val albumArtist: String?, val trackNo: Int, val discNo: Int,
  val durationMs: Long, val year: Int?, val genre: String?,
  val artworkUri: String?, val folderPath: String,
  val dateAdded: Long, val size: Long, val source: String = "LOCAL")

@Entity PlaylistEntity(@PrimaryKey(autoGenerate=true) val id: Long,
  val name: String, val createdAt: Long, val updatedAt: Long)

@Entity(primaryKeys=["playlistId","trackId"])
PlaylistTrackCrossRef(val playlistId: Long, val trackId: Long, val position: Int)

@Entity PlayHistoryEntity(@PrimaryKey(autoGenerate=true) val id: Long,
  val trackId: Long, val playedAt: Long)

@Entity LikedEntity(@PrimaryKey val trackId: Long, val likedAt: Long)
```

### Derived queries (examples)
- Recently played: `SELECT DISTINCT trackId FROM PlayHistory ORDER BY playedAt DESC LIMIT 20`.
- Most played: `GROUP BY trackId ORDER BY COUNT(*) DESC`.
- Albums: `SELECT album, albumArtist, MIN(artworkUri)… GROUP BY album, albumArtist`.

---

## 6. Functional spec — feature by feature

Format: **Feature — behaviour — acceptance criteria (AC).**

### 6.1 Onboarding & permissions
- On first launch show a one-screen intro → request audio permission
  (`READ_MEDIA_AUDIO` API33+, else `READ_EXTERNAL_STORAGE`).
- If denied: show a friendly empty state with a "Grant access" button that deep-links to
  app settings.
- **AC:** granting permission kicks off a scan; a progress indicator shows song count;
  library populates without restart.

### 6.2 Home
- `Recently played` horizontal rail (album/track cards) + `Your albums` 2-col grid.
- **AC:** rail reflects real play history; empty history hides the rail; tapping a card
  opens album detail; grid scrolls; mini-player visible if something is loaded.

### 6.3 Library (Songs / Albums / Artists / Folders tabs)
- **Songs:** alphabetical (with sort options: title, artist, date added, duration).
  Tap = play in context (that list becomes the queue).
- **Albums:** grid; tap → album detail.
- **Artists:** round avatars + album/song counts; tap → artist detail (their albums + songs).
- **Folders:** filesystem grouping by parent folder; tap → songs in that folder.
- **AC:** each tab lists correct derived data; sort persists; play-in-context sets queue
  correctly; long-press opens a context menu (Play next, Add to queue, Add to playlist,
  Go to album/artist, Like).

### 6.4 Album / Playlist detail
- Big cover, serif title, artist, `year · N songs · total time`, **Play** + **Shuffle**,
  numbered track list; the currently-playing row is highlighted gold with an equalizer mark.
- **AC:** Play starts track 1 (queue = album); Shuffle randomizes; tapping a row starts
  there; playlist detail additionally supports reorder (drag handle) and remove.

### 6.5 Search
- Debounced (~250ms) search across title/artist/album; results grouped
  (Songs / Albums / Artists). `Browse` chips as shortcuts. Recent searches persisted,
  clearable individually.
- **AC:** typing filters live; empty query shows browse chips + recents; result taps
  navigate/play appropriately; "no results" state is friendly.

### 6.6 Playlists
- List user playlists + **Liked Songs** (auto playlist). Create (`+`), rename, delete,
  add/remove tracks, reorder. Persist in Room.
- **AC:** CRUD works and survives restart; Liked Songs reflects the like toggle everywhere;
  reordering persists positions.

### 6.7 Now Playing
- Spinning record + tonearm (spins only while playing; honors reduce-motion); serif title;
  `artist · album`; scrubber (drag to seek) with elapsed/remaining; transport row
  **shuffle · prev · play(gold) · next · repeat**; chevron/swipe-down collapses to mini-player.
- Secondary: queue view (reorderable), like toggle, add-to-playlist, (optional) sleep timer.
- **AC:** all transport controls work and reflect real state; seeking updates audio;
  shuffle/repeat visibly toggle and change behaviour; disc rotation matches play state.

### 6.8 Mini-player
- Docked above the tab bar on every top-level screen when a track is loaded: small cover,
  title/artist, play-pause, next, thin progress line. Tap = expand to Now Playing; swipe
  down = dismiss (keeps playing) — keep simple: tap to expand only for v1.
- **AC:** stays in sync with playback; visible across tab navigation; expands correctly.

### 6.9 Settings (minimal v1)
- Rescan library, "reduce motion respects system" note, about. (Equalizer/sleep timer
  optional.) Phase 2 will add "Add streaming server" here.

---

## 7. State management conventions
- One `UiState` data class per screen (immutable); ViewModel exposes `StateFlow<UiState>`.
- User actions are ViewModel functions (intents); no business logic in composables.
- Loading / empty / error states are explicit in `UiState` (e.g. `sealed interface`).
- Use `collectAsStateWithLifecycle()`; hoist state; keep composables stateless & previewable.
- Long operations on `Dispatchers.IO`; never block the main thread.

---

## 8. Error handling & edge cases
- No songs on device → friendly empty state + Rescan.
- Permission denied/revoked → gated empty state + settings deep-link.
- Missing/deleted file at play time → skip with a toast, advance queue.
- Corrupt/missing artwork → gold monogram placeholder (album initial).
- Very large libraries → paginate lists (`LazyColumn` + paging or chunked Flows); scan in
  batches with progress.
- Config changes / process death → restore playback + UI state (MediaSession restores;
  persist "last played" queue in Room/DataStore).

---

## 9. Testing & verification
- **Unit:** repositories, `QueueManager` (shuffle/repeat logic), scanner diffing, search.
- **Instrumented:** Room DAOs; a smoke test that scans a fixture and plays.
- **Manual (must pass — see `DESIGN.md §11`):** scan real files, background playback,
  lock-screen/bluetooth controls, call-interruption resume, playlist persistence,
  reduce-motion stops the spin.

---

## 10. Phase 2 hooks (designed, not built)
- `SubsonicSource : MusicSource` (Retrofit + OkHttp + kotlinx.serialization) targeting a
  self-hosted **Navidrome** (OpenSubsonic API). Salted-token auth.
- `PlaybackRepository` already source-agnostic → remote `MediaItem`s stream via ExoPlayer.
- Offline: Media3 `DownloadManager`; mark `cached=true`; prefer cache on playback.
- Settings screen gains "Add server"; a source switch/merge in `LibraryRepository`.
- **No Phase-2 code in v1** — just keep the `MusicSource` seam clean.

---

## 11. Guardrails (non-negotiable)
- Plays only files the user already owns; **no** ripping/scraping/downloading from
  Spotify/Amazon/YouTube. Phase 2 streams only the user's **own** self-hosted library.
- Phase 1 is fully offline: no accounts, no network, no analytics.
- Android only; single dark theme for v1.
