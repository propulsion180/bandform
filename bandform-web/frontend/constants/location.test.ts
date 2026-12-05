import { describe, expect, it } from "vitest";
import { formatLocation } from "./location";

describe("formatLocation", () => {
  it("includes a region that differs from the city", () => {
    expect(formatLocation({ city: "North Shore", region: "Auckland", country: "New Zealand" })).toBe(
      "North Shore, Auckland, New Zealand"
    );
  });

  it("skips a region that repeats the city", () => {
    expect(formatLocation({ city: "Auckland", region: "auckland", country: "New Zealand" })).toBe("Auckland, New Zealand");
  });

  it("skips a missing region", () => {
    expect(formatLocation({ city: "Hamilton", region: null, country: "New Zealand" })).toBe("Hamilton, New Zealand");
  });
});
