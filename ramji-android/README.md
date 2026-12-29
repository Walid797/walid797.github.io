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
3. Native Google sign-in and online tables.
4. Friends, profile, levels, designs, coins and arenas, missions.
5. Voice, play without internet with friends, notifications.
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
./gradlew :androidApp:testDebugUnitTest  # opens the app in a simulated Android
RAMJI_KEY=/path/key.properties ./gradlew :androidApp:assembleRelease
```

The signing key and its passwords are never committed.

## Rules not ported

Not ported: `arrange2`, the stronger computer of the coin arenas, which runs only on the server.
