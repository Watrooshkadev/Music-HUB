# Music HUB

Music HUB is an Android music player built with Kotlin and Jetpack Compose.

**License:** GPL-3.0-or-later. See [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Project principles

- YouTube Music guest playback is the primary listening experience; account connection is optional.
- External services are independent integrations. A service is only used for playback when its supported access model permits it; otherwise Music HUB can import metadata and match tracks to available sources.
- Integrations are isolated behind provider interfaces so one provider failure does not break the player.
- The project is implemented independently. Vivi Music is a technical reference only; its source code is not copied.
- The YouTube extraction integration currently uses NewPipeExtractor, which is licensed under GPL-3.0-or-later.

## Tech stack

- Kotlin with the Compose compiler plugin
- Jetpack Compose and Material 3
- AndroidX Media3 (player foundation)
- Coroutines and Flow
- Minimum Android version: 9 (API 28)

## Build

Open the project in the latest stable Android Studio and allow Gradle sync. The project uses Gradle 9.1.0 and Android Gradle Plugin 9.0.1.

## Planned structure

- `app` — application entry point and navigation
- `core/player` — playback engine, queue and media session
- `core/model` — shared track, album, artist and playlist models
- `core/data` — repository contracts and persistence
- `integrations/youtube` — YouTube Music provider
- `integrations/spotify`, `soundcloud`, `vk`, `yandex` — optional service integrations
- `feature/*` — home, search, library, playlists, player and settings

The first commit contains the runnable app foundation. Provider implementations and playback flows will be added incrementally.
