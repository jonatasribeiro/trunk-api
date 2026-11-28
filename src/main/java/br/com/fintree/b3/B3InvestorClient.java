package br.com.fintree.b3;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class B3InvestorClient {

    static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");

    @Inject
    B3Config config;

    @Inject
    ObjectMapper mapper;

    private volatile String accessToken;
    private volatile Instant accessTokenExpiresAt = Instant.EPOCH;

    public boolean credentialsPresent() {
        return present(config.clientId()) && present(config.clientSecret());
    }

    public boolean certificatePresent() {
        return present(config.keystorePath()) && present(config.keystorePassword());
    }

    public String optInUrl() {
        return config.optInUrl().filter(value -> !value.isBlank()).orElse(null);
    }

    public void requireReady() {
        if (!credentialsPresent()) {
            throw new B3AccessException("B3_NOT_CONFIGURED", 503,
                    "O pacote de acesso da B3 ainda não está configurado.");
        }
        if (!certificatePresent()) {
            throw new B3AccessException("B3_CERTIFICATE_MISSING", 503,
                    "Falta o certificado do pacote de acesso da B3.");
        }
    }

    public List<JsonNode> positions(String document) {
        LocalDate reference = LocalDate.now(SAO_PAULO).minusDays(1);
        return pages("/api/position/v3/equities/investors/" + document, reference, reference, "data", "equitiesPositions");
    }

    public List<JsonNode> movements(String document) {
        LocalDate end = LocalDate.now(SAO_PAULO).minusDays(1);
        LocalDate start = end.withDayOfYear(1).minusYears(1);
        List<JsonNode> rows = new ArrayList<>();
        for (JsonNode page : pageBodies("/api/movement/v2/equities/investors/" + document, start, end, "data", "equitiesPeriods")) {
            if (page.path("equitiesMovements").isArray()) {
                page.path("equitiesMovements").forEach(rows::add);
            }
        }
        return rows;
    }

    private List<JsonNode> pages(String path, LocalDate start, LocalDate end, String... arrayPath) {
        return pageBodies(path, start, end, arrayPath);
    }

    private List<JsonNode> pageBodies(String path, LocalDate start, LocalDate end, String... arrayPath) {
        List<JsonNode> rows = new ArrayList<>();
        String previousFirst = null;
        for (int page = 1; page <= 25; page++) {
            String query = "referenceStartDate=" + start + "&referenceEndDate=" + end + "&page=" + page;
            JsonNode body = get(path + "?" + query);
            List<JsonNode> pageRows = readArray(body, arrayPath);
            if (pageRows.isEmpty()) break;
            String first = pageRows.get(0).toString();
            if (first.equals(previousFirst)) break;
            previousFirst = first;
            rows.addAll(pageRows);
        }
        return rows;
    }

    private List<JsonNode> readArray(JsonNode body, String... path) {
        JsonNode current = body;
        for (String step : path) current = current.path(step);
        List<JsonNode> rows = new ArrayList<>();
        if (current.isArray()) current.forEach(rows::add);
        return rows;
    }

    private JsonNode get(String path) {
        requireReady();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(config.baseUrl() + path))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Bearer " + token())
                .header("Accept", "application/json")
                .GET()
                .build();
        return send(request, apiClient());
    }

    private String token() {
        if (accessToken != null && Instant.now().isBefore(accessTokenExpiresAt)) return accessToken;
        String form = "grant_type=client_credentials"
                + "&client_id=" + url(config.clientId().orElse(""))
                + "&client_secret=" + url(config.clientSecret().orElse(""))
                + "&scope=" + url(config.scope());
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(config.tokenUrl()))
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();
        JsonNode body = send(request, plainClient());
        String token = body.path("access_token").asText("");
        if (token.isBlank()) {
            throw new B3AccessException("B3_UNAUTHORIZED", 502, "A B3 não devolveu o token de acesso.");
        }
        long expiresIn = body.path("expires_in").asLong(300);
        accessToken = token;
        accessTokenExpiresAt = Instant.now().plusSeconds(Math.max(30, expiresIn - 60));
        return token;
    }

    private JsonNode send(HttpRequest request, HttpClient client) {
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 401) {
                accessToken = null;
                throw new B3AccessException("B3_UNAUTHORIZED", 502, "O pacote de acesso da B3 recusou a chamada.");
            }
            if (response.statusCode() == 403 || response.statusCode() == 422) {
                throw new B3AccessException("B3_CONSENT_REQUIRED", 409,
                        "A B3 ainda não liberou este CPF para o FinTree. Conclua a autorização na Área do Investidor.");
            }
            if (response.statusCode() >= 400) {
                throw new B3AccessException("B3_UPSTREAM", 502, "A B3 não respondeu a consulta de renda variável.");
            }
            if (response.body() == null || response.body().isBlank()) return mapper.createObjectNode();
            return mapper.readTree(response.body());
        } catch (B3AccessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new B3AccessException("B3_UPSTREAM", 502, "Não foi possível falar com a B3.");
        }
    }

    private HttpClient plainClient() {
        return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
    }

    private HttpClient apiClient() {
        try {
            return HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(15))
                    .sslContext(clientContext())
                    .build();
        } catch (Exception exception) {
            throw new B3AccessException("B3_CERTIFICATE_MISSING", 503, "O certificado do pacote de acesso da B3 não abriu.");
        }
    }

    private SSLContext clientContext() throws Exception {
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        char[] password = config.keystorePassword().orElse("").toCharArray();
        try (InputStream input = Files.newInputStream(Path.of(config.keystorePath().orElse("")))) {
            keyStore.load(input, password);
        }
        KeyManagerFactory factory = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        factory.init(keyStore, password);
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(factory.getKeyManagers(), null, null);
        return context;
    }

    private static boolean present(java.util.Optional<String> value) {
        return value.filter(text -> !text.isBlank()).isPresent();
    }

    private static String url(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
