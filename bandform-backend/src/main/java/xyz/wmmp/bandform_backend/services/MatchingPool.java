package xyz.wmmp.bandform_backend.services;

import org.springframework.stereotype.Service;
import xyz.wmmp.bandform_backend.data.User;
import xyz.wmmp.bandform_backend.repositories.BandMemberRepository;
import xyz.wmmp.bandform_backend.repositories.UserRepository;

/**
 * Keeps users' matching status in step with their band memberships (rules in
 * MembershipStatus). Depends only on repositories so both BandService and
 * BandMemberService can use it without a circular dependency.
 */
@Service
public class MatchingPool {

    private final UserRepository userRepository;
    private final BandMemberRepository bandMemberRepository;

    public MatchingPool(UserRepository userRepository, BandMemberRepository bandMemberRepository) {
        this.userRepository = userRepository;
        this.bandMemberRepository = bandMemberRepository;
    }

    /** A user who joins a band leaves automatic matching, so they can't be placed in a second band. */
    public void markJoined(User user) {
        user.setStatus(MembershipStatus.afterJoining(user.getStatus()));
        userRepository.updateStatus(user.getId(), user.getStatus());
    }

    /** Once a user belongs to no band at all, they become matchable again. */
    public void returnIfBandless(User user) {
        if (bandMemberRepository.existsByUserId(user.getId())) return;
        user.setStatus(MembershipStatus.afterLeavingLastBand(user.getStatus()));
        userRepository.updateStatus(user.getId(), user.getStatus());
    }
}
