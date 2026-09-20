import React, { useState } from "react";
import { View } from "react-native";
import { useLocalSearchParams, useRouter } from "expo-router";
import { useMutation } from "@apollo/client/react";
import { LOGIN } from "@/graphql/mutations";
import { useAuth } from "@/auth/AuthContext";
import { Button, ErrorText, Field, Screen, Txt } from "@/components/ui";
import { useTheme } from "@/theme/theme";

export default function Login() {
  const router = useRouter();
  const params = useLocalSearchParams<{ created?: string }>();
  const { refreshUser } = useAuth();
  const { palette, spacing } = useTheme();

  const [name, setName] = useState("");
  const [password, setPassword] = useState("");
  const [err, setErr] = useState("");

  const [login, { loading }] = useMutation(LOGIN);

  const handleSubmit = async () => {
    setErr("");
    try {
      const result = await login({ variables: { name, password } });
      if (result.data?.login.user) {
        await refreshUser();
        router.replace("/(tabs)/discover");
      }
    } catch (error) {
      setErr("Invalid username or password.");
      console.error("Login failed:", error);
    }
  };

  return (
    <Screen scroll>
      <Txt variant="title">Log in</Txt>
      {params.created ? (
        <Txt color={palette.success} variant="muted">
          Account created. Log in to continue.
        </Txt>
      ) : null}

      <View style={{ gap: spacing.md }}>
        <Field
          label="Username"
          value={name}
          onChangeText={setName}
          autoCapitalize="none"
          autoCorrect={false}
        />
        <Field
          label="Password"
          value={password}
          onChangeText={setPassword}
          secureTextEntry
        />
        {err ? <ErrorText>{err}</ErrorText> : null}
        <Button
          title={loading ? "Logging in…" : "Log in"}
          onPress={handleSubmit}
          loading={loading}
        />
        <Button
          title="Need an account? Sign up"
          variant="text"
          onPress={() => router.replace("/signup")}
        />
      </View>
    </Screen>
  );
}
