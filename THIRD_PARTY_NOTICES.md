# Third-party notices — CAR TUNING KZ

## AndroidX Media3
- Component: AndroidX Media3 ExoPlayer / Common / Session
- Version: 1.11.1
- License: Apache License 2.0
- Source: https://github.com/androidx/media

## Media3 FFmpeg audio decoder
- Component: `io.put:media3-ffmpeg-decoder`
- Version: `1.11.1+1`
- Java/JNI wrapper: Apache License 2.0
- Bundled FFmpeg: LGPL-2.1-or-later; built without GPL and nonfree components.
- Source: https://github.com/putdotio/media3-ffmpeg-decoder
- Maven artifact: https://central.sonatype.com/artifact/io.put/media3-ffmpeg-decoder/1.11.1+1

Distribution requirements:
1. Preserve all files under `META-INF/media3-ffmpeg-decoder/` in the APK.
2. Display the bundled NOTICE, LICENSE, COPYING.LGPLv2.1 and FFMPEG-LICENSE.md in the app's open-source notices screen or ship them alongside the APK.
3. Offer the exact matching FFmpeg source archive published alongside this AAR, or host an equivalent source offer.
4. Do not remove the ability for users to replace the bundled `libffmpegJNI.so` with a compatible rebuilt version.

The decoder dependency is included in the build graph. Its presence does not mean every listed codec has been tested on every device; format validation is a separate acceptance gate.
