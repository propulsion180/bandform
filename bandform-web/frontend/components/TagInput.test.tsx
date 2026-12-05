import React, { useState } from "react";
import { describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import TagInput from "./TagInput";

function Harness({ allowDuplicates }: { allowDuplicates?: boolean }) {
  const [values, setValues] = useState<string[]>([]);
  return (
    <>
      <TagInput label="Instruments" values={values} onChange={setValues} placeholder="add" allowDuplicates={allowDuplicates} />
      <output>{values.join("|")}</output>
    </>
  );
}

const addTwice = async () => {
  const input = screen.getByPlaceholderText("add");
  await userEvent.type(input, "Guitar{Enter}");
  await userEvent.type(input, "Guitar{Enter}");
};

describe("TagInput", () => {
  it("ignores a repeated tag by default", async () => {
    render(<Harness />);
    await addTwice();
    expect(screen.getByRole("status").textContent).toBe("Guitar");
  });

  it("keeps repeats when duplicates are allowed, and removes only the one clicked", async () => {
    render(<Harness allowDuplicates />);
    await addTwice();
    expect(screen.getByRole("status").textContent).toBe("Guitar|Guitar");

    await userEvent.click(screen.getAllByLabelText("Remove Guitar")[0]);
    expect(screen.getByRole("status").textContent).toBe("Guitar");
  });
});
