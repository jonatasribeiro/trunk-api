package br.com.fintree.resource;

import br.com.fintree.domain.ObjectiveStatus;
import br.com.fintree.dto.CreateObjectiveRequest;
import br.com.fintree.dto.UpdateObjectiveRequest;
import br.com.fintree.entity.Objective;
import io.quarkus.security.Authenticated;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.net.URI;
import java.time.Instant;
import java.util.List;

@Path("/objectives")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Authenticated
@Blocking
public class ObjectiveResource {

    @Inject
    JsonWebToken jwt;

    @GET
    public List<Objective> list() {
        return Objective.findByUserId(jwt.getSubject());
    }

    @POST
    public Response create(@Valid CreateObjectiveRequest req) {
        Objective obj = new Objective();
        obj.userId = jwt.getSubject();
        obj.title = req.title();
        obj.type = req.type();
        obj.targetAmount = req.targetAmount();
        obj.targetDate = req.targetDate();
        obj.strategyId = req.strategyId();
        obj.status = ObjectiveStatus.ACTIVE;
        obj.createdAt = Instant.now();
        obj.updatedAt = Instant.now();
        obj.persist();
        return Response
                .created(URI.create("/objectives/" + obj.id.toHexString()))
                .entity(obj)
                .build();
    }

    @GET
    @Path("/{id}")
    public Objective getOne(@PathParam("id") String id) {
        Objective obj = Objective.findByIdAndUserId(id, jwt.getSubject());
        if (obj == null) throw new NotFoundException("Objective not found");
        return obj;
    }

    @PUT
    @Path("/{id}")
    public Objective update(@PathParam("id") String id, @Valid UpdateObjectiveRequest req) {
        Objective obj = Objective.findByIdAndUserId(id, jwt.getSubject());
        if (obj == null) throw new NotFoundException("Objective not found");
        obj.title = req.title();
        obj.type = req.type();
        obj.targetAmount = req.targetAmount();
        obj.targetDate = req.targetDate();
        obj.status = req.status();
        obj.strategyId = req.strategyId();
        obj.updatedAt = Instant.now();
        obj.update();
        return obj;
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") String id) {
        Objective obj = Objective.findByIdAndUserId(id, jwt.getSubject());
        if (obj == null) throw new NotFoundException("Objective not found");
        obj.delete();
        return Response.noContent().build();
    }
}
