# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Repository layout

Monorepo with three independent projects (no root build). The backend is the single source of truth: both clients talk to its GraphQL API.

- `bandform-backend/`: Spring Boot 4 / Java 21 GraphQL server on `:8080` (HTTP `/graphql`, WebSocket `/graphql-ws`).
- `bandform-web/`: React 19 + TypeScript SPA, bundled by esbuild (not Vite), Apollo Client, pnpm.
- `bandform-android/`: Kotlin/Compose client using Apollo Kotlin. It is early-stage and not part of the server deployment.

Production deployment (Postgres, reverse proxy, env vars) is described in `DEPLOYMENT.md`.

## Commands

Backend (run from `bandform-backend/`, needs JDK 21):
```bash
SERVER_JWT_SECRET='<32+ byte secret>' ./mvnw spring-boot:run   # dev: in-memory H2, seeds demo data
./mvnw test                                                     # unit tests + full-context *IT tests (H2, no env vars needed)
./mvnw test -Dtest=AuthResolverIT                               # single class
./mvnw test -Dtest='AuthResolverIT#someMethod'                  # single method
./mvnw clean package                                            # -> target/*.jar
```
Surefire is configured to include `*IT.java` in `mvn test`, so the integration tests have no separate failsafe phase. `src/test/resources/application.properties` completely replaces the main properties file on the test classpath. Any new required property must be added there too.

Web (run from `bandform-web/`):
```bash
pnpm install
pnpm dev            # graphql-codegen, then esbuild dev server on :3000 (expects backend on :8080)
pnpm build          # graphql-codegen + minified bundle into dist/; use `BF_API_ORIGIN= pnpm build` for same-origin prod
pnpm typecheck      # tsc --noEmit (older *.test.tsx files fail it: vitest globals aren't typed; new tests import describe/it/expect from "vitest")
pnpm test           # Vitest (jsdom), frontend/**/*.test.{ts,tsx}
pnpm vitest run frontend/windows/layout.test.ts   # single test file
pnpm e2e            # Playwright; backend must already be running on :8080 with the dev seeder
```
The e2e tests run serially with one worker because they share the seeded accounts and their lockout counters. All seeded dev accounts (e.g. `Alex Admin`, `Nora Normal`, `Sam Seeker`) use the password `Password123`; `DevDataSeeder` also creates a pool of musicians with regions and matching statuses for testing auto-matching.

Android (run from `bandform-android/`): `./gradlew assembleDebug`.

`bandform-backend/hurl-tests/` is stale. Those tests target an old REST API (`/data/users`) that no longer exists.

## Architecture

### GraphQL schema is shared across projects
- The canonical schema is `bandform-backend/src/main/resources/graphql/schema.graphqls`. Backend resolvers are Spring for GraphQL annotated controllers in `resolvers/` (`@QueryMapping`, `@MutationMapping`, `@SchemaMapping`).
- The web app's `codegen.ts` reads that backend file directly, so the backend source must be present to build the web app. Operations are written as `graphql(\`...\`)` calls in `frontend/graphql/*.ts`. Codegen produces typed documents in `frontend/gql/`, which is generated but committed. Codegen runs automatically on `pnpm dev` and `pnpm build`.
- Android keeps its own copy at `app/src/main/graphql/schema.graphqls`, and that copy has drifted from the backend schema.

### Auth model (backend)
- Login (`AuthResolver`) issues a JWT inside an HttpOnly `session` cookie. Clients never handle the token directly. The web client sends it with `credentials: "include"`.
- `JwtAuthFilter` validates the cookie on every request. It also checks that the token's `jti` matches `User.jtiToken` and that `tokenExpiry` hasn't passed. That server-side check is what makes logout and password changes revoke existing tokens.
- Roles become `ROLE_<UserType>` authorities, checked with `@PreAuthorize`. `/graphql` and `/graphql-ws` are `permitAll` at the HTTP layer, so every resolver must carry its own `@PreAuthorize`.
- Per-resource checks (self, band owner/manager, band member, global admin) live in `BandAuthorizationService` and are called from resolvers. Lower-level services are intentionally unguarded because internal flows reuse them (e.g. `JoinRequestService.accept()`).
- Repeated failed logins lock the account. Only an admin can unlock it (`unlockUser`). Login errors are deliberately the same for unknown user, wrong password, and locked account.

