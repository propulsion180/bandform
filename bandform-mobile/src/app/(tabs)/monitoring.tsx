import React from "react";
import { View } from "react-native";
import { useQuery } from "@apollo/client/react";
import { SYSTEM_METRICS } from "@/graphql/queries";
import { Card, EmptyState, ErrorText, Screen, SectionTitle, Txt } from "@/components/ui";
import { useTheme } from "@/theme/theme";

function bytes(n: number): string {
  if (n <= 0) return "0 B";
  const units = ["B", "KB", "MB", "GB", "TB"];
  const i = Math.min(units.length - 1, Math.floor(Math.log(n) / Math.log(1024)));
  return `${(n / Math.pow(1024, i)).toFixed(1)} ${units[i]}`;
}

function pct(load: number): string {
  return load < 0 ? "n/a" : `${(load * 100).toFixed(1)}%`;
}

function duration(ms: number): string {
  const s = Math.floor(ms / 1000);
  const d = Math.floor(s / 86400);
  const h = Math.floor((s % 86400) / 3600);
  const m = Math.floor((s % 3600) / 60);
  if (d > 0) return `${d}d ${h}h ${m}m`;
  if (h > 0) return `${h}h ${m}m`;
  return `${m}m ${s % 60}s`;
}

function Metric({
  value,
  label,
  sub,
}: {
  value: React.ReactNode;
  label: string;
  sub?: string;
}) {
  return (
    <Card style={{ flexGrow: 1, flexBasis: "46%", minWidth: 140 }}>
      <Txt variant="title">{value}</Txt>
      <Txt variant="label">{label}</Txt>
      {sub ? <Txt variant="faint">{sub}</Txt> : null}
    </Card>
  );
}

function Grid({ children }: { children: React.ReactNode }) {
  return (
    <View style={{ flexDirection: "row", flexWrap: "wrap", gap: 8 }}>{children}</View>
  );
}

export default function Monitoring() {
  const { spacing } = useTheme();
  const { data, loading, error } = useQuery(SYSTEM_METRICS, { pollInterval: 5000 });

  if (loading && !data) return <Screen><EmptyState>Loading metrics…</EmptyState></Screen>;
  if (error)
    return (
      <Screen>
        <ErrorText>Could not load metrics: {error.message}</ErrorText>
      </Screen>
    );
  if (!data) return null;

  const m = data.systemMetrics;
  const errorRate = m.graphqlRequests > 0 ? (m.graphqlErrors / m.graphqlRequests) * 100 : 0;

  return (
    <Screen scroll contentStyle={{ gap: spacing.sm }}>
      <Txt variant="title">Monitoring</Txt>
      <Txt variant="faint">Auto-refreshing every 5s.</Txt>

      <SectionTitle>System &amp; JVM</SectionTitle>
      <Grid>
        <Metric value={pct(m.systemCpuLoad)} label="System CPU" sub={`${m.availableProcessors} cores`} />
        <Metric value={pct(m.processCpuLoad)} label="Process CPU" />
        <Metric value={bytes(m.heapUsed)} label="Heap used" sub={`of ${bytes(m.heapMax)}`} />
        <Metric value={bytes(m.nonHeapUsed)} label="Non-heap used" />
        <Metric
          value={bytes(m.systemMemoryTotal - m.systemMemoryFree)}
          label="System memory"
          sub={`of ${bytes(m.systemMemoryTotal)}`}
        />
        <Metric value={bytes(m.diskFree)} label="Disk free" sub={`of ${bytes(m.diskTotal)}`} />
        <Metric value={m.threadCount} label="Threads" sub={`peak ${m.peakThreadCount}, ${m.daemonThreadCount} daemon`} />
        <Metric value={m.gcCount} label="GC collections" sub={`${m.gcTimeMs} ms total`} />
        <Metric value={duration(m.uptimeMs)} label="Uptime" sub={`since ${new Date(m.startTime).toLocaleString()}`} />
      </Grid>

      <SectionTitle>Database</SectionTitle>
      <Grid>
        <Metric value={m.dbReachable ? "Up" : "Down"} label="Reachability" />
        <Metric value={m.dbPoolActive ?? "-"} label="Pool active" sub={`max ${m.dbPoolMax ?? "-"}`} />
        <Metric value={m.dbPoolIdle ?? "-"} label="Pool idle" />
        <Metric value={m.dbPoolPending ?? "-"} label="Awaiting connection" />
        <Metric value={m.dbPoolTotal ?? "-"} label="Pool total" />
      </Grid>

      <SectionTitle>Traffic (since startup)</SectionTitle>
      <Grid>
        <Metric value={m.graphqlRequests} label="GraphQL requests" />
        <Metric value={m.graphqlErrors} label="Error responses" sub={`${errorRate.toFixed(1)}% error rate`} />
        <Metric value={`${m.graphqlAvgLatencyMs.toFixed(1)} ms`} label="Avg latency" />
      </Grid>

      <SectionTitle>App &amp; Security</SectionTitle>
      <Grid>
        <Metric value={m.totalUsers} label="Users" />
        <Metric value={m.activeSessions} label="Active sessions" />
        <Metric value={m.lockedAccounts} label="Locked accounts" />
        <Metric value={m.usersWithFailedLogins} label="Users w/ failed logins" />
        <Metric value={m.totalBands} label="Bands" />
        <Metric value={m.openPositions} label="Open positions" />
        <Metric value={m.pendingJoinRequests} label="Pending requests" />
        <Metric value={m.totalMessages} label="Messages" />
      </Grid>

      <SectionTitle>Recent logins</SectionTitle>
      {m.recentLogins.length === 0 ? (
        <EmptyState>No logins recorded yet.</EmptyState>
      ) : (
        m.recentLogins.map((r) => (
          <Card key={r.userId}>
            <Txt variant="bodyStrong">{r.name}</Txt>
            <Txt variant="faint">
              {(r.ip ?? "-") + "  ·  " + (r.country ?? "-")}
            </Txt>
            <Txt variant="faint">{r.at ? new Date(r.at).toLocaleString() : "-"}</Txt>
          </Card>
        ))
      )}
    </Screen>
  );
}
