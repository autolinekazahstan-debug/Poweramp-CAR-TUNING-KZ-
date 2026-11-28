# CAR TUNING KZ Player

**CAR TUNING KZ** — самостоятельный Android-плеер с премиальным красно-чёрным интерфейсом и собственным DSP-движком в разработке. Он не запускает Poweramp и не использует его закрытые компоненты.

## Текущее состояние (v0.2.0 — foundation)

- Отдельный Android application ID: `kz.cartuning.player`.
- Базовый интерфейс плеера с фирменной красно-чёрной палитрой.
- Чтение локальной музыкальной библиотеки через MediaStore после разрешения пользователя.
- Очередь воспроизведения и базовые play/pause, previous/next, seek на AndroidX Media3.
- Начальный DSP kernel: biquad peaking EQ, 10 частотных полос, preamp и мягкий ограничитель как отдельный модуль исходного кода.

## Честно о готовности

Это ранняя инженерная сборка. DSP kernel пока не подключён к PCM-цепочке Media3, а ползунки эквалайзера, визуализатор, фоновой MediaSession/служба, gapless/crossfade, ReplayGain, обложки, плейлисты и импорт пресетов ещё предстоит реализовать и протестировать. Нельзя считать качество или функциональность равной Poweramp до этих этапов и сравнительных испытаний на реальных устройствах.

## Технологии

- AndroidX Media3 / ExoPlayer для декодирования и управления воспроизведением.
- Собственная DSP-цепочка на PCM: biquad EQ, параметрические фильтры, headroom, bass processing, stereo tools и limiter.
- Android NDK + Oboe рассматриваются для отдельного low-latency output backend после профилирования.
- FFT визуализатор с данными из воспроизводимого сигнала, не с микрофона.
- Preset engine с A/B, импортом/экспортом и профилями выходных устройств.

На 28 ноября 2026 года актуальная стабильная версия Media3 в официальном каталоге — 1.11.1. Нативный low-latency этап будет строиться с учётом рекомендаций Android по Oboe/AAudio, без обещаний одинаковой задержки на всех телефонах.

## Сборка

JDK 17, Android SDK 35:

```bash
gradle :app:assembleDebug
```

GitHub Actions собирает debug APK при изменениях Android-проекта.

## Архитектура и план

- [Audio Engine Architecture](docs/AUDIO_ENGINE_ARCHITECTURE.md)
- [Standalone Player Roadmap](docs/STANDALONE_PLAYER_ROADMAP.md)
