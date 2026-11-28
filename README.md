# CAR TUNING KZ Player

**CAR TUNING KZ** — самостоятельный Android-плеер с премиальным красно-чёрным интерфейсом. Проект не запускает Poweramp, не использует его Skin SDK и не зависит от его закрытых компонентов.

## Текущее состояние

- Отдельное Android-приложение: `kz.cartuning.player`.
- Базовый интерфейс, локальная медиатека и управление воспроизведением на AndroidX Media3.
- Первичная реализация FFT-визуализатора на аудиосессии плеера.
- Системные Android Equalizer / BassBoost / Virtualizer доступны как device-dependent эффекты.
- Начальный 10-полосный biquad DSP kernel написан отдельно; подключение к PCM-потоку и управление им из интерфейса — следующий инженерный этап.
- GitHub Actions собирает debug APK; сборка требует Android API 36 и проверяется после каждого изменения.

## Что ещё предстоит довести до готового продукта

- Интеграция собственного DSP в PCM-цепочку Media3, плавная смена параметров и тесты.
- Параметрический EQ, Bass Studio, Stereo Space, Exciter, loudness и защита от клиппинга.
- MediaSessionService для фонового воспроизведения, уведомления и управления с экрана блокировки.
- Плейлисты, очередь, обложки, сортировка/поиск, gapless и crossfade.
- FFT peak-hold, waterfall, oscilloscope и stereo vectorscope.
- Сохранение/импорт пресетов, A/B-сравнение и профили аудиовыходов.
- Проверка на реальных Android-устройствах, измерения CPU/задержки и тесты качества звука.

Это ранняя инженерная версия, а не завершённая замена Poweramp. Сравнение качества и производительности возможно только после интеграции DSP и испытаний на устройствах.

## Технологии

- AndroidX Media3 / ExoPlayer.
- Собственная PCM DSP-цепочка.
- Android NDK + Oboe — возможный последующий backend после профилирования.
- FFT-анализ воспроизводимого сигнала; микрофон для визуализации музыки не используется.

## Сборка

Требуются JDK 17, Android SDK Platform 36 и Gradle 8.11.1 или совместимая версия:

```bash
gradle :app:assembleDebug
```

## Документация

- [Audio Engine Architecture](docs/AUDIO_ENGINE_ARCHITECTURE.md)
- [Standalone Player Roadmap](docs/STANDALONE_PLAYER_ROADMAP.md)
- [Implementation Plan](docs/IMPLEMENTATION_PLAN.md)
