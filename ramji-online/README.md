# Ramji online

Three-player Ramji at https://ramji.hoshmand.net: tables by link, computer players, offline play, voice.

- `server.js`: Node 22.13+ with no packages. Tables live in SQLite (`~/ramji-data/ramji.db`, or `DATA_DIR`), outside the deployed folder.
- `public/engine.js`: all rules and the round flow. The server and the offline game use this same file.
- `public/app.js`, `app.css`, `index.html`: the phone app. `sw.js` keeps it on the phone for offline play.
- Phones ask the server every 1 to 2 seconds. Do not hold requests open: shared hosting stalls with a handful of waiting connections.
- A player is never sent another player's cards before all three are ready.
- An unfinished game against the computer is kept; "Play the computer" asks: continue or new game. After 10 minutes away the site opens at the menu and an online seat is given up (a waiting table is kept).
- Voice goes directly between phones (WebRTC); if a network blocks that, through the relay `/g/v`.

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

## 2.1: levels, rewards, table

- Points (online games with at least two people): 30 / 10 / 0 by place, +10 per hammer, +5 per four of a kind. Written once, in the same transaction as the table. Levels at 0, 300, 1200, 4000, 12000, 30000. Points against the computer stay on the phone.
- Each level opens a frame, chair, table, card back and title (designs 1-6). Designs 7-10 are for the coin shop. The server checks every choice.
- `vip.json` next to `server.js` (never committed): a JSON list of 8-digit player IDs for which every design is open, for checking.
- Pictures in `public/i/*.webp` are kept by the service worker in their own cache (`ramji-art-1`); change that name when a picture changes.
- Tests: `node test/points.js`, `node test/menu-pages.js fa|en`.

## 2.2: leader and spectators

- `r.lead` is the seat of whoever opened the table; `order()` hands it to the longest-seated person when the leader is gone. The leader's table and card back are shown to everyone.
- Spectators live in `r.sp` with numbers 3-7 and read the same `/g/s`; `view()` never gives them a hand. Only signed-in friends of a seated player may watch, through `/g/watch`, after the leader opens it.
- Text and voice have two groups (players, spectators) until the leader mixes them. Spectator voice goes through the relay only, and needs the leader's permission.
- A free seat changes hands at the start of a round (`enterNext`). Whoever joined for less than half of a game's rounds gets no place points.
- Tests: `node test/leader.js`, `node test/watch-pages.js fa|en`.

## Coins, shop, missions (2.3)

- All amounts are in `public/engine.js`: `COIN` (50/20/10), `CAP` (300 a day, missions included), `PRICE`, `rent` (one tenth for 7 days), `daily`, `WEEK`, `MONTH`, `STREAK`.
- Coins come only from finished online games with at least two people. They are never sold and are separate from points.
- `account.js`: `earn` runs in the same transaction as the end of the game; every change of coins is a row in `ledger`; owned and rented designs are in `own` (`till` 0 = forever); day, week and 30-day counters are in `tally`.
- A purchase carries the balance the phone saw, so a repeated request cannot charge twice.
- The day starts at midnight in Kabul (UTC+4:30), the week on Saturday.
- Tests: `node test/coins.js`, `node test/shop-pages.js fa|en`, `node test/win-coins.js`.

## Backup, safety, history, alerts (2.4)

- `backup.js`: one copy of the database a day (after 04:00 Kabul) and one before each new version, in `~/ramji-data/backup/`, checked after writing. Kept: 7 days, 4 weekly, 3 before updates, none older than 35 days. `/g/health` shows the age in hours as `bk` (-1 = none yet). The copies are on the same server; they do not protect against losing the whole hosting account.
- Restore, also while the game runs: `node restore.js` lists the copies, `node restore.js NAME` puts one back. The state before it is saved first.
- Block: ends the friendship, stops requests, invitations and joining the blocker's table; the blocker no longer hears that player. Reports: only about someone at the same table, a friend or a requester; the last messages are taken from the table itself. The accounts in `vip.json` see open reports under Me and can clear a name and photo or close online play for 7 days.
- History: the last 50 online games per account, for 90 days, without names of accounts (only their numbers), so a deleted account disappears from it.
- Alerts: `push.js` is Web Push without packages (VAPID, aes128gcm). The server key is made once in `~/ramji-data/push-key.json`; if it is lost, everyone must turn alerts on again. Only the official push hosts of the browsers are accepted.
- Quick phrases travel as a number, so each player reads them in their own language.
- Any new table with a player's id must be added to `erase` in `account.js`.
- Tests: `node test/safety.js`, `node test/pages-2.4.js fa|en`, `node test/owner-reports.js`.

## Copy in Google Drive (2.4.1)

