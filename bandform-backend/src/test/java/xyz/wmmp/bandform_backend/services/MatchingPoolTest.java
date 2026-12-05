package xyz.wmmp.bandform_backend.services;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import xyz.wmmp.bandform_backend.data.User;
import xyz.wmmp.bandform_backend.data.UserStatus;
import xyz.wmmp.bandform_backend.repositories.BandMemberRepository;
import xyz.wmmp.bandform_backend.repositories.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MatchingPoolTest {

    @Mock private UserRepository userRepository;
    @Mock private BandMemberRepository bandMemberRepository;
    @InjectMocks private MatchingPool matchingPool;

    private static User user(UserStatus status) {
        User u = new User();
        u.setId(5L);
        u.setStatus(status);
        return u;
    }

    @Test
    void joiningTakesAnOptedInUserOutOfMatching() {
        User u = user(UserStatus.NOBANDRAND);

        matchingPool.markJoined(u);

        assertThat(u.getStatus()).isEqualTo(UserStatus.BAND);
        verify(userRepository).updateStatus(5L, UserStatus.BAND);
    }

    @Test
    void leavingTheLastBandMakesTheUserMatchableAgain() {
        User u = user(UserStatus.BAND);
        when(bandMemberRepository.existsByUserId(5L)).thenReturn(false);

        matchingPool.returnIfBandless(u);

        verify(userRepository).updateStatus(5L, UserStatus.NOBANDRAND);
    }

    @Test
    void leavingOneOfSeveralBandsChangesNothing() {
        User u = user(UserStatus.BAND);
        when(bandMemberRepository.existsByUserId(5L)).thenReturn(true);

        matchingPool.returnIfBandless(u);

        verify(userRepository, never()).updateStatus(anyLong(), any());
    }
}
