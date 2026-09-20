import React, { useEffect, useState } from "react";
import { Pressable, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import {
  useApolloClient,
  useMutation,
  useSubscription,
} from "@apollo/client/react";
import { ISSUE_WS_TICKET } from "@/graphql/mutations";
import { NOTIFICATIONS } from "@/graphql/subscriptions";
import { useAuth } from "@/auth/AuthContext";
import { useTheme } from "@/theme/theme";
import { Txt } from "./ui";

type Toast = { id: string; message: string };

const TOAST_LIFETIME_MS = 6000;

// Ported from bandform-web/frontend/components/NotificationListener.tsx: opens a
// ticketed WS subscription, shows a transient toast per notification, and evicts
// + refetches the queries a notification can invalidate.
export default function NotificationListener() {
  const { user } = useAuth();
  const client = useApolloClient();
  const insets = useSafeAreaInsets();
  const { palette, radius, spacing } = useTheme();
  const [ticket, setTicket] = useState<string | null>(null);
  const [toasts, setToasts] = useState<Toast[]>([]);

  const [issueWsTicket] = useMutation(ISSUE_WS_TICKET);

  useEffect(() => {
    if (!user) {
      setTicket(null);
      return;
    }
    issueWsTicket().then(({ data }) => {
      if (data?.issueWsTicket) setTicket(data.issueWsTicket);
    });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [user?.id]);

  useSubscription(NOTIFICATIONS, {
    variables: { ticket: ticket ?? "" },
    skip: !ticket,
    onData: ({ data }) => {
      const notification = data.data?.notifications;
      if (!notification) return;

      client.cache.evict({ fieldName: "bandJoinRequests" });
      client.cache.evict({ fieldName: "userJoinRequests" });
      client.cache.evict({ fieldName: "band" });
      client.cache.evict({ fieldName: "me" });
      client.cache.gc();
      // Refetch whatever is currently mounted; the eviction above forces any
      // unmounted query (userJoinRequests / bandJoinRequests / band / me) to hit
      // the network on its next mount. Using "active" avoids Apollo's "unknown
      // query in refetchQueries.include" warning for screens not on-screen.
      client.refetchQueries({ include: "active" });

      setToasts((current) => [
        ...current,
        { id: notification.id, message: notification.message },
      ]);
      setTimeout(() => {
        setToasts((current) => current.filter((t) => t.id !== notification.id));
      }, TOAST_LIFETIME_MS);
    },
    onError: (error) => {
      console.error("Notification subscription error:", error);
    },
  });

  if (toasts.length === 0) return null;

  return (
    <View
      pointerEvents="box-none"
      style={{
        position: "absolute",
        top: insets.top + 8,
        left: 0,
        right: 0,
        alignItems: "center",
        gap: spacing.xs,
        zIndex: 1000,
      }}
    >
      {toasts.map((toast) => (
        <Pressable
          key={toast.id}
          onPress={() =>
            setToasts((current) => current.filter((t) => t.id !== toast.id))
          }
          style={{
            maxWidth: "92%",
            backgroundColor: palette.accent,
            borderRadius: radius.sm,
            paddingVertical: 10,
            paddingHorizontal: spacing.md,
            shadowColor: "#000",
            shadowOpacity: 0.25,
            shadowRadius: 6,
            shadowOffset: { width: 0, height: 2 },
            elevation: 4,
          }}
        >
          <Txt color={palette.accentContrast} variant="bodyStrong">
            {toast.message}
          </Txt>
        </Pressable>
      ))}
    </View>
  );
}
