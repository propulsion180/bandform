package xyz.wmmp.bandform_backend.services;

import xyz.wmmp.bandform_backend.data.Instrument;
import xyz.wmmp.bandform_backend.data.SearchArea;
import xyz.wmmp.bandform_backend.data.User;
import xyz.wmmp.bandform_backend.services.RankingService.ScoredUser;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pure slot-filling logic for automatic band creation: no database access, so
 * it's fully unit-testable. Candidates come from a {@link Ranker}, one search
 * area at a time, narrowest first.
 */
public final class LineupPlanner {

    /** Points per unit of versatility weight for each further band instrument a candidate plays. */
    static final double VERSATILITY_POINTS = 10.0;

    /** Ranks the candidates within one search area, best first. */
    @FunctionalInterface
    public interface Ranker {
        List<ScoredUser> rank(SearchArea area);
    }

    /** A slot's proposed musician (null when nobody is available) and runners-up to swap in. */
    public record Slot(Instrument instrument, User first, List<User> alternatives) {}

    private final List<SearchArea> areas;
    private final Ranker ranker;
    private final Set<Instrument> bandInstruments;
    private final int versatility;
    private final Map<SearchArea, List<ScoredUser>> ranked = new EnumMap<>(SearchArea.class);

    public LineupPlanner(List<SearchArea> areas, Ranker ranker, Set<Instrument> bandInstruments, int versatility) {
        this.areas = areas;
        this.ranker = ranker;
        this.bandInstruments = bandInstruments;
        this.versatility = versatility;
    }

    /**
     * Fills each slot with the best free musician, widening area by area: a
     * slot only looks further out if nobody nearer is free. Then lists up to
     * {@code alternatives} runners-up per slot (they may repeat across slots of
     * the same instrument; the caller stops one musician being chosen twice).
     */
    public List<Slot> plan(List<Instrument> slots, Set<Long> excluded, int alternatives) {
        Set<Long> taken = new HashSet<>(excluded);
        User[] firsts = new User[slots.size()];
        for (SearchArea area : areas) {
            List<ScoredUser> candidates = rankedIn(area);
            boolean anyOpen = false;
            for (int i = 0; i < slots.size(); i++) {
                if (firsts[i] != null) continue;
                User match = bestMatch(candidates, slots.get(i), taken);
                if (match != null) {
                    firsts[i] = match;
                    taken.add(match.getId());
                } else {
                    anyOpen = true;
                }
            }
            if (!anyOpen) break;
        }

        List<Slot> result = new ArrayList<>();
        for (int i = 0; i < slots.size(); i++) {
            List<User> alts = new ArrayList<>();
            if (alternatives > 0) {
                Set<Long> skip = new HashSet<>(taken);
                for (SearchArea area : areas) {
                    while (alts.size() < alternatives) {
                        User next = bestMatch(rankedIn(area), slots.get(i), skip);
                        if (next == null) break;
                        alts.add(next);
                        skip.add(next.getId());
                    }
                }
            }
            result.add(new Slot(slots.get(i), firsts[i], alts));
        }
        return result;
    }

    /** The single best free musician for one instrument (backfill and substitutions). */
    public User pickOne(Instrument instrument, Set<Long> excluded) {
        for (SearchArea area : areas) {
            User match = bestMatch(rankedIn(area), instrument, excluded);
            if (match != null) return match;
        }
        return null;
    }

    private List<ScoredUser> rankedIn(SearchArea area) {
        return ranked.computeIfAbsent(area, a -> withVersatility(ranker.rank(a), bandInstruments, versatility));
    }

    /** The areas to search, narrowest first, up to and including {@code widest}; REGION only if the band has one. */
    public static List<SearchArea> searchOrder(SearchArea widest, String bandRegion) {
        boolean hasRegion = bandRegion != null && !bandRegion.isBlank();
        SearchArea max = widest == null ? SearchArea.ANYWHERE : widest;
        return Arrays.stream(SearchArea.values())
                .filter(a -> a.ordinal() <= max.ordinal())
                .filter(a -> a != SearchArea.REGION || hasRegion)
                .toList();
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
