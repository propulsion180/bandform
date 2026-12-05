import { describe, expect, it } from "vitest";
import { describeResult } from "./BandCreator";

describe("describeResult", () => {
  it("counts only the musicians added besides the creator", () => {
    expect(describeResult(3, 1)).toBe("2 musicians added plus you, 1 position still open.");
  });

  it("uses singular forms", () => {
    expect(describeResult(2, 2)).toBe("1 musician added plus you, 2 positions still open.");
  });

  it("handles a fully filled band", () => {
    expect(describeResult(4, 0)).toBe("3 musicians added plus you, every position filled.");
  });

  it("handles nobody matched", () => {
    expect(describeResult(1, 2)).toBe("No musicians matched yet, so it's just you for now, 2 positions still open.");
    expect(describeResult(1, 0)).toBe("Band created with just you.");
  });
});
