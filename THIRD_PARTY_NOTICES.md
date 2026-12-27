# Third-party notices

## NewPipeExtractor

Music HUB uses [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor) version `v0.26.5` for YouTube stream extraction.

- Project: https://github.com/TeamNewPipe/NewPipeExtractor
- License: GNU General Public License, version 3 or (at your option) any later version (GPL-3.0-or-later).
- Upstream license text: https://github.com/TeamNewPipe/NewPipeExtractor/blob/v0.26.5/LICENSE

NewPipeExtractor is an independent third-party project. Music HUB does not include or copy source code from Vivi Music.

The Music HUB distribution is licensed under GPL-3.0-or-later. Source code corresponding to each distributed app build must be made available under the applicable GPL terms. The app must also provide users with the license text and appropriate legal notices.

## Cronet via Google Play services

Music HUB uses the Media3 Cronet data source with the Chromium network stack provided by Google Play services when available.

- Dependency: `com.google.android.gms:play-services-cronet:18.1.1`
- Media3 adapter: `androidx.media3:media3-datasource-cronet:1.11.1`
- If a Cronet provider is unavailable, playback falls back to Android's `DefaultHttpDataSource`.
- Cronet project: https://chromium.googlesource.com/chromium/src/+/main/components/cronet/

## Spotify integration adapted from Vivi Music

The Spotify integration client and track-matching implementation under
`integrations/spotify/` are copied from and adapted from:

- Project: [vivizzz007/vivi-music](https://github.com/vivizzz007/vivi-music)
- Copyright: Vivi Music contributors, 2026
- License: GNU General Public License v3.0 (GPL-3.0)

The adapted files retain their original attribution headers. Changes made for
Music HUB include module/package integration and app-specific session handling
and UI. The full GPL-3.0 license is provided in the repository's `LICENSE` file.

Spotify is a trademark of Spotify AB. Music HUB is not affiliated with or
endorsed by Spotify.
