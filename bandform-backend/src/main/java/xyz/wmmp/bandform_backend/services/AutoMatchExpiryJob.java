package xyz.wmmp.bandform_backend.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Expires unanswered auto-matched invitations, which starts backfill for each one. */
@Component
public class AutoMatchExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(AutoMatchExpiryJob.class);

    private final JoinRequestService joinRequestService;

    public AutoMatchExpiryJob(JoinRequestService joinRequestService) {
        this.joinRequestService = joinRequestService;
    }

    @Scheduled(fixedDelayString = "${app.automatch.expiry-check:PT1M}")
    public void run() {
        int expired = joinRequestService.expireOverdueAutoInvites();
        if (expired > 0) {
            log.info("Expired {} auto-matched invitation(s)", expired);
        }
    }
}
