import React, { useState } from "react";
import { describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import LineupReview, { initialSlots, leaveOpen, lineupOf, nextChoice, ReviewSlot, swap } from "./LineupReview";

const person = (id: string, name: string) => ({
  id,
  name,
  city: "Auckland",
  region: "Auckland",
  country: "New Zealand",
  instruments: [{ name: "Drums" }],
});

const dan = person("1", "Dan");
const dee = person("2", "Dee");
const kai = person("3", "Kai");

// Two drum slots sharing the same pool of drummers.
const proposal = [
  { instrument: "Drums", first: dan, alternatives: [kai] },
  { instrument: "Drums", first: dee, alternatives: [kai] },
  { instrument: "Vocals", first: null, alternatives: [] },
];

describe("lineup review state", () => {
  it("starts each slot on its proposed musician", () => {
    const slots = initialSlots(proposal);
    expect(lineupOf(slots)).toEqual([
      { instrument: "Drums", userId: "1" },
      { instrument: "Drums", userId: "2" },
      { instrument: "Vocals" },
    ]);
  });

  it("swaps to the next musician not already chosen for another slot", () => {
    let slots = swap(initialSlots(proposal), 0);
    expect(lineupOf(slots)[0]).toEqual({ instrument: "Drums", userId: "3" });
    // Kai is now taken by slot 0, so slot 1 has nobody else to swap to.
    expect(nextChoice(slots, 1)).toBeNull();
    slots = swap(slots, 0);
    expect(lineupOf(slots)[0]).toEqual({ instrument: "Drums", userId: "1" });
  });

  it("can leave a slot open and choose someone again", () => {
    let slots: ReviewSlot[] = leaveOpen(initialSlots(proposal), 0);
    expect(lineupOf(slots)[0]).toEqual({ instrument: "Drums" });
    slots = swap(slots, 0);
    expect(lineupOf(slots)[0]).toEqual({ instrument: "Drums", userId: "1" });
  });
});

function Harness() {
  const [slots, setSlots] = useState(initialSlots(proposal));
  return <LineupReview slots={slots} onChange={setSlots} />;
}

describe("LineupReview", () => {
  it("shows proposals, swaps on click, and explains empty slots", async () => {
    render(<Harness />);
    expect(screen.getByText("Dan")).toBeTruthy();
    expect(screen.getByText(/Nobody is available right now/)).toBeTruthy();

    await userEvent.click(screen.getAllByRole("button", { name: "Swap" })[0]);

    expect(screen.queryByText("Dan")).toBeNull();
    expect(screen.getByText("Kai")).toBeTruthy();
  });
});
