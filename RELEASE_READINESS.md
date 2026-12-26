# Release Readiness (v1.0.0)

Scripture Atlas **1.0.0** (`versionCode = 3`) uses application ID `com.scriptureatlas.app`, targets Android API 36, and supports Android 8.0 (API 26) and later. The release build enables R8 code shrinking, obfuscation, and resource shrinking (`app-release-unsigned.apk` / `app-release.aab`). Production signing key configuration remains outside source control.

## Public Store Submission Checklist

- **Privacy Policy URL**: Host `PRIVACY_POLICY.md` at a public HTTPS URL with a developer contact address and link it in the Play Console listing. The in-app disclosure lives in **Settings → About Scripture Atlas**.
- **Data Safety & Declarations**: Declare zero account collection, zero analytics/ads, no device location access, and optional user-initiated network fetches (Bible Hub / Open Bible audio streams, Esri / CARTO map tiles).
- **Rights & Markets**: Review `LICENSES.md` before choosing distribution territories, including the KJV UK royal-prerogative exception.
- **App Signing**: Configure an authorized upload keystore securely outside the repository and enroll in Google Play App Signing before uploading the signed release `.aab` (`./gradlew :app:bundleRelease`).
- **Play Testing & Device Matrix**: Complete the device QA pass in `TESTING.md` (TalkBack, large font scale, rotation, tablet, airplane mode, and audio focus/interruption checks) and capture fresh store screenshots from the signed build.

> Note: The GitHub Release APK (`ScriptureAtlas-1.0.0.apk`) is debug-signed for direct sideload installation and upgrades over prior development installs. Moving to a Play-signed production build uses a different signing key; export your data via **Library → Backup & Restore** before switching signing certificates.
