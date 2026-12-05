package xyz.wmmp.bandform_backend.resolvers;

import java.time.Instant;

import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;
import xyz.wmmp.bandform_backend.data.User;
import xyz.wmmp.bandform_backend.data.UserProfile;
import xyz.wmmp.bandform_backend.services.BandAuthorizationService;

/**
 * Field-level guard for the (PII) User.email field. The GraphQL "User" type is
 * populated from two source shapes depending on the path -- UserProfile records
 * (me/users/user/recommendUser) and User entities (band.members[].user,
 * joinRequest.user, bandPosition.filledBy, message.sender, ...). Either way,
 * email is only returned to the user themselves or a global admin/owner;
 * everyone else (including anonymous or WS-context resolution with no
 * SecurityContext) gets null. Schema declares email as nullable so an
 * unauthorized read resolves cleanly to null rather than erroring the parent.
 */
@Controller
public class UserFieldResolver {

    private final BandAuthorizationService bandAuthorizationService;

    public UserFieldResolver(BandAuthorizationService bandAuthorizationService) {
        this.bandAuthorizationService = bandAuthorizationService;
    }

    // Street line and postcode are private, like email: only the user themselves
    // or a global admin sees them. City, region and country stay public.
    @SchemaMapping(typeName = "User", field = "addressLine")
    public String addressLine(Object source) {
        return selfOrAdminOnly(source, source instanceof UserProfile up ? up.addressLine()
                : source instanceof User u ? u.getAddressLine() : null);
    }

    @SchemaMapping(typeName = "User", field = "postcode")
    public String postcode(Object source) {
        return selfOrAdminOnly(source, source instanceof UserProfile up ? up.postcode()
                : source instanceof User u ? u.getPostcode() : null);
    }

    private <T> T selfOrAdminOnly(Object source, T value) {
        Long targetId = source instanceof UserProfile up ? up.id() : source instanceof User u ? u.getId() : null;
        Long currentId = bandAuthorizationService.currentUserIdOrNull();
        if (targetId == null || currentId == null) {
            return null;
        }
        return currentId.equals(targetId) || bandAuthorizationService.isGlobalAdmin(currentId) ? value : null;
    }

    @SchemaMapping(typeName = "User", field = "email")
    public String email(Object source) {
        Long targetId;
        String email;
        if (source instanceof UserProfile up) {
            targetId = up.id();
            email = up.email();
        } else if (source instanceof User u) {
            targetId = u.getId();
            email = u.getEmail();
        } else {
            return null;
        }

        Long currentId = bandAuthorizationService.currentUserIdOrNull();
        if (currentId == null) {
            return null;
        }
        if (currentId.equals(targetId) || bandAuthorizationService.isGlobalAdmin(currentId)) {
            return email;
        }
        return null;
    }

    // Lock status is likewise only meaningful to the account owner or an admin
    // (who needs it to unlock). Everyone else -- and anonymous/WS-context reads
    // with no SecurityContext -- gets null.
    @SchemaMapping(typeName = "User", field = "locked")
    public Boolean locked(Object source) {
        Long targetId;
        boolean locked;
        if (source instanceof UserProfile up) {
            targetId = up.id();
            locked = up.locked();
        } else if (source instanceof User u) {
            targetId = u.getId();
            locked = u.isLocked();
        } else {
            return null;
        }

        Long currentId = bandAuthorizationService.currentUserIdOrNull();
        if (currentId == null) {
            return null;
        }
        if (currentId.equals(targetId) || bandAuthorizationService.isGlobalAdmin(currentId)) {
            return locked;
        }
        return null;
    }

    // Last-login origin fields, for the admin monitoring view. Same self/admin
    // guard as email/locked.
    @SchemaMapping(typeName = "User", field = "lastLoginIp")
    public String lastLoginIp(Object source) {
        if (source instanceof UserProfile up) {
            return mayView(up.id()) ? up.lastLoginIp() : null;
        } else if (source instanceof User u) {
            return mayView(u.getId()) ? u.getLastLoginIp() : null;
        }
        return null;
    }

    @SchemaMapping(typeName = "User", field = "lastLoginAt")
    public String lastLoginAt(Object source) {
        Instant at;
        Long targetId;
        if (source instanceof UserProfile up) {
            targetId = up.id();
            at = up.lastLoginAt();
        } else if (source instanceof User u) {
            targetId = u.getId();
            at = u.getLastLoginAt();
        } else {
            return null;
        }
        return (mayView(targetId) && at != null) ? at.toString() : null;
    }

    @SchemaMapping(typeName = "User", field = "lastLoginCountry")
    public String lastLoginCountry(Object source) {
        if (source instanceof UserProfile up) {
            return mayView(up.id()) ? up.lastLoginCountry() : null;
        } else if (source instanceof User u) {
            return mayView(u.getId()) ? u.getLastLoginCountry() : null;
        }
        return null;
    }

    // True when the current viewer may see the target user's private fields:
    // the target themselves, or a global admin/owner. Anonymous / WS-context
    // reads (no SecurityContext) return false.
    private boolean mayView(Long targetId) {
        Long currentId = bandAuthorizationService.currentUserIdOrNull();
        if (currentId == null) {
            return false;
        }
        return currentId.equals(targetId) || bandAuthorizationService.isGlobalAdmin(currentId);
    }
}
