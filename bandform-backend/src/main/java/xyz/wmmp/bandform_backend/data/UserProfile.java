package xyz.wmmp.bandform_backend.data;

import java.time.Instant;
import java.util.List;

public record UserProfile (Long id, String name, String email, Integer age, String city, String region, String country, String addressLine, String postcode, String description, UserType role, UserStatus status, boolean locked, String lastLoginIp, Instant lastLoginAt, String lastLoginCountry, List<Genre> genres, List<Instrument> instruments, List<BandMember> bandMemberships){
    public static UserProfile from(User user){
        return new UserProfile(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getAge(),
                user.getCity(),
                user.getRegion(),
                user.getCountry(),
                user.getAddressLine(),
                user.getPostcode(),
                user.getDescription(),
                user.getRole(),
                user.getStatus(),
                user.isLocked(),
                user.getLastLoginIp(),
                user.getLastLoginAt(),
                user.getLastLoginCountry(),
                user.getGenres(),
                user.getInstruments(),
                user.getBandMemberships()
        );
    }
}
