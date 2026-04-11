package br.com.fintree.resource;

import br.com.fintree.dto.CreateStrategyRequest;
import br.com.fintree.dto.UpdateStrategyRequest;
import br.com.fintree.entity.Strategy;
import io.quarkus.security.Authenticated;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.bson.types.ObjectId;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.net.URI;
import java.time.Instant;
import java.util.List;

@Path("/strategies")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Authenticated
@Blocking
public class StrategyResource {

    @Inject
    JsonWebToken jwt;

    /** Lists all public strategies (marketplace browse). */
    @GET
    public List<Strategy> listPublic() {
        return Strategy.findPublic();
    }

    /** Lists strategies created by the current user. */
    @GET
    @Path("/mine")
    public List<Strategy> listMine() {
        return Strategy.findByAuthorId(jwt.getSubject());
    }

    @GET
    @Path("/{id}")
    public Strategy getOne(@PathParam("id") String id) {
        Strategy s = Strategy.findById(new ObjectId(id));
        if (s == null) throw new NotFoundException("Strategy not found");
        // Private strategies are only visible to their author
        if (!s.isPublic && !s.authorId.equals(jwt.getSubject())) {
            throw new ForbiddenException();
        }
        return s;
    }

    @POST
    public Response create(@Valid CreateStrategyRequest req) {
        Strategy s = new Strategy();
        s.title = req.title();
        s.description = req.description();
        s.authorId = jwt.getSubject();
        s.isPublic = req.isPublic();
        s.riskProfile = req.riskProfile();
        s.allocations = req.allocations();
        s.rebalancingFrequency = req.rebalancingFrequency();
        s.createdAt = Instant.now();
        s.updatedAt = Instant.now();
        s.persist();
        return Response
                .created(URI.create("/strategies/" + s.id.toHexString()))
                .entity(s)
                .build();
    }

    @PUT
    @Path("/{id}")
    public Strategy update(@PathParam("id") String id, @Valid UpdateStrategyRequest req) {
        Strategy s = Strategy.findById(new ObjectId(id));
        if (s == null) throw new NotFoundException("Strategy not found");
        if (!s.authorId.equals(jwt.getSubject())) throw new ForbiddenException();
        s.title = req.title();
        s.description = req.description();
        s.isPublic = req.isPublic();
        s.riskProfile = req.riskProfile();
        s.allocations = req.allocations();
        s.rebalancingFrequency = req.rebalancingFrequency();
        s.updatedAt = Instant.now();
        s.update();
        return s;
    }
}
