# CAR TUNING KZ — Rebuild Decision (2026-11-28)

## Decision

The current 5 MB Java application is a prototype, not the product target. Do not continue extending its hand-built single-Activity UI as if it were a production player. The next implementation must be a real multi-screen application with a service-owned playback session, persistent library, a complete DSP chain, and a designed visual system.

## Repository audit

Current repository: `autolinekazahstan-debug/Poweramp-CAR-TUNING-KZ-`.

Current app facts:
- Java 17, Android application, Media3 ExoPlayer 1.11.1.
- One Activity builds the UI programmatically.
- Audio path currently contains a custom 10-band biquad processor plus Android platform Equalizer/BassBoost/Virtualizer/Visualizer hooks.
- No bundled FFmpeg decoder, no native DSP library, no Room-backed library, and no multi-screen design system were found in the inspected app module.
- The current workflow builds only `:app:assembleDebug`; a successful build is not evidence of visual or device QA.

## Open-source audit and reuse decision

### 1. Rhythm — primary Android product/UX reference
Repository: https://github.com/cromaguy/Rhythm
- Kotlin + Jetpack Compose + Material 3, Media3, FFmpeg, Room, Coil, WorkManager.
- Public screenshots cover home, player, synced lyrics, playlist, queue, search, settings, artist and tablet layouts.
- Documented features include gapless/high-res playback, 10-band EQ, 6,032+ AutoEQ presets, ReplayGain, crossfade, synced lyrics, smart library, stats, widgets and server integrations.
- GPL-3.0. Any copied or derivative application code must preserve GPL obligations, notices and source availability. Do not copy it under a permissive-license assumption.
- Use as the main reference for screen coverage, navigation, library and mature Android architecture. Do not copy its visual identity; create CAR TUNING KZ's own motorsport hi-fi system.

### 2. Flick — audio-engine reference and possible MIT components
Repository: https://github.com/moss-apps/Flick
- Flutter/Riverpod UI with Rust audio backend; 3,332 commits observed in the repository listing.
- Documents a 31-band parametric EQ, compressor/limiter, convolution reverb, crossfade, gapless, metadata library, CUE support, synced lyrics, widgets, FFT visualizer and Rust-based USB DAC path.
- MIT license according to the repository README.
- Its full Flutter/Rust architecture is not a drop-in Java library. Audit individual crates and interfaces before porting; do not claim bit-perfect USB output unless the complete device path is implemented and tested.

### 3. Tryptify — DSP reference
Repository: https://github.com/tryptz/Tryptify
- Native Android + C++17 DSP console, 32 processors, AutoEQ from measured headphone responses, ProjectM visualizer and USB DAC path.
- GPL-3.0-or-later with separately licensed bundled components. Treat as a technical reference unless the project intentionally adopts compatible GPL obligations.

### 4. SpotPlayer — focused Java feature reference
Repository: https://github.com/xuneta/SpotPlayer
- Java + Media3 1.11.1, MIT.
- Documents a 10-band parametric EQ, limiter/headroom, AutoEQ profiles, ReplayGain/loudness normalization, stereo balance, LRC lyrics, waveform seekbar, sleep timer, A-B repeat, playlists, listening stats and car mode.
- README reports an approximately 760 KB APK despite the feature list. This is direct evidence that APK size is not a reliable proxy for feature depth.

### 5. Timbra — Poweramp-style interaction reference
Repository: https://github.com/fulalas/timbra
- Explicitly inspired by Poweramp v2; folder-first navigation, library categories, FFmpeg-backed formats, gapless playback and custom 7-band EQ.
- GPL-3.0-or-later; small/early project. Use for interaction inspiration, not as the sole production foundation.

## Product design direction

Own CAR TUNING KZ identity:
- Deep black / graphite surfaces, rich racing red, restrained brushed-metal details.
- Premium automotive hi-fi styling, strong editorial typography, real album artwork and carefully composed full-screen player.
- No generic Android demo screens, no placeholder equalizer, no decorative controls that do nothing.
- Motion is purposeful: cover transitions, spectrum/FFT, waveform seek, tactile controls and smooth screen transitions.

Required screen map:
1. Home / recently played / albums and quick access.
2. Full-screen Now Playing with artwork, waveform seek, transport, queue, lyrics and visualizer modes.
3. Library: tracks, albums, artists, genres, folders, playlists, favorites and search.
4. Queue and playlist management with reorder and persistence.
5. DSP Studio: parametric/graphic EQ, preamp, limiter, bass, stereo, crossfeed, reverb and saved presets; each effect must be backed by a real signal path.
6. AutoEQ/headphone profiles and per-output profiles where supported.
7. Lyrics with local LRC and optional online lookup.
8. Audio format / playback quality and output-device information.
9. Settings, themes, permissions, backup and about/open-source notices.

## Engineering gates (must pass before calling it complete)

- Playback continues correctly in background and after screen-off; media session, notification, lockscreen, Bluetooth/headset actions work.
- Scan and index local music safely; handle permission denial, empty library, SD/USB storage and rescans.
- Verify every advertised codec against bundled decoder support; do not label a file Hi-Res based only on its extension.
- DSP is in the actual PCM path, sample-rate/channel safe, click-free on parameter changes, and tested with clipping/headroom cases.
- EQ and DSP presets persist and are restored correctly.
- UI checked on a real Android phone at compact and large font sizes; screenshots captured for every primary screen.
- Debug and release builds both pass; release APK is signed with a stable project key and artifact size is reported with ABI breakdown.
- APK size is allowed to grow when justified by bundled codecs, native libraries, presets, fonts, artwork and visualizer assets. Never add dummy assets or duplicate libraries to inflate it.

## License policy

Keep a machine-readable inventory of every reused library, version/commit, license, modifications and required notices. MIT/Apache/BSD dependencies are preferred for reusable modules. GPL code is permitted only when the resulting distribution complies with its copyleft obligations. Preserve upstream attribution and source notices.

## Important

This file records the audited decision and acceptance criteria. It does not claim that the screens, codecs, DSP modules or device QA above have already been implemented.
