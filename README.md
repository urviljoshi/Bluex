# Bluex

Bluex is a native Android music player for songs stored on the device. It scans local audio with MediaStore, stores the library in Room, and plays tracks through Media3/ExoPlayer with background playback support.

The app is currently focused on local-first playback. There are no accounts, subscriptions, or scraping/downloading from streaming services.

## Current Features

- Local music scan from device storage
- Runtime audio permission handling
- Room-backed library index
- Albums, artists, folders, genres, playlists, and liked songs
- Search across library content
- Queue management in a bottom sheet that shows the real play order when shuffled
- Background playback with a MediaSession service
- Mini player (swipe to skip), full Now Playing screen, shuffle, repeat, seek, next/previous
- System back navigation through detail screens, with scroll and tab state kept per screen
- Likes, playlists and history survive unmounted SD cards and MediaStore re-indexing
  (missing files are hidden, not deleted, and re-linked by path when they return)
- Reduce-motion setting for player visuals

## Tech Stack

- Kotlin
- Jetpack Compose with Material 3
- Media3 / ExoPlayer
- Room
- Hilt
- Coil
- JUnit tests

Android config:

- `minSdk`: 26
- `targetSdk`: 36
- `compileSdk`: 36
- App module: `:app`
- Package: `com.bluex`

## Project Layout

```text
app/src/main/java/com/bluex
|-- MainActivity.kt          Android entry point
|-- BluexApp.kt              Hilt application class
|-- di/                      Hilt dependency modules
|-- data/
|   |-- db/                  Room database, entities, DAOs, migrations
|   |-- model/               Domain/UI models
|   |-- repo/                Library, playlist, playback, preferences repositories
|   |-- scan/                MediaStore scanning
|   `-- source/              Local music source abstraction
|-- player/                  Media3 playback service and controller
`-- ui/
    |-- BluexApp.kt          Main app shell, screen switching, permission gate
    |-- BluexViewModel.kt    App state and actions
    |-- components/          Shared Compose UI
    |-- screens/             Screen composables
    `-- theme/               Colors, type, theme
```

## Build And Run

Open the repo in Android Studio and run the `app` configuration on an emulator or Android device.

Command-line checks:

```powershell
.\gradlew.bat :app:compileDebugKotlin
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
```

The debug APK is produced under:

```text
app/build/outputs/apk/debug/
```

## Permissions

Bluex requests:

- `READ_MEDIA_AUDIO` on Android 13+
- `READ_EXTERNAL_STORAGE` on Android 12 and below
- `POST_NOTIFICATIONS` on Android 13+
- foreground service permissions for media playback
- `WAKE_LOCK` for playback continuity

If no songs appear, grant audio permission and use the in-app rescan action.

## Compose Previews

Some previews may not render if they target the full app shell directly. `BluexApp` depends on Hilt, permissions, lifecycle state, repositories, and playback state, so Android Studio Preview is not the best way to render the whole app.

Use no-argument preview wrapper composables around individual screens with fake data from `SampleLibrary.kt`.

See [SCREEN_GUIDE.md](./SCREEN_GUIDE.md) for preview examples, screen diagrams, and navigation notes.

## Documentation

- [SCREEN_GUIDE.md](./SCREEN_GUIDE.md): screen map, preview guidance, project diagrams
- [ARCHITECTURE.md](./ARCHITECTURE.md): architecture and functional spec
- [DESIGN.md](./DESIGN.md): visual direction and design notes
- [design/bluex-audiophile.html](./design/bluex-audiophile.html): older visual reference

## Development Notes

- UI navigation is currently local Compose state in `ui/BluexApp.kt`, not Navigation Compose.
- Screen composables live in `ui/screens/`.
- Shared UI pieces live in `ui/components/`.
- Runtime app state flows through `BluexViewModel`.
- UI should not call Room, MediaStore, or ExoPlayer directly; use ViewModel and repositories.

## Scope

Built scope:

- Local-device music library and playback.

Possible future scope:

- Optional self-hosted personal library streaming through a clean `MusicSource` implementation.

Out of scope:

- Downloading, ripping, or scraping music from Spotify, Amazon, YouTube, or other streaming services.
