import { describe, expect, it } from "vitest";
import { timeLeft } from "./time";

const NOW = Date.parse("2026-12-05T12:00:00Z");

describe("timeLeft", () => {
  it("counts minutes, hours, then days", () => {
    expect(timeLeft("2026-12-05T12:34:10Z", NOW)).toBe("35m left");
    expect(timeLeft("2026-12-07T11:30:00Z", NOW)).toBe("47h left");
    expect(timeLeft("2026-12-09T12:00:00Z", NOW)).toBe("4d left");
  });

  it("handles a lapsed or missing deadline", () => {
    expect(timeLeft("2026-12-05T11:00:00Z", NOW)).toBe("expired");
    expect(timeLeft(null, NOW)).toBeNull();
  });

  it("reads the server's microsecond timestamps", () => {
    expect(timeLeft("2026-12-05T13:00:00.123456Z", NOW)).toBe("1h left");
  });
});
