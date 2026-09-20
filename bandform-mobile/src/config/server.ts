import AsyncStorage from "@react-native-async-storage/async-storage";

// Backend origin the GraphQL client talks to. Defaults to the PC's LAN IP (the
// same default the Android client used); override at runtime from the in-app
// Settings screen, or at build time via EXPO_PUBLIC_BF_API_ORIGIN.
//
// On a device over `adb reverse tcp:8080 tcp:8080` use http://localhost:8080.
export const DEFAULT_ORIGIN =
  process.env.EXPO_PUBLIC_BF_API_ORIGIN ?? "http://192.168.1.207:8080";

const STORAGE_KEY = "bf.apiOrigin";

let cachedOrigin = DEFAULT_ORIGIN;

/** Load the persisted origin into the module cache. Call once at startup. */
export async function loadOrigin(): Promise<string> {
  try {
    const stored = await AsyncStorage.getItem(STORAGE_KEY);
    cachedOrigin = stored && stored.trim() ? stored.trim() : DEFAULT_ORIGIN;
  } catch {
    cachedOrigin = DEFAULT_ORIGIN;
  }
  return cachedOrigin;
}

export function getOrigin(): string {
  return cachedOrigin;
}

export async function setOrigin(origin: string): Promise<void> {
  cachedOrigin = origin.trim() || DEFAULT_ORIGIN;
  try {
    await AsyncStorage.setItem(STORAGE_KEY, cachedOrigin);
  } catch {
    // best-effort; the in-memory value still applies for this session
  }
}

const trimSlash = (o: string) => o.replace(/\/+$/, "");

export function httpUrl(origin: string = cachedOrigin): string {
  return `${trimSlash(origin)}/graphql`;
}

export function wsUrl(origin: string = cachedOrigin): string {
  return `${trimSlash(origin).replace(/^http/, "ws")}/graphql-ws`;
}
