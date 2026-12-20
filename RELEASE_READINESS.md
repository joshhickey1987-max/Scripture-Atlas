# Release Readiness

Scripture Atlas 1.0.0-rc1 (version code 2) uses application ID `com.scriptureatlas.app`, targets Android API 36, and supports API 26 and later. The release build enables R8 and resource shrinking. Production signing is pending.

## Store Submission

- Complete the privacy policy with the publishing entity and contact, then host it on a public URL for the listing and link it from the app. The About screen contains the policy text and source attributions.
- Confirm the target age groups. Including children requires reviewing the Google Play Families requirements and completing the Target Audience and Content declaration. Complete the Data Safety and content-rating forms based on the distributed build and its audio providers. See [app content declarations](https://support.google.com/googleplay/android-developer/answer/9859455), [target audience requirements](https://support.google.com/googleplay/android-developer/answer/9867159), and [Data Safety](https://support.google.com/googleplay/android-developer/answer/10787469).
- Confirm release markets against LICENSES.md, including the KJV rights exception in the United Kingdom. Verify attribution for bundled data and audio, and use the listing copy in STORE_LISTING.md as a draft.
- Configure an authorized upload key securely outside the project and enroll the app in Play App Signing. Sign the app bundle and upload it to the appropriate test track first. See [Android app signing](https://developer.android.com/studio/publish/app-signing).
- Confirm Play Console account eligibility. Personal accounts created after November 13, 2023 generally must complete a closed test with at least 12 opted-in testers for 14 continuous days before requesting production access. See [Google Play testing requirements](https://support.google.com/googleplay/android-developer/answer/14151465).
- Complete the device matrix in TESTING.md, including TalkBack, large text, rotation, tablet, airplane mode, and audio interruptions. Capture store screenshots from the tested build.

Use the debug APK for upgrades to the current development installation on the Pixel. A Play-signed build with a different signing certificate cannot replace that installation in place. Plan any move between signing certificates with the user's local bookmarks, notes, and collections in mind.
