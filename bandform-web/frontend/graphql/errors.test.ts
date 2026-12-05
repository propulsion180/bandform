import { describe, expect, it } from "vitest";
import { CombinedGraphQLErrors } from "@apollo/client/errors";
import { friendlyError } from "./errors";

function gqlError(message: string, classification: string) {
  return new CombinedGraphQLErrors({ errors: [{ message, extensions: { classification } }] });
}

describe("friendlyError", () => {
  it("shows the server's message for validation errors", () => {
    expect(friendlyError(gqlError("Versatility weight must be between 0 and 10.", "BAD_REQUEST"))).toBe(
      "Versatility weight must be between 0 and 10."
    );
  });

  it("hides internal error details", () => {
    expect(friendlyError(gqlError("INTERNAL_ERROR for 1234-abcd", "INTERNAL_ERROR"))).toBe(
      "Something went wrong. Please try again."
    );
  });

  it("explains permission errors", () => {
    expect(friendlyError(gqlError("Forbidden", "FORBIDDEN"))).toBe("You don't have permission to do that.");
  });

  it("explains network failures", () => {
    expect(friendlyError(new TypeError("Failed to fetch"))).toBe(
      "Couldn't reach the server. Check your connection and try again."
    );
  });

  it("uses the caller's fallback for anything else", () => {
    expect(friendlyError(new Error("boom"), "Could not create the band.")).toBe("Could not create the band.");
  });
});
