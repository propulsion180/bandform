package xyz.wmmp.bandform_backend.services;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import xyz.wmmp.bandform_backend.data.UserStatus;

import static org.assertj.core.api.Assertions.assertThat;

class MembershipStatusTest {

    @ParameterizedTest
    @CsvSource({
            "NOBANDRAND, BAND",
            "BANDRAND, BAND",
            "BAND, BAND",
            "NOBANDSEL, BANDSEL",
            "BANDSEL, BANDSEL",
    })
    void joiningLeavesAutomaticMatchingButKeepsHandPickedPreference(UserStatus before, UserStatus after) {
        assertThat(MembershipStatus.afterJoining(before)).isEqualTo(after);
    }

    @ParameterizedTest
    @CsvSource({
            "BAND, NOBANDRAND",
            "BANDRAND, NOBANDRAND",
            "BANDSEL, NOBANDSEL",
            "NOBANDRAND, NOBANDRAND",
            "NOBANDSEL, NOBANDSEL",
    })
    void leavingTheLastBandMakesTheUserMatchableAgain(UserStatus before, UserStatus after) {
        assertThat(MembershipStatus.afterLeavingLastBand(before)).isEqualTo(after);
    }
}
