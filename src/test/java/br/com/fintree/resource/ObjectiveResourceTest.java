package br.com.fintree.resource;

import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.jwt.build.Jwt;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import jakarta.ws.rs.core.MediaType;
import java.time.LocalDate;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class ObjectiveResourceTest {

    private static final String TEST_USER_UID = "test-user-firebase-uid-001";

    /**
     * Mints a signed RS256 JWT using the test private key at src/test/resources/privateKey.pem.
     * The %test profile configures the verifier to use the matching publicKey.pem.
     */
    private String token() {
        return Jwt.issuer("https://securetoken.google.com/fintree-test")
                .subject(TEST_USER_UID)
                .audience("fintree-test")
                .sign();
    }

    @BeforeEach
    void cleanDb() {
        br.com.fintree.entity.Objective.deleteAll();
    }

    @Test
    void list_returnsEmptyArray_whenNoObjectivesExist() {
        given()
            .header("Authorization", "Bearer " + token())
        .when()
            .get("/objectives")
        .then()
            .statusCode(200)
            .body("$", hasSize(0));
    }

    @Test
    void create_returns201_withCreatedObjective() {
        String body = """
            {
              "title": "Aposentadoria",
              "type": "LONG_TERM",
              "targetAmount": 1000000.00,
              "targetDate": "%s"
            }
            """.formatted(LocalDate.now().plusYears(20));

        given()
            .header("Authorization", "Bearer " + token())
            .contentType(MediaType.APPLICATION_JSON)
            .body(body)
        .when()
            .post("/objectives")
        .then()
            .statusCode(201)
            .header("Location", notNullValue())
            .body("title", equalTo("Aposentadoria"))
            .body("type", equalTo("LONG_TERM"))
            .body("status", equalTo("ACTIVE"))
            .body("userId", equalTo(TEST_USER_UID))
            .body("id", notNullValue());
    }

    @Test
    void create_returns400_whenTitleIsBlank() {
        String body = """
            {
              "title": "",
              "type": "SHORT_TERM",
              "targetAmount": 5000.00,
              "targetDate": "%s"
            }
            """.formatted(LocalDate.now().plusMonths(6));

        given()
            .header("Authorization", "Bearer " + token())
            .contentType(MediaType.APPLICATION_JSON)
            .body(body)
        .when()
            .post("/objectives")
        .then()
            .statusCode(400)
            .body("code", equalTo("VALIDATION_ERROR"));
    }

    @Test
    void getOne_returns404_whenAccessedByDifferentUser() {
        String createBody = """
            {
              "title": "Viagem",
              "type": "SHORT_TERM",
              "targetAmount": 10000.00,
              "targetDate": "%s"
            }
            """.formatted(LocalDate.now().plusYears(1));

        String location = given()
            .header("Authorization", "Bearer " + token())
            .contentType(MediaType.APPLICATION_JSON)
            .body(createBody)
        .when()
            .post("/objectives")
        .then()
            .statusCode(201)
            .extract().header("Location");

        String objectiveId = location.substring(location.lastIndexOf('/') + 1);

        String otherToken = Jwt.issuer("https://securetoken.google.com/fintree-test")
                .subject("other-user-uid-999")
                .audience("fintree-test")
                .sign();

        given()
            .header("Authorization", "Bearer " + otherToken)
        .when()
            .get("/objectives/" + objectiveId)
        .then()
            .statusCode(404);
    }

    @Test
    void delete_returns204_andRemovesObjective() {
        String createBody = """
            {
              "title": "Carro",
              "type": "MID_TERM",
              "targetAmount": 80000.00,
              "targetDate": "%s"
            }
            """.formatted(LocalDate.now().plusYears(3));

        String location = given()
            .header("Authorization", "Bearer " + token())
            .contentType(MediaType.APPLICATION_JSON)
            .body(createBody)
        .when()
            .post("/objectives")
        .then()
            .statusCode(201)
            .extract().header("Location");

        String objectiveId = location.substring(location.lastIndexOf('/') + 1);

        given()
            .header("Authorization", "Bearer " + token())
        .when()
            .delete("/objectives/" + objectiveId)
        .then()
            .statusCode(204);

        given()
            .header("Authorization", "Bearer " + token())
        .when()
            .get("/objectives/" + objectiveId)
        .then()
            .statusCode(404);
    }

    @Test
    void unauthenticated_returns401() {
        given()
        .when()
            .get("/objectives")
        .then()
            .statusCode(401);
    }
}
