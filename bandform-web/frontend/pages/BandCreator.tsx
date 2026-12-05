import React, { useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useApolloClient, useMutation, useQuery } from "@apollo/client/react";
import { CREATE_AUTO_BAND, CREATE_BAND, CREATE_BAND_MEMBER } from "../graphql/mutations";
import { AUTO_MATCH_SUPPLY, PREVIEW_AUTO_BAND } from "../graphql/queries";
import LineupReview, { initialSlots, lineupOf, ReviewSlot } from "../components/LineupReview";
import { useDebounced } from "../hooks/useDebounced";
import { useAuth } from "../auth/AuthContext";
import { friendlyError } from "../graphql/errors";
import TagInput from "../components/TagInput";
import { FIELD_MAX } from "../constants/validation";
import type { SearchArea } from "../gql/graphql";
import { useOpenBandWindow, useWindowManager } from "../windows/WindowManagerContext";

/** Search-distance slider stops, narrowest first; the backend widens through each up to the chosen one. */
export const SEARCH_STEPS: { area: SearchArea; label: string }[] = [
  { area: "CITY", label: "Same city" },
  { area: "REGION", label: "Same region" },
  { area: "COUNTRY", label: "Same country" },
  { area: "ANYWHERE", label: "No limit" },
];

/** "2 invitations sent (48 hours to reply), 1 position open." */
export function describeAutoResult(sent: number, open: number, replyWithin: string): string {
  const parts: string[] = [];
  if (sent > 0) parts.push(`${sent} ${sent === 1 ? "invitation" : "invitations"} sent (${replyWithin} to reply)`);
  if (open > 0) parts.push(`${open} ${open === 1 ? "position" : "positions"} open`);
  if (parts.length === 0) return "Your band is ready. It's just you for now.";
  return parts.join(", ") + ".";
}

/** "Drums: 0 in your city · 1 in your region · 2 in your country · 3 anywhere" (region only when given). */
export function formatSupply(s: { instrument: string; city: number; region?: number | null; country: number; anywhere: number }): string {
  const parts = [`${s.city} in your city`];
  if (s.region != null) parts.push(`${s.region} in your region`);
  parts.push(`${s.country} in your country`, `${s.anywhere} anywhere`);
  return `${s.instrument}: ${parts.join(" · ")}`;
}

