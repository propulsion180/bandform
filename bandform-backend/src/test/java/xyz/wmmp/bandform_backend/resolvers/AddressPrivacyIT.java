package xyz.wmmp.bandform_backend.resolvers;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import xyz.wmmp.bandform_backend.AbstractGraphQlIT;
import xyz.wmmp.bandform_backend.data.User;
import xyz.wmmp.bandform_backend.data.UserType;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Street address and postcode are private like email; city and region stay public. */
class AddressPrivacyIT extends AbstractGraphQlIT {

    private static final String PW = "Abcdef12";
    private static final String USER = "query($id:ID!){ user(id:$id){ city region addressLine postcode } }";

    private Long owenId;

    @BeforeEach
    void seed() {
        userRepository.deleteAll();
        User owen = seedUser("Owen", PW, UserType.NORMAL);
        owen.setRegion("Auckland");
        owen.setAddressLine("1 Queen Street");
        owen.setPostcode("1010");
        owenId = userRepository.save(owen).getId();
        seedUser("Nora", PW, UserType.NORMAL);
        seedUser("Alex", PW, UserType.ADMIN);
    }

    private Gql readOwenAs(String name) {
        return post(USER, Map.of("id", owenId), login(name, PW));
    }

    @Test
    void otherUsersSeeCityAndRegionButNotStreetOrPostcode() {
        Gql r = readOwenAs("Nora");

        assertThat(r.data().path("user").path("city").asText()).isEqualTo("Auckland");
        assertThat(r.data().path("user").path("region").asText()).isEqualTo("Auckland");
        assertThat(r.data().path("user").path("addressLine").isNull()).isTrue();
        assertThat(r.data().path("user").path("postcode").isNull()).isTrue();
    }

    @Test
    void theUserThemselvesSeesTheirFullAddress() {
        Gql r = readOwenAs("Owen");

        assertThat(r.data().path("user").path("addressLine").asText()).isEqualTo("1 Queen Street");
        assertThat(r.data().path("user").path("postcode").asText()).isEqualTo("1010");
    }

    @Test
    void anAdminSeesTheFullAddress() {
        Gql r = readOwenAs("Alex");

        assertThat(r.data().path("user").path("addressLine").asText()).isEqualTo("1 Queen Street");
    }
}
