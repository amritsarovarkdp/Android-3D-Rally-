# Rally 3D Android – v2.0

Android Studio project based on the supplied Java ME Rally 3D JAR assets.

## Included
- Original 128x128 car sprites: cars 1–4
- Original track01.bin through track12.bin
- Original summer/desert/night/winter background assets
- 4-car selection UI
- Sequential stage unlocks
- Car unlocks: Car 1 immediately, Car 2 after Stage 3, Car 3 after Stage 6, Car 4 after Stage 9
- Progress saved with SharedPreferences
- 12 sequential stages
- Landscape pseudo-3D rally renderer
- Touch steering, throttle and brake
- Stage completion and progress dialog
- No INTERNET or Bluetooth permission

## Build
Open this folder in Android Studio and choose Build > Build APK(s).
The project uses Android Gradle Plugin 8.6.1, compileSdk 35, minSdk 23.

Note: the supplied original track BIN format is preserved and sampled into the Android renderer; the original Nokia Java ME 3D engine is not directly executable on Android.
