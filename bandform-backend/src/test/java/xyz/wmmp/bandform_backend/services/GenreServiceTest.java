package xyz.wmmp.bandform_backend.services;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GenreServiceTest {

    @Test
    void anyAndAnyGenreMeanNoGenreFilter() {
        assertThat(GenreService.withoutWildcards(List.of("Any", " any  genre ", "ANY GENRES", ""))).isEmpty();
    }

    @Test
    void keepsRealGenres() {
        assertThat(GenreService.withoutWildcards(List.of("Rock", "any", "Jazz"))).containsExactly("Rock", "Jazz");
    }

    @Test
    void nullMeansNoGenres() {
        assertThat(GenreService.withoutWildcards(null)).isEmpty();
    }
}
