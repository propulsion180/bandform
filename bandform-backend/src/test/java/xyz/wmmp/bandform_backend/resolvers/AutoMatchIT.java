package xyz.wmmp.bandform_backend.resolvers;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import xyz.wmmp.bandform_backend.AbstractGraphQlIT;
import xyz.wmmp.bandform_backend.data.*;
import xyz.wmmp.bandform_backend.repositories.*;
import xyz.wmmp.bandform_backend.services.JoinRequestService;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Automatic band creation end to end over GraphQL: preview, create with a
 * reviewed lineup, decline -> backfill, expiry -> backfill, accept.
 */
class AutoMatchIT extends AbstractGraphQlIT {

    private static final String PW = "Abcdef12";

    @Autowired private BandRepository bandRepository;
    @Autowired private JoinRequestRepository joinRequestRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private InstrumentRepository instrumentRepository;
    @Autowired private GenreRepository genreRepository;
    @Autowired private JoinRequestService joinRequestService;

    private Instrument guitar, drums, bass;
    private Genre rock;

    @BeforeEach
    void seed() {
        clean();
        guitar = instrumentRepository.save(new Instrument(null, "Guitar"));
        drums = instrumentRepository.save(new Instrument(null, "Drums"));
        bass = instrumentRepository.save(new Instrument(null, "Bass"));
        rock = genreRepository.save(new Genre(null, "Rock"));

        musician("Olive", "Auckland", UserStatus.NOBANDSEL, guitar);
        musician("Dan", "Auckland", UserStatus.NOBANDRAND, drums);     // best drummer: same city
        musician("Dee", "Wellington", UserStatus.NOBANDRAND, drums);   // next best: same country
        musician("Bea", "Auckland", UserStatus.NOBANDRAND, bass);
    }

    @AfterEach
    void clean() {
        joinRequestRepository.deleteAll();
        bandRepository.deleteAll();
        notificationRepository.deleteAll();
        userRepository.deleteAll();
        instrumentRepository.deleteAll();
        genreRepository.deleteAll();
    }

    private void musician(String name, String city, UserStatus status, Instrument instrument) {
        User u = seedUser(name, PW, UserType.NORMAL);
        u.setCity(city);
        u.setStatus(status);
        u.setInstruments(new java.util.ArrayList<>(List.of(instrument)));
        u.setGenres(new java.util.ArrayList<>(List.of(rock)));
        userRepository.save(u);
    }

    private Long idOf(String name) {
        return userRepository.findByName(name).orElseThrow().getId();
    }

    private Map<String, Object> bandVars() {
        Map<String, Object> v = new HashMap<>();
        v.put("yourInstrument", "Guitar");
        v.put("city", "Auckland");
        v.put("country", "New Zealand");
        v.put("genres", List.of("Rock"));
        v.put("instruments", List.of("Guitar", "Drums", "Bass"));
        v.put("versatilityWeight", 0);
        return v;
    }

    private static final String PREVIEW = """
            query($yourInstrument:String!,$city:String!,$country:String!,$genres:[String!]!,$instruments:[String!]!,$versatilityWeight:Int!){
              previewAutoBand(yourInstrument:$yourInstrument,city:$city,country:$country,genres:$genres,
                              instruments:$instruments,versatilityWeight:$versatilityWeight){
                instrument first{ name } alternatives{ name } } }
            """;

    private static final String CREATE = """
            mutation($yourInstrument:String!,$city:String!,$country:String!,$genres:[String!]!,$instruments:[String!]!,
                     $versatilityWeight:Int!,$lineup:[SlotChoiceInput!]!){
              createAutoBand(yourInstrument:$yourInstrument,name:"Auto",description:"d",city:$city,country:$country,
                             genres:$genres,instruments:$instruments,versatilityWeight:$versatilityWeight,lineup:$lineup){
                band{ id } invitationsSent openPositions substitutions } }
            """;

    private static final String MY_INVITES = """
            query($id:ID!){ userJoinRequests(uID:$id){ id status autoMatched expiresAt invitedByBand position{ id } } }
            """;

