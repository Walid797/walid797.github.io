# Ramji online

Three-player Ramji at https://ramji.hoshmand.net: tables by link, computer players, offline play, voice.

- `server.js`: Node 22.13+ with no packages. Tables live in SQLite (`~/ramji-data/ramji.db`, or `DATA_DIR`), outside the deployed folder.
- `public/engine.js`: all rules and the round flow. The server and the offline game use this same file.
- `public/app.js`, `app.css`, `index.html`: the phone app. `sw.js` keeps it on the phone for offline play.
- Phones ask the server every 1 to 2 seconds. Do not hold requests open: shared hosting stalls with a handful of waiting connections.
- A player is never sent another player's cards before all three are ready.
- Voice goes directly between phones (WebRTC, STUN only, no relay).

Run: `node server.js` (port 3000, or `PORT`).
Tests: `node test/rules.js`, then with the server on port 3100 `node test/server.js`, and with Playwright `node test/three-phones.js`, `node test/cases.js four|hammer|minus|late|offline`, `node test/voice.js`, `node test/gate.js`.
