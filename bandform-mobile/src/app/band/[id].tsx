import React, { useEffect, useState } from "react";
import { Alert, View } from "react-native";
import { useLocalSearchParams, useRouter } from "expo-router";
import {
  useApolloClient,
  useLazyQuery,
  useMutation,
  useQuery,
} from "@apollo/client/react";
import {
  GET_BAND,
  GET_BAND_JOIN_REQUESTS,
  GET_RECOMMENDED_USERS,
  GET_USER_JOIN_REQUESTS,
} from "@/graphql/queries";
import {
  ACCEPT_JOIN_REQUEST,
  CREATE_BAND_POSITION,
  CREATE_JOIN_REQUEST,
  DELETE_BAND_MEMBER,
  DELETE_JOIN_REQUEST,
  INVITE_TO_BAND,
  REJECT_JOIN_REQUEST,
} from "@/graphql/mutations";
import { useAuth } from "@/auth/AuthContext";
import BandChat from "@/components/BandChat";
import StackHeader from "@/components/StackHeader";
import {
  Badge,
  Button,
  Card,
  Chip,
  Divider,
  EmptyState,
  Field,
  Loading,
  Screen,
  SectionTitle,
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

export default function BandDetail() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const router = useRouter();
  const client = useApolloClient();
  const { user, isAdmin } = useAuth();
  const { spacing } = useTheme();

  const [tab, setTab] = useState<"overview" | "chat" | "manage">("overview");
  const [joinPositionId, setJoinPositionId] = useState<string | null>(null);
  const [joinMessage, setJoinMessage] = useState("");
  const [newPositionInstrument, setNewPositionInstrument] = useState("");
  const [newPositionDescription, setNewPositionDescription] = useState("");
  const [findMembersFor, setFindMembersFor] = useState<string | null>(null);
  const [invitingCandidateId, setInvitingCandidateId] = useState<string | null>(null);
  const [inviteRole, setInviteRole] = useState("");
  const [acceptingId, setAcceptingId] = useState<string | null>(null);
  const [bandRole, setBandRole] = useState("");

  const { data, loading, refetch } = useQuery(GET_BAND, {
    variables: { id: id ?? "" },
    skip: !id,
  });

  const [loadJoinRequests, { data: jrData, refetch: refetchJoinRequests }] =
    useLazyQuery(GET_BAND_JOIN_REQUESTS);

  const { data: recommendedData, loading: recommendedLoading } = useQuery(
    GET_RECOMMENDED_USERS,
    {
      variables: {
        bp: findMembersFor ?? "",
        withinCity: false,
        withinCountry: true,
        sameGenre: true,
        singleInstrument: true,
        locGenreWeight: 0,
      },
      skip: !findMembersFor,
    },
  );

  useEffect(() => {
    return () => {
      if (id) {
        client.cache.evict({
          id: client.cache.identify({ __typename: "Band", id }),
        });
        client.cache.gc();
      }
    };
  }, [client, id]);

  const [createJoinRequest, { loading: joining }] = useMutation(CREATE_JOIN_REQUEST);
  const [createBandPosition] = useMutation(CREATE_BAND_POSITION);
  const [inviteToBand, { loading: inviting }] = useMutation(INVITE_TO_BAND);
  const [deleteBandMember] = useMutation(DELETE_BAND_MEMBER);
  const [acceptJoinRequest] = useMutation(ACCEPT_JOIN_REQUEST);
  const [rejectJoinRequest] = useMutation(REJECT_JOIN_REQUEST);
  const [deleteJoinRequest] = useMutation(DELETE_JOIN_REQUEST);

  if (!id) return null;
  if (loading) return <Loading label="Loading band…" />;

  const band = data?.band;
  if (!band)
    return (
      <View style={{ flex: 1 }}>
        <StackHeader title="Band" />
        <Screen>
          <EmptyState>Band not found.</EmptyState>
        </Screen>
      </View>
    );

  const myMembership = band.members.find((m) => m?.user.id === user?.id);
  const isMember = myMembership != null;
  const isOwner = band.owner?.id === user?.id || isAdmin;
  const myInstruments = user?.instruments
    .map((i) => i?.name)
    .filter(Boolean) as string[] | undefined;

  const handleOpenManage = () => {
    setTab("manage");
    loadJoinRequests({ variables: { bID: id } });
  };

  const handleJoinRequest = async (positionId: string) => {
    if (!user) return;
    await createJoinRequest({
      variables: {
        uID: user.id,
        bID: band.id,
        bpId: positionId,
        interestedInstruments: myInstruments,
        message: joinMessage,
      },
      refetchQueries: [
        { query: GET_USER_JOIN_REQUESTS, variables: { uID: user.id } },
      ],
    });
    setJoinPositionId(null);
    setJoinMessage("");
    refetch();
  };

  const confirmLeave = () => {
    if (!myMembership) return;
    Alert.alert("Leave band", `Leave ${band.name}?`, [
      { text: "Cancel", style: "cancel" },
      {
        text: "Leave",
        style: "destructive",
        onPress: async () => {
          await deleteBandMember({ variables: { bmID: myMembership.id } });
          router.replace("/(tabs)/discover");
        },
      },
    ]);
  };

  const handleCreatePosition = async () => {
    if (!newPositionInstrument.trim()) return;
    await createBandPosition({
      variables: {
        bandId: band.id,
        instrumentName: newPositionInstrument,
        description: newPositionDescription,
      },
    });
    setNewPositionInstrument("");
    setNewPositionDescription("");
    refetch();
  };

  const handleInvite = async (positionId: string, candidateId: string) => {
    if (!inviteRole.trim()) return;
    await inviteToBand({
      variables: {
        bID: band.id,
        bpId: positionId,
        uID: candidateId,
        proposedRole: inviteRole,
      },
    });
    setInvitingCandidateId(null);
    setInviteRole("");
    refetchJoinRequests();
  };

  const handleAccept = async (requestId: string) => {
    if (!bandRole.trim()) return;
    await acceptJoinRequest({ variables: { id: requestId, bandRole } });
    setAcceptingId(null);
    setBandRole("");
    refetch();
    refetchJoinRequests();
  };

  const handleReject = async (requestId: string) => {
    await rejectJoinRequest({ variables: { id: requestId } });
    refetchJoinRequests();
  };

  const handleCancelInvite = async (requestId: string) => {
    await deleteJoinRequest({ variables: { id: requestId } });
    refetchJoinRequests();
  };

  const confirmRemoveMember = (memberId: string, memberName: string) => {
    Alert.alert("Remove member", `Remove ${memberName} from ${band.name}?`, [
      { text: "Cancel", style: "cancel" },
      {
        text: "Remove",
        style: "destructive",
        onPress: async () => {
          await deleteBandMember({ variables: { bmID: memberId } });
          refetch();
        },
      },
    ]);
  };

  const tabs: { value: "overview" | "chat" | "manage"; label: string }[] = [
    { value: "overview", label: "Overview" },
    ...(isMember ? [{ value: "chat" as const, label: "Chat" }] : []),
    ...(isOwner ? [{ value: "manage" as const, label: "Manage" }] : []),
  ];

  return (
    <View style={{ flex: 1 }}>
      <StackHeader title={band.name} />
      <Screen scroll>
        <Txt variant="muted">
          {band.city}, {band.country}
        </Txt>
        {band.owner ? <Badge tone="neutral" label={`Owned by ${band.owner.name}`} /> : null}
        <View style={{ flexDirection: "row", flexWrap: "wrap", gap: 4 }}>
          {band.genres.map((g) => (g?.name ? <Chip key={g.name} label={g.name} /> : null))}
        </View>
        {band.description ? <Txt variant="body">{band.description}</Txt> : null}

        {isMember && !isOwner ? (
          <Button title="Leave this band" variant="danger" onPress={confirmLeave} />
        ) : null}

        <View
          style={{
            flexDirection: "row",
            gap: spacing.sm,
            flexWrap: "wrap",
            marginTop: spacing.xs,
          }}
        >
          {tabs.map((t) => (
            <Button
              key={t.value}
              title={t.label}
              variant={tab === t.value ? "primary" : "outline"}
              onPress={() => (t.value === "manage" ? handleOpenManage() : setTab(t.value))}
            />
          ))}
        </View>

        {tab === "overview" ? (
          <View style={{ gap: spacing.sm }}>
            <SectionTitle>Members</SectionTitle>
            {band.members.map((m) =>
              m ? (
                <Card key={m.id}>
                  <Txt variant="bodyStrong">{m.user.name}</Txt>
                  <Txt variant="faint">{m.role}</Txt>
                  <Txt variant="muted">
                    {m.instruments?.map((i) => i?.name).filter(Boolean).join(", ")}
                  </Txt>
                </Card>
              ) : null,
            )}

            <SectionTitle>Open positions</SectionTitle>
            {band.openPositions.filter((p) => p && !p.filled).length === 0 ? (
              <EmptyState>No open positions right now.</EmptyState>
            ) : null}
            {band.openPositions
              .filter((p) => p && !p.filled)
              .map((position) =>
                position ? (
                  <Card key={position.id}>
                    <Txt variant="bodyStrong">{position.instrument.name}</Txt>
                    {position.description ? (
                      <Txt variant="muted">{position.description}</Txt>
                    ) : null}
                    {isMember ? (
                      <Badge tone="neutral" label="You're already in this band" />
                    ) : joinPositionId === position.id ? (
                      <View style={{ gap: spacing.sm }}>
                        <Field
                          placeholder="Message to the band (optional)"
                          value={joinMessage}
                          onChangeText={setJoinMessage}
                          maxLength={FIELD_MAX.message}
                          multiline
                        />
                        <View style={{ flexDirection: "row", gap: spacing.sm }}>
                          <Button
                            title={joining ? "Sending…" : "Send request"}
                            style={{ flex: 1 }}
                            onPress={() => handleJoinRequest(position.id)}
                          />
                          <Button
                            title="Cancel"
                            variant="outline"
                            style={{ flex: 1 }}
                            onPress={() => setJoinPositionId(null)}
                          />
                        </View>
                      </View>
                    ) : (
                      <Button
                        title="Request to join"
                        onPress={() => setJoinPositionId(position.id)}
                      />
                    )}
                  </Card>
                ) : null,
              )}
          </View>
        ) : null}

        {tab === "chat" && isMember ? <BandChat bandId={id} /> : null}

        {tab === "manage" && isOwner ? (
          <View style={{ gap: spacing.sm }}>
            <SectionTitle>Open positions</SectionTitle>
            {band.openPositions.map((position) =>
              position ? (
                <Card key={position.id}>
                  <View style={{ flexDirection: "row", alignItems: "center", gap: spacing.sm }}>
                    <Txt variant="bodyStrong">{position.instrument.name}</Txt>
                    <Badge
                      tone={position.filled ? "success" : "accent"}
                      label={position.filled ? "filled" : "open"}
                    />
                  </View>
                  {position.description ? <Txt variant="muted">{position.description}</Txt> : null}
                  {!position.filled ? (
                    <Button
                      title={findMembersFor === position.id ? "Hide candidates" : "Find members"}
                      variant="outline"
                      onPress={() =>
                        setFindMembersFor(
                          findMembersFor === position.id ? null : position.id,
                        )
                      }
                    />
                  ) : null}
                  {findMembersFor === position.id ? (
                    <View style={{ gap: spacing.sm, marginTop: 4 }}>
                      {recommendedLoading ? <EmptyState>Searching…</EmptyState> : null}
                      {recommendedData?.recommendUser.map((candidate) => (
                        <Card key={candidate.id} style={{ backgroundColor: undefined }}>
                          <Txt variant="bodyStrong">
                            {candidate.name} — {candidate.city}, {candidate.country}
                          </Txt>
                          <View style={{ flexDirection: "row", flexWrap: "wrap", gap: 4 }}>
                            {candidate.instruments.map((i) =>
                              i?.name ? <Chip key={i.name} label={i.name} /> : null,
                            )}
                          </View>
                          {invitingCandidateId === candidate.id ? (
                            <View style={{ gap: spacing.sm }}>
                              <Field
                                placeholder="Role you're offering"
                                value={inviteRole}
                                onChangeText={setInviteRole}
                                maxLength={FIELD_MAX.role}
                              />
                              <Button
                                title={inviting ? "Sending…" : "Send invitation"}
                                onPress={() => handleInvite(position.id, candidate.id)}
                              />
                              <Button
                                title="Cancel"
                                variant="outline"
                                onPress={() => setInvitingCandidateId(null)}
                              />
                            </View>
                          ) : (
                            <Button
                              title="Invite"
                              onPress={() => {
                                setInvitingCandidateId(candidate.id);
                                setInviteRole(position.instrument.name ?? "");
                              }}
                            />
                          )}
                        </Card>
                      ))}
                    </View>
                  ) : null}
                </Card>
              ) : null,
            )}

            <Card>
              <Txt variant="label">Open a new position</Txt>
              <Field
                placeholder="Instrument"
                value={newPositionInstrument}
                onChangeText={setNewPositionInstrument}
              />
              <Field
                placeholder="Description"
                value={newPositionDescription}
                onChangeText={setNewPositionDescription}
                maxLength={FIELD_MAX.positionDescription}
              />
              <Button title="Add position" onPress={handleCreatePosition} />
            </Card>

            <SectionTitle>Join requests &amp; invitations</SectionTitle>
            {(jrData?.bandJoinRequests?.length ?? 0) === 0 ? (
              <EmptyState>No join requests or invitations yet.</EmptyState>
            ) : null}
            {jrData?.bandJoinRequests?.map((request) => {
              const requestId = request?.id;
              if (!request || !requestId) return null;
              return (
                <Card key={requestId}>
                  <View style={{ flexDirection: "row", alignItems: "center", gap: spacing.sm, flexWrap: "wrap" }}>
                    <Txt variant="bodyStrong">
                      {request.invitedByBand
                        ? `You invited ${request.user?.name}${request.proposedRole ? ` as ${request.proposedRole}` : ""}`
                        : `${request.user?.name} wants to join`}
                    </Txt>
                    <Badge tone={statusTone[request.status ?? "PENDING"] ?? "neutral"} label={request.status} />
                  </View>
                  {request.message ? <Txt variant="muted">{request.message}</Txt> : null}
                  <View style={{ flexDirection: "row", flexWrap: "wrap", gap: 4 }}>
                    {request.interestedInstruments?.map((i) =>
                      i?.name ? <Chip key={i.name} label={i.name} /> : null,
                    )}
                  </View>
                  {request.status === "PENDING" && request.invitedByBand ? (
                    <Button
                      title="Cancel invitation"
                      variant="outline"
                      onPress={() => handleCancelInvite(requestId)}
                    />
                  ) : null}
                  {request.status === "PENDING" && !request.invitedByBand ? (
                    acceptingId === requestId ? (
                      <View style={{ gap: spacing.sm }}>
                        <Field
                          placeholder="Role in the band"
                          value={bandRole}
                          onChangeText={setBandRole}
                          maxLength={FIELD_MAX.role}
                        />
                        <Button title="Confirm" onPress={() => handleAccept(requestId)} />
                      </View>
                    ) : (
                      <View style={{ flexDirection: "row", gap: spacing.sm }}>
                        <Button title="Accept" style={{ flex: 1 }} onPress={() => setAcceptingId(requestId)} />
                        <Button
                          title="Reject"
                          variant="danger"
                          style={{ flex: 1 }}
                          onPress={() => handleReject(requestId)}
                        />
                      </View>
                    )
                  ) : null}
                </Card>
              );
            })}

            <Divider />
            <SectionTitle>Members</SectionTitle>
            {band.members.map((m) =>
              m ? (
                <View
                  key={m.id}
                  style={{
                    flexDirection: "row",
                    alignItems: "center",
                    justifyContent: "space-between",
                    gap: spacing.sm,
                  }}
                >
                  <Txt variant="body" style={{ flex: 1 }}>
                    {m.user.name} — {m.role}
                  </Txt>
                  {m.user.id !== user?.id ? (
                    <Button
                      title="Remove"
                      variant="danger"
                      onPress={() => confirmRemoveMember(m.id, m.user.name)}
                    />
                  ) : null}
                </View>
              ) : null,
            )}
          </View>
        ) : null}
      </Screen>
    </View>
  );
}
