import React from "react";
import { Redirect } from "expo-router";
import { useAuth } from "@/auth/AuthContext";
import { Loading } from "@/components/ui";

export default function Index() {
  const { user, loading } = useAuth();
  if (loading) return <Loading label="Loading…" />;
  return <Redirect href={user ? "/(tabs)/discover" : "/landing"} />;
}
