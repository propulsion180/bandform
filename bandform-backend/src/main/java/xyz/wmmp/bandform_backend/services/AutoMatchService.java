package xyz.wmmp.bandform_backend.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;
import xyz.wmmp.bandform_backend.data.*;
import xyz.wmmp.bandform_backend.repositories.JoinRequestRepository;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Automatic band creation by invitation. The creator previews a proposed
 * lineup, adjusts it, and confirms; each chosen musician then gets an
 * invitation that expires. When one is declined or expires, the next-best
 * musician within the band's search distance is invited (backfill).
 */
@Service
public class AutoMatchService {

    private static final Logger log = LoggerFactory.getLogger(AutoMatchService.class);

    /** Only users who opted in to random matching are candidates. */
    static final List<UserStatus> MATCHABLE_STATUSES = List.of(UserStatus.NOBANDRAND, UserStatus.BANDRAND);
    static final int MAX_VERSATILITY_WEIGHT = 10;
    static final int ALTERNATIVES_PER_SLOT = 3;
    private static final int LOC_WEIGHT = 5;
    private static final int GENRE_WEIGHT = 5;

    /** What the creator asked for. Name and description are only needed to create. */
    public record Spec(Long creatorId, String yourInstrument, String yourRole, String name, String description,
                       String city, String region, String country, List<String> genres, List<String> instruments,
                       Integer versatilityWeight, SearchArea maxSearchArea) {}

    /** The creator's decision for one slot: a musician to invite, or null to leave it open. */
    public record SlotChoice(String instrument, Long userId) {}

    public record ProposedSlot(String instrument, UserProfile first, List<UserProfile> alternatives) {}

    /** replyWithin: how long invitees have, e.g. "48 hours". */
    public record Result(Band band, int invitationsSent, int openPositions, List<String> substitutions, String replyWithin) {}

    /** Available musicians per instrument at each distance (cumulative). region is null when no region was given. */
    public record InstrumentSupply(String instrument, int city, Integer region, int country, int anywhere) {}

    private final BandService bandService;
    private final UserService userService;
    private final InstrumentService instrumentService;
    private final GenreService genreService;
    private final BandMemberService bandMemberService;
    private final BandPositionService bandPositionService;
    private final RankingService rankingService;
    private final JoinRequestService joinRequestService;
    private final JoinRequestRepository joinRequestRepository;
    private final NotificationService notificationService;
    private final Clock clock;
    private final Duration inviteTtl;
    private final TransactionTemplate inNewTransaction;

