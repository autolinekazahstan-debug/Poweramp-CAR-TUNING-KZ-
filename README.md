# CAR TUNING KZ Player

**CAR TUNING KZ** — самостоятельный Android-аудиоплеер с фирменным красно-чёрным интерфейсом. Приложение больше не запускает и не требует установленный Poweramp.

## Уже реализовано в первой версии проекта

- Самостоятельный Android-проект с собственным package ID: `kz.cartuning.player`.
- Воспроизведение локальных аудиофайлов через AndroidX Media3 ExoPlayer.
- Чтение музыкальной библиотеки устройства через MediaStore.
- Список треков, текущий трек, play/pause, следующий/предыдущий и перемотка.
- Панель эквалайзера на системном Android Equalizer API.
- Подключение BassBoost и Virtualizer, если они поддерживаются устройством.
- Экран LIVE SPECTRUM на Android Visualizer API.
- Красно-чёрная тема CAR TUNING KZ.

## Что пока не реализовано

Это ранний рабочий каркас, а не готовая замена Poweramp. Пока нет полноценной фоновой службы/MediaSession, сканирования папок и плейлистов, обложек альбомов, gapless/crossfade, ReplayGain, пользовательских пресетов EQ, импорта MilkDrop-паков и продвинутого 3D-визуализатора.

Закрытый движок Poweramp, его проприетарные DSP-модули, MilkDrop runtime и пресеты не были скопированы. Используются независимые Android-компоненты; доступность системных аудиоэффектов зависит от устройства.

## Сборка

Открой проект в Android Studio (JDK 17, Android SDK 35) или запусти:

```bash
gradle :app:assembleDebug
```

GitHub Actions автоматически собирает debug APK при изменениях Android-проекта и публикует его как artifact.

## План развития

Смотри [STANDALONE_PLAYER_ROADMAP.md](docs/STANDALONE_PLAYER_ROADMAP.md).
