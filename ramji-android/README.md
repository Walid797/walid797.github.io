# Ramji for Android (native Kotlin)

The native app for Google Play (`net.hoshmand.ramji`). Stage 3 onwards it talks to the same server and accounts as the website (`ramji-online/`).

Kotlin Multiplatform with Compose Multiplatform: logic and screens are shared, so the same code builds the iPhone app later.

| Folder | What it is |
| --- | --- |
| `engine/` | card rules and the table (Android, iOS, JVM) |
| `shared/` | all screens, art and fonts (Android, iOS, desktop for tests) |
| `androidApp/` | the Android app: activity, storage, icon |
| `iosApp/` | Swift entry files; needs a Mac to build (not tried yet) |
| `app/` | the earlier web-in-a-shell trial; replaced, not part of the build |

## Stages

1. **Rules and offline table** (`engine/`, done): a pure Kotlin port of the card rules in `ramji-online/public/engine.js`, and the flow of a game against two computers.
2. Game table screen and play against the computer (done, `1.0.0-beta1`).
3. Native Google sign-in and online tables. Online guest play is done (`1.0.0-beta2`): new table, join by code or invite link, computer chairs, emoji and messages, return after closing. Google sign-in is in `1.0.0-beta3`: the Android account window (Credential Manager), or the phone browser when that is not possible. The account pages come from the website in a WebView.
4. The website's screens in Kotlin, at the same sizes: sign-in, menu, table, score sheet and win page (`1.0.0-beta4`); friends, friend page, report and block, friend guide, table with friends, waiting page, coin arenas and search (`1.0.0-beta5`). `Tables.kt` and `Friends.kt` follow `#bet`, `#arena`, `#lobby`, `#find`, `#friends`, `#prof`, `#rep` and `#fhelp` of the site. The table's own panels are in `1.0.0-beta6` (`Panels.kt`): emoji, messages, player card, watchers and the leader's requests, muting, and all the sounds of the website (`Sounds.kt`; the recordings are in `androidApp/src/main/assets/snd` and `iosApp/snd`). 
5. Voice (`1.0.0-beta7`), see below. The Me page in Kotlin with the website's pages kept on the phone, and the new game sounds (`1.0.0-beta8`). Narrow phones (pages are checked at 360, the menu pages also at 320), live table sounds and the player card without boxes (`1.0.0-beta9`). Next: play without internet with friends, notifications. Voice repaired, menu after 10 minutes away, continue or new game against the computer (`1.0.0-beta10`).
6. Store listing and release.

## The rules live in two places

A rule change must be made in `engine.js` and in `engine/`. Check that both agree:

```
node ramji-android/tools/make-vectors.js      # from the repository root: answers of engine.js
cd ramji-android && ./gradlew :engine:jvmTest      # Kotlin must give the same answers
```

## Build and test

Needs JDK 17+, and the Android SDK (platform 37.1) in `ANDROID_HOME`.

```
./gradlew :engine:jvmTest              # rules, table, saving
./gradlew :shared:desktopTest          # plays whole games on screen; pictures in shared/build/shots
# online play is tested only when a local game server runs:
#   PORT=3100 node ramji-online/server.js, then RAMJI_SERVER=http://localhost:3100
./gradlew :androidApp:testDebugUnitTest  # opens the app in a simulated Android
RAMJI_KEY=/path/key.properties ./gradlew :androidApp:assembleRelease
```

The signing key and its passwords are never committed.

## Online play

`shared/…/Online.kt` talks to the same JSON interface as the website (`/g/create`, `/g/join`, `/g/s`, `/g/act`); the server is the referee. A change to `view()` in `engine.js` or to those routes can break installed apps, so keep them backward compatible.

## Voice

`Voice.kt` follows the voice part of the website's `app.js`, so the app and the website talk at one table: phone to phone (WebRTC, connected from the start of the table; it also carries the "something changed" nudge) and, where a network blocks that, short 8 kHz pieces over `/g/v`. The packets must stay the same bit for bit (`PackerTest`). Each platform supplies a `VoiceGear`:

- Android: `PhoneVoice.kt`, with `io.github.webrtc-sdk:android`. The microphone permission is asked on the first tap of the button. The library starts recording by itself with the first connection; without the permission that fails and it never recovers, with it the microphone would stay open. So recording is started once in silent mode (`setAudioRecordEnabled(false)`) and only the button opens the microphone.
- iOS: not written yet; without a `VoiceGear` the button does not appear. The microphone text for `Info.plist` is needed then.
- Tests: `DeskVoice.kt`, real WebRTC on the computer. `VoiceTest` sits at a table with real pages of the site: set `RAMJI_SERVER` and `RAMJI_PAGES=<path of tools/voice-pages.js>` (needs Playwright).

## Friends, no internet

`Near.kt` is the website's `near.js` in Kotlin, so phones with the app and phones with the website sit at one table, in either role. The host's phone runs the table (`NearRoom.kt`, the same steps as `engine.js`) and sends every guest only what that guest may see. Phones meet by two QR codes (`NearCode.kt`) and talk over WebRTC data channels on one hotspot or Wi-Fi; no server is involved. A change to the messages, the code or `PROTO` must be made on both sides together.

- `RoomParityTest` replays `room.txt` (made from `engine.js` by `tools/make-room.js`; make it again after a change of the rules).
- `NearTest`: three apps with real connections: lost links, a closed host, a guest away for two minutes. `NearWebTest`: the app with real pages of the site in both roles, with real QR pictures (`tools/near-pages.js`; same variables as `VoiceTest`). `NearLookTest`: by touch, with pictures.
- Android: `PhoneNear.kt`. The camera (CameraX) opens only on the scanning page and nothing is kept; ZXing reads the code on the phone. The library's network monitor is off, because it hides the address of the phone's own hotspot. A hotspot has no internet, so Android would send through the SIM: while such a game lasts the app is bound to the Wi-Fi, except on the phone that is the hotspot itself.
- iOS: not written yet; without a `NearGear` the menu says so. `Info.plist` needs the camera and local network texts then.

## The Me page

- `Me.kt` draws the page itself. What a tap opens (level, shop, missions, last games, tutorial, blocked, and for the owner the panel, reports and Drive backup) are pages of the website in one web view.
- The web view loads behind the native page as soon as Me opens, with `/?app=full&n=<account id>`. The site then keeps itself, its pictures and the last answers on the phone (service worker and local storage), so later the pages open without internet with the last saved state and refresh when the internet is back.
- The app calls `ramjiOpen(page, language, muted)`; the page answers true when it is showing. Going back sends `ramji-app://acct`.
- The rows of the list come from `/me.json` on the site (kept on the phone), so a new page needs no app update. `who`: everyone, `user`, `owner` or `drive`; `badge`: `blocked`, `reports` or `drive`.
- Tests: `MeTest`; the web side in `ramji-online/test/app-pages.js`.

## Rules not ported

Not ported: `arrange2`, the stronger computer of the coin arenas, which runs only on the server.
