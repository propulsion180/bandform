import React from "react";
import { describe, expect, it, vi } from "vitest";
import { render } from "@testing-library/react";

// Drive useQuery(GET_ME) by hand so we can step through the render where the
// query has finished but the result hasn't been copied into `user` yet.
const queryState = vi.hoisted(() => ({ current: { loading: true, data: undefined as unknown } }));
vi.mock("@apollo/client/react", () => ({
  useQuery: () => ({ ...queryState.current, refetch: vi.fn() }),
}));

import { AuthProvider, useAuth } from "./AuthContext";

const seen: Array<{ loading: boolean; signedIn: boolean }> = [];
function Probe() {
  const { loading, user } = useAuth();
  seen.push({ loading, signedIn: user !== null });
  return null;
}

describe("AuthProvider", () => {
  it("never reports a signed-in user as signed out while `me` is being applied", () => {
    seen.length = 0;
    queryState.current = { loading: true, data: undefined };
    const { rerender } = render(
      <AuthProvider>
        <Probe />
      </AuthProvider>
    );

    queryState.current = { loading: false, data: { me: { id: "4", name: "Sam Seeker", role: "NORMAL" } } };
    rerender(
      <AuthProvider>
        <Probe />
      </AuthProvider>
    );

    // The bug: a render with loading=false and no user, which made App.tsx redirect to /login.
    expect(seen.some((s) => !s.loading && !s.signedIn)).toBe(false);
    expect(seen[seen.length - 1]).toEqual({ loading: false, signedIn: true });
  });

  it("finishes loading as signed out when there is no session", () => {
    seen.length = 0;
    queryState.current = { loading: false, data: undefined };
    render(
      <AuthProvider>
        <Probe />
      </AuthProvider>
    );

    expect(seen[seen.length - 1]).toEqual({ loading: false, signedIn: false });
  });
});
