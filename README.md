# Music HUB

**Music without borders.**

Music HUB is an independent Android music player built with Kotlin and Jetpack Compose. Discover music, connect your existing libraries, and listen through one customizable interface.

## Features

### Discover music
- Search YouTube Music with search suggestions.
- Explore popular tracks, moods, genres and music categories.
- Listen without connecting an account.
- Optionally connect a YouTube Music account to access playlists and favorite tracks.

### Spotify library
- Connect your Spotify account to browse playlists, albums and saved tracks.
- Play matching tracks through YouTube Music rather than streaming directly from Spotify.
- Prepare the rest of a collection in the background as playback starts, and cache successful track matches for reuse.

### Playback
- Mini-player and full-screen player with album artwork, playback controls and seeking.
- Playback queue with reordering and automatic track transitions.
- Playback caching and preloading, with buffering progress.
- Restore the previous playback queue and position.
- Optional music video display in the full-screen player when a compatible video is available.

### Personal library
- Dedicated Home, Library, Favorites and Settings screens.
- Separate library sections for YouTube Music and Spotify.
- Favorite tracks and current-track indicators.
- Tile and list views in the Glass and Flow themes.

### Unified library and history
- Opening **Библиотека** shows **Все треки** by default. Switch to **Сервисы** for individual collections. Search device audio, downloads, YouTube Music favorites, Spotify saved tracks and loaded Yandex Music collections. Local files require audio access.
- Matching titles and artists are grouped with up to five seconds of duration drift, preferring local and downloaded copies. Selecting a song queues the entire library in order, including tracks before the selection. Spotify and Yandex entries are matched on demand.
- Use **Версия** on a Spotify or Yandex Music entry to choose a YouTube Music recording. The choice is cached on the device.
- **Библиотека → История** lists the 100 most recent distinct tracks observed playing by the app. Tap **Очистить** and confirm to clear it.

### Personal playlists, listening statistics and queue
- In **Библиотека → Плейлисты**, create a local playlist or play and edit an existing one. The playlist button in the full player and track list adds tracks. Spotify and Yandex entries use their matched YouTube recording.
- Swipe the library tabs to **Статистика** for listening time, starts, top artists and tracks. The playback service records elapsed playing time locally, with checkpoints every ten seconds. Pauses and buffering are excluded.
- Unavailable recordings are skipped after alternate versions fail, up to five consecutive skips. Network errors stop the attempt.
- Enable **Продолжать после конца очереди** in the queue to continue with a shuffled mix of up to 30 tracks from the queue, favorites, downloads and history. This is off by default.

### Personalized Home and HUB Flow 2.0
- Home shows a time-based greeting, recent tracks, favorite artists, personalized mixes and recommendations based on listening history. Fresh uploads use publication dates within 90 days on verified or Topic channels for up to two favorite artists. Empty sections are hidden.
- Tap **HUB Flow** in the player to start from a track or artist. In **Библиотека → Плейлисты**, open a personal playlist to start a wave from it.
- On Home, **Применить и слушать** starts a fresh selection immediately. In the player, **Применить без паузы** keeps the current recording unless excluded and updates the next picks. An empty selection leaves the previous wave intact.
- During a wave, use **Больше похожего**, **Не нравится** or **Настроить волну**. Feedback stays separate from account favorites. Hidden tracks can be restored in the wave settings.
- Language and genre preferences influence search queries when discovering tracks. They cannot guarantee the language of vocals or genre. The app uses YouTube search and related items for recommendations, with local suggestions where available.
- Start a wave from Home. Choose **Для меня**, **Открытия**, **Любимое**, **Энергия**, **Спокойствие** or **Ностальгия**.
- **Для меня** mixes familiar tracks with a target percentage of new music. Listening time, recent plays and skips within the first 30 seconds influence ranking. **Настроить** lets you exclude the current artist or restore excluded artists.
- Sources include loaded device tracks, downloads, favorites, local playlists, previously matched Spotify and Yandex entries, recent plays, trending music and search results. Mood modes use themed searches. Discovery excludes known tracks and artists from the loaded library and history.
- While the app is running, Flow selects up to three upcoming tracks and refills during playback, retaining the already preloaded song. If results run out it can revisit earlier picks. The HUB Flow button in the player shows the current mode and track instead of a fixed queue. Leaving Flow keeps the current short queue. Preferences and skip counts stay on the device.

### Appearance

| Theme | Style |
| --- | --- |
| **Glass** | Translucent surfaces, blurred backgrounds and customizable tile or list views. |
| **Flow** | HUB Flow’s indigo, violet and deep teal gradient with aqua highlights, animated waves and a matching player. |
| **Obsidian** | Dark interface with red accents, compact layouts and grouped track lists. |
| **Pearl** | Light interface with red accents, subtle shadows and compact layouts. |

Themes can be changed without restarting the app, and the selected theme is saved.

### Updates
Music HUB supports automatic update checks at startup and manual checks in Settings. The project is actively developed; some features in the main branch may be newer than the distributed APK.

## Requirements

- Android 9 (API 28) or later.
- An internet connection for music discovery and online playback.
- A YouTube Music or Spotify account only for the corresponding personal library features.

## Build from source

Open the project in Android Studio, allow Gradle sync, and run the `app` configuration on an Android device or emulator.

The project uses Java 17, Gradle and the Android Gradle Plugin. Build a debug APK with:

```bash
./gradlew assembleDebug
```

On Windows, run `gradlew.bat assembleDebug`.

## Technology and architecture

- Kotlin, Jetpack Compose and Material 3
- AndroidX Media3 for playback and media sessions
- Coroutines and Flow
- NewPipeExtractor for the YouTube integration

| Module | Responsibility |
| --- | --- |
| `app` | User interface, navigation, settings and application coordination |
| `core/player` | Playback engine, caching, queue and media session |
| `integrations/youtube` | YouTube Music discovery, account library and playback integration |
| `integrations/spotify` | Spotify library and track matching integration |

## Project principles

- YouTube Music guest playback is the primary listening experience; account connection is optional.
- Third-party integrations are independent. Music HUB uses supported access models for each service, importing metadata and matching tracks where direct playback is not supported.
- Music HUB is an independent project. It is not affiliated with YouTube, Google or Spotify.
- The Spotify integration includes code adapted from [Vivi Music](https://github.com/vivizzz007/vivi-music) under GPL-3.0. See [Third-party notices](THIRD_PARTY_NOTICES.md#spotify-integration-adapted-from-vivi-music) for attribution and licensing details.
- NewPipeExtractor is licensed under GPL-3.0-or-later.

## License

Music HUB is distributed under **GPL-3.0-or-later**. See [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
