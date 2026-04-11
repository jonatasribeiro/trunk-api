package br.com.fintree.resource;

import br.com.fintree.dto.UpsertUserProfileRequest;
import br.com.fintree.entity.UserProfile;
import io.quarkus.security.Authenticated;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.time.Instant;

@Path("/users")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Authenticated
@Blocking
public class UserResource {

    @Inject
    JsonWebToken jwt;

    @GET
    @Path("/me")
    public UserProfile getMe() {
        UserProfile profile = UserProfile.findByFirebaseUid(jwt.getSubject());
        if (profile == null) throw new NotFoundException("User profile not found");
        return profile;
    }

    /**
     * Creates or updates the user profile (upsert).
     * Called on first login and whenever the user updates their info.
     */
    @PUT
    @Path("/me")
    public UserProfile upsertMe(@Valid UpsertUserProfileRequest req) {
        String uid = jwt.getSubject();
        UserProfile profile = UserProfile.findByFirebaseUid(uid);
        if (profile == null) {
            profile = new UserProfile();
            profile.firebaseUid = uid;
            profile.createdAt = Instant.now();
        }
        profile.email = req.email();
        profile.name = req.name();
        profile.role = req.role();
        profile.updatedAt = Instant.now();
        profile.persistOrUpdate();
        return profile;
    }
}
