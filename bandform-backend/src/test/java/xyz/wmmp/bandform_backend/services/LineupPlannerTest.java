package xyz.wmmp.bandform_backend.services;

import org.junit.jupiter.api.Test;
import xyz.wmmp.bandform_backend.data.Instrument;
import xyz.wmmp.bandform_backend.data.SearchArea;
import xyz.wmmp.bandform_backend.data.User;
import xyz.wmmp.bandform_backend.services.RankingService.ScoredUser;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class LineupPlannerTest {

    private final Instrument guitar = new Instrument(1L, "Guitar");
    private final Instrument bass = new Instrument(2L, "Bass");
    private final Instrument drums = new Instrument(3L, "Drums");

    private static User user(long id, Instrument... instruments) {
        User u = new User();
        u.setId(id);
        u.setName("U" + id);
        u.setInstruments(List.of(instruments));
        return u;
    }

    private static ScoredUser scored(User u, double score) {
        return new ScoredUser(u, score);
    }

    /** Ranker over fixed lists; records which areas were queried. */
    private static final class FakeRanker implements LineupPlanner.Ranker {
        final Map<SearchArea, List<ScoredUser>> byArea = new EnumMap<>(SearchArea.class);
        final List<SearchArea> asked = new ArrayList<>();

        FakeRanker in(SearchArea area, ScoredUser... users) {
            byArea.put(area, List.of(users));
            return this;
        }

        @Override
        public List<ScoredUser> rank(SearchArea area) {
            asked.add(area);
            return byArea.getOrDefault(area, List.of());
        }
    }

    private LineupPlanner planner(FakeRanker ranker, SearchArea widest, String region, int versatility) {
        return new LineupPlanner(LineupPlanner.searchOrder(widest, region), ranker, Set.of(guitar, bass, drums), versatility);
    }

    @Test
    void widensOnlyForSlotsANarrowerAreaCouldNotFill() {
        User cityBassist = user(2, bass);
        User regionDrummer = user(3, drums);
        FakeRanker ranker = new FakeRanker()
                .in(SearchArea.CITY, scored(cityBassist, 90))
                .in(SearchArea.REGION, scored(cityBassist, 90), scored(regionDrummer, 70));

        List<LineupPlanner.Slot> plan = planner(ranker, SearchArea.ANYWHERE, "Auckland", 0)
                .plan(List.of(bass, drums), Set.of(), 0);

        assertThat(plan).extracting(LineupPlanner.Slot::first).containsExactly(cityBassist, regionDrummer);
        assertThat(ranker.asked).containsExactly(SearchArea.CITY, SearchArea.REGION);
    }

    @Test
    void stopsAtTheChosenSearchAreaAndSkipsRegionWithoutOne() {
        FakeRanker ranker = new FakeRanker().in(SearchArea.COUNTRY, scored(user(3, drums), 50));

        List<LineupPlanner.Slot> capped = planner(ranker, SearchArea.CITY, null, 0).plan(List.of(drums), Set.of(), 0);

        assertThat(capped.get(0).first()).isNull();
        assertThat(ranker.asked).containsExactly(SearchArea.CITY);
        assertThat(LineupPlanner.searchOrder(SearchArea.ANYWHERE, " "))
                .containsExactly(SearchArea.CITY, SearchArea.COUNTRY, SearchArea.ANYWHERE);
    }

    @Test
    void fillsRepeatedSlotsWithDifferentPeopleAndOffersAlternatives() {
        User d1 = user(11, drums), d2 = user(12, drums), d3 = user(13, drums), d4 = user(14, drums);
        FakeRanker ranker = new FakeRanker().in(SearchArea.CITY, scored(d1, 90), scored(d2, 80), scored(d3, 70), scored(d4, 60));

        List<LineupPlanner.Slot> plan = planner(ranker, SearchArea.CITY, null, 0).plan(List.of(drums, drums), Set.of(), 3);

        assertThat(plan).extracting(LineupPlanner.Slot::first).containsExactly(d1, d2);
        // Runners-up never include anyone already proposed for a slot.
        assertThat(plan.get(0).alternatives()).containsExactly(d3, d4);
        assertThat(plan.get(1).alternatives()).containsExactly(d3, d4);
    }

    @Test
    void neverProposesExcludedMusicians() {
        User reserved = user(5, bass);
        User free = user(6, bass);
        FakeRanker ranker = new FakeRanker().in(SearchArea.CITY, scored(reserved, 99), scored(free, 10));

        List<LineupPlanner.Slot> plan = planner(ranker, SearchArea.CITY, null, 0).plan(List.of(bass), Set.of(5L), 3);

        assertThat(plan.get(0).first()).isSameAs(free);
        assertThat(plan.get(0).alternatives()).isEmpty();
    }

    @Test
    void pickOneReturnsTheBestFreeMusicianOrNull() {
        User a = user(7, guitar), b = user(8, guitar);
        FakeRanker ranker = new FakeRanker().in(SearchArea.CITY, scored(a, 90), scored(b, 80));
        LineupPlanner planner = planner(ranker, SearchArea.CITY, null, 0);

        assertThat(planner.pickOne(guitar, Set.of(7L))).isSameAs(b);
        assertThat(planner.pickOne(guitar, Set.of(7L, 8L))).isNull();
    }

    // ---- ranking helpers carried over from the old creator ----

    @Test
    void bestMatchTakesHighestScoreAndBreaksTiesByWhoListsTheInstrumentEarlier() {
        User listsBassSecond = user(2, guitar, bass);
        User listsBassFirst = user(3, bass);

        assertThat(LineupPlanner.bestMatch(List.of(scored(listsBassSecond, 100), scored(listsBassFirst, 50)), bass, Set.of()))
                .isSameAs(listsBassSecond);
        assertThat(LineupPlanner.bestMatch(List.of(scored(listsBassSecond, 50), scored(listsBassFirst, 50)), bass, Set.of()))
                .isSameAs(listsBassFirst);
    }

    @Test
    void versatilityWeightPromotesPlayersWhoCoverMoreBandInstruments() {
        User specialist = user(2, bass);
        User multi = user(3, bass, drums, guitar);
        List<ScoredUser> ranked = List.of(scored(specialist, 90), scored(multi, 50));

        assertThat(LineupPlanner.withVersatility(ranked, Set.of(guitar, bass, drums), 0)).isSameAs(ranked);
        List<ScoredUser> weighted = LineupPlanner.withVersatility(ranked, Set.of(guitar, bass, drums), 3);
        // 50 + 3 * 10 * 2 extra instruments = 110
        assertThat(weighted).extracting(ScoredUser::user).containsExactly(multi, specialist);
        assertThat(weighted.get(0).score()).isEqualTo(110.0);
    }
}
