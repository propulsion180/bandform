package xyz.wmmp.bandform_backend.resolvers;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import xyz.wmmp.bandform_backend.data.SearchArea;
import xyz.wmmp.bandform_backend.services.AutoMatchService;
import xyz.wmmp.bandform_backend.services.AutoMatchService.InstrumentSupply;
import xyz.wmmp.bandform_backend.services.AutoMatchService.ProposedSlot;
import xyz.wmmp.bandform_backend.services.AutoMatchService.Result;
import xyz.wmmp.bandform_backend.services.AutoMatchService.SlotChoice;
import xyz.wmmp.bandform_backend.services.AutoMatchService.Spec;
import xyz.wmmp.bandform_backend.services.BandAuthorizationService;

import java.util.List;

/** Automatic band creation: preview a lineup, then create the band and send invitations. */
@Controller
public class AutoMatchResolver {

    private final AutoMatchService autoMatchService;
    private final BandAuthorizationService bandAuthorizationService;

    public AutoMatchResolver(AutoMatchService autoMatchService, BandAuthorizationService bandAuthorizationService) {
        this.autoMatchService = autoMatchService;
        this.bandAuthorizationService = bandAuthorizationService;
    }

    @PreAuthorize("isAuthenticated()")
    @QueryMapping
    public List<ProposedSlot> previewAutoBand(
            @Argument String yourInstrument,
            @Argument String city,
            @Argument String region,
            @Argument String country,
            @Argument List<String> genres,
            @Argument List<String> instruments,
            @Argument Integer versatilityWeight,
            @Argument SearchArea maxSearchArea
    ) {
        return autoMatchService.preview(new Spec(bandAuthorizationService.currentUserId(), yourInstrument, null, null, null,
                city, region, country, genres, instruments, versatilityWeight, maxSearchArea));
    }

    @PreAuthorize("isAuthenticated()")
    @MutationMapping
    public Result createAutoBand(
            @Argument String yourInstrument,
            @Argument String yourRole,
            @Argument String name,
            @Argument String description,
            @Argument String city,
            @Argument String region,
            @Argument String country,
            @Argument List<String> genres,
            @Argument List<String> instruments,
            @Argument Integer versatilityWeight,
            @Argument SearchArea maxSearchArea,
            @Argument List<SlotChoice> lineup
    ) {
        return autoMatchService.create(new Spec(bandAuthorizationService.currentUserId(), yourInstrument, yourRole, name, description,
                city, region, country, genres, instruments, versatilityWeight, maxSearchArea), lineup);
    }

    @PreAuthorize("isAuthenticated()")
    @QueryMapping
    public List<InstrumentSupply> autoMatchSupply(
            @Argument String city,
            @Argument String region,
            @Argument String country,
            @Argument List<String> genres,
            @Argument List<String> instruments
    ) {
        return autoMatchService.supply(city, region, country, genres, instruments);
    }
}
