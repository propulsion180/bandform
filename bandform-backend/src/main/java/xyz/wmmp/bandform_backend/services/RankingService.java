package xyz.wmmp.bandform_backend.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import xyz.wmmp.bandform_backend.data.Band;
import xyz.wmmp.bandform_backend.data.BandPosition;
import xyz.wmmp.bandform_backend.data.Genre;
import xyz.wmmp.bandform_backend.data.Instrument;
import xyz.wmmp.bandform_backend.data.User;
import xyz.wmmp.bandform_backend.data.UserStatus;
import xyz.wmmp.bandform_backend.repositories.UserRepository;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class RankingService {

    /** How far from the band to look, from narrowest to widest. */
    public enum SearchArea { CITY, REGION, COUNTRY, ANYWHERE }

    /** A candidate and their score, ordered best-first by {@link #rankCandidates}. */
    public record ScoredUser(User user, double score) {}

    private final UserRepository userRepository;

    @Autowired
    public RankingService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Ranks users against a band's open positions. The returned map iterates
     * best score first.
     */
    public Map<User, Double> rankedUsers(
            Band b,
            Boolean withinCity,
            Boolean withinCountry,
            Boolean sameGenre,
            Boolean singleInstrument,
            Integer locWeight,
            Integer genreWeight
    ){
        Set<Instrument> openInstruments = b.getOpenPositions().stream()
                .map(BandPosition::getInstrument)
                .collect(Collectors.toSet());
        Map<User, Double> ranked = new LinkedHashMap<>();
        SearchArea area = withinCity ? SearchArea.CITY : withinCountry ? SearchArea.COUNTRY : SearchArea.ANYWHERE;
        for (ScoredUser su : rankCandidates(b, openInstruments, area, sameGenre,
                singleInstrument, locWeight, genreWeight, null)) {
            ranked.put(su.user(), su.score());
        }
        return ranked;
    }

    /**
     * Ranks users against an explicit set of wanted instruments, best score
     * first. Used when the band has no open positions yet (e.g. automatic band
     * creation). When {@code statuses} is non-null, only users with one of those
     * statuses are loaded, so the filtering happens in the database.
     * A band with no genres accepts every genre.
     */
    public List<ScoredUser> rankCandidates(
            Band b,
            Collection<Instrument> wantedInstruments,
            SearchArea area,
            boolean sameGenre,
            boolean singleInstrument,
            int locWeight,
            int genreWeight,
            Collection<UserStatus> statuses
    ){
        Specification<User> spec = (root, query, criteriaBuilder) -> criteriaBuilder.conjunction();
        if(area != SearchArea.ANYWHERE){
            spec = spec.and(sameText("country", b.getCountry()));
        }
        if(area == SearchArea.REGION){
            spec = spec.and(sameText("region", b.getRegion()));
        }
        if(area == SearchArea.CITY){
            spec = spec.and(sameText("city", b.getCity()));
        }

        if(sameGenre && !b.getGenres().isEmpty()){
            spec = spec.and((root, query, criteriaBuilder) -> {
                query.distinct(true);
                return root.join("genres").in(b.getGenres());
            });
        }

        if(statuses != null){
            spec = spec.and((root, query, criteriaBuilder) -> root.get("status").in(statuses));
        }

        Set<Instrument> wanted = Set.copyOf(wantedInstruments);

        return userRepository.findAll(spec).stream()
                .map(u -> new ScoredUser(u, score(u, b, wanted, singleInstrument, locWeight, genreWeight)))
                .sorted(Comparator.comparingDouble(ScoredUser::score).reversed())
                .toList();
    }

    /** Case- and whitespace-insensitive equality; a blank band value matches nobody. */
    private static Specification<User> sameText(String field, String value) {
        String wanted = norm(value);
        return (root, query, criteriaBuilder) -> wanted == null
                ? criteriaBuilder.disjunction()
                : criteriaBuilder.equal(criteriaBuilder.lower(criteriaBuilder.trim(root.<String>get(field))), wanted);
    }

    static String norm(String s) {
        return s == null || s.isBlank() ? null : s.trim().toLowerCase();
    }

    private static boolean same(String a, String b) {
        String na = norm(a);
        return na != null && na.equals(norm(b));
    }

    private double score(User u, Band b, Set<Instrument> wanted, boolean singleInstrument, int locWeight, int genreWeight) {
        double score = 0.0;

        boolean sameCountry = same(u.getCountry(), b.getCountry());
        if(sameCountry){
            score += 15.0 * locWeight;
            if(same(u.getRegion(), b.getRegion())){
                score += 10.0 * locWeight;
            }
        }

        if(same(u.getCity(), b.getCity())){
            score += 15.0 * locWeight;
        }

        if(!b.getGenres().isEmpty()){
            double genreInc = 25.0 / b.getGenres().size();
            for(Genre g : b.getGenres()){
                if(u.getGenres().contains(g)){
                    score += genreInc * genreWeight;
                }
            }
        }

        if(!wanted.isEmpty()){
            Set<Instrument> userI = Set.copyOf(u.getInstruments());
            if(singleInstrument){
                if(wanted.stream().anyMatch(userI::contains)){
                    score += 25.0;
                }
            }else{
                double instruIncrement = 25.0 / wanted.size();
                for(Instrument i : wanted){
                    if(userI.contains(i)){
                        score += instruIncrement;
                    }
                }
            }
        }

        return score;
    }
}
