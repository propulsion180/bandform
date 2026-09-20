import React from "react";
import { View } from "react-native";
import { useRouter } from "expo-router";
import { Button, Card, Screen, Txt } from "@/components/ui";
import { useTheme } from "@/theme/theme";

export default function Landing() {
  const router = useRouter();
  const { spacing } = useTheme();

  return (
    <Screen scroll>
      <View style={{ gap: spacing.sm }}>
        <Txt variant="display">Find your band.{"\n"}Or build one.</Txt>
        <Txt variant="muted">
          Bandform matches musicians by instrument, genre, and location — browse
          bands looking for members, or let us auto-assemble a band around the
          sound you&apos;re going for.
        </Txt>
      </View>

      <View style={{ flexDirection: "row", gap: spacing.sm }}>
        <Button title="Sign up" onPress={() => router.push("/signup")} style={{ flex: 1 }} />
        <Button
          title="Log in"
          variant="secondary"
          onPress={() => router.push("/login")}
          style={{ flex: 1 }}
        />
      </View>

      <Card>
        <Txt variant="heading">Find a band</Txt>
        <Txt variant="muted">
          Browse open bands by genre, instrument, and location, then request to
          join.
        </Txt>
      </Card>
      <Card>
        <Txt variant="heading">Start a band</Txt>
        <Txt variant="muted">
          Create a band, open positions for the instruments you need, and manage
          requests.
        </Txt>
      </Card>
      <Card>
        <Txt variant="heading">Auto-match</Txt>
        <Txt variant="muted">
          Tell us the instruments and genres you want — we&apos;ll assemble a
          band from musicians open to joining.
        </Txt>
      </Card>

      <Button
        title="Server settings"
        variant="text"
        onPress={() => router.push("/settings")}
      />
    </Screen>
  );
}
