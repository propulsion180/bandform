package xyz.wmmp.bandform_backend.resolvers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import xyz.wmmp.bandform_backend.data.User;
import xyz.wmmp.bandform_backend.data.UserProfile;
import xyz.wmmp.bandform_backend.data.UserStatus;
import xyz.wmmp.bandform_backend.repositories.UserRepository;
import xyz.wmmp.bandform_backend.services.UserService;

import java.util.List;

@Controller
public class UserResolver{
    private final UserService userService;

    @Autowired
    public UserResolver(UserService userService){
        this.userService = userService;
    }

    @PreAuthorize("isAuthenticated()")
    @QueryMapping
    public UserProfile me(){
        Long uid = Long.parseLong((String) SecurityContextHolder.getContext().getAuthentication().getPrincipal());
        return userService.getUserProfileById(uid);
    }

    @PreAuthorize("isAuthenticated()")
    @QueryMapping
    public List<UserProfile> users(){
        return userService.getAllUsers();
    }

    @PreAuthorize("isAuthenticated()")
    @QueryMapping
    public UserProfile user(@Argument Long id){
        return userService.getUserProfileById(id);
    }

    @MutationMapping
    public UserProfile createUser(
            @Argument String name,
            @Argument String email,
            @Argument String plainPassword,
            @Argument Integer age,
            @Argument String city,
            @Argument String region,
            @Argument String country,
            @Argument String addressLine,
            @Argument String postcode,
            @Argument String description,
            @Argument List<String> genres,
            @Argument List<String> instruments,
            @Argument UserStatus status
    ){
        return userService.createUser(name, email, plainPassword, age, city, region, country, addressLine, postcode, description, genres, instruments, status);
    }


    @PreAuthorize("isAuthenticated() and (hasAnyRole('ADMIN', 'OWNER') or #id.toString() == authentication.principal)")
    @MutationMapping
    public Long updateUser(
            @Argument Long id,
            @Argument String name,
            @Argument String email,
            @Argument Integer age,
            @Argument String city,
            @Argument String region,
            @Argument String country,
            @Argument String addressLine,
            @Argument String postcode,
            @Argument String description,
            @Argument UserStatus status,
            @Argument List<String> genres,
            @Argument List<String> instruments
    ){
        return userService.updateUser(id, name, email, age, city, region, country, addressLine, postcode, description, status, genres, instruments, null, null);
    }

    @PreAuthorize("isAuthenticated() and (hasAnyRole('ADMIN', 'OWNER') or #id.toString() == authentication.principal)")
    @MutationMapping
    public Long deleteUser(@Argument Long id){
         return userService.deleteUser(id);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'OWNER')")
    @MutationMapping
    public boolean unlockUser(@Argument Long id){
        return userService.unlockUser(id);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'OWNER')")
    @MutationMapping
    public String adminResetPassword(@Argument Long id){
        return userService.adminResetPassword(id);
    }
}