- `drive.js` sends the newest daily copy, gzipped, to the folder "Ramji backup" in the Drive of an owner account (`vip.json`), after they connect it under Me. Scope `drive.file` only; same Google sign-in client and the same redirect address. The Google Drive API must be enabled in that Google Cloud project.
- Removed before sending: sessions, sign-in tokens, alert addresses, open tables, voice. Copies older than 30 days are deleted. State and the sealed key: `~/ramji-data/drive.json`.
- Restore: download the file, `gunzip` it into `~/ramji-data/backup/`, then `node restore.js NAME.db`. Players sign in once more and turn alerts on again.
- Test: `node test/drive.js`.

## 2.5 and 2.6: player card, messages at the photo, play without internet

- Tapping a player opens a card (`/g/card`, only for people at the same table): level, points, games, wins, losses, hammers, active table and active chair, friend request, emoji. Opened chairs are listed only if the player turned it on in Me. Coins and account numbers are never sent.
- "Friends, no internet" in the menu: phones on one hotspot or Wi-Fi connect directly (WebRTC data channel). The connection data goes through two QR codes, so no server is involved. The host's phone runs the same `engine.js` as the server and sends each guest only its own view (`R.view`).
- A broken link is repaired with connection data exchanged in advance; if that fails, or a phone was reloaded, a new code brings the player back to the same seat. The host can continue a table for 30 minutes after closing the app. If a phone sleeps, the game clock on the host waits with it.
- Special chairs, frames and tables that a phone does not have come from the owner's phone. These games give no points or coins.
- On phones with several cameras the scanner shows a button for each one (back, wide, zoom, front) and remembers the choice.
- `public/qr.js` holds jsQR 1.4.0 (Apache-2.0) and qrcode-generator 2.0.4 (MIT), minified.
- Tests: `node test/player-card.js fa|en`, `node test/no-internet.js fa|en`, `node test/no-internet-2.js fa|en`, `node test/camera-choice.js fa|en`.

## 2.7: all phones together

- Moves follow one timeline on the server's clock (`mark`, `beat` in `app.js`): every step has a fixed time, so a slow phone catches up instead of falling behind. `tell` keeps the clock difference from the answer with the least delay.
- The phones at a table connect to each other when it opens (WebRTC, one connection per pair). Voice starts at once and every move wakes the other phones; `/g/s` polling stays as the safe way: slow (2.6 s) while all phones are connected, and exact before a timed event (`d`).
- If a network blocks direct connections, voice goes through Cloudflare TURN when `TURN_KEY_ID` and `TURN_KEY_TOKEN` are set (`/g/ice` gives short-lived credentials), otherwise through `/g/v` in 0.3 s pieces.
- A new table, chair or frame is shown only after its picture is ready. All designs are downloaded once in the background.
- Tests: `node test/together.js fa|en`, `node test/voice-delay.js direct|relay`, `node test/table-change.js`.

## 2.8: admin panel

- Owner accounts (`vip.json`) see "Admin panel" in Me: accounts with name, ID, email, online state, last visit and game numbers; active tables; totals. The server checks the owner on every call (`k:'panel'` in `/g/acc`); cards are not sent (table codes are, since 2.9.15).
- Google sign-in now asks for `email`. It is kept in `idents.em`, shown only in the panel, deleted with the account and left out of the copy in Google Drive. Accounts made before 2.8 get it at their next Google sign-in.
- Test: `node test/admin-panel.js fa|en`.

## 2.8.1: smooth on every phone, leaving means leaving

- A phone that gets the news late no longer hops: `beat` plays every move whole, up to twice as fast, until it has caught up with the others (`RT`, `OWN`). Cards are flat (one layer each) instead of 3D. If frames come late while shuffling, heavy decoration is off for a week (`ramji-lite`).
- After leaving a table the menu offers no way back. Someone who opens the table link again while signed in gets the own seat at once (`retake`); the cards stay untouched for a minute.
- Tests: `node test/leave.js fa|en`, `node test/smooth.js`.

## 2.9: coin arenas

