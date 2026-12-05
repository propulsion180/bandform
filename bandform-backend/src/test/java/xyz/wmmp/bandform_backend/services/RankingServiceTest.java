package xyz.wmmp.bandform_backend.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;
import xyz.wmmp.bandform_backend.data.Band;
import xyz.wmmp.bandform_backend.data.BandPosition;
import xyz.wmmp.bandform_backend.data.Genre;
import xyz.wmmp.bandform_backend.data.Instrument;
import xyz.wmmp.bandform_backend.data.SearchArea;
import xyz.wmmp.bandform_backend.data.User;
import xyz.wmmp.bandform_backend.repositories.UserRepository;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Pins the recommender scoring so the math doesn't silently drift. The
 * SQL Specification is exercised elsewhere; here findAll(spec) is stubbed so we
 * assert only the in-memory scoring in RankingService.rankedUsers.
 */
@ExtendWith(MockitoExtension.class)
class RankingServiceTest {

    @Mock
    private UserRepository userRepository;

    private RankingService rankingService;

    private final Genre rock = new Genre(1L, "Rock");
    private final Instrument guitar = new Instrument(1L, "Guitar");
    private final Instrument bass = new Instrument(2L, "Bass");

    @BeforeEach
    void setUp() {
        rankingService = new RankingService(userRepository);
    }

    private Band bandInAuckland(List<Genre> genres, Instrument... openInstruments) {
        Band b = new Band();
        b.setCity("Auckland");
        b.setCountry("New Zealand");
        b.setGenres(genres);
        b.setOpenPositions(java.util.Arrays.stream(openInstruments).map(i -> {
            BandPosition p = new BandPosition();
            p.setInstrument(i);
            return p;
        }).toList());
        return b;
    }

    private User user(String city, String country, List<Genre> genres, List<Instrument> instruments) {
        User u = new User();
        u.setCity(city);
        u.setCountry(country);
        u.setGenres(genres);
        u.setInstruments(instruments);
        return u;
    }

    @Test
    void scoresLocationGenreAndSingleInstrumentMatch() {
        Band band = bandInAuckland(List.of(rock), guitar);
        User u = user("Auckland", "New Zealand", List.of(rock), List.of(guitar));
        when(userRepository.findAll(any(Specification.class))).thenReturn(List.of(u));

        Map<User, Double> ranked = rankingService.rankedUsers(band, false, false, false, true, 1, 1);

        // country 15 + city 15 + genre (25/1) + single-instrument match 25 = 80
        assertThat(ranked.get(u)).isCloseTo(80.0, within(1e-9));
    }

    @Test
    void multiInstrumentSplitsTheInstrumentScoreAcrossOpenPositions() {
        Band band = bandInAuckland(List.of(rock), guitar, bass);
        // Matches only one of the two open instruments -> 25/2 = 12.5.
        User u = user("Auckland", "New Zealand", List.of(rock), List.of(guitar));
        when(userRepository.findAll(any(Specification.class))).thenReturn(List.of(u));

        Map<User, Double> ranked = rankingService.rankedUsers(band, false, false, false, false, 1, 1);

        // 15 + 15 + 25 + 12.5 = 67.5
        assertThat(ranked.get(u)).isCloseTo(67.5, within(1e-9));
    }

    @Test
    void locationWeightScalesOnlyTheLocationContribution() {
        Band band = bandInAuckland(List.of(rock), guitar);
        User u = user("Auckland", "New Zealand", List.of(rock), List.of(guitar));
        when(userRepository.findAll(any(Specification.class))).thenReturn(List.of(u));

        Map<User, Double> ranked = rankingService.rankedUsers(band, false, false, false, true, 2, 1);

        // (15 + 15) * locWeight(2) + genre 25 * genreWeight(1) + single-instrument 25 = 110
        assertThat(ranked.get(u)).isCloseTo(110.0, within(1e-9));
    }

    @Test
    void genreWeightScalesTheGenreContribution() {
        Band band = bandInAuckland(List.of(rock), guitar);
        User u = user("Auckland", "New Zealand", List.of(rock), List.of(guitar));
        when(userRepository.findAll(any(Specification.class))).thenReturn(List.of(u));

        Map<User, Double> ranked = rankingService.rankedUsers(band, false, false, false, true, 1, 3);

        // (15 + 15) * 1 + 25 * genreWeight(3) + 25 = 130
        assertThat(ranked.get(u)).isCloseTo(130.0, within(1e-9));
    }

