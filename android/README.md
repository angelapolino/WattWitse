# WattWise – Native Android Project

**Package:** `com.wattwise.app`  
**Min SDK:** 26 | **Compile & Target SDK:** 35  
**Stack:** Kotlin, Jetpack Compose, Material 3, MVVM, Room Database, DataStore, CameraX, Google ML Kit Text Recognition, Google Gemini API (`gemini-3.5-flash-lite`)

## Building the APK in Android Studio
1. Open the `android/` folder in **Android Studio** (Ladybug or newer).
2. Create `android/local.properties` (never commit this file) and add your SDK path and Gemini API key:
   ```properties
   sdk.dir=YOUR_ANDROID_SDK_PATH
   GEMINI_API_KEY=your_actual_gemini_api_key
   ```
3. Sync Gradle (`File > Sync Project with Gradle Files`).
4. Build the standalone APK via `Build > Build Bundle(s) / APK(s) > Build APK(s)` or run:
   ```bash
   ./gradlew assembleDebug
   ```
   The APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.
