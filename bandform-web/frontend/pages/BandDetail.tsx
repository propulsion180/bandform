import React, { useEffect, useState } from "react";
import { useApolloClient, useLazyQuery, useMutation, useQuery } from "@apollo/client/react";
import { GET_BAND, GET_BAND_JOIN_REQUESTS, GET_RECOMMENDED_USERS, GET_USER_JOIN_REQUESTS } from "../graphql/queries";
import {
  ACCEPT_JOIN_REQUEST,
  CREATE_BAND_POSITION,
  CREATE_JOIN_REQUEST,
  DELETE_BAND_MEMBER,
  DELETE_JOIN_REQUEST,
  INVITE_TO_BAND,
  REJECT_JOIN_REQUEST,
} from "../graphql/mutations";
import { useAuth } from "../auth/AuthContext";
import { friendlyError } from "../graphql/errors";
import { timeLeft } from "../constants/time";
import { useOpenPath } from "../windows/useOpenPath";
import { useWindowManager } from "../windows/WindowManagerContext";
import BandChat from "../components/BandChat";
import { FIELD_MAX } from "../constants/validation";
import { formatLocation } from "../constants/location";
import GenreChips from "../components/GenreChips";

const statusBadgeClass: Record<string, string> = {
  PENDING: "badge-warning",
  ACCEPTED: "badge-success",
  REJECTED: "badge-danger",
  EXPIRED: "badge-muted",
  CANCELLED: "badge-muted",
};

