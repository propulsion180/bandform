package xyz.wmmp.bandform_backend.services;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import xyz.wmmp.bandform_backend.data.*;
import xyz.wmmp.bandform_backend.repositories.JoinRequestRepository;
import xyz.wmmp.bandform_backend.repositories.NotificationRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@Service
public class JoinRequestService {

    private final JoinRequestRepository joinRequestRepository;
    private final UserService userService;
    private final BandService bandService;
    private final BandPositionService bandPositionService;
    private final InstrumentService instrumentService;
    private final BandMemberService bandMemberService;
    private final NotificationRepository notificationRepository;
    private final NotificationPublisher notificationPublisher;
    private final BandAuthorizationService bandAuthorizationService;
    private final NotificationService notificationService;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    @Autowired
    public JoinRequestService(JoinRequestRepository joinRequestRepository, UserService userService, BandService bandService, BandPositionService bandPositionService, InstrumentService instrumentService, BandMemberService bandMemberService, NotificationRepository notificationRepository, NotificationPublisher notificatonPublisher, BandAuthorizationService bandAuthorizationService, NotificationService notificationService, ApplicationEventPublisher events, Clock clock){
        this.joinRequestRepository = joinRequestRepository;
        this.userService = userService;
        this.bandService = bandService;
        this.bandPositionService = bandPositionService;
        this.instrumentService = instrumentService;
        this.bandMemberService = bandMemberService;
        this.notificationRepository = notificationRepository;
        this.notificationPublisher = notificatonPublisher;
        this.bandAuthorizationService = bandAuthorizationService;
        this.notificationService = notificationService;
        this.events = events;
        this.clock = clock;
    }

    public List<JoinRequest> getAllJoinRequests(Long id){
        return joinRequestRepository.findAll();
    }

    public List<JoinRequest> getUserJoinRequests(Long uID){
        bandAuthorizationService.requireSelf(uID);
        return joinRequestRepository.findByUserId(uID).orElseThrow(() -> new NoSuchElementException("No joinRequests reffering to user " + uID));
    }

    public List<JoinRequest> getBandJoinRequests(Long bID){
        bandAuthorizationService.requireBandManager(bandService.getBandById(bID));
        return joinRequestRepository.findByBandId(bID).orElseThrow(() -> new NoSuchElementException("No joinRequests refering to the band " + bID));
    }

    public JoinRequest getJoinRequestById(Long id){
        return joinRequestRepository.findById(id).orElseThrow(() -> new NoSuchElementException("No joinRequest with ID " + id));
    }

    public Long deleteJoinRequestById(Long id){
        JoinRequest jr = getJoinRequestById(id);
        boolean allowed = bandAuthorizationService.isSelf(jr.getUser().getId())
                || bandAuthorizationService.isBandManager(jr.getBand());
        if (!allowed) {
            throw new org.springframework.security.access.AccessDeniedException("You can only withdraw your own request or cancel your own band's invitation.");
        }
        if (jr.isAutoMatched() && jr.getStatus() == RequestStatus.PENDING) {
            // Keep a record so backfill never re-invites someone the band withdrew.
            jr.setStatus(RequestStatus.CANCELLED);
            joinRequestRepository.save(jr);
        } else {
            joinRequestRepository.deleteById(id);
        }

        if (jr.isInvitedByBand()) {
            Notification n = new Notification();
            n.setUser(jr.getUser());
            n.setMessage(jr.getBand().getName() + " withdrew its invitation to join as " + jr.getProposedRole() + ".");
            n.setRead(false);
            n.setSender(jr.getBand().getName());
            notificationRepository.save(n);
            notificationPublisher.publish(jr.getUser().getId(), n);
        }

        return id;
        //find a better options rather than boolean.
    }

