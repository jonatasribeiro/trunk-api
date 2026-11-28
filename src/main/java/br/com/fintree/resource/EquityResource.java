package br.com.fintree.resource;

import br.com.fintree.b3.B3AccessException;
import br.com.fintree.b3.B3Documents;
import br.com.fintree.b3.B3EquityMapper;
import br.com.fintree.b3.B3InvestorClient;
import br.com.fintree.dto.B3LinkResponse;
import br.com.fintree.dto.LinkB3Request;
import br.com.fintree.entity.B3Consent;
import br.com.fintree.entity.EquityEarning;
import br.com.fintree.entity.EquityPosition;
import br.com.fintree.exception.ErrorResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.quarkus.security.Authenticated;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Path("/equities")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Authenticated
@Blocking
public class EquityResource {

    @Inject
    JsonWebToken jwt;

    @Inject
    B3InvestorClient b3;

    @GET
    @Path("/positions")
    public List<EquityPosition> positions() {
        return EquityPosition.findByUserId(jwt.getSubject());
    }

    @GET
    @Path("/earnings")
    public List<EquityEarning> earnings() {
        return EquityEarning.findByUserId(jwt.getSubject());
    }

    @GET
    @Path("/b3")
    public B3LinkResponse link() {
        return response(B3Consent.findByUserId(jwt.getSubject()));
    }

    @POST
    @Path("/b3")
    public B3LinkResponse link(@Valid LinkB3Request request) {
        String document = B3Documents.cpf(request.documentNumber());
        if (document == null) {
            throw failure(400, "INVALID_DOCUMENT", "Informe um CPF válido. A senha da B3 não entra aqui.");
        }
        Instant now = Instant.now();
        B3Consent consent = B3Consent.findByUserId(jwt.getSubject());
        if (consent == null) {
            consent = new B3Consent();
            consent.userId = jwt.getSubject();
            consent.linkedAt = now;
        }
        consent.documentNumber = document;
        consent.status = "PENDING";
        consent.lastError = null;
        if (consent.id == null) consent.persist();
        else consent.update();
        return response(consent);
    }

    @POST
    @Path("/b3/sync")
    public B3LinkResponse sync() {
        B3Consent consent = B3Consent.findByUserId(jwt.getSubject());
        if (consent == null || consent.documentNumber == null) {
            throw new NotFoundException("Autorize o CPF na B3 antes de atualizar.");
        }
        try {
            Instant now = Instant.now();
            List<JsonNode> positionRows = b3.positions(consent.documentNumber);
            List<JsonNode> movementRows = b3.movements(consent.documentNumber);
            ObjectNode positionBody = JsonNodeFactory.instance.objectNode();
            positionBody.putObject("data").putArray("equitiesPositions").addAll(positionRows);
            ObjectNode movementBody = JsonNodeFactory.instance.objectNode();
            movementBody.putObject("data").putArray("equitiesPeriods").addObject().putArray("equitiesMovements").addAll(movementRows);

            List<EquityPosition> positions = B3EquityMapper.positions(consent.userId, positionBody, now);
            List<EquityEarning> earnings = B3EquityMapper.earnings(consent.userId, movementBody, now);
            EquityPosition.deleteByUserAndSource(consent.userId, "B3");
            EquityEarning.deleteByUserAndSource(consent.userId, "B3");
            positions.forEach(position -> position.persist());
            earnings.forEach(earning -> earning.persist());

            consent.status = "AUTHORIZED";
            consent.lastSyncAt = now;
            consent.referenceDate = positions.stream().map(position -> position.referenceDate).filter(date -> date != null).max(LocalDate::compareTo).orElse(null);
            consent.lastError = null;
            consent.positionsCount = positions.size();
            consent.earningsCount = earnings.size();
            consent.update();
            return response(consent);
        } catch (B3AccessException exception) {
            consent.lastError = exception.code;
            consent.update();
            throw failure(exception.status, exception.code, exception.getMessage());
        }
    }

    private B3LinkResponse response(B3Consent consent) {
        if (consent == null) {
            return new B3LinkResponse("ABSENT", "", b3.optInUrl(), b3.credentialsPresent() && b3.certificatePresent(),
                    null, null, null, 0, 0);
        }
        return new B3LinkResponse(
                consent.status,
                B3Documents.mask(consent.documentNumber),
                b3.optInUrl(),
                b3.credentialsPresent() && b3.certificatePresent(),
                consent.lastSyncAt,
                consent.referenceDate,
                consent.lastError,
                consent.positionsCount,
                consent.earningsCount
        );
    }

    private WebApplicationException failure(int status, String code, String message) {
        return new WebApplicationException(Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ErrorResponse(code, message))
                .build());
    }
}
