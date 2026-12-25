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

## Accounts (Google and Facebook)

`account.js` handles sign-in, photos, friends and invitations. A sign-in button appears only when both of its keys are set as environment variables on the server. Never put the keys in this repository.

| Service | Variables | Redirect address to register |
| --- | --- | --- |
| Google | `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | `https://ramji.hoshmand.net/g/auth/google/cb` |
| Facebook | `FACEBOOK_APP_ID`, `FACEBOOK_APP_SECRET` | `https://ramji.hoshmand.net/g/auth/facebook/cb` |

Facebook data deletion callback: `https://ramji.hoshmand.net/g/auth/facebook/delete`. Privacy page: `/privacy`. Optional: `BASE_URL`, `FACEBOOK_VERSION`. `OAUTH_TEST` is for local tests only (`node test/accounts.js`).

Facebook stays hidden until `FACEBOOK_PUBLIC=1` is set; `/?fb=1` shows its button on one phone (for the owner and for app review). Every account has an 8-digit ID that signed-in players can search.
