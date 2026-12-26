# Scripture Atlas

Native Android Bible study companion (`com.scriptureatlas.app`, v1.0.0) featuring five complete offline translations (BSB, KJV, WEB, ASV, YLT), Parallel & Paragraph reading modes, a street-level full-screen Biblical Atlas, a 66-book Chronological Timeline & Reading Plan, an interactive OT/NT Scripture Connections wheel (336,848 cross-references), a private On-Device AI Study Guide (zero cloud API keys), Natural Female Voice narration, Study Notebook, and portable JSON Backup & Restore.

## Download APK

Grab the latest installable Android APK directly from [GitHub Releases](https://github.com/joshhickey1987-max/Scripture-Atlas/releases).

## Build from Source

Requires JDK 21 and Android SDK API 36 (`ANDROID_HOME` configured):

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease :app:lintRelease
```

On Windows PowerShell:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.scriptureatlas.app/.MainActivity
```

Verify offline Scripture, translation, and atlas datasets:

```bash
python3 tools/verify_content.py
python3 tools/verify_upgrade.py
```

See [DEVELOPMENT_STATUS.md](DEVELOPMENT_STATUS.md), [LICENSES.md](LICENSES.md), [PRIVACY_POLICY.md](PRIVACY_POLICY.md), [KNOWN_LIMITATIONS.md](KNOWN_LIMITATIONS.md), and [RELEASE_READINESS.md](RELEASE_READINESS.md) for full details.
