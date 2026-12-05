import React, { useState } from "react";

interface TagInputProps {
  label: string;
  values: string[];
  onChange: (values: string[]) => void;
  placeholder?: string;
  /** Small text between the label and the input. */
  note?: string;
  /** Small text under the input. */
  hint?: string;
  /** Allow the same tag more than once (e.g. a band needing two guitarists). */
  allowDuplicates?: boolean;
}

export default function TagInput({ label, values, onChange, placeholder, note, hint, allowDuplicates = false }: TagInputProps) {
  const [draft, setDraft] = useState("");

  const addTag = () => {
    const tag = draft.trim();
    if (tag && (allowDuplicates || !values.includes(tag))) {
      onChange([...values, tag]);
    }
    setDraft("");
  };

  const removeAt = (index: number) => {
    onChange(values.filter((_, i) => i !== index));
  };

  const handleKeyDown = (e: React.KeyboardEvent<HTMLInputElement>) => {
    if (e.key === "Enter" || e.key === ",") {
      e.preventDefault();
      addTag();
    } else if (e.key === "Backspace" && draft === "" && values.length > 0) {
      removeAt(values.length - 1);
    }
  };

  return (
    <div>
      <label>{label}</label>
      {note && <p className="field-note">{note}</p>}
      <div className="chip-row">
        {values.map((tag, index) => (
          <span key={`${tag}-${index}`} className="chip">
            {tag}{" "}
            <a onClick={() => removeAt(index)} style={{ cursor: "pointer" }} aria-label={`Remove ${tag}`}>
              ×
            </a>
          </span>
        ))}
      </div>
      <input
        className="form-input"
        type="text"
        value={draft}
        placeholder={placeholder}
        onChange={(e) => setDraft(e.target.value)}
        onKeyDown={handleKeyDown}
        onBlur={addTag}
      />
      {hint && <p className="field-hint">{hint}</p>}
    </div>
  );
}
