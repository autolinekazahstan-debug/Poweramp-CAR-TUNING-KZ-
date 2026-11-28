# CAR TUNING KZ — красная тема для Poweramp

Проект содержит исходники отдельной темы **CAR TUNING KZ — RED** для Poweramp Build 981.

**Важно:** это не модифицированная копия Poweramp. Тема устанавливается отдельным APK и применяется к оригинальному Poweramp через официальный механизм Poweramp v3 Skin SDK. Так сохраняются исходный аудиодвижок, DSP, эквалайзер, эффекты, музыкальная библиотека, MilkDrop runtime, визуализации, шейдеры и пресеты — они остаются в исходном приложении.

## Что уже создано

- Android-проект отдельного Poweramp Skin APK.
- Метаданные темы CAR TUNING KZ.
- Красно-чёрная палитра, основанная на штатной тёмной теме Poweramp.
- Только цветовые overrides; MilkDrop/visualizer ресурсы не переопределяются.
- Инструкция локальной сборки: [BUILDING.md](BUILDING.md).

## Сборка

Для линковки ресурсов необходим именно исходный APK пользователя. Скопируйте его в корень проекта как `Poweramp-build-981-uni.apk`. Этот файл исключён из Git и не должен публиковаться в открытом репозитории.

Затем откройте проект в Android Studio (JDK 17, Android SDK 35) или выполните `gradle :app:assembleDebug`. Подробности — в [BUILDING.md](BUILDING.md).

## Официальная техническая база

- [Poweramp Skin SDK sample](https://github.com/maxmpz/powerampapi/tree/master/poweramp_skin_sample)
- [Документация Poweramp v3 Skin](https://github.com/maxmpz/powerampapi/blob/master/poweramp_skin_sample/readme.md)
- [Справочник цветовых атрибутов](https://github.com/maxmpz/powerampapi/blob/master/poweramp_skin_sdk/reference_resources/values/attrs-colors.xml)

## Текущий статус

- [x] Репозиторий и Android skin project созданы.
- [x] Имя и метаданные CAR TUNING KZ добавлены.
- [x] Красно-чёрные цветовые overrides добавлены.
- [x] Оригинальный Poweramp APK исключён из Git.
- [x] Debug APK успешно собран через GitHub Actions с официальными reference-ресурсами Poweramp Build 1037.
- [ ] Проверка установки и темы на устройстве с Poweramp Build 981 (ещё не выполнена; точная локальная сборка по APK Build 981 остаётся следующим этапом).

Собираемый skin APK пока не проверен на устройстве. Не считайте его готовым релизом до успешной сборки и тестирования.