    public JoinRequest createJoinRequest(Long userId, Long bandId, Long positionId, List<String> interestedInstruments, String message){
        bandAuthorizationService.requireSelf(userId);

        JoinRequest jr = new JoinRequest();
        User requester = userService.getUserById(userId);
        jr.setUser(requester);
        Band b = bandService.getBandById(bandId);
        jr.setBand(b);
        jr.setPosition(bandPositionService.getBandPositionById(positionId));
        jr.setInterestedInstruments(instrumentService.getInstrumentsByNameAndAddIfNecessary(interestedInstruments));
        jr.setMessage(message);
        jr.setRequestedDate(LocalDateTime.now());
        jr.setInvitedByBand(false);
        jr = joinRequestRepository.save(jr);
        List<JoinRequest> toUpdate = b.getJoinRequests();
        toUpdate.add(jr);
        bandService.updateBand(bandId, null, null, null, null, null, null, null, toUpdate);
        List<User> toNotify = b.getMembers().stream().map(m -> m.getUser()).collect(Collectors.toList());

        StringBuilder s = new StringBuilder();
        interestedInstruments.forEach(ii -> s.append(ii));

        toNotify.forEach((u) -> {
            Notification n = new Notification();
            n.setUser(u);
            n.setMessage("New join request from " + requester.getName() +  ". " + requester.getName() + " is interested in playing one or more of these instruments" + s );
            n.setRead(false);
            n.setSender(requester.getName());
            notificationRepository.save(n);
            notificationPublisher.publish(u.getId(), n);
        });


        return jr;
    }

    public JoinRequest inviteToBand(Long bandId, Long positionId, Long candidateUserId, String proposedRole, String message){
        Band b = bandService.getBandById(bandId);
        bandAuthorizationService.requireBandManager(b);

        BandPosition position = bandPositionService.getBandPositionById(positionId);
        User candidate = userService.getUserById(candidateUserId);
        return createInvitation(b, position, candidate, proposedRole, message, false, null,
                b.getName() + " invited you to join as " + proposedRole + ".");
    }

    /**
     * Records a band's invitation and notifies the musician. No permission
     * check: callers either checked it (inviteToBand) or act for the system
     * (automatic matching and backfill).
     */
    public JoinRequest createInvitation(Band b, BandPosition position, User candidate, String proposedRole, String message,
                                        boolean autoMatched, Instant expiresAt, String notificationText){
        JoinRequest jr = new JoinRequest();
        jr.setUser(candidate);
        jr.setBand(b);
        jr.setPosition(position);
        jr.setInterestedInstruments(new ArrayList<>(List.of(position.getInstrument())));
        jr.setMessage(message);
        jr.setRequestedDate(LocalDateTime.now(clock));
        jr.setInvitedByBand(true);
        jr.setProposedRole(proposedRole);
        jr.setAutoMatched(autoMatched);
        jr.setExpiresAt(expiresAt);
        jr = joinRequestRepository.save(jr);
        List<JoinRequest> toUpdate = b.getJoinRequests();
        toUpdate.add(jr);
        bandService.updateBand(b.getId(), null, null, null, null, null, null, null, toUpdate);

        notificationService.send(candidate, b.getName(), notificationText);
        return jr;
    }

    /** Only a pending invitation or request that hasn't lapsed can be answered. */
    private void requireOpen(JoinRequest jr){
        boolean lapsed = jr.getExpiresAt() != null && !Instant.now(clock).isBefore(jr.getExpiresAt());
        if (jr.getStatus() != RequestStatus.PENDING || lapsed) {
            throw new IllegalArgumentException("This invitation is no longer open.");
        }
    }

    /**
     * Expires auto-matched invitations whose time is up and starts backfill for
     * each one. Called by AutoMatchExpiryJob; returns how many expired.
     */
    @Transactional
    public int expireOverdueAutoInvites(){
        List<JoinRequest> overdue = joinRequestRepository
                .findByAutoMatchedTrueAndStatusAndExpiresAtBefore(RequestStatus.PENDING, Instant.now(clock));
        for (JoinRequest jr : overdue) {
            jr.setStatus(RequestStatus.EXPIRED);
            joinRequestRepository.save(jr);
            notificationService.send(jr.getUser(), jr.getBand().getName(),
                    "Your invitation to join " + jr.getBand().getName() + " as " + jr.getProposedRole() + " has expired.");
            if (jr.getPosition() != null) {
                events.publishEvent(new AutoInviteEnded(jr.getPosition().getId(), jr.getUser().getName(), AutoInviteEnded.Reason.EXPIRED));
            }
        }
        return overdue.size();
    }