export default function BandCreator() {
  const { user, refreshUser } = useAuth();
  const navigate = useNavigate();
  const openBand = useOpenBandWindow();
  const { closeWindow } = useWindowManager();

  const goToBand = (bandId: string) => {
    navigate(`/band/${bandId}`);
    openBand(bandId);
    closeWindow("create-band");
  };
  const [mode, setMode] = useState<"choose" | "manual" | "auto">("choose");

  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [city, setCity] = useState(user?.city ?? "");
  const [region, setRegion] = useState(user?.region ?? "");
  const [country, setCountry] = useState(user?.country ?? "");
  const [genres, setGenres] = useState<string[]>([]);
  const [instruments, setInstruments] = useState<string[]>([]);
  const [yourInstrument, setYourInstrument] = useState("");
  const [yourRole, setYourRole] = useState("");
  const [versatilityWeight, setVersatilityWeight] = useState(0);
  const [searchStep, setSearchStep] = useState(SEARCH_STEPS.length - 1);
  const [result, setResult] = useState<{
    id: string;
    sent: number;
    open: number;
    substitutions: string[];
    replyWithin: string;
  } | null>(null);
  const [formError, setFormError] = useState<string | null>(null);
  // Automatic mode: fill in the form, then review the proposed lineup before anything is sent.
  const [reviewSlots, setReviewSlots] = useState<ReviewSlot[] | null>(null);
  const [previewing, setPreviewing] = useState(false);

  const client = useApolloClient();
  const [createBand, { loading: creatingManual }] = useMutation(CREATE_BAND);
  const [createBandMember] = useMutation(CREATE_BAND_MEMBER);
  const [createAutoBand, { loading: creatingAuto }] = useMutation(CREATE_AUTO_BAND);

  // Live availability counts for the instruments listed so far.
  // Debounce a string key: a fresh object every render would restart the timer forever.
  const supplyKey = useDebounced(JSON.stringify({ city, region, country, genres, instruments: [...new Set(instruments)] }), 400);
  const supplyVariables = useMemo(
    () => JSON.parse(supplyKey) as { city: string; region: string; country: string; genres: string[]; instruments: string[] },
    [supplyKey]
  );
  const { data: supplyData } = useQuery(AUTO_MATCH_SUPPLY, {
    variables: supplyVariables,
    skip: mode !== "auto" || supplyVariables.instruments.length === 0 || !supplyVariables.city || !supplyVariables.country,
  });

  if (!user) return null;

  const handleManualSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setFormError(null);
    try {
      const response = await createBand({ variables: { name, description, city, region, country, genres } });
      const bandId = response.data?.createBand.id;
      if (bandId) {
        await createBandMember({
          variables: {
            bID: bandId,
            uID: user.id,
            instrumentNames: yourInstrument ? [yourInstrument] : [],
            role: yourRole || yourInstrument,
          },
        });
        await refreshUser();
        goToBand(bandId);
      }
    } catch (error) {
      setFormError(friendlyError(error, "Couldn't create the band. Please try again."));
    }
  };

  const matchVariables = () => ({
    yourInstrument,
    city,
    region,
    country,
    genres,
    instruments,
    versatilityWeight,
    maxSearchArea: SEARCH_STEPS[searchStep].area,
  });

  const handleFindMusicians = async (e: React.FormEvent) => {
    e.preventDefault();
    setFormError(null);
    setPreviewing(true);
    try {
      const { data } = await client.query({ query: PREVIEW_AUTO_BAND, variables: matchVariables(), fetchPolicy: "network-only" });
      setReviewSlots(initialSlots(data?.previewAutoBand ?? []));
    } catch (error) {
      setFormError(friendlyError(error, "Couldn't look for musicians. Please try again."));
    } finally {
      setPreviewing(false);
    }
  };

  const handleSendInvitations = async () => {
    if (!reviewSlots) return;
    setFormError(null);
    try {
      const response = await createAutoBand({
        variables: { ...matchVariables(), yourRole: yourRole || null, name, description, lineup: lineupOf(reviewSlots) },
      });
      const created = response.data?.createAutoBand;
      if (created) {
        await refreshUser();
        setResult({
          id: created.band.id,
          sent: created.invitationsSent,
          open: created.openPositions,
          substitutions: created.substitutions,
          replyWithin: created.replyWithin,
        });
      }
    } catch (error) {
      setFormError(friendlyError(error, "Couldn't create the band. Please try again."));
    }
  };

  const formErrorNote = formError && (
    <p className="error-text" role="alert">
      {formError}
    </p>
  );

  if (result) {
    return (
      <div className="page">
        <div className="card">
          <h2>Band created!</h2>
          <p>{describeAutoResult(result.sent, result.open, result.replyWithin)}</p>
          {result.substitutions.map((note) => (
            <p key={note} className="field-hint">
              {note}
            </p>
          ))}
          {result.sent > 0 && (
            <p className="field-hint">If someone declines or doesn't reply, we'll invite the next best musician automatically.</p>
          )}
          <a className="small-button" onClick={() => goToBand(result.id)}>
            Go to your band
          </a>
        </div>
      </div>
    );
  }

  if (mode === "choose") {
    return (
      <div className="page">
        <h2>Create a band</h2>
        <div className="card-grid">
          <div className="card">
            <h3>Manual</h3>
            <p>Create the band yourself, then invite or accept members one at a time.</p>
            <a className="small-button" onClick={() => setMode("manual")}>
              Start manually
            </a>
          </div>
          <div className="card">
            <h3>Automatic</h3>
            <p>Tell us the instruments and genres you want -- we'll assemble a band from musicians open to joining.</p>
            <a className="small-button" onClick={() => setMode("auto")}>
              Start automatic
            </a>
          </div>
        </div>
      </div>
    );
  }

  if (mode === "auto" && reviewSlots) {
    return (
      <div className="form-container">
        <h2>Review your lineup</h2>
        <p className="field-hint">
          Nothing has been sent yet. Swap anyone you'd rather not invite, or leave a slot open to fill it yourself later.
        </p>
        <LineupReview slots={reviewSlots} onChange={setReviewSlots} />
        {formErrorNote}
        <div className="navButtonContainer">
          <button type="button" className="small-button" onClick={handleSendInvitations} disabled={creatingAuto}>
            {creatingAuto ? "Sending..." : "Send invitations & create band"}
          </button>
          <button type="button" className="small-button secondary" onClick={() => setReviewSlots(null)}>
            Back
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="form-container">
      <h2>{mode === "manual" ? "Create a band" : "Automatic band creator"}</h2>
      <form onSubmit={mode === "manual" ? handleManualSubmit : handleFindMusicians}>
        <div>
          <label>Band name</label>
          <input
            className="form-input"
            value={name}
            onChange={(e) => setName(e.target.value)}
            maxLength={FIELD_MAX.bandName}
            required
          />
        </div>
        <div>
          <label>Description</label>
          <input
            className="form-input"
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            maxLength={FIELD_MAX.bandDescription}
            required
          />
        </div>
        <div>
          <label>City</label>
          <input
            className="form-input"
            value={city}
            onChange={(e) => setCity(e.target.value)}
            maxLength={FIELD_MAX.city}
            required
          />
        </div>
        <div>
          <label>Region, state or county (optional)</label>
          <input
            className="form-input"
            value={region}
            onChange={(e) => setRegion(e.target.value)}
            maxLength={FIELD_MAX.region}
          />
        </div>
        <div>
          <label>Country</label>
          <input
            className="form-input"
            value={country}
            onChange={(e) => setCountry(e.target.value)}
            maxLength={FIELD_MAX.country}
            required
          />
        </div>
        <TagInput
          label="Genres"
          values={genres}
          onChange={setGenres}
          placeholder="Type a genre, press Enter"
          note="Leave empty, or type “any”, to welcome every genre."
        />

        <div>
          <label>Instrument you'll play</label>
          <input
            className="form-input"
            value={yourInstrument}
            onChange={(e) => setYourInstrument(e.target.value)}
            required
          />
        </div>
        <div>
          <label>Your role (optional)</label>
          <input
            className="form-input"
            value={yourRole}
            onChange={(e) => setYourRole(e.target.value)}
            maxLength={FIELD_MAX.role}
          />
        </div>

        {mode === "manual" && formErrorNote}
        {mode === "manual" && (
          <button type="submit" className="small-button" disabled={creatingManual}>
            {creatingManual ? "Creating..." : "Create band"}
          </button>
        )}

        {mode === "auto" && (
          <>
            <TagInput
              label="Instruments the band needs"
              values={instruments}
              onChange={setInstruments}
              placeholder="Type an instrument, press Enter"
              hint="Every instrument the finished band should have. Add one twice to find two players. If yours is on the list, you fill that slot."
              allowDuplicates
            />
            {supplyData && supplyData.autoMatchSupply.length > 0 && (
              <ul className="supply-lines" aria-label="Musicians available">
                {supplyData.autoMatchSupply.map((s) => (
                  <li key={s.instrument}>{formatSupply(s)}</li>
                ))}
              </ul>
            )}
            <div>
              <label>How far to look: {SEARCH_STEPS[searchStep].label}</label>
              <input
                className="form-input"
                type="range"
                min={0}
                max={SEARCH_STEPS.length - 1}
                step={1}
                value={searchStep}
                onChange={(e) => setSearchStep(parseInt(e.target.value, 10))}
                aria-valuetext={SEARCH_STEPS[searchStep].label}
              />
              <p className="field-hint">
                We look in your city first, then widen step by step up to this limit.
              </p>
            </div>
            <div>
              <label>Prefer versatile musicians ({versatilityWeight} of 10)</label>
              <input
                className="form-input"
                type="range"
                min={0}
                max={10}
                value={versatilityWeight}
                onChange={(e) => setVersatilityWeight(parseInt(e.target.value, 10))}
              />
              <p className="field-hint">
                Raise this to favour people who can also play other instruments on your list, for a more flexible
                lineup. At 0, matching uses location and genre only.
              </p>
            </div>
            {formErrorNote}
            <button type="submit" className="small-button" disabled={previewing}>
              {previewing ? "Looking..." : "Find musicians"}
            </button>
          </>
        )}
      </form>
    </div>
  );
}
