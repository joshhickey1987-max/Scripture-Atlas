# Scripture Atlas

Native Android Bible study app with five offline translations, verse comparison, indexed cross-references, a biblical timeline, a regional atlas, and on-device study notes and collections.

## Build on Windows

Open this directory in Android Studio and use its bundled JDK. Point Android Studio to the installed Android SDK with API 36. From PowerShell with JAVA_HOME and ANDROID_HOME configured, run:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

Install the APK at app/build/outputs/apk/debug/app-debug.apk. Connect and authorize a device in Android Studio, or run:

```powershell
adb devices -l
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.scriptureatlas.app/.MainActivity
```

To authorize USB debugging on a Pixel, enable Developer options by tapping Build number seven times in Settings > About phone. Then enable USB debugging in Settings > System > Developer options, connect a data-capable USB cable, and accept the device’s authorization prompt. For wireless debugging, enable Wireless debugging on the same network and use Android Studio’s Pair Devices Using Wi-Fi workflow.

See DEVELOPMENT_STATUS.md for the current checkpoint, TESTING.md for reproduction, DATA_SOURCES.md for attribution, and RELEASE_READINESS.md for the Play release requirements.

## Recover the local checkpoint

Extract backups/ScriptureAtlas-1.0.0-rc1-source.zip into a new directory. The archive contains the Gradle wrapper, project and test sources, and the generated content package. Build from the restored directory using the commands above. Personal notes and settings live in the app on the phone.
