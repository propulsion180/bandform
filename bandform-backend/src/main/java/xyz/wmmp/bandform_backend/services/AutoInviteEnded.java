package xyz.wmmp.bandform_backend.services;

/**
 * Published when an auto-matched invitation stops being pending without being
 * accepted, so AutoMatchService can invite the next musician for the position.
 * An event keeps JoinRequestService from depending on AutoMatchService (which
 * depends on it).
 */
public record AutoInviteEnded(Long positionId, String inviteeName, Reason reason) {
    public enum Reason { DECLINED, EXPIRED }
}
