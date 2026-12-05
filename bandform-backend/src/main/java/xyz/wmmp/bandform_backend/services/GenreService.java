package xyz.wmmp.bandform_backend.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import xyz.wmmp.bandform_backend.data.Genre;
import xyz.wmmp.bandform_backend.repositories.GenreRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class GenreService {
    private static final Logger log = LoggerFactory.getLogger(GenreService.class);
    private final GenreRepository genreRepository;

    @Autowired
    public GenreService(GenreRepository genreRepository){
        this.genreRepository = genreRepository;
    }

    /**
     * Drops "any" / "any genre" (any case, any spacing). A band with no genres
     * left accepts every genre when matching musicians.
     */
    public static List<String> withoutWildcards(List<String> genreNames){
        if (genreNames == null) return List.of();
        return genreNames.stream()
                .filter(g -> g != null && !g.isBlank())
                .filter(g -> {
                    String n = g.trim().toLowerCase().replaceAll("\\s+", " ");
                    return !n.equals("any") && !n.equals("any genre") && !n.equals("any genres");
                })
                .toList();
    }

    /** Genres that already exist with these names; never creates any. */
    public List<Genre> findExisting(List<String> genreNames){
        return genreNames.isEmpty() ? List.of() : genreRepository.findByNameIn(genreNames);
    }

    public List<Genre> getGenresByNameAndAddIfNecessary(List<String> genreNames){

        List<Genre> existingGenres = genreRepository.findByNameIn(genreNames);

        Set<String> existingGenresNames = existingGenres.stream().map(Genre::getName).collect(Collectors.toSet());

        List<String> missingGenreNames = genreNames.stream().filter(n -> !existingGenresNames.contains(n)).collect(Collectors.toList());

        List<Genre> newGenres = missingGenreNames.stream()
                .map(n -> {
                    Genre g = new Genre();
                    g.setName(n);
                    return g;
                })
                .collect(Collectors.toList());

        if (!newGenres.isEmpty()){
            log.info(newGenres.size() + "new genres were added to the database");
            genreRepository.saveAll(newGenres);
        }

        List<Genre> allG = new ArrayList<>(existingGenres);
        allG.addAll(newGenres);

        return allG;
    }
}
