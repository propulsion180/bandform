import React, { useState } from "react";
import { Pressable, View } from "react-native";
import { useRouter } from "expo-router";
import { useMutation } from "@apollo/client/react";
import { SIGNUP } from "@/graphql/mutations";
import { UserStatus } from "@/gql/graphql";
import TagInput from "@/components/TagInput";
import { Button, ErrorText, Field, Screen, Txt } from "@/components/ui";
import { NOT_IN_BAND_STATUS_OPTIONS } from "@/constants/userStatus";
import {
  FIELD_MAX,
  isStrongPassword,
  isValidEmail,
  PASSWORD_RULE,
} from "@/constants/validation";
import { useTheme } from "@/theme/theme";

export default function Signup() {
  const router = useRouter();
  const { palette, radius, spacing } = useTheme();

  const [name, setName] = useState("");
  const [plainPassword, setPlainPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [email, setEmail] = useState("");
  const [age, setAge] = useState("18");
  const [city, setCity] = useState("");
  const [country, setCountry] = useState("");
  const [description, setDescription] = useState("");
  const [genres, setGenres] = useState<string[]>([]);
  const [instruments, setInstruments] = useState<string[]>([]);
  const [status, setStatus] = useState<UserStatus>("NOBANDSEL");
  const [err, setErr] = useState("");

  const [createUser, { loading }] = useMutation(SIGNUP);

  const handleSubmit = async () => {
    setErr("");
    if (!isValidEmail(email)) {
      setErr("Please enter a valid email address.");
      return;
    }
    if (!isStrongPassword(plainPassword)) {
      setErr(PASSWORD_RULE);
      return;
    }
    if (plainPassword !== confirmPassword) {
      setErr("Passwords do not match.");
      return;
    }
    try {
      const response = await createUser({
        variables: {
          name,
          plainPassword,
          email,
          age: parseInt(age, 10) || 0,
          city,
          country,
          description,
          genres,
          instruments,
          status,
        },
      });
      if (response.data?.createUser.id != null) {
        router.replace({ pathname: "/login", params: { created: "1" } });
      }
    } catch (error) {
      setErr(error instanceof Error ? error.message : "Could not create account.");
      console.error("Signup failed:", error);
    }
  };

  return (
    <Screen scroll>
      <Txt variant="title">Sign up</Txt>
      <View style={{ gap: spacing.md }}>
        <Field
          label="Username"
          value={name}
          onChangeText={setName}
          maxLength={FIELD_MAX.name}
          autoCapitalize="none"
        />
        <View style={{ gap: 4 }}>
          <Field
            label="Password"
            value={plainPassword}
            onChangeText={setPlainPassword}
            secureTextEntry
          />
          <Txt variant="faint">{PASSWORD_RULE}</Txt>
        </View>
        <Field
          label="Confirm password"
          value={confirmPassword}
          onChangeText={setConfirmPassword}
          secureTextEntry
        />
        <Field
          label="Email"
          value={email}
          onChangeText={setEmail}
          maxLength={FIELD_MAX.email}
          autoCapitalize="none"
          keyboardType="email-address"
        />
        <Field
          label="Age"
          value={age}
          onChangeText={(t) => setAge(t.replace(/[^0-9]/g, ""))}
          keyboardType="number-pad"
        />
        <Field
          label="City"
          value={city}
          onChangeText={setCity}
          maxLength={FIELD_MAX.city}
        />
        <Field
          label="Country"
          value={country}
          onChangeText={setCountry}
          maxLength={FIELD_MAX.country}
        />
        <Field
          label="Description"
          value={description}
          onChangeText={setDescription}
          maxLength={FIELD_MAX.userDescription}
          multiline
        />

        <View style={{ gap: 6 }}>
          <Txt variant="label">How do you want to be matched?</Txt>
          {NOT_IN_BAND_STATUS_OPTIONS.map((option) => {
            const selected = status === option.value;
            return (
              <Pressable
                key={option.value}
                onPress={() => setStatus(option.value)}
                style={{
                  borderWidth: 1,
                  borderColor: selected ? palette.accent : palette.border,
                  backgroundColor: selected ? palette.accentMuted : palette.surface,
                  borderRadius: radius.sm,
                  padding: spacing.md,
                  gap: 2,
                }}
              >
                <Txt variant="bodyStrong">{option.label}</Txt>
                <Txt variant="faint">{option.description}</Txt>
              </Pressable>
            );
          })}
        </View>

        <TagInput
          label="Genres you play"
          values={genres}
          onChange={setGenres}
          placeholder="Type a genre, press Enter"
        />
        <TagInput
          label="Instruments you play"
          values={instruments}
          onChange={setInstruments}
          placeholder="Type an instrument, press Enter"
        />

        {err ? <ErrorText>{err}</ErrorText> : null}
        <Button
          title={loading ? "Creating account…" : "Sign up"}
          onPress={handleSubmit}
          loading={loading}
        />
        <Button
          title="Have an account? Log in"
          variant="text"
          onPress={() => router.replace("/login")}
        />
      </View>
    </Screen>
  );
}
