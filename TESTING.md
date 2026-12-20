# Testing

Run `python tools/verify_content.py` for canon counts, full-text search, graph integrity, Daniel-to-Revelation records, and the import report.

Run `.\gradlew.bat :app:testDebugUnitTest` for reference parsing and chronology logic.

Run `.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest`, install both APKs on an authorized device, then run:

```powershell
adb shell am instrument -w -r com.scriptureatlas.app.test/com.scriptureatlas.app.AtlasSmoke
```

The runner checks the installed canon, chapter boundaries, reference resolution, full-text queries, verse links, direct and alternate book paths, and a personal schema migration and collection round trip against a uniquely named temporary file in the app cache. Check the output for PASS and final instrumentation code -1.

Use the phone UI to confirm loading, navigation, notes, reader settings, and accessibility. Consult DEVELOPMENT_STATUS.md for the checks actually performed.

## Upgrade verification

Run python tools/verify_upgrade.py to check edition counts, scoped full-text search, map geometry coverage, journey stop availability, and every atlas Scripture link. The upgraded Android instrumentation test also checks ASV and YLT text, search in all five editions, and the installed atlas asset on the Pixel.

## Release Candidate Device Checks

| Area | Verify |
|---|---|
| Navigation and verse numbering | Open a linked passage, choose a different edition from Compare Translations, recreate the Activity, and use Back to return to the prior edition and passage. Use the WEB Romans doxology to exercise alternate numbering. |
| Timeline and Atlas | Use search, list selection, era presets, chart markers, and manual date entry. On the atlas, open a numbered group, choose a place, and open its linked passage. Check Back, pinch, zoom buttons, and reset. |
| Reading and personal data | Upgrade in place with a matching certificate. Verify a pre-existing bookmark, note, highlight, saved place, collection, and reading position. Create and delete new items and exercise Share and Export. |
| Accessibility and layout | Check system text scaling, TalkBack traversal and action labels, dark appearance, tablet widths, and portrait and landscape. Use the lists to reach records shown in the map and chart. |
| Offline and audio | In airplane mode, launch, search and compare, open the atlas and read with an installed offline voice. On a network, start each recorded narrator and verify playback stops or pauses when the app leaves the foreground. |

The development instrumentation runner links to the debug build's classes. Use a debug installation for the runner above and UI checks against the optimized build. For Play validation, test the actual Play-signed build from the test track.