    private JsonNode pendingInvite(String name, String cookie) {
        for (JsonNode jr : post(MY_INVITES, Map.of("id", idOf(name)), cookie).data().path("userJoinRequests")) {
            if (jr.path("status").asText().equals("PENDING")) return jr;
        }
        return null;
    }

    private String createWithDanAndOpenBass(String olive) {
        Map<String, Object> v = bandVars();
        v.put("lineup", List.of(
                Map.of("instrument", "Drums", "userId", idOf("Dan")),
                Map.of("instrument", "Bass")));
        Gql r = post(CREATE, v, olive);
        assertThat(r.hasErrors()).as(r.firstErrorMessage()).isFalse();
        return r.data().path("createAutoBand").path("band").path("id").asText();
    }

    @Test
    void previewProposesTheNearestMusiciansWithoutCreatingAnything() {
        Gql r = post(PREVIEW, bandVars(), login("Olive", PW));

        JsonNode slots = r.data().path("previewAutoBand");
        assertThat(slots).hasSize(2);
        assertThat(slots.get(0).path("instrument").asText()).isEqualTo("Drums");
        assertThat(slots.get(0).path("first").path("name").asText()).isEqualTo("Dan");
        assertThat(slots.get(0).path("alternatives").get(0).path("name").asText()).isEqualTo("Dee");
        assertThat(slots.get(1).path("first").path("name").asText()).isEqualTo("Bea");
        assertThat(bandRepository.count()).isZero();
        assertThat(joinRequestRepository.count()).isZero();
    }

    @Test
    void createInvitesChosenMusiciansAndLeavesDroppedSlotsOpen() {
        String olive = login("Olive", PW);
        Map<String, Object> v = bandVars();
        v.put("lineup", List.of(Map.of("instrument", "Drums", "userId", idOf("Dan")), Map.of("instrument", "Bass")));

        JsonNode result = post(CREATE, v, olive).data().path("createAutoBand");

        assertThat(result.path("invitationsSent").asInt()).isEqualTo(1);
        assertThat(result.path("openPositions").asInt()).isEqualTo(1);
        JsonNode invite = pendingInvite("Dan", login("Dan", PW));
        assertThat(invite).isNotNull();
        assertThat(invite.path("autoMatched").asBoolean()).isTrue();
        assertThat(invite.path("expiresAt").isNull()).isFalse();
        // Dan is in nobody's band yet: he only got an invitation.
        assertThat(userRepository.findByName("Dan").orElseThrow().getStatus()).isEqualTo(UserStatus.NOBANDRAND);
    }

    @Test
    void aMusicianWithAPendingInvitationIsNotProposedElsewhere() {
        createWithDanAndOpenBass(login("Olive", PW));

        Gql again = post(PREVIEW, bandVars(), login("Bea", PW));

        assertThat(again.data().path("previewAutoBand").get(0).path("first").path("name").asText()).isEqualTo("Dee");
    }

    @Test
    void decliningInvitesTheNextMusicianWhoCanAccept() {
        createWithDanAndOpenBass(login("Olive", PW));
        String dan = login("Dan", PW);

        post("mutation($id:ID!){ reject(id:$id) }", Map.of("id", pendingInvite("Dan", dan).path("id").asText()), dan);

        String dee = login("Dee", PW);
        JsonNode deeInvite = pendingInvite("Dee", dee);
        assertThat(deeInvite).as("Dee should be invited after Dan declines").isNotNull();

        Gql accepted = post("mutation($id:ID!){ accept(id:$id) }", Map.of("id", deeInvite.path("id").asText()), dee);

        assertThat(accepted.hasErrors()).as(accepted.firstErrorMessage()).isFalse();
        assertThat(userRepository.findByName("Dee").orElseThrow().getStatus()).isEqualTo(UserStatus.BAND);
        assertThat(joinRequestRepository.findById(Long.valueOf(deeInvite.path("id").asText())).orElseThrow().getStatus())
                .isEqualTo(RequestStatus.ACCEPTED);
    }

