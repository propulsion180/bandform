import React, { useEffect, useMemo, useState } from "react";
import { View } from "react-native";
import { useRouter } from "expo-router";
import { useApolloClient, useQuery } from "@apollo/client/react";
import { GET_BANDS, GET_RECOMMENDED_BANDS } from "@/graphql/queries";
import {
  Badge,
  Button,
  Card,
  Chip,
  EmptyState,
  Field,
  Screen,
  Segmented,
  Txt,
} from "@/components/ui";
import { useTheme } from "@/theme/theme";

const PAGE_SIZE = 12;

export default function Discover() {
  const client = useApolloClient();
  const router = useRouter();
  const { spacing } = useTheme();
  const [tab, setTab] = useState<"bands" | "recommended">("bands");
  const [filter, setFilter] = useState("");
  const [visible, setVisible] = useState(PAGE_SIZE);

  const { data: bandsData, loading: bandsLoading } = useQuery(GET_BANDS, {
    skip: tab !== "bands",
    fetchPolicy: "cache-first",
  });

  const { data: recData, loading: recLoading } = useQuery(GET_RECOMMENDED_BANDS, {
    variables: {
      withinCity: false,
      withinCountry: true,
      sameGenre: true,
      locGenreWeight: 0,
    },
    skip: tab !== "recommended",
    fetchPolicy: "cache-first",
  });

  useEffect(() => {
    return () => {
      client.cache.evict({ fieldName: "bands" });
      client.cache.evict({ fieldName: "recommendBand" });
      client.cache.gc();
    };
  }, [client]);

  const bands =
    tab === "bands" ? bandsData?.bands ?? [] : recData?.recommendBand ?? [];
  const loading = tab === "bands" ? bandsLoading : recLoading;

  const filtered = useMemo(() => {
    const needle = filter.trim().toLowerCase();
    if (!needle) return bands;
    return bands.filter(
      (b) =>
        b.name.toLowerCase().includes(needle) ||
        b.city?.toLowerCase().includes(needle) ||
        b.genres.some((g) => g?.name?.toLowerCase().includes(needle)),
    );
  }, [bands, filter]);

  return (
    <Screen scroll>
      <Txt variant="title">Discover</Txt>
      <Segmented
        value={tab}
        onChange={(t) => {
          setTab(t);
          setVisible(PAGE_SIZE);
        }}
        options={[
          { value: "bands", label: "All bands" },
          { value: "recommended", label: "Recommended" },
        ]}
      />
      <Field
        placeholder="Filter by name, city, or genre"
        value={filter}
        onChangeText={setFilter}
        autoCapitalize="none"
      />

      {loading ? <EmptyState>Loading bands…</EmptyState> : null}
      {!loading && filtered.length === 0 ? (
        <EmptyState>No bands found.</EmptyState>
      ) : null}

      <View style={{ gap: spacing.sm }}>
        {filtered.slice(0, visible).map((band) => {
          const open = band.openPositions.filter((p) => p && !p.filled).length;
          return (
            <Card
              key={band.id}
              onPress={() =>
                router.push({ pathname: "/band/[id]", params: { id: band.id } })
              }
            >
              <Txt variant="bodyStrong">{band.name}</Txt>
              <Txt variant="muted">
                {band.city}, {band.country}
              </Txt>
              <View style={{ flexDirection: "row", flexWrap: "wrap", gap: 4, marginVertical: 2 }}>
                {band.genres.map((g) =>
                  g?.name ? <Chip key={g.name} label={g.name} /> : null,
                )}
              </View>
              <Badge
                tone="accent"
                label={`${open} open position${open === 1 ? "" : "s"}`}
              />
            </Card>
          );
        })}
      </View>

      {visible < filtered.length ? (
        <Button
          title="Load more"
          variant="outline"
          onPress={() => setVisible((v) => v + PAGE_SIZE)}
        />
      ) : null}
    </Screen>
  );
}
