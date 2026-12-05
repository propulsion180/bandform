import { describe, expect, it } from "vitest";
import { describeAutoResult, formatSupply } from "./BandCreator";

describe("describeAutoResult", () => {
  it("reports invitations with the reply window and open positions", () => {
    expect(describeAutoResult(2, 1, "48 hours")).toBe("2 invitations sent (48 hours to reply), 1 position open.");
  });

  it("uses singular forms", () => {
    expect(describeAutoResult(1, 0, "48 hours")).toBe("1 invitation sent (48 hours to reply).");
    expect(describeAutoResult(0, 1, "48 hours")).toBe("1 position open.");
  });

  it("handles a band of just the creator", () => {
    expect(describeAutoResult(0, 0, "48 hours")).toBe("Your band is ready. It's just you for now.");
  });
});

describe("formatSupply", () => {
  it("lists counts from nearest to anywhere", () => {
    expect(formatSupply({ instrument: "Drums", city: 0, region: 1, country: 2, anywhere: 3 })).toBe(
      "Drums: 0 in your city · 1 in your region · 2 in your country · 3 anywhere"
    );
  });

  it("leaves out the region when none was given", () => {
    expect(formatSupply({ instrument: "Bass", city: 1, region: null, country: 1, anywhere: 4 })).toBe(
      "Bass: 1 in your city · 1 in your country · 4 anywhere"
    );
  });
});
