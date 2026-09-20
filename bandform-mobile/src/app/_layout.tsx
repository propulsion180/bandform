import React, { useEffect, useMemo, useState } from "react";
import { GestureHandlerRootView } from "react-native-gesture-handler";
import { SafeAreaProvider } from "react-native-safe-area-context";
import { Stack } from "expo-router";
import { StatusBar } from "expo-status-bar";
import * as SplashScreen from "expo-splash-screen";
import { ApolloProvider } from "@apollo/client/react";
import {
  useFonts,
  Inter_400Regular,
  Inter_500Medium,
  Inter_600SemiBold,
} from "@expo-google-fonts/inter";
import {
  SpaceGrotesk_600SemiBold,
  SpaceGrotesk_700Bold,
} from "@expo-google-fonts/space-grotesk";
import { createApolloClient } from "@/apollo/client";
import { getOrigin, loadOrigin, setOrigin } from "@/config/server";
import { ServerConfigContext } from "@/config/ServerConfigContext";
import { AuthProvider } from "@/auth/AuthContext";
import NotificationListener from "@/components/NotificationListener";

SplashScreen.preventAutoHideAsync();

export default function RootLayout() {
  const [origin, setOriginState] = useState<string | null>(null);
  const [fontsLoaded] = useFonts({
    Inter_400Regular,
    Inter_500Medium,
    Inter_600SemiBold,
    SpaceGrotesk_600SemiBold,
    SpaceGrotesk_700Bold,
  });

  useEffect(() => {
    loadOrigin().then(setOriginState);
  }, []);

  // Recreating the client (and remounting the tree via the `key`) on origin
  // change forces a fresh auth check against the new backend.
  const client = useMemo(
    () => (origin ? createApolloClient(origin) : null),
    [origin],
  );

  const ready = !!client && fontsLoaded;

  useEffect(() => {
    if (ready) SplashScreen.hideAsync();
  }, [ready]);

  if (!ready || !client || !origin) return null;

  const updateOrigin = async (next: string) => {
    await setOrigin(next);
    setOriginState(getOrigin());
  };

  return (
    <GestureHandlerRootView style={{ flex: 1 }}>
      <SafeAreaProvider>
        <ServerConfigContext.Provider value={{ origin, updateOrigin }}>
          <ApolloProvider client={client} key={origin}>
            <AuthProvider>
              <StatusBar style="auto" />
              <Stack screenOptions={{ headerShown: false }} />
              <NotificationListener />
            </AuthProvider>
          </ApolloProvider>
        </ServerConfigContext.Provider>
      </SafeAreaProvider>
    </GestureHandlerRootView>
  );
}