    public AutoMatchService(BandService bandService, UserService userService, InstrumentService instrumentService,
                            GenreService genreService, BandMemberService bandMemberService,
                            BandPositionService bandPositionService, RankingService rankingService,
                            JoinRequestService joinRequestService, JoinRequestRepository joinRequestRepository,
                            NotificationService notificationService, Clock clock,
                            @Value("${app.automatch.invite-ttl:PT48H}") Duration inviteTtl,
                            PlatformTransactionManager transactionManager) {
        this.bandService = bandService;
        this.userService = userService;
        this.instrumentService = instrumentService;
        this.genreService = genreService;
        this.bandMemberService = bandMemberService;
        this.bandPositionService = bandPositionService;
        this.rankingService = rankingService;
        this.joinRequestService = joinRequestService;
        this.joinRequestRepository = joinRequestRepository;
        this.notificationService = notificationService;
        this.clock = clock;
        this.inviteTtl = inviteTtl;
        this.inNewTransaction = new TransactionTemplate(transactionManager);
        this.inNewTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    // ---- preview -------------------------------------------------------------

    /** Proposes a lineup without creating or reserving anything. */
    public List<ProposedSlot> preview(Spec spec) {
        int weight = validWeight(spec.versatilityWeight());
        Instrument creatorInstrument = instrumentService.lookupWithoutCreating(List.of(spec.yourInstrument())).getFirst();
        List<Instrument> slots = slotsToFill(instrumentService.lookupWithoutCreating(spec.instruments()), creatorInstrument);

        Optional<Band> draft = draftBand(spec.city(), spec.region(), spec.country(), spec.genres());
        if (draft.isEmpty()) {
            return slots.stream().map(i -> new ProposedSlot(i.getName(), null, List.of())).toList();
        }

        Set<Long> excluded = new HashSet<>(joinRequestRepository.findUserIdsWithPendingAutoInvites());
        excluded.add(spec.creatorId());
        LineupPlanner planner = planner(draft.get(), slots, creatorInstrument, spec.maxSearchArea(), weight);

        return planner.plan(slots, excluded, ALTERNATIVES_PER_SLOT).stream()
                .map(s -> new ProposedSlot(s.instrument().getName(),
                        s.first() == null ? null : UserProfile.from(s.first()),
                        s.alternatives().stream().map(UserProfile::from).toList()))
                .toList();
    }

    // ---- create --------------------------------------------------------------

    /**
     * Creates the band with the creator as a member and an open position per
     * slot, then invites each chosen musician. Anyone who became unavailable
     * since the preview is replaced by the next best, and the result says so.
     */
    public Result create(Spec spec, List<SlotChoice> lineup) {
        int weight = validWeight(spec.versatilityWeight());
        User creator = userService.getUserById(spec.creatorId());
        Instrument creatorInstrument = instrumentService.getInstrumentsByNameAndAddIfNecessary(List.of(spec.yourInstrument())).getFirst();
        List<Instrument> slots = slotsToFill(instrumentService.getInstrumentsByNameAndAddIfNecessary(spec.instruments()), creatorInstrument);
        checkLineupMatches(lineup, slots);

        Band band = bandService.createBand(spec.name(), spec.description(), spec.city(), spec.region(), spec.country(), spec.genres(), creator);
        bandService.setAutoMatchSettings(band, spec.maxSearchArea() == null ? SearchArea.ANYWHERE : spec.maxSearchArea(), weight);
        bandMemberService.createBandMember(band, creator, List.of(creatorInstrument), spec.yourRole());

        Set<Long> taken = unavailableFor(band);
        LineupPlanner planner = planner(band, slots, creatorInstrument, band.getAutoMatchArea(), weight);
        Map<String, Deque<Instrument>> slotsByName = slots.stream()
                .collect(Collectors.groupingBy(Instrument::getName, LinkedHashMap::new, Collectors.toCollection(ArrayDeque::new)));

        int sent = 0;
        int open = 0;
        List<String> substitutions = new ArrayList<>();
        for (SlotChoice choice : lineup) {
            Instrument instrument = slotsByName.get(choice.instrument()).pop();
            BandPosition position = bandPositionService.createBandPosition(band, instrument, "");
            if (choice.userId() == null) {
                open++;
                continue;
            }
            User chosen = userService.getUserById(choice.userId());
            User invitee = chosen;
            if (!isAvailable(chosen, instrument, taken)) {
                invitee = planner.pickOne(instrument, taken);
                substitutions.add(chosen.getName() + " is no longer available, so "
                        + (invitee == null ? "the " + instrument.getName() + " position is open." : "we invited " + invitee.getName() + " instead."));
            }
            if (invitee == null) {
                open++;
                continue;
            }
            invite(band, position, invitee, creator.getName());
            taken.add(invitee.getId());
            sent++;
        }
        return new Result(band, sent, open, substitutions, describe(inviteTtl));
    }

    // ---- backfill ------------------------------------------------------------

    /**
     * An auto-matched invitation was declined or expired: invite the next
     * musician, or tell the owner nobody is left. Runs after the decline/expiry
     * commits (or straight away when there was no transaction), in its own
     * transaction, so a backfill failure can never undo what triggered it.
     */
    @TransactionalEventListener(fallbackExecution = true)
    public void onInviteEnded(AutoInviteEnded event) {
        try {
            inNewTransaction.executeWithoutResult(status -> backfill(event));
        } catch (RuntimeException e) {
            // Never let backfill trouble undo the decline/expiry that triggered it.
            log.error("Backfill failed for position {}", event.positionId(), e);
        }
    }

    void backfill(AutoInviteEnded event) {
        BandPosition position = bandPositionService.getBandPositionById(event.positionId());
        Band band = position.getBand();
        if (position.isFilled() || band.getAutoMatchArea() == null
                || joinRequestRepository.existsByPositionIdAndStatus(position.getId(), RequestStatus.PENDING)) {
            return;
        }

        Instrument instrument = position.getInstrument();
        Set<Instrument> bandInstruments = new HashSet<>();
        band.getOpenPositions().forEach(p -> bandInstruments.add(p.getInstrument()));
        band.getMembers().forEach(m -> bandInstruments.addAll(m.getInstruments()));

        LineupPlanner planner = new LineupPlanner(
                LineupPlanner.searchOrder(band.getAutoMatchArea(), band.getRegion()),
                ranker(band, List.of(instrument)), bandInstruments,
                band.getAutoMatchVersatility() == null ? 0 : band.getAutoMatchVersatility());
        User next = planner.pickOne(instrument, unavailableFor(band));

        String what = event.inviteeName() + (event.reason() == AutoInviteEnded.Reason.DECLINED ? " declined" : " didn't reply in time");
        User owner = band.getOwner();
        if (next != null) {
            invite(band, position, next, owner == null ? band.getName() : owner.getName());
            if (owner != null) {
                notificationService.send(owner, band.getName(),
                        what + ", so we invited " + next.getName() + " to play " + instrument.getName() + " in " + band.getName() + ".");
            }
        } else if (owner != null) {
            notificationService.send(owner, band.getName(),
                    what + ". No other " + instrument.getName() + " players are available within your search distance, so the position in "
                            + band.getName() + " is open. Use Find members to invite someone.");
        }
    }

    // ---- availability counts ---------------------------------------------------

    /** How many musicians are available for each instrument at each distance. Counts only, never names. */
    public List<InstrumentSupply> supply(String city, String region, String country, List<String> genres, List<String> instrumentNames) {
        List<String> names = instrumentNames.stream().filter(n -> n != null && !n.isBlank()).distinct().toList();
        List<Instrument> instruments = instrumentService.lookupWithoutCreating(names);
        Optional<Band> draft = draftBand(city, region, country, genres);
        boolean hasRegion = region != null && !region.isBlank();
        if (draft.isEmpty() || instruments.stream().allMatch(i -> i.getId() == null)) {
            return instruments.stream().map(i -> new InstrumentSupply(i.getName(), 0, hasRegion ? 0 : null, 0, 0)).toList();
        }

        Set<Long> reserved = joinRequestRepository.findUserIdsWithPendingAutoInvites();
        Map<SearchArea, List<User>> available = new EnumMap<>(SearchArea.class);
        for (SearchArea area : LineupPlanner.searchOrder(SearchArea.ANYWHERE, region)) {
            available.put(area, rankingService.rankCandidates(draft.get(), instruments, area, true, true, LOC_WEIGHT, GENRE_WEIGHT, MATCHABLE_STATUSES)
                    .stream().map(RankingService.ScoredUser::user).filter(u -> !reserved.contains(u.getId())).toList());
        }
        Function<SearchArea, Function<Instrument, Integer>> count = area -> instrument ->
                (int) available.getOrDefault(area, List.of()).stream().filter(u -> u.getInstruments().contains(instrument)).count();

        return instruments.stream().map(i -> new InstrumentSupply(i.getName(),
                count.apply(SearchArea.CITY).apply(i),
                hasRegion ? count.apply(SearchArea.REGION).apply(i) : null,
                count.apply(SearchArea.COUNTRY).apply(i),
                count.apply(SearchArea.ANYWHERE).apply(i))).toList();
    }

    // ---- helpers ---------------------------------------------------------------

    private void invite(Band band, BandPosition position, User invitee, String inviterName) {
        String instrument = position.getInstrument().getName();
        joinRequestService.createInvitation(band, position, invitee, instrument, "You were matched automatically.",
                true, Instant.now(clock).plus(inviteTtl),
                inviterName + " would like you on " + instrument + " in " + band.getName()
                        + ". You were matched automatically. Reply within " + describe(inviteTtl) + ".");
    }

    /** Members, anyone this band already invited, and anyone holding another auto-matched invitation. */
    private Set<Long> unavailableFor(Band band) {
        Set<Long> ids = new HashSet<>(joinRequestRepository.findUserIdsWithPendingAutoInvites());
        ids.addAll(joinRequestRepository.findUserIdsInvitedByBand(band.getId()));
        band.getMembers().stream().map(BandMember::getUser).filter(Objects::nonNull).forEach(u -> ids.add(u.getId()));
        if (band.getOwner() != null) ids.add(band.getOwner().getId());
        return ids;
    }

    private static boolean isAvailable(User u, Instrument instrument, Set<Long> taken) {
        return MATCHABLE_STATUSES.contains(u.getStatus()) && !taken.contains(u.getId()) && u.getInstruments().contains(instrument);
    }

    private LineupPlanner planner(Band band, List<Instrument> slots, Instrument creatorInstrument, SearchArea widest, int weight) {
        Set<Instrument> bandInstruments = new HashSet<>(slots);
        bandInstruments.add(creatorInstrument);
        return new LineupPlanner(LineupPlanner.searchOrder(widest, band.getRegion()), ranker(band, slots), bandInstruments, weight);
    }

    private LineupPlanner.Ranker ranker(Band band, List<Instrument> wanted) {
        return area -> rankingService.rankCandidates(band, wanted, area, true, true, LOC_WEIGHT, GENRE_WEIGHT, MATCHABLE_STATUSES);
    }

    /**
     * An unsaved band carrying the location and genres to match against, or
     * empty when real genres were asked for but none exist yet (so nobody can
     * match; an empty list would mean "any genre" instead).
     */
    private Optional<Band> draftBand(String city, String region, String country, List<String> genres) {
        List<String> wanted = GenreService.withoutWildcards(genres);
        List<Genre> existing = genreService.findExisting(wanted);
        if (!wanted.isEmpty() && existing.isEmpty()) return Optional.empty();
        Band b = new Band();
        b.setCity(city);
        b.setRegion(region);
        b.setCountry(country);
        b.setGenres(new ArrayList<>(existing));
        return Optional.of(b);
    }

    /** The band's instrument list minus one slot for the creator's own instrument. */
    private static List<Instrument> slotsToFill(List<Instrument> instruments, Instrument creatorInstrument) {
        List<Instrument> slots = new ArrayList<>(instruments);
        slots.remove(creatorInstrument);
        return slots;
    }

    private static void checkLineupMatches(List<SlotChoice> lineup, List<Instrument> slots) {
        Map<String, Long> expected = slots.stream().collect(Collectors.groupingBy(Instrument::getName, Collectors.counting()));
        Map<String, Long> given = lineup.stream().collect(Collectors.groupingBy(SlotChoice::instrument, Collectors.counting()));
        if (!expected.equals(given)) {
            throw new IllegalArgumentException("The lineup doesn't match the instruments the band needs. Please preview again.");
        }
        List<Long> chosen = lineup.stream().map(SlotChoice::userId).filter(Objects::nonNull).toList();
        if (new HashSet<>(chosen).size() != chosen.size()) {
            throw new IllegalArgumentException("The same musician was chosen for two slots.");
        }
    }

    private static int validWeight(Integer weight) {
        if (weight == null || weight < 0 || weight > MAX_VERSATILITY_WEIGHT) {
            throw new IllegalArgumentException("Versatility weight must be between 0 and " + MAX_VERSATILITY_WEIGHT + ".");
        }
        return weight;
    }

    /** "48 hours", "2 minutes", "1 hour". */
    static String describe(Duration d) {
        long hours = d.toHours();
        if (hours >= 1) return hours + (hours == 1 ? " hour" : " hours");
        long minutes = Math.max(1, d.toMinutes());
        return minutes + (minutes == 1 ? " minute" : " minutes");
    }
}
