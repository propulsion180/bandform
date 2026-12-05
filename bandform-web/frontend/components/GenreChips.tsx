import React from "react";

/** A band's genre chips; a band with no genres accepts any genre, so say so. */
export default function GenreChips({ genres }: { genres: ReadonlyArray<{ name?: string | null } | null> }) {
  const named = genres.filter((g): g is { name: string } => !!g?.name);
  if (named.length === 0) {
    return <span className="chip chip-muted">Any genre</span>;
  }
  return (
    <>
      {named.map((g) => (
        <span key={g.name} className="chip">
          {g.name}
        </span>
      ))}
    </>
  );
}