export default function BandDetail({ bandId: id }: { bandId: string }) {
  const client = useApolloClient();
  const openPath = useOpenPath();
  const { closeWindow } = useWindowManager();
  const { user, isAdmin, refreshUser } = useAuth();
  const [tab, setTab] = useState<"overview" | "chat" | "manage">("overview");
  const [joinPositionId, setJoinPositionId] = useState<string | null>(null);
  const [joinMessage, setJoinMessage] = useState("");
  const [newPositionInstrument, setNewPositionInstrument] = useState("");
  const [newPositionDescription, setNewPositionDescription] = useState("");
  const [findMembersFor, setFindMembersFor] = useState<string | null>(null);
  const [invitingCandidateId, setInvitingCandidateId] = useState<string | null>(null);
  const [inviteRole, setInviteRole] = useState("");
  const [acceptingId, setAcceptingId] = useState<string | null>(null);
  const [bandRole, setBandRole] = useState("");
  // Which inline form (e.g. "join:<positionId>") last failed, and why.
  const [formError, setFormError] = useState<{ form: string; message: string } | null>(null);

  const { data, loading, refetch } = useQuery(GET_BAND, {
    variables: { id: id ?? "" },
    skip: !id,
  });

  const [loadJoinRequests, { data: jrData, refetch: refetchJoinRequests }] = useLazyQuery(
    GET_BAND_JOIN_REQUESTS
  );

  const { data: recommendedData, loading: recommendedLoading } = useQuery(GET_RECOMMENDED_USERS, {
    variables: {
      bp: findMembersFor ?? "",
      withinCity: false,
      withinCountry: true,
      sameGenre: true,
      singleInstrument: true,
      locGenreWeight: 0,
    },
    skip: !findMembersFor,
  });

  useEffect(() => {
    return () => {
      if (id) {
        client.cache.evict({ id: client.cache.identify({ __typename: "Band", id }) });
        client.cache.gc();
      }
    };
  }, [client, id]);

  const [createJoinRequest, { loading: joining }] = useMutation(CREATE_JOIN_REQUEST);
  const [createBandPosition] = useMutation(CREATE_BAND_POSITION);
  const [inviteToBand, { loading: inviting }] = useMutation(INVITE_TO_BAND);
  const [deleteBandMember] = useMutation(DELETE_BAND_MEMBER);
  const [acceptJoinRequest] = useMutation(ACCEPT_JOIN_REQUEST);
  const [rejectJoinRequest] = useMutation(REJECT_JOIN_REQUEST);
  const [deleteJoinRequest] = useMutation(DELETE_JOIN_REQUEST);

  // Owners see each open position's invitation status on Overview, so load the
  // band's requests and invitations up front (they're owner-only).
  const ownsBand = !!data?.band && (data.band.owner?.id === user?.id || isAdmin);
  useEffect(() => {
    if (ownsBand && id) loadJoinRequests({ variables: { bID: id } });
  }, [ownsBand, id, loadJoinRequests]);

  if (!id) return null;
  if (loading) return <div className="page">Loading band...</div>;

  const band = data?.band;
  if (!band) return <div className="page empty-state">Band not found.</div>;

  const myMembership = band.members.find((m) => m?.user.id === user?.id);
  const isMember = myMembership != null;
  const isOwner = band.owner?.id === user?.id || isAdmin;
  const myInstruments = user?.instruments.map((i) => i?.name).filter(Boolean) as string[] | undefined;

  const pendingInvitationFor = (positionId: string) =>
    jrData?.bandJoinRequests?.find(
      (r) => r?.position?.id === positionId && r.status === "PENDING" && r.invitedByBand
    );

  const handleOpenManage = () => {
    setTab("manage");
    loadJoinRequests({ variables: { bID: id } });
  };

  /** Runs a form action, showing a failure inline next to that form instead of losing it. */
  const attempt = async (form: string, fallback: string, action: () => Promise<void>) => {
    setFormError(null);
    try {
      await action();
    } catch (error) {
      setFormError({ form, message: friendlyError(error, fallback) });
    }
  };

  const errorFor = (form: string) =>
    formError?.form === form ? (
      <p className="error-text" role="alert">
        {formError.message}
      </p>
    ) : null;

  const handleJoinRequest = (positionId: string) =>
    attempt(`join:${positionId}`, "Couldn't send your request. Please try again.", async () => {
      if (!user) return;
      await createJoinRequest({
        variables: {
          uID: user.id,
          bID: band.id,
          bpId: positionId,
          interestedInstruments: myInstruments,
          message: joinMessage,
        },
        refetchQueries: [{ query: GET_USER_JOIN_REQUESTS, variables: { uID: user.id } }],
      });
      setJoinPositionId(null);
      setJoinMessage("");
      refetch();
    });

  const handleLeaveBand = async () => {
    if (!myMembership) return;
    await deleteBandMember({ variables: { bmID: myMembership.id } });
    await refreshUser();
    closeWindow(`band-detail:${id}`);
    openPath("/discover");
  };

  const handleCreatePosition = (e: React.FormEvent) => {
    e.preventDefault();
    return attempt("position", "Couldn't add the position. Please try again.", async () => {
      if (!newPositionInstrument.trim()) return;
      await createBandPosition({
        variables: {
          bandId: band.id,
          instrumentName: newPositionInstrument,
          description: newPositionDescription,
        },
      });
      setNewPositionInstrument("");
      setNewPositionDescription("");
      refetch();
    });
  };

  const handleInvite = (positionId: string, candidateId: string) =>
    attempt(`invite:${candidateId}`, "Couldn't send the invitation. Please try again.", async () => {
      if (!inviteRole.trim()) return;
      await inviteToBand({
        variables: { bID: band.id, bpId: positionId, uID: candidateId, proposedRole: inviteRole },
      });
      setInvitingCandidateId(null);
      setInviteRole("");
      refetchJoinRequests();
    });

  const handleAccept = (requestId: string) =>
    attempt(`accept:${requestId}`, "Couldn't accept the request. Please try again.", async () => {
      if (!bandRole.trim()) return;
      await acceptJoinRequest({ variables: { id: requestId, bandRole } });
      setAcceptingId(null);
      setBandRole("");
      refetch();
      refetchJoinRequests();
    });

  const handleReject = async (requestId: string) => {
    await rejectJoinRequest({ variables: { id: requestId } });
    refetchJoinRequests();
  };

  const handleCancelInvite = async (requestId: string) => {
    await deleteJoinRequest({ variables: { id: requestId } });
    refetchJoinRequests();
  };

  return (
    <div className="page">
      <h2>{band.name}</h2>
      <p>
        {formatLocation(band)}
        {band.owner && <span className="badge badge-muted" style={{ marginLeft: "var(--space-2)" }}>Owned by {band.owner.name}</span>}
      </p>
      <div className="chip-row">
        <GenreChips genres={band.genres} />
      </div>
      <p>{band.description}</p>

      {isMember && !isOwner && (
        <a className="small-button danger" onClick={handleLeaveBand}>
          Leave this band
        </a>
      )}

      <div className="tab-row">
        <button
          className={`tab-button ${tab === "overview" ? "active" : ""}`}
          onClick={() => setTab("overview")}
        >
          Overview
        </button>
        {isMember && (
          <button
            className={`tab-button ${tab === "chat" ? "active" : ""}`}
            onClick={() => setTab("chat")}
          >
            Chat
          </button>
        )}
        {isOwner && (
          <button
            className={`tab-button ${tab === "manage" ? "active" : ""}`}
            onClick={handleOpenManage}
          >
            Manage
          </button>
        )}
      </div>

      {tab === "overview" && (
        <>
          <div className="section-title">Members</div>
          <table className="data-table">
            <thead>
              <tr>
                <th>Name</th>
                <th>Role</th>
                <th>Instruments</th>
              </tr>
            </thead>
            <tbody>
              {band.members.map((m) => (
                <tr key={m?.id}>
                  <td>{m?.user.name}</td>
                  <td>{m?.role}</td>
                  <td>{m?.instruments?.map((i) => i?.name).join(", ")}</td>
                </tr>
              ))}
            </tbody>
          </table>

          <div className="section-title">Open positions</div>
          {band.openPositions.filter((p) => p && !p.filled).length === 0 && (
            <p className="empty-state">No open positions right now.</p>
          )}
          {band.openPositions
            .filter((p) => p && !p.filled)
            .map((position) => (
              <div key={position!.id} className="card" style={{ marginBottom: "var(--space-2)" }}>
                <strong>{position!.instrument.name}</strong>
                <p>{position!.description}</p>
                {isOwner ? (
                  <>
                    {(() => {
                      const invite = pendingInvitationFor(position!.id);
                      return invite ? (
                        <p className="field-hint">
                          Invitation sent to {invite.user?.name}
                          {invite.expiresAt ? ` · ${timeLeft(invite.expiresAt)}` : ""}
                        </p>
                      ) : null;
                    })()}
                    <a
                      className="small-button secondary"
                      onClick={() => {
                        handleOpenManage();
                        setFindMembersFor(position!.id);
                      }}
                    >
                      Find members
                    </a>
                  </>
                ) : isMember ? (
                  <span className="badge badge-muted">Recruiting</span>
                ) : joinPositionId === position!.id ? (
                  <div>
                    <textarea
                      className="form-input"
                      placeholder="Message to the band (optional)"
                      value={joinMessage}
                      onChange={(e) => setJoinMessage(e.target.value)}
                      maxLength={FIELD_MAX.message}
                    />
                    {errorFor(`join:${position!.id}`)}
                    <div className="navButtonContainer">
                      <a
                        className="small-button"
                        onClick={() => handleJoinRequest(position!.id)}
                      >
                        {joining ? "Sending..." : "Send request"}
                      </a>
                      <a
                        className="small-button secondary"
                        onClick={() => {
                          setJoinPositionId(null);
                          setFormError(null);
                        }}
                      >
                        Cancel
                      </a>
                    </div>
                  </div>
                ) : (
                  <a className="small-button" onClick={() => setJoinPositionId(position!.id)}>
                    Request to join
                  </a>
                )}
              </div>
            ))}
        </>
      )}

      {tab === "chat" && isMember && <BandChat bandId={id} />}

      {tab === "manage" && isOwner && (
        <>
          <div className="section-title">Open positions</div>
          {band.openPositions.map((position) => (
            <div key={position!.id} className="card" style={{ marginBottom: "var(--space-2)" }}>
              <strong>{position!.instrument.name}</strong>{" "}
              <span className={`badge ${position!.filled ? "badge-success" : "badge-accent"}`}>
                {position!.filled ? "filled" : "open"}
              </span>
              <p>{position!.description}</p>
              {!position!.filled && (
                <a
                  className="small-button secondary"
                  onClick={() =>
                    setFindMembersFor(findMembersFor === position!.id ? null : position!.id)
                  }
                >
                  Find members
                </a>
              )}
              {findMembersFor === position!.id && (
                <div>
                  {recommendedLoading && <p className="empty-state">Searching...</p>}
                  {!recommendedLoading && recommendedData?.recommendUser.length === 0 && (
                    <p className="empty-state">
                      No matching musicians in your country yet. Try again later, or check the band's genres.
                    </p>
                  )}
                  {recommendedData?.recommendUser.map((candidate) => (
                    <div key={candidate.id} className="card" style={{ marginTop: "var(--space-2)" }}>
                      <strong>{candidate.name}</strong> -- {candidate.city}, {candidate.country}
                      <div className="chip-row">
                        {candidate.instruments.map((i) => i && <span key={i.name} className="chip">{i.name}</span>)}
                      </div>
                      {invitingCandidateId === candidate.id && errorFor(`invite:${candidate.id}`)}
                      {invitingCandidateId === candidate.id ? (
                        <div className="navButtonContainer">
                          <input
                            className="form-input"
                            placeholder="Role you're offering"
                            value={inviteRole}
                            onChange={(e) => setInviteRole(e.target.value)}
                            maxLength={FIELD_MAX.role}
                          />
                          <a className="small-button" onClick={() => handleInvite(position!.id, candidate.id)}>
                            {inviting ? "Sending..." : "Send invitation"}
                          </a>
                          <a
                            className="small-button secondary"
                            onClick={() => {
                              setInvitingCandidateId(null);
                              setFormError(null);
                            }}
                          >
                            Cancel
                          </a>
                        </div>
                      ) : (
                        <a
                          className="small-button"
                          onClick={() => {
                            setInvitingCandidateId(candidate.id);
                            setInviteRole(position!.instrument.name ?? "");
                          }}
                        >
                          Invite
                        </a>
                      )}
                    </div>
                  ))}
                </div>
              )}
            </div>
          ))}
          <form onSubmit={handleCreatePosition} className="card">
            <label>Open a new position</label>
            <input
              className="form-input"
              placeholder="Instrument"
              value={newPositionInstrument}
              onChange={(e) => setNewPositionInstrument(e.target.value)}
            />
            <input
              className="form-input"
              placeholder="Description"
              value={newPositionDescription}
              onChange={(e) => setNewPositionDescription(e.target.value)}
              maxLength={FIELD_MAX.positionDescription}
            />
            {errorFor("position")}
            <button type="submit" className="small-button">
              Add position
            </button>
          </form>

          <div className="section-title">Join requests &amp; invitations</div>
          {(jrData?.bandJoinRequests?.length ?? 0) === 0 && (
            <p className="empty-state">No join requests or invitations yet.</p>
          )}
          {jrData?.bandJoinRequests?.map((request) => {
            const requestId = request?.id;
            if (!request || !requestId) return null;
            return (
              <div key={requestId} className="card" style={{ marginBottom: "var(--space-2)" }}>
                {request.invitedByBand ? (
                  <strong>
                    You invited {request.user?.name}
                    {request.proposedRole ? ` as ${request.proposedRole}` : ""}
                    {request.autoMatched ? " (matched automatically)" : ""}
                    {request.status === "PENDING" && request.expiresAt ? ` · ${timeLeft(request.expiresAt)}` : ""}
                  </strong>
                ) : (
                  <strong>{request.user?.name} wants to join</strong>
                )}{" "}
                <span className={`badge ${statusBadgeClass[request.status ?? "PENDING"]}`}>
                  {request.status}
                </span>
                <p>{request.message}</p>
                <div className="chip-row">
                  {request.interestedInstruments?.map((i) => i && <span key={i.name} className="chip">{i.name}</span>)}
                </div>
                {request.status === "PENDING" && request.invitedByBand && (
                  <a className="small-button secondary" onClick={() => handleCancelInvite(requestId)}>
                    Cancel invitation
                  </a>
                )}
                {request.status === "PENDING" && !request.invitedByBand && (
                  <>
                    {acceptingId === requestId && errorFor(`accept:${requestId}`)}
                    {acceptingId === requestId ? (
                      <div className="navButtonContainer">
                        <input
                          className="form-input"
                          placeholder="Role in the band"
                          value={bandRole}
                          onChange={(e) => setBandRole(e.target.value)}
                          maxLength={FIELD_MAX.role}
                        />
                        <a className="small-button" onClick={() => handleAccept(requestId)}>
                          Confirm
                        </a>
                      </div>
                    ) : (
                      <div className="navButtonContainer">
                        <a className="small-button" onClick={() => setAcceptingId(requestId)}>
                          Accept
                        </a>
                        <a className="small-button danger" onClick={() => handleReject(requestId)}>
                          Reject
                        </a>
                      </div>
                    )}
                  </>
                )}
              </div>
            );
          })}

          <div className="section-title">Members</div>
          {band.members.map((m) => (
            <div key={m?.id} className="navButtonContainer">
              <span>
                {m?.user.name} -- {m?.role}
              </span>
              {m?.user.id !== user?.id && (
                <a
                  className="small-button danger"
                  onClick={async () => {
                    await deleteBandMember({ variables: { bmID: m!.id } });
                    refetch();
                  }}
                >
                  Remove
                </a>
              )}
            </div>
          ))}
        </>
      )}
    </div>
  );
}