- Eight arenas (`ARENA` in `engine.js`: entry 100 to 200,000), each with its own table (`i/talla1..8.webp`, `i/tablea1..8.webp`) and separate queues for 50 and 100 point games. First place gets twice the entry, second gets the entry back, third nothing; equal places share. Someone who leaves loses the entry and is not counted in the ranking.
- A search is an ordinary room in phase `lobby` with `ar` set and a row in `queue`. `/g/arena` finds or opens it in one transaction. After 30 seconds the computer takes empty seats in arenas up to 1,000; from 10,000 up it never does, and after 2 minutes without three players all entries go back. The computer there arranges better (`arrange2`), using only its own cards.
- Coins on a table live in `bets` (one row per player and table), written in the same transaction as the room: `stake`, `refund`, `flow`, `paid` in `account.js`. A sweep every 20 seconds frees searches nobody watches and returns coins of tables that no longer exist.
- Friends tables: 50 or 100 points, with or without a stake. With a stake (10 to 1,000,000) the game starts only after all three accepted; accepting sets the coins aside, leaving before the start returns them. If someone leaves after a game, the table goes back to the waiting page.
- Coins: 1,000 at the start (once per account, also for accounts made before), 100 every 24 hours, 200/100/0 without stake (half in a 50 point game, at most 1,000 a day), 2,000 for inviting a new friend who finishes 3 online games and 500 for the friend (5 a day). Coins are never sold.
- Admin panel: a list of people who won at least 5 times and 2,000 coins from the same person in 7 days. Information only.
- Card moves are one precomputed animation per card (`film` in `app.js`), so a busy phone no longer makes them uneven. A late phone plays the same film at one steady, slightly higher speed.
- Tests: `node test/arena-money.js`, `node test/arena-pages.js fa|en`, `node test/smooth.js`.

## 2.9.1: recorded sounds

- Every part of the game has its own sound, cut from real recordings: dealing, turning, placing, picking, shuffling, valid hand, ready, the five hand wins (rising bell), minus, hammer with crowd, four of a kind, clock, coins, shop, messages, requests, chair, door. Card sounds have several takes with a small change of pitch and level, so repeats do not sound the same.
- `i/snd-a1.flac` holds the short sounds (exact positions), `i/snd-b1.mp3` the long ones; positions are in `IX` in `sfx.js`. Together about 830 KB, downloaded once and kept with the pictures. If a sound changes, give the file a new number, because it is cached for a year. Until the files arrive, or if a browser cannot decode them, the older generated sounds play.
- Inside a card film sounds are handed to the audio clock up to 0.45 s early, so their rhythm stays even on a busy phone. More than 0.12 s late means not played.
- Tests: `node test/sounds.js`, `node test/real-sounds.js`.

All recordings are CC0 (public domain), from freesound.org through the FSD50K collection. Number and author:

14FPanska_Nemec_Petr (420220), Adam_N (144946, 349277), Anthousai (406278), atonia (144843), BerlinGameScene (267248), BMacZero (96130), cabled_mess (348917), cmorris035 (319154), deathpie (19245), fauxpress (42137), FoolBoyMedia (397435), FractalStudios (363089), hmilleo (412550), jentlemen (432329), Kodack (256508), lafashion (361743), ldezem (386106, 386113), Loremonger (395824), organicmanpl (149270), shnur_ (400112), Skullfire2099 (403001), SomeoneCool14 (423767), SoundsForHim (412857), SpliceSound (188204), stamperadam (96088), Timmeh515 (413272), Tomoyo Ichijouji (211246), VKProduktion (217501, 217502, 217503), win88emily (262812), Zott820 (209578).

## 2.9.2: Android app

- `public/.well-known/assetlinks.json` ties the site to the Android app in `ramji-android/`.
- The title of the shop page no longer runs under the coins.

## 2.9.3: second kind of four of a kind

- Before, only all four 4s in one deal counted. Now all four cards of two other ranks (four aces and four 5s, for example) count too: the round ends and the player scores 15. One rank alone, other than 4, is nothing.
- `fours` in `engine.js` finds the cards and `fourOf` finds the player. If two players have one in the same deal (about 3 in 10,000 deals), four 4s come first, then the player who was dealt to first.
- About 2.8% of deals have four 4s and 0.8% have the new kind.
- Tests: `node test/four.js`, `node test/four-page.js fa|en 0|1|2`.

## 2.9.4: games against the computer in the admin panel

- A game against the computer still runs fully on the phone. After each round the phone keeps a short result (`ramji-pcq`: date, rounds, goal, scores) and sends it to `/g/pc` when it is online. One game is one row (`pcg`), updated round by round.
- A signed-in player's games are linked to the account. Guests are stored without a name, phone number or device identifier. Rows are deleted after 180 days, with the account, or beyond 50,000.
- The admin panel has two tabs: "Online" and "Computer games" (totals and the latest games); each account card shows its games against the computer.
- The results are reported by the phone, so they are statistics only: they give no points or coins.
- Test: `node test/computer-report.js fa|en`.
- "How do I add a friend?" on the Friends page opens a picture guide in four steps (link, 8-digit ID, at the table, accepting). It also opens by itself on the first visit to Friends, once for each account on a phone (`ramji-fhelp`), for new and existing players. Test: `node test/friend-guide.js fa|en`.

## 2.9.5: the Android beta on the site

The native app (`ramji-android/`) is offered as `/beta/<name>.apk`. The file is put in `public/beta/` before a deploy and is not committed. The service worker leaves `/beta/` to the server.

