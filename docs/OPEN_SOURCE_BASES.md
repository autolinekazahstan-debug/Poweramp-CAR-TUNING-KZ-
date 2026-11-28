# Open-source foundations and license audit

## Selected technical base

Primary candidate for direct code reuse: **SpotPlayer**  
Repository: https://github.com/xuneta/SpotPlayer  
License: MIT (the repository contains an explicit MIT LICENSE).

Why it fits:
- Native Android application written in Java, compatible with this project's Java/Media3 direction.
- Media3 / ExoPlayer playback.
- Existing queue, playback service, audio effects, parametric EQ, loudness normalization, ReplayGain, crossfade/gapless logic.
- Media library, album artwork, lyrics, waveform seeking, playlists and related player functionality.
- Existing source files include Player, PlaybackService, MusicLibrary, Song, WaveformView and audio processors.

Important: SpotPlayer is not being copied as a finished branded application. Its reusable technical modules will be reviewed and adapted to the CAR TUNING KZ package, architecture, visual identity and requirements. SpotPlayer branding, name, icon and green theme are not to be shipped.

## Other projects reviewed

| Project | License | Decision |
|---|---|---|
| SpotPlayer — https://github.com/xuneta/SpotPlayer | MIT | Primary source for reusable playback/library/audio modules, subject to file-level review |
| MoonPlayer — https://github.com/Moon-Ecosystem/MoonPlayer | MIT | Secondary reference for modern Android architecture; no bulk copying planned |
| Jockey — https://github.com/marverenic/Jockey | Apache-2.0 | Secondary reference; older implementation |
| Rhythm — https://github.com/cromaguy/Rhythm | GPL-3.0 | Not selected for direct reuse unless the project's distribution is intentionally made GPL-3.0 compatible |
| SoundCrowd — https://github.com/soundcrowd/soundcrowd | GPL-3.0 | Not selected for direct reuse for the same copyleft reason |

## Copyright and compliance

Open-source does not mean copyright-free. The authors retain copyright and grant permissions under the repository's license. For MIT and Apache-2.0 material that is reused:
- retain the required copyright and license notices;
- mark modified upstream files clearly;
- include the applicable license text and attribution in the distributed source/artifact;
- audit transitive dependencies and bundled assets separately;
- do not copy upstream trademarks, product identity, screenshots or artwork as CAR TUNING KZ branding.

No GPL-only source, proprietary Poweramp code, Poweramp Skin SDK, paid assets, API keys or secret credentials are to be introduced without a deliberate licensing and architecture decision.

## Implementation direction

1. Preserve CAR TUNING KZ as a standalone Android app and keep its application ID.
2. Port mature modules selectively: library/model, queue/playback service, audio-effects and waveform infrastructure.
3. Rebuild the presentation layer as an original premium red/black interface inspired by the interaction density and visual polish requested by the user; do not ship SpotPlayer's UI unchanged.
4. Keep a source/NOTICE record for every imported or adapted file.
5. Build and test after each coherent integration step; do not call a feature complete until it is present in the APK and verified.

## Initial audit status

- SpotPlayer repository MIT LICENSE: inspected.
- SpotPlayer app stack and core source layout: inspected.
- Third-party dependency and asset-level audit: pending before importing each component.
- No upstream code has been copied into this project by this audit document alone.
