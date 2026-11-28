# CAR TUNING KZ — Hi-Fi Music Player

CAR TUNING KZ is a standalone Android music player built from the open-source Tryptify 1.9.51 codebase and rebranded with its own black / graphite / racing-red visual identity.

## Engineering foundation

- Native Android application: Kotlin, Jetpack Compose and Media3 / ExoPlayer.
- Native C++17 DSP and JNI audio-processing path.
- ProjectM visualizer, spectrum / waterfall rendering and audio-reactive visuals.
- AutoEQ, ReplayGain, mixer and effect-chain infrastructure.
- Local music library, playlists, lyrics, queue, widgets and background playback.
- USB audio / DAC path inherited from the upstream implementation; hardware compatibility must be verified on target devices.

## Build

Requires JDK 17, Android SDK 36, NDK 29.0.14206865 and CMake 3.22.1.

Build command: ./gradlew :app:assembleDebug

## Upstream and license

This project is derived from Tryptify (https://github.com/tryptz/Tryptify), pinned to tag 1.9.51. The upstream application is licensed GPL-3.0-or-later. This derivative remains under GPL-3.0-or-later; see LICENSE, upstream notices and third-party license files in the source tree. Modifications and source are kept in this repository.
