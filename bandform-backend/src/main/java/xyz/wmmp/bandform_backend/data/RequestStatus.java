package xyz.wmmp.bandform_backend.data;

public enum RequestStatus {
    PENDING,
    ACCEPTED,
    REJECTED,
    // An auto-matched invitation that wasn't answered before expiresAt.
    EXPIRED,
    // An auto-matched invitation the band withdrew (kept so it isn't re-sent).
    CANCELLED
}