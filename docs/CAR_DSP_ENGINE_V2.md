# CAR TUNING KZ Audio Engine — engineering direction

This document replaces the earlier "10-band EQ = audio engine" assumption. The current Java biquad processor is a prototype only and must not be described as a Poweramp-class engine.

## Target architecture

### Playback / decode
- AndroidX Media3 remains responsible for file decoding, playlists/queue, gapless transitions, metadata and audio focus.
- The audio processing stage is inserted after decode and before output.
- A future native low-latency output path may use Google Oboe, but Oboe is not a codec and does not by itself improve EQ sound quality.

### DSP core (CAR DSP Engine)
Build an original, deterministic, allocation-free native DSP chain for stereo PCM:
1. Input gain / headroom and per-track ReplayGain.
2. 10/15/31-band graphic EQ plus parametric EQ (frequency, Q, gain).
3. Bass architecture: sub-bass shelf, harmonic bass exciter and mono-bass management.
4. Multiband dynamics: low/mid/high compressors with adjustable crossover, threshold, ratio, attack and release.
5. Transient shaping and harmonic exciter with oversampling where profiling justifies it.
6. Stereo image: width, mid/side balance and optional crossfeed.
7. Headphone/speaker profiles and AutoEQ import support.
8. Loudness compensation, true-peak-aware limiter and output safety.
9. Preset engine: built-in curves, user presets, JSON import/export, device-specific profiles.
10. Realtime telemetry: peak/RMS, clipping, gain reduction, latency and spectrum data.

The DSP callback must not allocate memory, block, access disk/network, or call UI code. Parameters are transferred through immutable snapshots or lock-free queues. Sample-rate/channel changes must be handled explicitly.

### Visualizer
- Analyze the exact post-decode PCM stream feeding the output, not the microphone.
- FFT with windowing and smoothing, beat/transient detection and frequency-band energy.
- Visual modes: spectrum bars, waveform, oscilloscope, radial spectrum, spectrogram and shader/particle scenes.
- Visualizer frame rate is independent from audio callback; never block audio for graphics.
- Microphone visualization is a separate opt-in mode only.

## Open-source components reviewed

| Component | License | Intended use |
|---|---|---|
| [Klarinet](https://github.com/vectencia/Klarinet) | Apache-2.0 | Candidate reference / possible DSP backend; contains Rust DSP, Oboe Android backend and real-time effect chain. API and Android integration must be proven in a sample before adoption. |
| [Google Oboe](https://github.com/google/oboe) | Apache-2.0 | Candidate low-latency native I/O backend if/when the app owns PCM output. Not a replacement for codecs or a DSP effects suite. |
| [SpotPlayer](https://github.com/xuneta/SpotPlayer) | MIT | Candidate source for mature player/library features, subject to file-by-file port and attribution. |
| [MWEngine](https://github.com/igorski/MWEngine) | MIT | Reference for native audio graph/effect-chain design; originally aimed at musical production/synthesis, so not automatically the right playback backend. |
| [ResonanceFX](https://github.com/xeloria/ResonanceFX) | GPL-3.0-or-later | Research reference only. Do not import code into this app unless distribution is intentionally made GPL-compatible. |

## Important technical reality

"More powerful than Poweramp" cannot be established by adding a dependency or listing effects. It requires controlled A/B listening, frequency-response and distortion tests, true-peak tests, latency/dropout measurements across devices, and feature parity testing. No claim of superiority is made until those results exist.

The immediate engineering path is:
1. Build a standalone proof-of-concept using Klarinet on Android and compare it with the current Media3 PCM processor.
2. Measure its Android build integration, supported sample formats, output route, callback safety and actual effect set.
3. Choose Klarinet or a custom native DSP core based on measured results; do not combine duplicate audio output engines blindly.
4. Integrate a single processing graph into the existing playback chain.
5. Add regression tests using generated sine sweeps, impulses, silence, full-scale and multichannel PCM.
6. Only then redesign the app's full UI around the final capability set.

## UI direction (not a generic music-player skin)

The app must have a distinctive premium automotive-audio identity:
- dark graphite/black surfaces, controlled red light accents, brushed-metal detail and restrained typography;
- large immersive Now Playing screen with cover art, track/artist, time scrubber, waveform and custom transport controls;
- dedicated DSP Studio with a live frequency curve, interactive bands, effect-chain rack and per-effect controls;
- visualizer as a first-class full-screen experience with selectable scenes and adjustable sensitivity;
- library with album/artist/genre/folder views, cover art and quick filters;
- compact persistent mini-player and polished navigation transitions;
- consistent motion design, haptics, loading/empty/error states and accessibility.

The visual language must be original to CAR TUNING KZ. It should be informed by the interaction depth and visual quality of premium players, not copied screen-for-screen or branded as Poweramp.
