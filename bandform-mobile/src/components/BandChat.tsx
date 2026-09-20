import React, { useEffect, useRef, useState } from "react";
import { ScrollView, View } from "react-native";
import {
  useMutation,
  useQuery,
  useSubscription,
} from "@apollo/client/react";
import { GET_BAND_MESSAGES } from "@/graphql/queries";
import { ISSUE_WS_TICKET, SEND_MESSAGE } from "@/graphql/mutations";
import { BAND_MESSAGE_ADDED } from "@/graphql/subscriptions";
import { GetBandMessagesQuery } from "@/gql/graphql";
import { useAuth } from "@/auth/AuthContext";
import { Button, EmptyState, Txt } from "@/components/ui";
import { FIELD_MAX } from "@/constants/validation";
import { useTheme } from "@/theme/theme";
import { TextInput } from "react-native";

type ChatMessage = GetBandMessagesQuery["bandMessages"][number];

export default function BandChat({ bandId }: { bandId: string }) {
  const { user } = useAuth();
  const { palette, radius, fontFamily, spacing } = useTheme();
  const [body, setBody] = useState("");
  const [liveMessages, setLiveMessages] = useState<ChatMessage[]>([]);
  const [ticket, setTicket] = useState<string | null>(null);
  const scrollRef = useRef<ScrollView>(null);

  const { data, loading } = useQuery(GET_BAND_MESSAGES, {
    variables: { bandId, limit: 50 },
  });

  const [issueWsTicket] = useMutation(ISSUE_WS_TICKET);

  useEffect(() => {
    issueWsTicket().then(({ data: ticketData }) => {
      if (ticketData?.issueWsTicket) setTicket(ticketData.issueWsTicket);
    });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [bandId]);

  useSubscription(BAND_MESSAGE_ADDED, {
    variables: { bandId, ticket: ticket ?? "" },
    skip: !ticket,
    onData: ({ data: subData }) => {
      const message = subData.data?.messageAdded;
      if (message) setLiveMessages((current) => [...current, message]);
    },
    onError: (error) => {
      console.error("Band chat subscription error:", error);
    },
  });

  const [sendMessage, { loading: sending }] = useMutation(SEND_MESSAGE);

  const history = data?.bandMessages ?? [];
  const allMessages = [...history, ...liveMessages];

  useEffect(() => {
    scrollRef.current?.scrollToEnd({ animated: true });
  }, [allMessages.length]);

  const handleSend = async () => {
    if (!body.trim()) return;
    await sendMessage({ variables: { bandId, body } });
    setBody("");
  };

  if (loading) return <EmptyState>Loading chat…</EmptyState>;

  return (
    <View style={{ gap: spacing.sm }}>
      <ScrollView
        ref={scrollRef}
        style={{
          maxHeight: 380,
          borderWidth: 1,
          borderColor: palette.border,
          borderRadius: radius.sm,
          backgroundColor: palette.bg,
        }}
        contentContainerStyle={{ padding: spacing.sm, gap: spacing.xs }}
        onContentSizeChange={() => scrollRef.current?.scrollToEnd({ animated: false })}
      >
        {allMessages.length === 0 ? (
          <EmptyState>No messages yet. Say hello.</EmptyState>
        ) : null}
        {allMessages.map((m) => {
          const own = m.sender.id === user?.id;
          return (
            <View
              key={m.id}
              style={{
                alignSelf: own ? "flex-end" : "flex-start",
                maxWidth: "82%",
                backgroundColor: own ? palette.accent2Muted : palette.surface,
                borderColor: palette.border,
                borderWidth: 1,
                borderRadius: radius.sm,
                paddingVertical: 6,
                paddingHorizontal: 10,
              }}
            >
              <Txt variant="faint" color={own ? palette.accent2 : palette.textFaint}>
                {m.sender.name}
              </Txt>
              <Txt variant="body">{m.body}</Txt>
            </View>
          );
        })}
      </ScrollView>

      <View style={{ flexDirection: "row", gap: spacing.sm, alignItems: "center" }}>
        <TextInput
          placeholder="Message the band…"
          placeholderTextColor={palette.textFaint}
          value={body}
          onChangeText={setBody}
          maxLength={FIELD_MAX.chatBody}
          onSubmitEditing={handleSend}
          style={{
            flex: 1,
            backgroundColor: palette.surface,
            borderColor: palette.border,
            borderWidth: 1,
            borderRadius: radius.sm,
            paddingHorizontal: spacing.md,
            paddingVertical: 10,
            color: palette.text,
            fontFamily: fontFamily.body,
            fontSize: 15,
          }}
        />
        <Button title="Send" onPress={handleSend} disabled={sending || !body.trim()} />
      </View>
    </View>
  );
}
