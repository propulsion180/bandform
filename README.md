# bandform
A  place for musicians looking to create, join, or fill a band

## Components

The repo holds three components. The **server-side deployment is just the backend + web** (Postgres
← backend on `:8080` ← reverse proxy, same origin → static web); the Android app and the web app are
both clients of the backend's GraphQL API. Production specifics (Docker Postgres, reverse-proxy
config, full env table) are in [`DEPLOYMENT.md`](DEPLOYMENT.md).



### `bandform-backend` — API server (`:8080`)
Spring Boot 4.0.3, Java 21, GraphQL over HTTP + WebSocket.

- **Dependencies:** JDK 21; Maven via the bundled `./mvnw`; **PostgreSQL** in production (dev uses an
  embedded H2 database, no external service).
- **Environment:** `SERVER_JWT_SECRET` (≥ 32 bytes) always; production also needs
  `SPRING_PROFILES_ACTIVE=prod`, `DB_HOST` / `DB_PORT` / `DB_NAME` / `DB_USER` / `DB_PASSWORD`, and
  `FRONTEND_ORIGIN`.
- **Run (dev — H2, seeds demo accounts):**
  ```bash
  cd bandform-backend
  SERVER_JWT_SECRET='<32+ byte secret>' JAVA_HOME=/path/to/jdk-21 ./mvnw spring-boot:run
  ```
- **Build & run (prod — Postgres):**
  ```bash
  JAVA_HOME=/path/to/jdk-21 ./mvnw clean package        # -> target/*.jar
  SPRING_PROFILES_ACTIVE=prod SERVER_JWT_SECRET='<32+ bytes>' \
  DB_HOST=localhost DB_PORT=5432 DB_NAME=bandform DB_USER=bandform DB_PASSWORD=<pw> \
  FRONTEND_ORIGIN=https://bandform.example java -jar target/*.jar
  ```
- **Test:** `JAVA_HOME=/path/to/jdk-21 ./mvnw test` — runs the JUnit unit tests
  (password policy, JWT, ranking, user-service rules) and the full-context GraphQL
  integration tests (`*IT`: login/lockout, authorization gates, error mapping) against
  an in-memory H2 database. No env vars needed (a test-only secret is baked in).


### `bandform-web` — web frontend (`:3000` in dev, static in prod)
React 19 + TypeScript, bundled by esbuild, GraphQL types generated with graphql-codegen.

- **Dependencies:** Node (20+ recommended) and pnpm 10.9.0 (`corepack enable`). At **build time**
  graphql-codegen reads the backend schema at
  `../bandform-backend/src/main/resources/graphql/schema.graphqls`, so the backend source must be
  present when building the web app. At runtime it calls the backend's `/graphql` and `/graphql-ws`.
- **Run (dev — talks to the backend on `localhost:8080`):**
  ```bash
  cd bandform-web
  pnpm install
  pnpm dev
  ```
- **Build (prod — same-origin reverse proxy):**
  ```bash
  BF_API_ORIGIN= pnpm build     # empty -> relative API URLs; static output under dist/
  ```
  Serve the built assets and `index.html` behind the reverse proxy (SPA fallback + `/graphql*`
  proxied to `:8080`). To host the backend on a different domain instead, build with
  `BF_API_ORIGIN=https://api.example.com`.
- **Test:**
  ```bash
  pnpm test          # Vitest unit + component tests (validation, layout, ProtectedRoute, Login, Signup)
  pnpm e2e           # Playwright end-to-end (needs the backend running on :8080 with the dev seeder)
  ```
  The e2e suite auto-starts the dev server and signs in with the seeded dev accounts
  (`Nora Normal` / `Alex Admin`, password `Password123`).

### `bandform-android` — mobile client (not deployed to the server)
A native Android GraphQL client of the backend: Kotlin + Jetpack Compose (Material 3), Apollo
Kotlin, `minSdk 24`. A bottom-nav app (Home · Discover · Requests · Profile, plus an Admin tab for
ADMIN/OWNER) reaching feature parity with the web app — auth, band discovery/recommendations, band
detail + join requests, band chat and notifications (over WebSocket subscriptions), profile editing,
admin user management, and the monitoring dashboard.

- **Session model:** the backend authenticates with an HttpOnly `session` cookie (no Bearer token),
  so the app persists that cookie via an OkHttp cookie jar (`SessionCookieJar`) and replays it on
  every request. `SameSite`/CORS are browser-only and don't affect the native client — **no backend
  changes are needed.**
- **Dependencies:** JDK 21 and the Android SDK (platform `android-36`, build-tools `36.0.0`,
  `platform-tools` for `adb`). Point Gradle at the SDK with `bandform-android/local.properties`
  (`sdk.dir=/path/to/android-sdk`) or `ANDROID_HOME`.
- **Build:**
  ```bash
  cd bandform-android
  JAVA_HOME=/path/to/jdk-21 ANDROID_HOME=/path/to/android-sdk ./gradlew assembleDebug
  # -> app/build/outputs/apk/debug/app-debug.apk
  ```
- **Run on a physical phone (no emulator needed):** enable Developer options → USB debugging on the
  phone, connect it (`adb devices`), then `./gradlew installDebug` (or sideload `app-debug.apk`).
  For a cable-free setup use Wi-Fi: `adb pair <phone-ip:port>` then `adb connect <phone-ip:port>`.
- **Pointing at the backend:** the phone and the PC must be on the **same LAN**, with the backend
  running on `:8080` (default binds all interfaces) and inbound `8080` allowed through the firewall.
  The default backend origin is baked in as `BF_API_ORIGIN` in `app/build.gradle.kts`, but is
  **overridable at runtime** from the ⚙ server-URL field on the login screen — set it to
  `http://<your-pc-lan-ip>:8080`. Sign in with the seeded dev accounts (`Nora Normal` / `Alex
  Admin`, password `Password123`). Not required for the web deployment.
