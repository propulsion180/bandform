import React, { useState } from "react";
import { View } from "react-native";
import { useMutation, useQuery } from "@apollo/client/react";
import { GET_ADMIN_BANDS, GET_ADMIN_USERS } from "@/graphql/queries";
import {
  ADMIN_RESET_PASSWORD,
  DELETE_BAND,
  DELETE_USER,
  UNLOCK_USER,
} from "@/graphql/mutations";
import {
  Badge,
  Button,
  Card,
  EmptyState,
  Field,
  Screen,
  Segmented,
  Txt,
} from "@/components/ui";
import { useTheme } from "@/theme/theme";

export default function Admin() {
  const { palette, spacing } = useTheme();
  const [tab, setTab] = useState<"users" | "bands">("users");
  const [userFilter, setUserFilter] = useState("");
  const [bandFilter, setBandFilter] = useState("");
  const [resetResult, setResetResult] = useState<{ id: string; password: string } | null>(null);

  const {
    data: usersData,
    loading: usersLoading,
    refetch: refetchUsers,
  } = useQuery(GET_ADMIN_USERS, {
    skip: tab !== "users",
    fetchPolicy: "cache-and-network",
  });
  const {
    data: bandsData,
    loading: bandsLoading,
    refetch: refetchBands,
  } = useQuery(GET_ADMIN_BANDS, {
    skip: tab !== "bands",
    fetchPolicy: "cache-and-network",
  });

  const [deleteUser] = useMutation(DELETE_USER);
  const [unlockUser] = useMutation(UNLOCK_USER);
  const [adminResetPassword] = useMutation(ADMIN_RESET_PASSWORD);
  const [deleteBand] = useMutation(DELETE_BAND);

  const filteredUsers = (usersData?.users ?? []).filter((u) =>
    u.name.toLowerCase().includes(userFilter.toLowerCase()),
  );
  const filteredBands = (bandsData?.bands ?? []).filter((b) =>
    b.name.toLowerCase().includes(bandFilter.toLowerCase()),
  );

  return (
    <Screen scroll>
      <Txt variant="title">Admin</Txt>
      <Segmented
        value={tab}
        onChange={setTab}
        options={[
          { value: "users", label: "Users" },
          { value: "bands", label: "Bands" },
        ]}
      />

      {tab === "users" ? (
        <View style={{ gap: spacing.sm }}>
          <Field placeholder="Filter users" value={userFilter} onChangeText={setUserFilter} autoCapitalize="none" />
          {usersLoading ? <EmptyState>Loading users…</EmptyState> : null}
          {filteredUsers.map((u) => (
            <Card key={u.id}>
              <View style={{ flexDirection: "row", alignItems: "center", gap: spacing.sm, flexWrap: "wrap" }}>
                <Txt variant="bodyStrong">{u.name}</Txt>
                <Badge tone="neutral" label={u.role} />
                {u.locked ? <Badge tone="danger" label="Locked" /> : null}
              </View>
              <Txt variant="muted">{u.email}</Txt>
              <Txt variant="faint">
                {u.city}, {u.country}
              </Txt>
              <View style={{ flexDirection: "row", flexWrap: "wrap", gap: spacing.sm, marginTop: 4 }}>
                {u.locked ? (
                  <Button
                    title="Unlock"
                    variant="outline"
                    onPress={async () => {
                      await unlockUser({ variables: { id: u.id } });
                      refetchUsers();
                    }}
                  />
                ) : null}
                <Button
                  title="Reset password"
                  variant="outline"
                  onPress={async () => {
                    setResetResult(null);
                    const res = await adminResetPassword({ variables: { id: u.id } });
                    const password = res.data?.adminResetPassword;
                    if (password) setResetResult({ id: u.id, password });
                  }}
                />
                <Button
                  title="Delete"
                  variant="danger"
                  onPress={async () => {
                    await deleteUser({ variables: { id: u.id } });
                    refetchUsers();
                  }}
                />
              </View>
              {resetResult?.id === u.id ? (
                <Txt color={palette.success} variant="muted">
                  Temp password: {resetResult.password} — share it with the user; shown once.
                </Txt>
              ) : null}
            </Card>
          ))}
        </View>
      ) : null}

      {tab === "bands" ? (
        <View style={{ gap: spacing.sm }}>
          <Field placeholder="Filter bands" value={bandFilter} onChangeText={setBandFilter} autoCapitalize="none" />
          {bandsLoading ? <EmptyState>Loading bands…</EmptyState> : null}
          {filteredBands.map((b) => (
            <Card key={b.id}>
              <Txt variant="bodyStrong">{b.name}</Txt>
              <Txt variant="faint">
                {b.city}, {b.country}
              </Txt>
              <Button
                title="Delete"
                variant="danger"
                style={{ alignSelf: "flex-start", marginTop: 4 }}
                onPress={async () => {
                  await deleteBand({ variables: { id: b.id } });
                  refetchBands();
                }}
              />
            </Card>
          ))}
        </View>
      ) : null}
    </Screen>
  );
}