    @Test
    void rankedUsersIteratesBestScoreFirst() {
        Band band = bandInAuckland(List.of(rock), guitar);
        User far = user("Sydney", "Australia", List.of(rock), List.of(guitar));
        User near = user("Auckland", "New Zealand", List.of(rock), List.of(guitar));
        User mid = user("Wellington", "New Zealand", List.of(rock), List.of(guitar));
        when(userRepository.findAll(any(Specification.class))).thenReturn(List.of(far, near, mid));

        Map<User, Double> ranked = rankingService.rankedUsers(band, false, false, false, true, 1, 1);

        assertThat(ranked.keySet()).containsExactly(near, mid, far);
    }

    @Test
    void rankCandidatesScoresAgainstExplicitInstrumentsWhenBandHasNoOpenPositions() {
        Band band = bandInAuckland(List.of(rock)); // no open positions
        User guitarist = user("Auckland", "New Zealand", List.of(rock), List.of(guitar));
        User bassist = user("Auckland", "New Zealand", List.of(rock), List.of(bass));
        when(userRepository.findAll(any(Specification.class))).thenReturn(List.of(bassist, guitarist));

        List<RankingService.ScoredUser> ranked =
                rankingService.rankCandidates(band, List.of(guitar), SearchArea.ANYWHERE, false, true, 1, 1, null);

        assertThat(ranked).extracting(RankingService.ScoredUser::user).containsExactly(guitarist, bassist);
        assertThat(ranked.get(0).score()).isCloseTo(80.0, within(1e-9));
        assertThat(ranked.get(1).score()).isCloseTo(55.0, within(1e-9));
    }

    @Test
    void noMatchesScoresZero() {
        Band band = bandInAuckland(List.of(rock), guitar);
        User u = user("Sydney", "Australia", List.of(new Genre(9L, "Jazz")), List.of(bass));
        when(userRepository.findAll(any(Specification.class))).thenReturn(List.of(u));

        Map<User, Double> ranked = rankingService.rankedUsers(band, false, false, false, true, 1, 1);

        assertThat(ranked.get(u)).isCloseTo(0.0, within(1e-9));
    }

    @Test
    void sameRegionScoresBetweenSameCountryAndSameCity() {
        Band band = bandInAuckland(List.of(rock), guitar);
        band.setRegion("Auckland");
        User northShore = user("North Shore", "New Zealand", List.of(rock), List.of(guitar));
        northShore.setRegion("auckland");   // case-insensitive
        User wellington = user("Wellington", "New Zealand", List.of(rock), List.of(guitar));
        wellington.setRegion("Wellington");
        when(userRepository.findAll(any(Specification.class))).thenReturn(List.of(wellington, northShore));

        Map<User, Double> ranked = rankingService.rankedUsers(band, false, false, false, true, 1, 1);

        // country 15 + region 10 + genre 25 + instrument 25 = 75 vs 15 + 25 + 25 = 65
        assertThat(ranked.get(northShore)).isCloseTo(75.0, within(1e-9));
        assertThat(ranked.get(wellington)).isCloseTo(65.0, within(1e-9));
        assertThat(ranked.keySet()).containsExactly(northShore, wellington);
    }

    @Test
    void cityAndCountryMatchIgnoringCaseAndSpaces() {
        Band band = bandInAuckland(List.of(rock), guitar);
        User u = user(" auckland ", "NEW ZEALAND", List.of(rock), List.of(guitar));
        when(userRepository.findAll(any(Specification.class))).thenReturn(List.of(u));

        Map<User, Double> ranked = rankingService.rankedUsers(band, false, false, false, true, 1, 1);

        assertThat(ranked.get(u)).isCloseTo(80.0, within(1e-9));
    }

    @Test
    void bandWithNoGenresAcceptsEveryGenre() {
        Band band = bandInAuckland(List.of(), guitar);
        User jazz = user("Auckland", "New Zealand", List.of(new Genre(9L, "Jazz")), List.of(guitar));
        when(userRepository.findAll(any(Specification.class))).thenReturn(List.of(jazz));

        // sameGenre=true would normally require a shared genre; with no band genres it can't exclude anyone.
        List<RankingService.ScoredUser> ranked =
                rankingService.rankCandidates(band, List.of(guitar), SearchArea.ANYWHERE, true, true, 1, 1, null);

        assertThat(ranked).extracting(RankingService.ScoredUser::user).containsExactly(jazz);
    }
}
