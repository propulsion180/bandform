package xyz.wmmp.bandform_backend.resolvers;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import xyz.wmmp.bandform_backend.data.Band;
import xyz.wmmp.bandform_backend.data.Instrument;
import xyz.wmmp.bandform_backend.data.User;
import xyz.wmmp.bandform_backend.data.UserStatus;
import xyz.wmmp.bandform_backend.services.*;
import xyz.wmmp.bandform_backend.services.RankingService.ScoredUser;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Controller
public class RandomizedBandCreator {

    /** Only users who opted in to random matching are candidates. */
    static final List<UserStatus> MATCHABLE_STATUSES = List.of(UserStatus.NOBANDRAND, UserStatus.BANDRAND);

    /**
     * Search areas tried in order: same city, then same country, then anywhere.
     * A wider area is only searched for instruments a narrower one couldn't fill.
     */
    enum SearchArea {
        CITY(true, true), COUNTRY(false, true), ANYWHERE(false, false);

        final boolean withinCity;
        final boolean withinCountry;

        SearchArea(boolean withinCity, boolean withinCountry) {
            this.withinCity = withinCity;
            this.withinCountry = withinCountry;
        }
    }

    static final int MAX_VERSATILITY_WEIGHT = 10;
    /** Points per unit of versatility weight for each further band instrument a candidate plays. */
    static final double VERSATILITY_POINTS = 10.0;

    private static final int LOC_WEIGHT = 5;
    private static final int GENRE_WEIGHT = 5;

    private final BandService bandService;
    private final UserService userService;
    private final InstrumentService instrumentService;
    private final BandMemberService bandMemberService;
    private final RankingService rankingService;
    private final BandPositionService bandPositionService;
    private final NotificationService notificationService;

    public RandomizedBandCreator(BandService bandService, UserService userService, InstrumentService instrumentService, BandMemberService bandMemberService, RankingService rankingService, BandPositionService bandPositionService, NotificationService notificationService) {
        this.bandService = bandService;
        this.userService = userService;
        this.instrumentService = instrumentService;
        this.bandMemberService = bandMemberService;
        this.rankingService = rankingService;
        this.bandPositionService = bandPositionService;
        this.notificationService = notificationService;
    }


    @PreAuthorize("isAuthenticated() and (hasAnyRole('ADMIN', 'OWNER') or #yourUID.toString() == authentication.principal)")
    @MutationMapping
    public Band randomizedBandCreator(
            @Argument Long yourUID,
            @Argument String yourInstrument,
            @Argument String yourRole,
            @Argument String name,
            @Argument List<String> instruments,
            @Argument String city,
            @Argument String country,
            @Argument List<String> genres,
            @Argument String description,
            @Argument Integer versatilityWeight
    ){
        if (versatilityWeight == null || versatilityWeight < 0 || versatilityWeight > MAX_VERSATILITY_WEIGHT) {
            throw new IllegalArgumentException("Versatility weight must be between 0 and " + MAX_VERSATILITY_WEIGHT + ".");
        }

        User creator = userService.getUserById(yourUID);
        Band b = bandService.createBand(name, description, city, country, genres, creator);

        Instrument creatorInstrument = instrumentService.getInstrumentsByNameAndAddIfNecessary(List.of(yourInstrument)).getFirst();
        bandMemberService.createBandMember(b, creator, List.of(creatorInstrument), yourRole);

        // `instruments` is what the finished band must contain. If the creator's
        // instrument is on the list, the creator fills that slot.
        List<Instrument> toFill = new ArrayList<>(instrumentService.getInstrumentsByNameAndAddIfNecessary(instruments));
        toFill.remove(creatorInstrument);

        Set<Instrument> bandInstruments = new HashSet<>(toFill);
        bandInstruments.add(creatorInstrument);

        Set<Long> taken = new HashSet<>();
        taken.add(creator.getId());

        // Each area is ranked at most once, and only if a narrower area left
        // instruments unfilled.
        List<Instrument> unfilled = toFill;
        for (SearchArea area : SearchArea.values()) {
            if (unfilled.isEmpty()) break;
            List<ScoredUser> candidates = withVersatility(
                    rankingService.rankCandidates(
                            b, unfilled, area.withinCity, area.withinCountry, true, true,
                            LOC_WEIGHT, GENRE_WEIGHT, MATCHABLE_STATUSES),
                    bandInstruments, versatilityWeight);

            List<Instrument> stillUnfilled = new ArrayList<>();
            for (Instrument instrument : unfilled) {
                User match = bestMatch(candidates, instrument, taken);
                if (match == null) {
                    stillUnfilled.add(instrument);
                } else {
                    bandMemberService.createBandMember(b, match, List.of(instrument), instrument.getName());
                    notificationService.send(match, b.getName(), creator.getName() + " formed " + b.getName()
                            + " through automatic matching and added you on " + instrument.getName() + ".");
                    taken.add(match.getId());
                }
            }
            unfilled = stillUnfilled;
        }

        // Nobody found anywhere: leave an open position the creator can fill by invitation.
        for (Instrument instrument : unfilled) {
            bandPositionService.createBandPosition(b, instrument, "");
        }

        return b;
    }

    /**
     * Adds a bonus for each further band instrument a candidate plays beyond
     * the one they would fill, scaled by {@code weight}, and re-sorts best
     * first. Weight 0 leaves the ranking unchanged.
     */
    static List<ScoredUser> withVersatility(List<ScoredUser> ranked, Set<Instrument> bandInstruments, int weight) {
        if (weight == 0) return ranked;
        return ranked.stream()
                .map(su -> {
                    long plays = su.user().getInstruments().stream().distinct().filter(bandInstruments::contains).count();
                    long extra = Math.max(0, plays - 1);
                    return new ScoredUser(su.user(), su.score() + weight * VERSATILITY_POINTS * extra);
                })
                .sorted(Comparator.comparingDouble(ScoredUser::score).reversed())
                .toList();
    }

    /**
     * Highest-scoring free candidate who plays {@code instrument}. On equal
     * scores, the one who lists it earlier (closer to their main instrument) wins.
     */
    static User bestMatch(List<ScoredUser> rankedCandidates, Instrument instrument, Set<Long> taken) {
        User best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        int bestIndex = Integer.MAX_VALUE;
        for (ScoredUser candidate : rankedCandidates) {
            User u = candidate.user();
            if (taken.contains(u.getId())) continue;
            int index = u.getInstruments().indexOf(instrument);
            if (index < 0) continue;
            if (candidate.score() > bestScore || (candidate.score() == bestScore && index < bestIndex)) {
                best = u;
                bestScore = candidate.score();
                bestIndex = index;
            }
        }
        return best;
    }

}
