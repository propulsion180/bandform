package xyz.wmmp.bandform_backend.resolvers;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import xyz.wmmp.bandform_backend.data.Band;
import xyz.wmmp.bandform_backend.data.Instrument;
import xyz.wmmp.bandform_backend.data.User;
import xyz.wmmp.bandform_backend.services.*;
import xyz.wmmp.bandform_backend.services.RankingService.ScoredUser;
import xyz.wmmp.bandform_backend.services.RankingService.SearchArea;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RandomizedBandCreatorTest {

    @Mock private BandService bandService;
    @Mock private UserService userService;
    @Mock private InstrumentService instrumentService;
    @Mock private BandMemberService bandMemberService;
    @Mock private RankingService rankingService;
    @Mock private BandPositionService bandPositionService;
    @Mock private NotificationService notificationService;

    private RandomizedBandCreator creator;

    private final Instrument guitar = new Instrument(1L, "Guitar");
    private final Instrument bass = new Instrument(2L, "Bass");
    private final Instrument drums = new Instrument(3L, "Drums");

    private final User owner = user(1L, guitar);
    private final Band band = new Band();

    @BeforeEach
    void setUp() {
        creator = new RandomizedBandCreator(bandService, userService, instrumentService,
                bandMemberService, rankingService, bandPositionService, notificationService);
    }

    private static User user(long id, Instrument... instruments) {
        User u = new User();
        u.setId(id);
        u.setInstruments(List.of(instruments));
        return u;
    }

    private static ScoredUser scored(User u, double score) {
        return new ScoredUser(u, score);
    }

    // ---- bestMatch ----

    @Test
    void bestMatchTakesHighestScoreWhereverTheInstrumentIsListed() {
        User plays2nd = user(2L, guitar, bass);   // bass listed 2nd, higher score
        User plays1st = user(3L, bass);           // bass listed 1st, lower score
        List<ScoredUser> ranked = List.of(scored(plays2nd, 100), scored(plays1st, 50));

        assertThat(RandomizedBandCreator.bestMatch(ranked, bass, Set.of())).isSameAs(plays2nd);
    }

    @Test
    void bestMatchBreaksTiesByWhoListsTheInstrumentEarlier() {
        User plays2nd = user(2L, guitar, bass);
        User plays1st = user(3L, bass);
        List<ScoredUser> ranked = List.of(scored(plays2nd, 50), scored(plays1st, 50));

        assertThat(RandomizedBandCreator.bestMatch(ranked, bass, Set.of())).isSameAs(plays1st);
    }

    @Test
    void bestMatchSkipsTakenUsersAndNonPlayers() {
        User taken = user(2L, bass);
        User guitarist = user(3L, guitar);
        List<ScoredUser> ranked = List.of(scored(taken, 90), scored(guitarist, 10));

        assertThat(RandomizedBandCreator.bestMatch(ranked, bass, Set.of(2L))).isNull();
    }

    // ---- versatility ----

    @Test
    void zeroVersatilityWeightLeavesRankingUnchanged() {
        List<ScoredUser> ranked = List.of(scored(user(2L, bass), 90), scored(user(3L, bass, drums, guitar), 50));

        assertThat(RandomizedBandCreator.withVersatility(ranked, Set.of(guitar, bass, drums), 0)).isSameAs(ranked);
    }

    @Test
    void versatilityWeightPromotesPlayersWhoCoverMoreBandInstruments() {
        User specialist = user(2L, bass);
        User multi = user(3L, bass, drums, guitar);   // plays 3 band instruments -> 2 extra
        List<ScoredUser> ranked = List.of(scored(specialist, 90), scored(multi, 50));

        List<ScoredUser> weighted = RandomizedBandCreator.withVersatility(ranked, Set.of(guitar, bass, drums), 3);

        // 50 + 3 * 10 * 2 = 110 beats the specialist's unchanged 90
        assertThat(weighted).extracting(ScoredUser::user).containsExactly(multi, specialist);
        assertThat(weighted.get(0).score()).isEqualTo(110.0);
        assertThat(RandomizedBandCreator.bestMatch(weighted, bass, Set.of())).isSameAs(multi);
    }

    @Test
    void versatilityIgnoresInstrumentsTheBandDoesNotNeed() {
        Instrument violin = new Instrument(9L, "Violin");
        List<ScoredUser> ranked = List.of(scored(user(2L, bass, violin), 50));

        assertThat(RandomizedBandCreator.withVersatility(ranked, Set.of(guitar, bass), 5).get(0).score()).isEqualTo(50.0);
    }

    @Test
    void rejectsVersatilityWeightOutsideRangeBeforeCreatingAnything() {
        assertThatThrownBy(() -> creator.randomizedBandCreator(1L, "Guitar", "Lead", "Name", List.of("Bass"),
                "Auckland", "Auckland", "New Zealand", List.of("Rock"), "desc", 11, SearchArea.ANYWHERE))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(bandService);
    }

    // ---- search widening ----

    private void stubBandAndInstruments() {
        when(userService.getUserById(1L)).thenReturn(owner);
        when(bandService.createBand(anyString(), anyString(), anyString(), any(), anyString(), anyList(), eq(owner))).thenReturn(band);
        when(instrumentService.getInstrumentsByNameAndAddIfNecessary(List.of("Guitar"))).thenReturn(List.of(guitar));
        when(instrumentService.getInstrumentsByNameAndAddIfNecessary(List.of("Guitar", "Bass", "Drums")))
                .thenReturn(List.of(guitar, bass, drums));
    }

    private void stubArea(SearchArea area, List<ScoredUser> result) {
        when(rankingService.rankCandidates(eq(band), anyCollection(), eq(area),
                anyBoolean(), anyBoolean(), anyInt(), anyInt(), any())).thenReturn(result);
    }

    private Band create() {
        return create(SearchArea.ANYWHERE);
    }

    private Band create(SearchArea widest) {
        return creator.randomizedBandCreator(1L, "Guitar", "Lead", "Name", List.of("Guitar", "Bass", "Drums"),
                "Auckland", "Auckland", "New Zealand", List.of("Rock"), "desc", 0, widest);
    }

    @Test
    void widensFromCityToRegionToCountryToAnywhereAndLeavesUnfilledPositionsOpen() {
        band.setRegion("Auckland");
        stubBandAndInstruments();
        User localBassist = user(2L, bass);
        stubArea(SearchArea.CITY, List.of(scored(localBassist, 80)));
        stubArea(SearchArea.REGION, List.of(scored(localBassist, 60)));    // already taken, must not be reused
        stubArea(SearchArea.COUNTRY, List.of(scored(localBassist, 50)));
        stubArea(SearchArea.ANYWHERE, List.of());

        create();

        verify(bandMemberService).createBandMember(band, owner, List.of(guitar), "Lead");
        verify(bandMemberService).createBandMember(band, localBassist, List.of(bass), "Bass");
        verify(bandPositionService).createBandPosition(band, drums, "");
        verify(bandPositionService, never()).createBandPosition(band, bass, "");
        verify(bandPositionService, never()).createBandPosition(band, guitar, "");
        verify(notificationService).send(eq(localBassist), any(), anyString());
        verify(notificationService, never()).send(eq(owner), any(), anyString());
    }

    @Test
    void stopsSearchingOnceEveryInstrumentIsFilled() {
        stubBandAndInstruments();
        User bassist = user(2L, bass);
        User drummer = user(3L, drums);
        stubArea(SearchArea.CITY, List.of(scored(bassist, 80), scored(drummer, 70)));

        create();

        verify(rankingService, never()).rankCandidates(any(), anyCollection(), eq(SearchArea.COUNTRY),
                anyBoolean(), anyBoolean(), anyInt(), anyInt(), any());
        verify(bandMemberService).createBandMember(band, drummer, List.of(drums), "Drums");
        verify(bandPositionService, never()).createBandPosition(any(Band.class), any(Instrument.class), anyString());
    }

    @Test
    void ranksOnlyOptedInStatuses() {
        stubBandAndInstruments();
        stubArea(SearchArea.CITY, List.of());
        stubArea(SearchArea.COUNTRY, List.of());
        stubArea(SearchArea.ANYWHERE, List.of());

        create();

        verify(rankingService).rankCandidates(eq(band), anyCollection(), eq(SearchArea.CITY),
                eq(true), eq(true), anyInt(), anyInt(), eq(RandomizedBandCreator.MATCHABLE_STATUSES));
    }

    @Test
    void stopsWideningAtTheChosenSearchArea() {
        stubBandAndInstruments();
        stubArea(SearchArea.CITY, List.of());

        create(SearchArea.CITY);

        verify(rankingService, never()).rankCandidates(any(), anyCollection(), eq(SearchArea.COUNTRY),
                anyBoolean(), anyBoolean(), anyInt(), anyInt(), any());
        verify(bandPositionService).createBandPosition(band, bass, "");
        verify(bandPositionService).createBandPosition(band, drums, "");
    }

    @Test
    void searchOrderSkipsRegionWhenTheBandHasNone() {
        assertThat(RandomizedBandCreator.searchOrder(SearchArea.ANYWHERE, null))
                .containsExactly(SearchArea.CITY, SearchArea.COUNTRY, SearchArea.ANYWHERE);
        assertThat(RandomizedBandCreator.searchOrder(SearchArea.COUNTRY, "Auckland"))
                .containsExactly(SearchArea.CITY, SearchArea.REGION, SearchArea.COUNTRY);
    }

    @Test
    void fillsTwoSlotsOfTheSameInstrumentWithDifferentPeople() {
        when(userService.getUserById(1L)).thenReturn(owner);
        when(bandService.createBand(anyString(), anyString(), anyString(), any(), anyString(), anyList(), eq(owner))).thenReturn(band);
        when(instrumentService.getInstrumentsByNameAndAddIfNecessary(List.of("Guitar"))).thenReturn(List.of(guitar));
        when(instrumentService.getInstrumentsByNameAndAddIfNecessary(List.of("Guitar", "Guitar", "Guitar")))
                .thenReturn(List.of(guitar, guitar, guitar));
        User first = user(2L, guitar);
        User second = user(3L, guitar);
        stubArea(SearchArea.CITY, List.of(scored(first, 90), scored(second, 80)));

        creator.randomizedBandCreator(1L, "Guitar", "Lead", "Name", List.of("Guitar", "Guitar", "Guitar"),
                "Auckland", null, "New Zealand", List.of(), "desc", 0, SearchArea.CITY);

        // The creator fills one guitar slot; the other two go to two different people.
        verify(bandMemberService).createBandMember(band, first, List.of(guitar), "Guitar");
        verify(bandMemberService).createBandMember(band, second, List.of(guitar), "Guitar");
        verify(bandPositionService, never()).createBandPosition(any(Band.class), any(Instrument.class), anyString());
    }
}
