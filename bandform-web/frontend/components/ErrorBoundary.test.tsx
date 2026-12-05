import React from "react";
import { describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import ErrorBoundary from "./ErrorBoundary";

let shouldThrow = true;
function Flaky() {
  if (shouldThrow) throw new Error("render failed");
  return <p>Window content</p>;
}

describe("ErrorBoundary", () => {
  it("shows a contained fallback and recovers on reload", async () => {
    const consoleError = vi.spyOn(console, "error").mockImplementation(() => {});
    shouldThrow = true;
    render(
      <ErrorBoundary>
        <Flaky />
      </ErrorBoundary>
    );

    expect(screen.getByRole("alert").textContent).toContain("This window hit a problem.");

    shouldThrow = false;
    await userEvent.click(screen.getByRole("button", { name: "Reload" }));

    expect(screen.getByText("Window content")).toBeTruthy();
    consoleError.mockRestore();
  });
});
