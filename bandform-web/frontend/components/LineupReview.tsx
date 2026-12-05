import React from "react";
import { formatLocation } from "../constants/location";

export interface Candidate {
  id: string;
  name: string;
  city: string;
  region?: string | null;
  country: string;
  instruments: ReadonlyArray<{ name?: string | null } | null>;
}

/** One slot under review: who could fill it, and which of them is chosen (null = leave open). */
export interface ReviewSlot {
  instrument: string;
  candidates: Candidate[];
  chosen: number | null;
}

/** Turns the server's proposal into review state: each slot starts with its proposed musician. */
export function initialSlots(
  proposal: ReadonlyArray<{ instrument: string; first?: Candidate | null; alternatives: ReadonlyArray<Candidate> }>
): ReviewSlot[] {
  return proposal.map((p) => ({
    instrument: p.instrument,
    candidates: p.first ? [p.first, ...p.alternatives] : [...p.alternatives],
    chosen: p.first ? 0 : null,
  }));
}

function chosenElsewhere(slots: ReviewSlot[], except: number): Set<string> {
  const ids = new Set<string>();
  slots.forEach((s, i) => {
    if (i !== except && s.chosen !== null) ids.add(s.candidates[s.chosen].id);
  });
  return ids;
}

/** The next candidate for slot `index` (wrapping around) who isn't chosen for another slot, or null. */
export function nextChoice(slots: ReviewSlot[], index: number): number | null {
  const slot = slots[index];
  const taken = chosenElsewhere(slots, index);
  const start = slot.chosen === null ? -1 : slot.chosen;
  for (let step = 1; step <= slot.candidates.length; step++) {
    const i = (start + step) % slot.candidates.length;
    if (i !== slot.chosen && !taken.has(slot.candidates[i].id)) return i;
  }
  return null;
}

export function swap(slots: ReviewSlot[], index: number): ReviewSlot[] {
  const next = nextChoice(slots, index);
  if (next === null) return slots;
  return slots.map((s, i) => (i === index ? { ...s, chosen: next } : s));
}

export function leaveOpen(slots: ReviewSlot[], index: number): ReviewSlot[] {
  return slots.map((s, i) => (i === index ? { ...s, chosen: null } : s));
}

/** What to send to createAutoBand. */
export function lineupOf(slots: ReviewSlot[]): { instrument: string; userId?: string }[] {
  return slots.map((s) =>
    s.chosen === null ? { instrument: s.instrument } : { instrument: s.instrument, userId: s.candidates[s.chosen].id }
  );
}

interface LineupReviewProps {
  slots: ReviewSlot[];
  onChange: (slots: ReviewSlot[]) => void;
}

/** The "review your lineup" list: one card per slot with Swap and Leave open. */
export default function LineupReview({ slots, onChange }: LineupReviewProps) {
  if (slots.length === 0) {
    return <p className="empty-state">You're covering every instrument yourself, so there's nobody to invite.</p>;
  }
  return (
    <div className="lineup-review">
      {slots.map((slot, index) => {
        const person = slot.chosen === null ? null : slot.candidates[slot.chosen];
        const canSwap = nextChoice(slots, index) !== null;
        return (
          <div key={index} className="card lineup-slot">
            <div className="lineup-slot-instrument">{slot.instrument}</div>
            {person ? (
              <>
                <strong>{person.name}</strong>
                <div className="field-hint">{formatLocation(person)}</div>
                <div className="chip-row">
                  {person.instruments.map((i, n) => i?.name && <span key={n} className="chip">{i.name}</span>)}
                </div>
              </>
            ) : (
              <p className="empty-state">
                {slot.candidates.length === 0
                  ? "Nobody is available right now, so this will stay an open position."
                  : "Left open: you can fill it later."}
              </p>
            )}
            <div className="navButtonContainer">
              {canSwap && (
                <button type="button" className="small-button secondary" onClick={() => onChange(swap(slots, index))}>
                  {person ? "Swap" : "Choose someone"}
                </button>
              )}
              {person && (
                <button type="button" className="small-button secondary" onClick={() => onChange(leaveOpen(slots, index))}>
                  Leave open
                </button>
              )}
            </div>
          </div>
        );
      })}
    </div>
  );
}
