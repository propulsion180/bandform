package xyz.wmmp.bandform_backend.resolvers;

import org.junit.jupiter.api.Test;
import xyz.wmmp.bandform_backend.data.Band;
import xyz.wmmp.bandform_backend.data.BandMember;
import xyz.wmmp.bandform_backend.data.User;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RecommenderResolverTest {

    private static User user(long id) {
        User u = new User();
        u.setId(id);
        return u;
    }

    private static Band band(User owner, User... members) {
        Band b = new Band();
        b.setOwner(owner);
        b.setMembers(java.util.Arrays.stream(members).map(u -> {
            BandMember m = new BandMember();
            m.setUser(u);
            return m;
        }).collect(java.util.stream.Collectors.toList()));
        return b;
    }

    @Test
    void ownedBandIsOwn() {
        assertThat(RecommenderResolver.isOwnBand(band(user(1L)), 1L)).isTrue();
    }

    @Test
    void bandUserPlaysInIsOwn() {
        assertThat(RecommenderResolver.isOwnBand(band(user(1L), user(1L), user(2L)), 2L)).isTrue();
    }

    @Test
    void otherBandIsNotOwn() {
        assertThat(RecommenderResolver.isOwnBand(band(user(1L), user(1L)), 2L)).isFalse();
        assertThat(RecommenderResolver.isOwnBand(band(null), 2L)).isFalse();
    }
}
