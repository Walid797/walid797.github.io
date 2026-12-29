# Ramji for Android (native Kotlin)

The native app for Google Play (`net.hoshmand.ramji`). It talks to the same server and accounts as the website (`ramji-online/`).

## Stages

1. **Rules and offline table** (`engine/`, done): a pure Kotlin port of the card rules in `ramji-online/public/engine.js`, and the flow of a game against two computers.
2. Game table screen and play against the computer (first installable build).
3. Native Google sign-in and online tables.
4. Friends, profile, levels, designs, coins and arenas, missions.
5. Voice, play without internet with friends, notifications.
6. Store listing and release.

## The rules live in two places

A rule change must be made in `engine.js` and in `engine/`. Check that both agree:

```
node ramji-android/tools/make-vectors.js      # from the repository root: answers of engine.js
cd ramji-android && gradle :engine:test       # Kotlin must give the same answers
```

Not ported: `arrange2`, the stronger computer of the coin arenas, which runs only on the server.
