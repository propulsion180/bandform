import React, { useState } from "react";
import { Pressable, View } from "react-native";
import { useRouter } from "expo-router";
import { useApolloClient, useMutation } from "@apollo/client/react";
import { CHANGE_PASSWORD, LOGOUT, UPDATE_USER } from "@/graphql/mutations";
import { UserStatus } from "@/gql/graphql";
import { useAuth } from "@/auth/AuthContext";
import TagInput from "@/components/TagInput";
import {
  Badge,
  Button,
  Card,
  Divider,
  ErrorText,
  Field,
  Screen,
  SectionTitle,
  Txt,
} from "@/components/ui";
import {
  IN_BAND_STATUS_OPTIONS,
  NOT_IN_BAND_STATUS_OPTIONS,
} from "@/constants/userStatus";
import {
  FIELD_MAX,
  isStrongPassword,
  isValidEmail,
  PASSWORD_RULE,
} from "@/constants/validation";
import { useTheme } from "@/theme/theme";

export default function Profile() {
  const { user, setUser } = useAuth();
  const router = useRouter();
  const client = useApolloClient();
  const { palette, radius, spacing } = useTheme();

  const [name, setName] = useState(user?.name ?? "");
  const [email, setEmail] = useState(user?.email ?? "");
  const [city, setCity] = useState(user?.city ?? "");
  const [country, setCountry] = useState(user?.country ?? "");
  const [description, setDescription] = useState(user?.description ?? "");
  const [status, setStatus] = useState<UserStatus>(user?.status ?? "NOBANDSEL");
  const [genres, setGenres] = useState<string[]>(
    (user?.genres.map((g) => g?.name).filter(Boolean) as string[]) ?? [],
  );
  const [instruments, setInstruments] = useState<string[]>(
    (user?.instruments.map((i) => i?.name).filter(Boolean) as string[]) ?? [],
  );
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [passwordErr, setPasswordErr] = useState("");
  const [saved, setSaved] = useState(false);
  const [err, setErr] = useState("");

  const [updateUser, { loading: saving }] = useMutation(UPDATE_USER);
  const [changePassword, { loading: changingPassword }] = useMutation(CHANGE_PASSWORD);
  const [logout] = useMutation(LOGOUT);

  if (!user) return null;

  const statusOptions =
    user.bandMemberships.length === 0
      ? NOT_IN_BAND_STATUS_OPTIONS
      : IN_BAND_STATUS_OPTIONS;
  const inBand = user.status.startsWith("BAND");

  const handleSave = async () => {
    setErr("");
    setSaved(false);
    if (!isValidEmail(email)) {
      setErr("Please enter a valid email address.");
      return;
    }
    try {
      await updateUser({
        variables: {
          id: user.id,
          name,
          email,
          city,
          country,
          description,
          status,
          genres,
          instruments,
        },
      });
      setUser({ ...user, name, email, city, country, description, status });
      setSaved(true);
    } catch (error) {
      setErr(error instanceof Error ? error.message : "Could not save changes.");
    }
  };

  const handleChangePassword = async () => {
    setPasswordErr("");
    if (!isStrongPassword(newPassword)) {
      setPasswordErr(PASSWORD_RULE);
      return;
    }
    if (newPassword !== confirmPassword) {
      setPasswordErr("Passwords do not match.");
      return;
    }
    await changePassword({ variables: { newPassword } });
    setUser(null);
    router.replace("/login");
  };

  const handleLogout = async () => {
    try {
      await logout();
    } catch (error) {
      console.error("Logout failed:", error);
    } finally {
      await client.clearStore();
      setUser(null);
      router.replace("/landing");
    }
  };

  return (
    <Screen scroll>
      <View style={{ flexDirection: "row", justifyContent: "space-between", alignItems: "center" }}>
        <Txt variant="title">Profile</Txt>
        <Button title="Log out" variant="outline" onPress={handleLogout} />
      </View>
      <Badge
        tone={inBand ? "success" : "accent"}
        label={inBand ? "In a band" : "Looking for a band"}
      />

      <View style={{ gap: spacing.md }}>
        <Field label="Name" value={name} onChangeText={setName} maxLength={FIELD_MAX.name} />
        <Field
          label="Email"
          value={email}
          onChangeText={setEmail}
          maxLength={FIELD_MAX.email}
          autoCapitalize="none"
          keyboardType="email-address"
        />
        <Field label="City" value={city} onChangeText={setCity} maxLength={FIELD_MAX.city} />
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
          {statusOptions.map((option) => {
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

        <TagInput label="Genres" values={genres} onChange={setGenres} placeholder="Type a genre, press Enter" />
        <TagInput
          label="Instruments"
          values={instruments}
          onChange={setInstruments}
          placeholder="Type an instrument, press Enter"
        />
        {err ? <ErrorText>{err}</ErrorText> : null}
        {saved ? <Txt color={palette.success} variant="muted">Saved.</Txt> : null}
        <Button
          title={saving ? "Saving…" : "Save changes"}
          onPress={handleSave}
          loading={saving}
        />
      </View>

      <Divider />

      <SectionTitle>Change password</SectionTitle>
      <Card>
        <View style={{ gap: spacing.md }}>
          <View style={{ gap: 4 }}>
            <Field
              label="New password"
              value={newPassword}
              onChangeText={setNewPassword}
              secureTextEntry
            />
            <Txt variant="faint">{PASSWORD_RULE}</Txt>
          </View>
          <Field
            label="Confirm new password"
            value={confirmPassword}
            onChangeText={setConfirmPassword}
            secureTextEntry
          />
          {passwordErr ? <ErrorText>{passwordErr}</ErrorText> : null}
          <Button
            title={changingPassword ? "Updating…" : "Change password"}
            variant="secondary"
            onPress={handleChangePassword}
            loading={changingPassword}
          />
        </View>
      </Card>

      <Button
        title="Server settings"
        variant="text"
        onPress={() => router.push("/settings")}
      />
    </Screen>
  );
}
