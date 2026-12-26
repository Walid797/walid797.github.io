# Ramji for Android

The website https://ramji.hoshmand.net as an app (Trusted Web Activity). The game itself lives in `ramji-online/`; a new version of the site reaches the app without a new upload. Package `net.hoshmand.ramji`, target Android 16 (API 36), from Android 7 (API 24).

- Build: Gradle 9.9.4, JDK 21, Android SDK 36: `RAMJI_KEY=/path/key.properties gradle :app:lintRelease :app:bundleRelease`. The result is `app/build/outputs/bundle/release/app-release.aab`. Raise `versionCode` for every upload.
- `key.properties` (`file`, `alias`, `password`) and the upload key are never in this repository. Google keeps the real signing key (Play App Signing); a lost upload key can be reset in Play Console.
- The address bar disappears only when `ramji-online/public/.well-known/assetlinks.json` contains the SHA-256 of the "App signing key certificate" from Play Console, next to the one of the upload key.
- Links to a table (`/t/`) or a friend (`/f/`) open in the app. Sign-in pages stay in the browser that started them. Notifications of the site appear under the name of the app.
- The app asks for one permission, notifications. Microphone and camera are asked by the browser for the site.
- `store/`: icon, large picture and texts of the store page. There is no advertising and nothing for sale; coins are play coins and are staked between players, which the content rating form must say.
