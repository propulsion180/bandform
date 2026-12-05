package xyz.wmmp.bandform_backend.services;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import xyz.wmmp.bandform_backend.data.Band;
import xyz.wmmp.bandform_backend.data.BandMember;
import xyz.wmmp.bandform_backend.data.Instrument;
import xyz.wmmp.bandform_backend.data.User;
import xyz.wmmp.bandform_backend.data.UserStatus;
import xyz.wmmp.bandform_backend.repositories.BandMemberRepository;
import xyz.wmmp.bandform_backend.repositories.BandRepository;
import xyz.wmmp.bandform_backend.repositories.UserRepository;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BandMemberServiceTest {

    @Mock private BandMemberRepository bandMemberRepository;
    @Mock private UserRepository userRepository;
    @Mock private BandRepository bandRepository;
    @Mock private InstrumentService instrumentService;
    @Mock private BandService bandService;
    @Mock private MatchingPool matchingPool;
    @InjectMocks private BandMemberService bandMemberService;

    @Test
    void joiningABandGoesThroughTheMatchingPool() {
        Band band = new Band();
        band.setId(7L);
        User user = new User();
        user.setId(2L);
        user.setStatus(UserStatus.NOBANDRAND);
        when(bandMemberRepository.save(any(BandMember.class))).thenAnswer(inv -> inv.getArgument(0));

        bandMemberService.createBandMember(band, user, List.of(new Instrument(1L, "Bass")), "Bassist");

        verify(matchingPool).markJoined(user);
    }

    @Test
    void leavingABandOffersTheUserBackToTheMatchingPool() {
        Band band = new Band();
        band.setId(7L);
        User user = new User();
        user.setId(2L);
        BandMember bm = new BandMember();
        bm.setId(11L);
        bm.setBand(band);
        bm.setUser(user);
        when(bandMemberRepository.findById(11L)).thenReturn(java.util.Optional.of(bm));

        bandMemberService.removeMember(11L);

        verify(bandMemberRepository).deleteById(11L);
        verify(matchingPool).returnIfBandless(user);
    }
}
