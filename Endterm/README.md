# GameTracker

An Android game tracker. Users keep their own collection: play status, hours played, rating and a review. Games are picked from a catalog that an administrator keeps up to date. Users can read reviews written by others and vote on them; useful reviews rise to the top.

The project has two parts:
- `android/` — the app, written in Kotlin with Jetpack Compose;
- `backend/` — our own REST API on Node.js (see `backend/README.md`).

## Features

**Catalog**
- Search games by title in the local database.
- The "Refresh" button loads new games from the network.
- Game card: cover, genre, platform, number of players, average hours to complete, average rating.

**Reviews**
- A list of reviews written by other users, sorted by votes.
- "+" and "−" votes. One vote per user per review; a vote can be changed or removed by tapping it again. You cannot vote on your own review.

**Tracker** (signed-in users only)
- Add a game from the catalog with status "Planned".
- Statuses: Planned, Playing, Completed, Dropped.
- Hours, rating from 1 to 10, review text.
- Tapping a game opens its card with reviews.

**Profile** (signed-in users only)
- Username, email, role and statistics: games in tracker, completed, total hours.
- Sign out.
- Administrators run the catalog import from FreeToGame. The "Check catalog updates" button is available to all signed-in users.

## Guest and authenticated users

| Feature | Guest | User | Administrator |
|---|:-----:|:----:|:-------------:|
| Search the catalog, open a game card, read reviews |  yes  | yes  |      yes      |
| Vote on reviews |   —   | yes  |      yes      |
| Add a game to the tracker, write a review |   —   | yes  |      yes      |
| Tracker and profile |   —   | yes  |      yes      |
| Import the catalog from FreeToGame |   —   |  —   |      yes      |

A guest who taps an action that needs an account is taken to the sign-in screen. Registration is required to get access to personal data.

## Screenshots

<table>
  <tr>
    <td align="center"><b>Sign in</b><br><img src="screenshots/login.png" width="240"></td>
    <td align="center"><b>Register</b><br><img src="screenshots/register.png" width="240"></td>
    <td align="center"><b>Catalog</b><br><img src="screenshots/catalog.png" width="240"></td>
  </tr>
  <tr>
    <td align="center"><b>Game card with reviews</b><br><img src="screenshots/game_detail.png" width="240"></td>
    <td align="center"><b>Tracker</b><br><img src="screenshots/tracker.png" width="240"></td>
    <td align="center"><b>Review dialog</b><br><img src="screenshots/review_dialog.png" width="240"></td>
  </tr>
  <tr>
    <td align="center"><b>Profile</b><br><img src="screenshots/profile.png" width="240"></td>
    <td align="center"><b>Guest mode</b><br><img src="screenshots/guest.png" width="240"></td>
    <td></td>
  </tr>
</table>

## Offline mode, network, notifications, background work

**Offline.** The catalog, game cards and the tracker are stored in a Room database. Without a connection, screens show the saved data, and a message "Could not refresh" tells the user the data may be outdated. Reviews are cached too: after a card has been opened, its reviews are available offline.

**Network.** All requests go through Retrofit and coroutines. Network errors and server responses are shown to the user; a failed request can be retried with the "Refresh" button. If the server rejects the token (response 401), the app signs the user out.

**Sync.** The catalog and tracker screens refresh their data when they open. The UI subscribes to the database through Flow, so changes appear immediately.

**Background task.** `WorkManager` refreshes the catalog every 12 hours. The task runs only when a network is available and retries up to three times on failure. It can also be started manually with the button in the profile.

**Notifications.** When the background refresh adds new games, the user gets a notification. It is sent on the "Catalog updates" channel. On Android 13 and newer, the app asks for notification permission when the user signs in.

**Session.** The token is stored in DataStore, so the user stays signed in after the app restarts.

## Technologies and architecture

**Android:** Kotlin 2.2, Jetpack Compose, Material 3, Lifecycle ViewModel and StateFlow, Retrofit 3 with coroutines, Room 2.8 (with a version 1→2 migration), DataStore, WorkManager, Coil 3 for cover images.

**Backend:** Node.js 22.5+, Express 4, the built-in `node:sqlite` module, bcryptjs for passwords, JWT for sessions.

**Architecture.** MVVM with repositories:
- `data/remote` — Retrofit interface and DTOs for server responses;
- `data/local` — Room entities, DAOs, migrations;
- `data/repository` — repositories that combine the network and the database;
- `domain` — domain models used by the screens;
- ViewModels with `StateFlow`, screens built with Compose.

Each session gets its own ViewModels, so one user's data does not appear for another user after sign-out.

## Installation and setup

### Backend

1. Install Node.js 22.5 or newer.
2. Go to the `backend` folder and run:
   ```bash
   npm install
   npm start
   ```
   The server listens on port 3000.
3. Register a user in the app, then make them an administrator:
   ```bash
   npm run make-admin -- <username>
   ```
4. Details and environment variables are in `backend/README.md`.

No secrets are stored in the repository: the token secret is generated on the server on first start and kept in `backend/data/`, which is excluded from Git.

### App

1. Open the `android` folder in Android Studio, a version that supports Android Gradle Plugin 8.13.
2. Wait for Gradle sync and run the app on an emulator.
3. The server address for the emulator is `http://10.0.2.2:3000/` (set in `app/build.gradle.kts`, field `API_BASE_URL`). For a physical phone, use your computer's IP on the local network and start the server on `0.0.0.0`. The project already has a `network_security_config` that allows plain HTTP only for the emulator address and `localhost`.
4. First run: register in the app. Registration does not sign you in automatically; sign in after registering.

### Catalog

An administrator opens the profile and taps "Import catalog from FreeToGame". The import needs access to `freetogame.com` from the computer running the server.
