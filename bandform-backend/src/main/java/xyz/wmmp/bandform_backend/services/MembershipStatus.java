package xyz.wmmp.bandform_backend.services;

import xyz.wmmp.bandform_backend.data.UserStatus;

/**
 * How a user's matching status changes as they join and leave bands.
 * Joining takes them out of automatic matching (so they can't be placed in a
 * second band) but remembers whether they only want to be chosen by hand;
 * leaving their last band puts them back in the matching pool.
 */
public final class MembershipStatus {

    private MembershipStatus() {}

    public static UserStatus afterJoining(UserStatus current) {
        if (current == null) return UserStatus.BAND;
        return switch (current) {
            case NOBANDSEL, BANDSEL -> UserStatus.BANDSEL;
            case NOBANDRAND, BANDRAND, BAND -> UserStatus.BAND;
        };
    }

    public static UserStatus afterLeavingLastBand(UserStatus current) {
        if (current == null) return UserStatus.NOBANDRAND;
        return switch (current) {
            case BANDSEL, NOBANDSEL -> UserStatus.NOBANDSEL;
            case BAND, BANDRAND, NOBANDRAND -> UserStatus.NOBANDRAND;
        };
    }
}