    @Test
    void anExpiredInvitationCannotBeAcceptedAndTheNextMusicianIsInvited() {
        createWithDanAndOpenBass(login("Olive", PW));
        String dan = login("Dan", PW);
        String inviteId = pendingInvite("Dan", dan).path("id").asText();
        JoinRequest jr = joinRequestRepository.findById(Long.valueOf(inviteId)).orElseThrow();
        jr.setExpiresAt(Instant.now().minusSeconds(60));
        joinRequestRepository.save(jr);

        Gql late = post("mutation($id:ID!){ accept(id:$id) }", Map.of("id", inviteId), dan);
        assertThat(late.firstErrorMessage()).isEqualTo("This invitation is no longer open.");

        assertThat(joinRequestService.expireOverdueAutoInvites()).isEqualTo(1);
        assertThat(joinRequestRepository.findById(Long.valueOf(inviteId)).orElseThrow().getStatus()).isEqualTo(RequestStatus.EXPIRED);
        assertThat(pendingInvite("Dee", login("Dee", PW))).isNotNull();
    }

    @Test
    void whenNobodyIsLeftThePositionStaysOpenAndTheOwnerIsTold() {
        createWithDanAndOpenBass(login("Olive", PW));
        userRepository.findByName("Dee").ifPresent(d -> userRepository.updateStatus(d.getId(), UserStatus.NOBANDSEL));
        String dan = login("Dan", PW);

        post("mutation($id:ID!){ reject(id:$id) }", Map.of("id", pendingInvite("Dan", dan).path("id").asText()), dan);

        assertThat(joinRequestRepository.findAll()).noneMatch(r -> r.getStatus() == RequestStatus.PENDING);
        assertThat(notificationRepository.findAll())
                .anyMatch(n -> n.getUser().getName().equals("Olive") && n.getMessage().contains("No other Drums players"));
    }

    @Test
    void aMusicianChosenTwiceIsRefused() {
        Map<String, Object> v = bandVars();
        v.put("instruments", List.of("Guitar", "Drums", "Drums"));
        v.put("lineup", List.of(Map.of("instrument", "Drums", "userId", idOf("Dan")),
                Map.of("instrument", "Drums", "userId", idOf("Dan"))));

        Gql r = post(CREATE, v, login("Olive", PW));

        assertThat(r.firstErrorMessage()).isEqualTo("The same musician was chosen for two slots.");
        assertThat(bandRepository.count()).isZero();
    }

    @Test
    void supplyCountsAvailableMusiciansPerInstrumentAndDistance() {
        Gql r = post("""
                query{ autoMatchSupply(city:"Auckland",country:"New Zealand",genres:["Rock"],instruments:["Drums","Theremin"]){
                  instrument city region country anywhere } }
                """, null, login("Olive", PW));

        JsonNode drumsSupply = r.data().path("autoMatchSupply").get(0);
        assertThat(drumsSupply.path("city").asInt()).isEqualTo(1);       // Dan
        assertThat(drumsSupply.path("country").asInt()).isEqualTo(2);    // Dan + Dee
        assertThat(drumsSupply.path("region").isNull()).isTrue();        // no region given
        assertThat(r.data().path("autoMatchSupply").get(1).path("anywhere").asInt()).isZero();
        assertThat(instrumentRepository.findByName("Theremin")).isEmpty(); // counting never creates instruments
    }

    @Test
    void aChoiceThatBecameUnavailableIsSubstitutedAndReported() {
        createWithDanAndOpenBass(login("Olive", PW));   // Dan now holds Olive's invitation
        Map<String, Object> v = bandVars();
        v.put("yourInstrument", "Bass");
        v.put("instruments", List.of("Bass", "Drums"));
        v.put("lineup", List.of(Map.of("instrument", "Drums", "userId", idOf("Dan"))));   // from a stale preview

        JsonNode result = post(CREATE, v, login("Bea", PW)).data().path("createAutoBand");

        assertThat(result.path("invitationsSent").asInt()).isEqualTo(1);
        assertThat(result.path("substitutions").get(0).asText())
                .isEqualTo("Dan is no longer available, so we invited Dee instead.");
        assertThat(pendingInvite("Dee", login("Dee", PW))).isNotNull();
    }
}
