import { ApolloClient, HttpLink, InMemoryCache, split } from "@apollo/client";
import { GraphQLWsLink } from "@apollo/client/link/subscriptions";
import { getMainDefinition } from "@apollo/client/utilities";
import { createClient } from "graphql-ws";
import { httpUrl, wsUrl } from "@/config/server";

// Mirrors bandform-web/frontend/main.tsx. HTTP for queries/mutations (the
// session cookie rides along via the native cookie store — RN's fetch persists
// and re-sends it, same effect as credentials:"include" in the browser), WS for
// subscriptions. Subscriptions authenticate with a per-subscription ticket
// (issueWsTicket), so the socket itself needs no auth params.
export function createApolloClient(origin: string): ApolloClient {
  const httpLink = new HttpLink({
    uri: httpUrl(origin),
    credentials: "include",
  });

  const wsLink = new GraphQLWsLink(
    createClient({
      url: wsUrl(origin),
      // RN provides a global WebSocket; graphql-ws uses it directly.
    }),
  );

  const splitLink = split(
    ({ query }) => {
      const definition = getMainDefinition(query);
      return (
        definition.kind === "OperationDefinition" &&
        definition.operation === "subscription"
      );
    },
    wsLink,
    httpLink,
  );

  return new ApolloClient({
    link: splitLink,
    cache: new InMemoryCache({
      typePolicies: {
        Band: {
          fields: {
            members: { merge: false },
            joinRequests: { merge: false },
            openPositions: { merge: false },
          },
        },
      },
    }),
  });
}