### Matching
- `RankingService.rankCandidates` scores users by location (country, then region, then city, compared ignoring case and spaces), genre and instrument, best first. `SearchArea` (CITY, REGION, COUNTRY, ANYWHERE) sets the location filter.
- Automatic band creation works by invitation (`AutoMatchService`, exposed by `AutoMatchResolver`):
  - `previewAutoBand` proposes a lineup and creates nothing. `LineupPlanner`, which is pure logic with no database access, widens through the search areas up to `maxSearchArea`, skipping REGION when the band has none. It fills each slot (repeats allowed) with the best free musician and lists runners-up.
  - `createAutoBand` takes the reviewed lineup, creates the band and an open position per slot, and sends auto-matched invitations (`JoinRequest.autoMatched`, `expiresAt`).
  - Only `NOBANDRAND`/`BANDRAND` users are candidates. A musician holds at most one pending auto-matched invitation, and a band never re-invites someone it already invited. `versatilityWeight` boosts players who cover several of the band's instruments.
  - Declining (`JoinRequestService.reject`) or expiry (`AutoMatchExpiryJob`, every `app.automatch.expiry-check`) publishes `AutoInviteEnded`. `AutoMatchService.onInviteEnded` then invites the next musician, using the search settings stored on `Band`, or tells the owner nobody is left. It runs after the triggering change commits, in its own transaction.
  - Invitations last `app.automatch.invite-ttl` (default `PT48H`). For demos, run with `-Dspring-boot.run.arguments="--app.automatch.invite-ttl=PT2M --app.automatch.expiry-check=PT15S"`. Tests set `app.scheduling.enabled=false` and call `expireOverdueAutoInvites()` directly. `Clock` is a bean.
  - `autoMatchSupply` returns available-musician counts per instrument and distance. It never names anyone, and like `previewAutoBand` it never creates genre or instrument rows.
- A band with no genres accepts any genre. `GenreService.withoutWildcards` strips "any" / "any genre" before saving.
- Users have optional `region`, `addressLine` and `postcode`; bands have `region`. Street and postcode are private.

### Membership status
- `UserStatus` combines "in a band?" with "open to random matching?". `MembershipStatus` holds the transitions, and `MatchingPool` applies them. Joining takes a user out of auto matching but keeps a "let me choose" preference. Leaving their last band (removal or band deletion) makes them matchable again.
- Change status with `UserRepository.updateStatus`, never `save(user)`: `User` cascades `bandMemberships`, so saving a stale user can re-create a membership that was just deleted.
- `BandService.updateBand(...)` is the positional helper internal flows use to replace member/position/request lists. Owner edits go through `updateBandDetails`, where an empty genre list means "any genre".

### Notifications and subscriptions
- `NotificationService.send` stores a notification and pushes it to the recipient (after commit, when a transaction is active). The web client's `NotificationListener` refetches `me` and band data whenever one arrives. Notify users when someone else changes their memberships (auto-match, removal) so their UI updates; for the user's own actions the page calls `refreshUser()`.
- Cookies are unreliable on WebSocket handshakes, so subscriptions authenticate with a ticket instead. The client calls the `issueWsTicket` mutation over HTTP, then passes the ticket as a subscription argument (`messageAdded(bandId, ticket)`, `notifications(ticket)`). `WsTicketService` stores tickets in memory; each is single-use with a 30-second lifetime.
- `MessagePublisher` and `NotificationPublisher` are in-process Reactor sinks, so the backend assumes a single instance.

### Errors
- `GraphQlExceptionResolver` converts `IllegalArgumentException` and Bean Validation `ConstraintViolationException` into `BAD_REQUEST` errors that keep the real message, including when the exception is wrapped. All other exceptions come back as generic internal errors. To show a user-facing validation message, throw `IllegalArgumentException`.
- On the web, `friendlyError()` (`frontend/graphql/errors.ts`) turns a failed operation into display text: it keeps `BAD_REQUEST` messages and replaces everything else with friendly copy. Forms show it inline as `.error-text` above the submit button. Each window, and each mobile page, is wrapped in `ErrorBoundary`.

### Private fields
Self/admin-only fields (`email`, `locked`, `lastLogin*`, `addressLine`, `postcode`) are guarded per field in `UserFieldResolver`, which returns null for anyone else. A new private `User` field needs a mapping there too; adding it to the schema alone exposes it.

### Profiles and data
- **Default profile:** H2 in memory. `DevDataSeeder` runs when `app.seed-data.enabled=true`, which is the default.
- **`prod` profile** (`application-prod.properties`): Postgres from the `DB_*` env vars, `ddl-auto=update` (there is no migration tool, and it won't widen enum check constraints; see "Upgrading an existing database" in `DEPLOYMENT.md`), Secure cookies, no seeder, H2 console disabled.
- `SERVER_JWT_SECRET` must be at least 32 bytes in every profile, or startup fails.

### Web frontend structure
- `main.tsx` wires up Apollo. Requests go through a split link: HTTP for queries and mutations, `graphql-ws` for subscriptions.
- esbuild injects `__BF_API_ORIGIN__` at build time from `BF_API_ORIGIN`, defaulting to `http://localhost:8080`. An empty value produces relative URLs for same-origin deployment.
- `App.tsx` handles routing. Logged-out users see Landing, Login, or Signup. Logged-in users get one of two shells depending on `useIsDesktopViewport` (768px breakpoint):
  - `Desktop`: a windowed UI built on `windows/` (`WindowManagerContext` handles open, focus, z-order, and minimize; `react-rnd` handles dragging and resizing; layouts are saved through `useWindowLayout`).
  - `MobileApp`: a single-page layout.

  Both shells render the same page components from `pages/`. Window z-index constants must stay in sync with `styles/tokens.scss`.
- The dev server and the production proxy both serve `index.html` as a fallback for unknown paths, so client-side routes work on deep links.

### Android
`ApolloClient.kt` hardcodes `http://10.0.2.2:8080/graphql`, which is the emulator's address for the host machine. Testing on a physical device over USB with `adb reverse tcp:8080 tcp:8080` requires changing it to `localhost:8080`.
