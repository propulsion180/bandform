import React, { useState } from "react";
import { View } from "react-native";
import { useRouter } from "expo-router";
import { useMutation, useQuery } from "@apollo/client/react";
import {
  GET_BAND_JOIN_REQUESTS,
  GET_USER_JOIN_REQUESTS,
} from "@/graphql/queries";
import { ACCEPT_JOIN_REQUEST, REJECT_JOIN_REQUEST } from "@/graphql/mutations";
import { RequestStatus } from "@/gql/graphql";
import { useAuth } from "@/auth/AuthContext";
import {
  Badge,
  Button,
  Card,
  EmptyState,
  Field,
  Screen,
  SectionTitle,
  Segmented,
  Txt,
} from "@/components/ui";
import { FIELD_MAX } from "@/constants/validation";
import { useTheme } from "@/theme/theme";

type Tone = "warning" | "success" | "danger" | "neutral";
const statusTone: Record<string, Tone> = {
  PENDING: "warning",
  ACCEPTED: "success",
  REJECTED: "danger",
};

function StatusBadge({ status }: { status: RequestStatus }) {
  return <Badge tone={statusTone[status] ?? "neutral"} label={status} />;
}

function ReceivedForBand({
  bandId,
  bandName,
}: {
  bandId: string;
  bandName: string;
}) {
  const { spacing } = useTheme();
  const { data, refetch } = useQuery(GET_BAND_JOIN_REQUESTS, {
    variables: { bID: bandId },
  });
  const [acceptingId, setAcceptingId] = useState<string | null>(null);
  const [bandRole, setBandRole] = useState("");
  const [acceptJoinRequest] = useMutation(ACCEPT_JOIN_REQUEST);
  const [rejectJoinRequest] = useMutation(REJECT_JOIN_REQUEST);

  const pending =
    data?.bandJoinRequests?.filter(
      (r) => r?.status === "PENDING" && !r?.invitedByBand,
    ) ?? [];
  if (pending.length === 0) return null;

  return (
    <View style={{ gap: spacing.sm }}>
      <SectionTitle>{bandName}</SectionTitle>
      {pending.map((request) =>
        request ? (
          <Card key={request.id}>
            <View style={{ flexDirection: "row", alignItems: "center", gap: spacing.sm }}>
              <Txt variant="bodyStrong">{request.user.name}</Txt>
              <StatusBadge status={request.status} />
            </View>
            {request.message ? <Txt variant="muted">{request.message}</Txt> : null}
            {acceptingId === request.id ? (
              <View style={{ gap: spacing.sm }}>
                <Field
                  placeholder="Role in the band"
                  value={bandRole}
                  onChangeText={setBandRole}
                  maxLength={FIELD_MAX.role}
                />
                <Button
                  title="Confirm"
                  onPress={async () => {
                    if (!bandRole.trim()) return;
                    await acceptJoinRequest({
                      variables: { id: request.id, bandRole },
                    });
                    setAcceptingId(null);
                    setBandRole("");
                    refetch();
                  }}
                />
              </View>
            ) : (
              <View style={{ flexDirection: "row", gap: spacing.sm }}>
                <Button
                  title="Accept"
                  onPress={() => setAcceptingId(request.id)}
                  style={{ flex: 1 }}
                />
                <Button
                  title="Reject"
                  variant="danger"
                  style={{ flex: 1 }}
                  onPress={async () => {
                    await rejectJoinRequest({ variables: { id: request.id } });
                    refetch();
                  }}
                />
              </View>
            )}
          </Card>
        ) : null,
      )}
    </View>
  );
}

export default function Requests() {
  const { user } = useAuth();
  const router = useRouter();
  const { spacing } = useTheme();
  const [tab, setTab] = useState<"requests" | "invitations" | "managing">(
    "requests",
  );

  const { data } = useQuery(GET_USER_JOIN_REQUESTS, {
    variables: { uID: user?.id ?? "" },
    skip: !user,
  });

  const [acceptJoinRequest] = useMutation(ACCEPT_JOIN_REQUEST);
  const [rejectJoinRequest] = useMutation(REJECT_JOIN_REQUEST);

  if (!user) return null;

  const myRequests =
    data?.userJoinRequests?.filter((r) => r && !r.invitedByBand) ?? [];
  const myInvitations =
    data?.userJoinRequests?.filter((r) => r && r.invitedByBand) ?? [];
  const ownedBands = user.bandMemberships.filter(
    (m) => m?.band?.owner?.id === user.id,
  );

  const options: { value: "requests" | "invitations" | "managing"; label: string }[] = [
    { value: "requests", label: "Requests" },
    { value: "invitations", label: "Invitations" },
    ...(ownedBands.length > 0
      ? [{ value: "managing" as const, label: "Managing" }]
      : []),
  ];

  return (
    <Screen scroll>
      <Txt variant="title">Requests</Txt>
      <Segmented value={tab} onChange={setTab} options={options} />

      {tab === "requests" ? (
        <View style={{ gap: spacing.sm }}>
          {myRequests.length === 0 ? (
            <EmptyState>You haven&apos;t requested to join any bands yet.</EmptyState>
          ) : null}
          {myRequests.map((request) =>
            request ? (
              <Card
                key={request.id}
                onPress={() =>
                  router.push({
                    pathname: "/band/[id]",
                    params: { id: request.band.id },
                  })
                }
              >
                <View style={{ flexDirection: "row", alignItems: "center", gap: spacing.sm }}>
                  <Txt variant="bodyStrong">{request.band.name}</Txt>
                  <StatusBadge status={request.status} />
                </View>
                {request.message ? <Txt variant="muted">{request.message}</Txt> : null}
              </Card>
            ) : null,
          )}
        </View>
      ) : null}

      {tab === "invitations" ? (
        <View style={{ gap: spacing.sm }}>
          {myInvitations.length === 0 ? <EmptyState>No invitations yet.</EmptyState> : null}
          {myInvitations.map((request) =>
            request ? (
              <Card key={request.id}>
                <View style={{ flexDirection: "row", alignItems: "center", gap: spacing.sm, flexWrap: "wrap" }}>
                  <Txt variant="bodyStrong">{request.band.name}</Txt>
                  <Txt variant="muted">
                    invited you{request.proposedRole ? ` as ${request.proposedRole}` : ""}
                  </Txt>
                  <StatusBadge status={request.status} />
                </View>
                {request.message ? <Txt variant="muted">{request.message}</Txt> : null}
                {request.status === "PENDING" ? (
                  <View style={{ flexDirection: "row", gap: spacing.sm }}>
                    <Button
                      title="Accept"
                      style={{ flex: 1 }}
                      onPress={() => acceptJoinRequest({ variables: { id: request.id } })}
                    />
                    <Button
                      title="Decline"
                      variant="danger"
                      style={{ flex: 1 }}
                      onPress={() => rejectJoinRequest({ variables: { id: request.id } })}
                    />
                  </View>
                ) : null}
              </Card>
            ) : null,
          )}
        </View>
      ) : null}

      {tab === "managing" ? (
        <View style={{ gap: spacing.sm }}>
          {ownedBands.length === 0 ? (
            <EmptyState>You&apos;re not managing any bands yet.</EmptyState>
          ) : null}
          {ownedBands.map((membership) =>
            membership?.band ? (
              <ReceivedForBand
                key={membership.band.id}
                bandId={membership.band.id}
                bandName={membership.band.name}
              />
            ) : null,
          )}
        </View>
      ) : null}
    </Screen>
  );
}
