# CAR TUNING KZ Audio Engine

## Product goal

Build an independent Android audio engine for CAR TUNING KZ Player. It must not launch, embed, copy, or depend on Poweramp. The app owns its playback pipeline, DSP settings, presets, visualizer, and UI.

The engine is developed in layers so every stage can be tested and measured. “Better than Poweramp” is a product ambition, not a claim of measured superiority; sound quality and latency must be benchmarked on real devices.

## Proposed signal chain

`Media3 source/decoder -> PCM normalization -> input gain -> 10-band graphic EQ -> parametric EQ -> bass processor -> stereo image -> loudness/limiter protection -> output gain -> Android audio output`

The chain is modular. Users can bypass each stage, reorder only where mathematically safe, and save a preset with all parameters.

## Core modules

### 1. Playback core
- Media3 ExoPlayer as the first reliable decoder/transport layer.
- Gapless playback, queue, resume position, metadata, artwork and Android media-session integration.
- Audio focus, noisy-output handling, Bluetooth/headset controls and notification controls.
- Later: evaluate a native low-latency output path only if measurements justify the added complexity.

### 2. CAR DSP
- 10-band graphic EQ with adjustable preamp.
- Parametric EQ: selectable frequency, gain and Q; support low/high shelf and peak filters.
- Bass Studio: sub-bass enhancement with a configurable crossover and a guard against clipping.
- Stereo Space: conservative width control with mono-compatibility checks.
- Harmonic Exciter: optional subtle upper-harmonic enhancement; off by default.
- Loudness compensation: volume-dependent correction with user-adjustable strength.
- True-peak-aware limiter / soft clip protection to reduce digital clipping.
- Per-output profiles (phone speaker, wired headphones, Bluetooth, car audio) without pretending Android exposes every hardware route's true response.

### 3. Visualization
- FFT spectrum with logarithmic frequency mapping and peak-hold.
- Waveform / oscilloscope mode.
- Stereo phase / vectorscope with mono-compatibility indicator.
- Beat pulse and spectral waterfall.
- Visualizer reads analysis taps from the playback signal; it must not request microphone permission for music already playing inside the app.

### 4. Preset system
- Factory presets: Flat, Vocal, Rock, Electronic, Classical, Acoustic, Podcast, Car Bass, Night.
- User presets with import/export JSON.
- A/B comparison and one-tap reset.
- Per-track and per-output optional presets.

## DSP implementation strategy

- Start with deterministic biquad filters (RBJ cookbook coefficients) and sample-rate-aware coefficient recalculation.
- Use double precision for coefficient calculation and float samples for processing.
- Smooth parameter changes to avoid clicks; never jump filter coefficients abruptly during playback.
- Keep headroom through preamp compensation and a final limiter.
- Process interleaved PCM in bounded buffers; avoid allocations inside the real-time audio callback.
- Add unit tests for frequency response, stability, clipping, denormals, channel handling and sample-rate changes.
- Compare null tests and measured frequency response against reference signals; do not claim fidelity based on listening impressions alone.

## Performance and quality targets

Initial engineering targets (to be validated on supported Android devices):
- No audible clicks when changing EQ or presets.
- No avoidable allocations in the audio processing hot path.
- Stable playback during screen-off and track changes.
- DSP processing budget below 5 ms per 10 ms audio block on a representative mid-range device.
- Correct handling of 44.1 kHz and 48 kHz first; add 96 kHz / 192 kHz only after end-to-end device support is verified.
- Bypass mode should be bit-transparent where the playback/output stack permits it.

## Development milestones

1. **Foundation:** playback, queue, media session, audio focus and library.
2. **DSP v1:** preamp, 10-band EQ, parametric EQ, clipping protection and preset storage.
3. **Visual lab:** FFT spectrum, peak hold, waveform and phase view.
4. **Sound design:** bass studio, loudness compensation, stereo space and exciter, each independently switchable.
5. **Validation:** automated DSP tests, battery/CPU/latency profiling, device matrix and listening tests.
6. **Advanced engine:** evaluate native C++/Oboe processing only after the Java/Media3 implementation establishes measurable bottlenecks.

## Non-negotiable design rules

- Independent application; no Poweramp launch intent, skin SDK, proprietary binary extraction or copied proprietary assets.
- Use documented Android APIs and permissively licensed open-source components; preserve all license notices.
- Effects that depend on Android's device-level audio effects must be labelled as device-dependent. The app's own DSP should remain predictable.
- No fake “Hi-Res”, “lossless enhancement” or unsupported sample-rate claims. Show the actual source format when available.
