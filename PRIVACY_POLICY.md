# Scripture Atlas Privacy Policy

This policy describes the Scripture Atlas Android app, version 1.0.0.

## Information Stored on Your Device

Scripture Atlas stores your bookmarks, color-coded highlights, verse notes, Study Notebook entries, recent reading history, saved map places, research collections, reading plan progress, and preferences strictly in private on-device app storage. No user account is required. Scripture Atlas includes no advertising, tracking, or analytics SDKs. Android automatic cloud backup is disabled. Local records remain on your device until you delete them, clear the app’s storage, or uninstall the app. Use Library → Backup & Restore to export a portable JSON copy whenever you wish.

## Audio, Maps, and Optional On-Device AI

- **Recorded Audio & Natural Female Narration**: When you stream recorded BSB human narration, Scripture Atlas requests the chapter manifest from Bible Hub and the MP3 audio from Open Bible, which receive standard connection metadata such as your IP address under their respective policies. The Natural Female Voice option uses on-device ML Kit GenAI Text-to-Speech (when supported) or your device’s installed Android Text-to-Speech voices.
- **Biblical Atlas Maps**: When you select **Satellite** or **Streets** view, Scripture Atlas downloads map tiles from Esri ArcGIS (`server.arcgisonline.com` / `services.arcgisonline.com`) or CARTO / OpenStreetMap (`basemaps.cartocdn.com`) and caches them locally in app cache storage. Switching to **Offline** view keeps mapping completely offline using the bundled Natural Earth basemap. Scripture Atlas never requests your GPS or device location.
- **On-Device Study Guide**: On supported Android devices, the optional Study Guide runs locally via Android AICore (Gemini Nano via Google ML Kit GenAI Prompt API). No cloud AI API key is bundled, and your questions are never sent to an external AI server. On devices without AICore, the Local Study Engine synthesizes answers 100% offline from your local Bible database.

## Sharing and External Links

When you use Share, Share Card, Export Study, or JSON Backup export, Android passes only the selected content to the destination app you choose. Optional museum, map, and reference links open in your external browser or maps app.

## Privacy Contact

Before publishing to Google Play, supply a developer-controlled privacy contact or support page and host this policy at a public URL. The in-app privacy summary is available in Settings → About Scripture Atlas.
