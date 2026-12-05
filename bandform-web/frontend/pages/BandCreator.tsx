import React, { useState } from "react";
import { useNavigate } from "react-router-dom";
import { useMutation } from "@apollo/client/react";
import { CREATE_BAND, CREATE_BAND_MEMBER, CREATE_RANDOMIZED_BAND } from "../graphql/mutations";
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

/** "2 musicians added plus you, 1 position still open." */
export function describeResult(members: number, open: number): string {
  const added = Math.max(0, members - 1); // members includes the creator
  if (added === 0 && open === 0) return "Band created with just you.";
  const addedText =
    added === 0 ? "No musicians matched yet, so it's just you for now" : `${added} ${added === 1 ? "musician" : "musicians"} added plus you`;
  const openText = open === 0 ? "every position filled" : `${open} ${open === 1 ? "position" : "positions"} still open`;
  return `${addedText}, ${openText}.`;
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
  const [result, setResult] = useState<{ id: string; members: number; open: number } | null>(null);
  const [formError, setFormError] = useState<string | null>(null);

  const [createBand, { loading: creatingManual }] = useMutation(CREATE_BAND);
  const [createBandMember] = useMutation(CREATE_BAND_MEMBER);
  const [createRandomizedBand, { loading: creatingAuto }] = useMutation(CREATE_RANDOMIZED_BAND);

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

  const handleAutoSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setFormError(null);
    try {
      const response = await createRandomizedBand({
        variables: {
          yourUID: user.id,
          yourInstrument,
          yourRole: yourRole || null,
          name,
          instruments,
          city,
          region,
          country,
          genres,
          description,
          versatilityWeight,
          maxSearchArea: SEARCH_STEPS[searchStep].area,
        },
      });
      if (response.data?.randomizedBandCreator) {
        const band = response.data.randomizedBandCreator;
        await refreshUser();
        setResult({ id: band.id, members: band.members.length, open: band.openPositions.length });
      }
    } catch (error) {
      setFormError(friendlyError(error, "Couldn't assemble the band. Please try again."));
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
          <p>{describeResult(result.members, result.open)}</p>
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

  return (
    <div className="form-container">
      <h2>{mode === "manual" ? "Create a band" : "Automatic band creator"}</h2>
      <form onSubmit={mode === "manual" ? handleManualSubmit : handleAutoSubmit}>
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
            <button type="submit" className="small-button" disabled={creatingAuto}>
              {creatingAuto ? "Assembling band..." : "Create band automatically"}
            </button>
          </>
        )}
      </form>
    </div>
  );
}
