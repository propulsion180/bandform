package xyz.wmmp.bandform_backend.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import xyz.wmmp.bandform_backend.data.*;
import xyz.wmmp.bandform_backend.repositories.BandPositionRepository;
import xyz.wmmp.bandform_backend.repositories.BandRepository;
import xyz.wmmp.bandform_backend.repositories.GenreRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class BandService {
    private static final Logger log = LoggerFactory.getLogger(BandService.class);
    private final BandRepository bandRepository;
    private final GenreRepository genreRepository;
    private final BandPositionRepository bandPositionRepository;
    private final GenreService genreService;
    private final MatchingPool matchingPool;

    @Autowired
    public BandService(BandRepository bandRepository, GenreRepository genreRepository, BandPositionRepository bandPositionRepository, GenreService genreService, MatchingPool matchingPool){
        this.bandRepository = bandRepository;
        this.genreRepository = genreRepository;
        this.bandPositionRepository = bandPositionRepository;
        this.genreService = genreService;
        this.matchingPool = matchingPool;
    }

    public List<Band> getAllBands(){
        log.debug("All bands requested");
        return bandRepository.findAll();
    }

    public Band getBandById(Long id){
        log.debug("User with id: {}, being retrieved", id);
        return bandRepository.findById(id).orElse(null);
    }

    public Long deleteBand(Long id){
        log.debug("Deleting band with id: {}", id);
        List<User> formerMembers = bandRepository.findById(id)
                .map(b -> b.getMembers().stream().map(BandMember::getUser).filter(Objects::nonNull).toList())
                .orElse(List.of());
        bandRepository.deleteById(id);
        formerMembers.forEach(matchingPool::returnIfBandless);
        log.debug("Deleted!!");
        return id;
    }

    public Band createBand(String name, String desc, String city, String region, String country, List<String> genreNames, User owner){
        log.debug("Creating band named: {}", name);
        Band b = new Band();
        b.setName(name);
        b.setDescription(desc);
        b.setCity(city);
        b.setRegion(blankToNull(region));
        b.setCountry(country);
        b.setGenres(genreService.getGenresByNameAndAddIfNecessary(GenreService.withoutWildcards(genreNames)));
        b.setOwner(owner);
        return bandRepository.save(b);
    }

    /**
     * Edits the details a band owner controls. Unlike updateBand, a non-null
     * genre list replaces the genres even when it's empty, which means "any genre".
     */
    public Long updateBandDetails(Long id, String name, String desc, String city, String region, String country, List<String> genreNames){
        Band b = bandRepository.findById(id).orElse(null);
        if(b == null){return null;}

        if(name != null && !name.isBlank()){b.setName(name);}
        if(desc != null && !desc.isBlank()){b.setDescription(desc);}
        if(city != null && !city.isBlank()){b.setCity(city);}
        if(region != null){b.setRegion(blankToNull(region));}
        if(country != null && !country.isBlank()){b.setCountry(country);}
        if(genreNames != null){b.setGenres(genreService.getGenresByNameAndAddIfNecessary(GenreService.withoutWildcards(genreNames)));}

        bandRepository.save(b);
        return id;
    }

    /** Remembers how an automatically created band searched, so backfill can search the same way. */
    public void setAutoMatchSettings(Band b, SearchArea area, int versatility){
        b.setAutoMatchArea(area);
        b.setAutoMatchVersatility(versatility);
        bandRepository.save(b);
    }

    private static String blankToNull(String s){
        return s == null || s.isBlank() ? null : s.trim();
    }

    public Long updateBand(Long id, String name, String desc, String city, String country, List<String> genreNames, List<BandMember> members, List<BandPosition> openPositions, List<JoinRequest> joinRequests){
        Band b = bandRepository.findById(id).orElse(null);
        if(b == null){return null;}

        if(name != null && !name.isBlank()){b.setName(name);}
        if(desc != null && !desc.isBlank()){b.setDescription(desc);}
        if(city != null && !city.isBlank()){b.setCity(city);}
        if(country != null && !country.isBlank()){b.setCountry(country);}
        if(genreNames != null && !genreNames.isEmpty()){b.setGenres(genreService.getGenresByNameAndAddIfNecessary(genreNames));}
        if(members != null && !members.isEmpty()){b.setMembers(members);}
        if(openPositions != null && !openPositions.isEmpty()){b.setOpenPositions(openPositions);}
        if(joinRequests != null && !joinRequests.isEmpty()){b.setJoinRequests(joinRequests);}

        bandRepository.save(b);
        return id;
    }





}