    public Long reject(Long jRID){
        JoinRequest jr = getJoinRequestById(jRID);

        if (jr.isInvitedByBand()) {
            bandAuthorizationService.requireSelf(jr.getUser().getId());
        } else {
            bandAuthorizationService.requireBandManager(jr.getBand());
        }
        requireOpen(jr);

        jr.setStatus(RequestStatus.REJECTED);
        joinRequestRepository.save(jr);

        Notification n = new Notification();
        n.setUser(jr.getUser());
        n.setMessage("Sorry " + jr.getUser().getName() + " but your request to join " + jr.getBand().getName() + " has been rejected");
        n.setRead(false);
        n.setSender(jr.getBand().getName());
        notificationRepository.save(n);
        notificationPublisher.publish(jr.getUser().getId(), n);

        Band b = jr.getBand();
        b.getMembers().stream().map(BandMember::getUser).forEach(member -> {
            Notification mn = new Notification();
            mn.setUser(member);
            mn.setMessage(jr.getUser().getName() + "'s " + (jr.isInvitedByBand() ? "invitation" : "request") + " for " + b.getName() + " was " + (jr.isInvitedByBand() ? "declined" : "rejected") + ".");
            mn.setRead(false);
            mn.setSender(b.getName());
            notificationRepository.save(mn);
            notificationPublisher.publish(member.getId(), mn);
        });

        if (jr.isAutoMatched() && jr.getPosition() != null) {
            events.publishEvent(new AutoInviteEnded(jr.getPosition().getId(), jr.getUser().getName(), AutoInviteEnded.Reason.DECLINED));
        }

        return jRID;// notify hook for notifications
    }

    public Long accept(Long jRID, String bandRole){
        JoinRequest jr = getJoinRequestById(jRID);

        if (jr.isInvitedByBand()) {
            bandAuthorizationService.requireSelf(jr.getUser().getId());
        } else {
            bandAuthorizationService.requireBandManager(jr.getBand());
        }

        requireOpen(jr);

        String role = (bandRole != null && !bandRole.isBlank()) ? bandRole : jr.getProposedRole();

        jr.setStatus(RequestStatus.ACCEPTED);
        joinRequestRepository.save(jr);

        //create bandmember and add to band
        Band b = jr.getBand();
        List<User> existingMembers = b.getMembers().stream().map(BandMember::getUser).collect(Collectors.toList());
        BandMember bm = bandMemberService.createBandMember(b, jr.getUser(), new ArrayList<>(jr.getInterestedInstruments()), role);

        if (jr.getPosition() != null) {
            bandPositionService.updateBandPosition(jr.getPosition().getId(), null, null, null, true, jr.getUser());
            resolveCompetingRequests(jr.getPosition().getId(), jr.getId());
        }

        Notification n = new Notification();
        n.setUser(jr.getUser());
        n.setMessage(jr.getUser().getName() + ", you have been accepted as a " + bm.getRole() + " for " + jr.getBand().getName());
        n.setRead(false);
        n.setSender(jr.getBand().getName());
        notificationRepository.save(n);
        notificationPublisher.publish(jr.getUser().getId(), n);

        existingMembers.forEach(member -> {
            Notification mn = new Notification();
            mn.setUser(member);
            mn.setMessage(jr.getUser().getName() + " has joined " + b.getName() + " as " + bm.getRole() + ".");
            mn.setRead(false);
            mn.setSender(b.getName());
            notificationRepository.save(mn);
            notificationPublisher.publish(member.getId(), mn);
        });

        return jRID;// notify hook for notifications
    }

    private void resolveCompetingRequests(Long positionId, Long acceptedRequestId){
        List<JoinRequest> competing = joinRequestRepository.findByPositionId(positionId).orElse(List.of());
        for (JoinRequest other : competing) {
            if (other.getId().equals(acceptedRequestId) || other.getStatus() != RequestStatus.PENDING) {
                continue;
            }
            other.setStatus(RequestStatus.REJECTED);
            joinRequestRepository.save(other);

            Notification n = new Notification();
            n.setUser(other.getUser());
            n.setMessage("The " + other.getPosition().getInstrument().getName() + " position for " + other.getBand().getName() + " has been filled by someone else.");
            n.setRead(false);
            n.setSender(other.getBand().getName());
            notificationRepository.save(n);
            notificationPublisher.publish(other.getUser().getId(), n);
        }
    }


}
