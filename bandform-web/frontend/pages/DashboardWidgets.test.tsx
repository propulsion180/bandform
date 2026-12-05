import React from "react";
import { describe, expect, it, vi } from "vitest";
import { render } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";

const refetch = vi.hoisted(() => vi.fn());
const auth = vi.hoisted(() => ({ user: { id: "4", bandMemberships: [] as { band: { id: string } }[] } }));

vi.mock("@apollo/client/react", () => ({
  useQuery: () => ({ data: { recommendBand: [] }, loading: false, refetch }),
}));
vi.mock("../auth/AuthContext", () => ({ useAuth: () => auth }));
vi.mock("../windows/WindowManagerContext", () => ({ useOpenBandWindow: () => () => {} }));

import { RecommendedBandsWidget } from "./DashboardWidgets";

const renderWidget = () =>
  render(
    <MemoryRouter>
      <RecommendedBandsWidget />
    </MemoryRouter>
  );

describe("RecommendedBandsWidget", () => {
  it("refetches recommendations when the user's bands change, and only then", () => {
    refetch.mockClear();
    auth.user = { id: "4", bandMemberships: [] };
    const { rerender } = renderWidget();
    expect(refetch).not.toHaveBeenCalled(); // the first load is the query itself

    auth.user = { id: "4", bandMemberships: [{ band: { id: "5" } }] }; // joined a band
    rerender(
      <MemoryRouter>
        <RecommendedBandsWidget />
      </MemoryRouter>
    );
    expect(refetch).toHaveBeenCalledTimes(1);

    auth.user = { id: "4", bandMemberships: [{ band: { id: "5" } }] }; // same bands, new object
    rerender(
      <MemoryRouter>
        <RecommendedBandsWidget />
      </MemoryRouter>
    );
    expect(refetch).toHaveBeenCalledTimes(1);
  });
});
