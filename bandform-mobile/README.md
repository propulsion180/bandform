# bandform-mobile — React Native client

A cross-platform (Android + iOS) GraphQL client of the Bandform backend, built
with **Expo** (SDK 57) + Expo Router. Shares the backend API and feature set with
`bandform-web` and the native Kotlin `bandform-android` app; the GraphQL
operations and types are generated from the same backend schema.

## Requirements
- **Node 20/22 LTS** (this repo was set up with Node 22 via `nvm`; Expo does not
  support Node 26). `npm`.
- The **backend** running and reachable (dev: `:8080`). See the repo root README.
- For **on-device dev**: the **Expo Go** app from the Play Store / App Store — no
  Android SDK or Xcode needed. (A custom native build is only required if a native
  module outside Expo Go's bundled set is added.)
- For **distributable builds**: an **Expo/EAS account** (`eas-cli`); iOS device /
  TestFlight builds additionally need an Apple Developer account. iOS builds are
  produced in the cloud by EAS Build — **no Mac required** for the build itself.

## Setup
```bash
cd bandform-mobile
npm install
npm run codegen        # generate src/gql from ../bandform-backend schema
```

## Configuring the backend origin
Defaults to `http://192.168.1.207:8080` (override with `EXPO_PUBLIC_BF_API_ORIGIN`
at start, or in-app via **Profile → Server settings**). On a device over USB use
`http://localhost:8080` together with `adb reverse tcp:8080 tcp:8080`; over Wi-Fi
use the PC's LAN IP.

## Run (Android/iOS via Expo Go)
```bash
npm start              # Metro dev server; open in Expo Go on the phone
# USB path (reliable): tunnel Metro + backend to the phone, then open Expo Go
adb reverse tcp:8081 tcp:8081 && adb reverse tcp:8080 tcp:8080
```
Then in Expo Go connect to the dev server (scan the QR, or it appears under
recently opened when tunneled). Dev accounts: `Nora Normal` / `Alex Admin`,
password `Password123`.

## iOS build without a Mac (EAS)
```bash
npm i -g eas-cli
eas login
eas build --platform ios --profile preview   # cloud build; install on device/TestFlight
```

## Type checking
```bash
npx tsc --noEmit
```

## Layout
- `src/app/` — Expo Router routes (auth stack, `(tabs)` navigator, `band/[id]`,
  `chat`, `settings`).
- `src/graphql/` — operations reused from `bandform-web`; `src/gql/` is generated.
- `src/apollo/` — Apollo client (HTTP + `graphql-ws` split link, cookie auth).
- `src/auth/`, `src/config/`, `src/theme/`, `src/components/` — providers, server
  config, "Analog warmth" theme, and shared UI (incl. `TagInput`,
  `NotificationListener`, `BandChat`).
