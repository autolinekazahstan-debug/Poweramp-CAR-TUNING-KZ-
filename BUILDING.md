# Сборка CAR TUNING KZ Player

## Требования
- JDK 17
- Android SDK Platform 35
- Android Build Tools 35.0.0
- Gradle 8.9 или Android Studio с совместимой Gradle-средой

## Сборка
Из корня репозитория:

```bash
gradle :app:assembleDebug
```

APK будет создан в:

```
app/build/outputs/apk/debug/app-debug.apk
```

Poweramp APK или закрытые ресурсы Poweramp для сборки не нужны и не используются.
