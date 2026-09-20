import React, { useState } from "react";
import { View } from "react-native";
import { useRouter } from "expo-router";
import { DEFAULT_ORIGIN } from "@/config/server";
import { useServerConfig } from "@/config/ServerConfigContext";
import StackHeader from "@/components/StackHeader";
import { Button, Card, Field, Screen, Txt } from "@/components/ui";
import { useTheme } from "@/theme/theme";

export default function Settings() {
  const router = useRouter();
  const { origin, updateOrigin } = useServerConfig();
  const { spacing } = useTheme();
  const [value, setValue] = useState(origin);
  const [saved, setSaved] = useState(false);

  const save = async () => {
    await updateOrigin(value.trim());
    setSaved(true);
  };

  return (
    <View style={{ flex: 1 }}>
      <StackHeader title="Server settings" />
      <Screen scroll>
        <Card>
          <Txt variant="label">Backend origin</Txt>
          <Txt variant="faint">
            The GraphQL API base URL. Over USB use {"http://localhost:8080"} with
            {"\n"}`adb reverse tcp:8080 tcp:8080`; over Wi-Fi use the PC&apos;s LAN
            IP.
          </Txt>
          <Field
            value={value}
            onChangeText={(t) => {
              setValue(t);
              setSaved(false);
            }}
            autoCapitalize="none"
            autoCorrect={false}
            keyboardType="url"
            placeholder={DEFAULT_ORIGIN}
          />
          <View style={{ flexDirection: "row", gap: spacing.sm }}>
            <Button title="Save" onPress={save} style={{ flex: 1 }} />
            <Button
              title="Reset"
              variant="outline"
              style={{ flex: 1 }}
              onPress={() => {
                setValue(DEFAULT_ORIGIN);
                setSaved(false);
              }}
            />
          </View>
          {saved ? (
            <Txt variant="muted">
              Saved. Changing the origin reconnects the app to the new backend.
            </Txt>
          ) : null}
        </Card>
        <Button title="Done" variant="text" onPress={() => router.back()} />
      </Screen>
    </View>
  );
}