## Native app: account pages and sign-in

- `/?app=me&lang=fa|en` shows only the account pages (level, coins, missions, face, shop, history, tutorial, blocked, and for the owner the panel, reports and Drive backup) inside the Android and iPhone apps. A change here appears in the apps without an app update. The page talks to the app with `ramji-app://signin|signout|play|drive`; the app calls `window.ramjiBack()` for the phone's back button.
- `POST /g/app/google` `{}` gives the web client id and a one-time nonce; with `{idToken}` it checks the Google signature, audience, issuer, time and nonce, and answers with a session `{t}`.
- Fallback through the phone browser: `/g/auth/google?app=<PKCE challenge>` returns a one-time code to `net.hoshmand.ramji://auth`, and `POST /g/app/token` `{code, verifier}` changes it to a session.
- Keep these routes backward compatible: installed apps depend on them.

## 2.9.10: new recordings and pages for the native Me page

- The 26 sounds of the list, and the sound for losing a hand, are recordings supplied by the owner of the game (they replace the CC0 ones of the same name). The shuffle (`riffle`) is made from the supplied shuffle: its uneven parts are levelled, the low thump at the end is removed, and a real CC0 riffle is mixed under it. The sounds that were not in the list (placing, picking, spreading, sorting and so on) are still the CC0 recordings named above.
- Files: `i/snd-a2.flac`, `i/snd-b2.mp3`. The supplied sounds are already at their final loudness; `LV` holds only the correction for the older ones.
- A player who loses a hand hears `lose`; the winner and watchers hear `win`.
- `/?app=full&n=<account id>`: the app draws Me itself and opens the other pages from here with `ramjiOpen`. Only in this mode the service worker also runs inside the app, and the last answers of `hist`, `reps` and `panel` are kept on the phone for that account. Without `n` everything is as before for the installed betas.
- `me.json` is the list on the native Me page.
- Test: `node test/app-pages.js fa|en`.

## 2.9.11: live table sounds, player card without boxes

- All 77 sounds are recordings of people doing the thing itself: a deck shuffled and dealt by hand, cards slapped on a wooden table, knuckles on the table for "ready", chips and coins, a small group that is surprised, disappointed or claps. They replace the packs a2/b2 (the supplied sounds and the mixed shuffle).
- Files: `i/snd-a3.flac`, `i/snd-b3.mp3`, positions in `IX`. Several takes for each card action, chosen at random; `riffle` is no longer fixed to the pass, and `win` is not pitched any more.
- Close recordings get a small room so that they sound like the same table.
- Sources, all CC0 (checked on each freesound.org page), author and number: noah0189 (264499), deleted_user_2104797 (325254), kyles (454222), IENBA (488472), HoseNoseSounds (510735), paulmerlo (539274), moogleoftheages (561359), prueslove (586974), dannydandanshababaloo (593180), Dentrabert (673315), JesterWhoo (706982), Za-Games (540369), AnikadeBeer_231312 (707910), Cultureshock007 (719539), Vrymaa (734631), qubodup (743671), Magnesus (749323), Nox_Sound (790019), hz37 (792298), Leonardmedia.nl (808200), bangcorrupt (832998), AardsReal (842173), Robo9418 (863035).
- The player card shows table and chairs without the dark boxes; on narrow phones its header leaves more room for the name.

## 2.9.12: the earlier sound for a lost hand

- `lose` is again the recording supplied by the owner of the game, unchanged. The short sounds are now in `i/snd-a4.flac`; the long ones stay in `i/snd-b3.mp3`.

## 2.9.15: the owner watches an active table from the admin panel

- Each started table in the admin panel gets a "View table" button that opens a quiet, read-only view of that game (`GET /g/peek`, owner only). The owner sees the table, the open cards, the scores and the messages at the table, never a player's hidden hand. `R.view(..., {ghost:1})` renders the game from a seat that is not in it: no hand, no arrangement, no targeted signals, and the request writes nothing, so the room is not changed and no spectator is added.
- The owner is invisible: players and watchers never see the owner, and there is no voice at all — the peek source turns the voice loop off (`PEEK`). The privacy page says the owner may watch an active table for fair play, without voice. Leaving goes back to the panel.
- Tests: `node test/admin-peek.js`, `node test/admin-peek-ui.js fa|en`.

## 2.9.16: the quiet view inside the app

- "Back to panel" and the phone's back button return to the panel in the native app too (its page opens at `p=acct`).
- The app kept reports under a wrong name (`reps`, the server knows `reports`), so the owner saw a false "No internet connection" note.
- The privacy page says plainly that players are not told when the owner is watching.
- `test/admin-peek.js` proves that the owner's view is the same whatever the hidden hands are.
