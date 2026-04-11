# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Stack

- **Quarkus 3.34.3** — Java 17, Maven
- **MongoDB** via `quarkus-mongodb-panache` (imperative, blocking)
- **Authentication** via `quarkus-smallrye-jwt` — verifies Firebase JWTs using Firebase's public JWKS endpoint (no Firebase Admin SDK)
- **REST** via `quarkus-rest` + `quarkus-rest-jackson`
- **Validation** via `quarkus-hibernate-validator`

## Commands

```bash
./mvnw quarkus:dev          # dev mode with live reload at localhost:8080
./mvnw test                 # run tests (uses Flapdoodle embedded MongoDB)
./mvnw test -pl . -Dtest=ObjectiveResourceTest  # run a single test class
./mvnw package              # build → target/quarkus-app/quarkus-run.jar
./mvnw package -Dnative     # native binary (requires GraalVM)
```

Swagger UI available at `http://localhost:8080/swagger-ui` in dev mode.

## Authentication

All endpoints require a valid Firebase JWT in the `Authorization: Bearer <token>` header. There are no public endpoints in v1.

The JWT is verified via JWKS — no Firebase Admin SDK. Config:
- JWKS: `https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com`
- Issuer: `https://securetoken.google.com/{fintree.firebase.project-id}`
- Audience: `{fintree.firebase.project-id}`

Set `FINTREE_FIREBASE_PROJECT_ID` env var in production (maps to `fintree.firebase.project-id`).

In resources, use `@Inject JsonWebToken jwt` and `jwt.getSubject()` to get the Firebase UID.

## Package Structure

```
br.com.fintree.
  config/          ObjectMapperConfig — Jackson: ObjectId→hex, Instant→ISO-8601
  domain/          Enums + Allocation (embedded MongoDB document)
  dto/             Request records (Java records with Bean Validation)
  entity/          PanacheMongoEntity subclasses (one per MongoDB collection)
  exception/       ErrorResponse record + ExceptionMapper @Provider classes
  resource/        JAX-RS resources — @Authenticated @Blocking on each class
```

## Domain Entities

| Entity | Collection | Key fields |
|---|---|---|
| `Objective` | `objectives` | `userId` (Firebase UID), `type` (SHORT_TERM/MID_TERM/LONG_TERM), `targetAmount`, `targetDate`, `status` (ACTIVE/PAUSED/COMPLETED), `strategyId` |
| `Strategy` | `strategies` | `authorId` (Firebase UID), `isPublic`, `riskProfile` (CONSERVADOR/MODERADO/ARROJADO), `allocations` (List<Allocation>), `rebalancingFrequency` |
| `UserProfile` | `user_profiles` | `firebaseUid`, `email`, `name`, `role` (INVESTOR/ANALYST) |

`Allocation` is an embedded document inside `Strategy`: `{assetClass: AssetClass, percentage: BigDecimal}`.

## Endpoints

| Method | Path | Description |
|---|---|---|
| GET | `/objectives` | List current user's objectives |
| POST | `/objectives` | Create objective |
| GET | `/objectives/{id}` | Get one (ownership enforced) |
| PUT | `/objectives/{id}` | Update (ownership enforced) |
| DELETE | `/objectives/{id}` | Delete → 204 |
| GET | `/strategies` | List public strategies (marketplace) |
| GET | `/strategies/mine` | List strategies by current user |
| GET | `/strategies/{id}` | Get one (private only visible to author) |
| POST | `/strategies` | Create strategy |
| PUT | `/strategies/{id}` | Update (author only) |
| GET | `/users/me` | Get current user profile |
| PUT | `/users/me` | Upsert user profile |

## Conventions

- **`@Blocking`** is required on all resource classes — MongoDB Panache imperative calls block the thread and cannot run on the Vert.x event loop.
- **Ownership checks**: always use finders that filter by both `id` and `userId` (e.g. `Objective.findByIdAndUserId`). Never fetch by ID alone and check after — it creates a TOCTOU window.
- **Timestamps**: always set `createdAt` and `updatedAt` as `Instant.now()` in the resource layer (not in the entity).
- **DTOs vs entities**: request bodies use records in `dto/`; responses return entities directly (Jackson serializes public fields).

## Testing

Tests use `quarkus-test-mongodb` (Flapdoodle embedded MongoDB) and `smallrye-jwt-build` to mint RS256 test tokens locally — no network or real Firebase needed.

RSA key pair for tests lives in `src/test/resources/`:
- `privateKey.pem` — used by `Jwt.sign()` in test classes
- `publicKey.pem` — referenced by `%test.mp.jwt.verify.publickey.location=publicKey.pem`

To regenerate the test key pair:
```bash
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out src/test/resources/privateKey.pem
openssl rsa -pubout -in src/test/resources/privateKey.pem -out src/test/resources/publicKey.pem
```

## Environment Variables (production)

| Env var | Maps to | Description |
|---|---|---|
| `FINTREE_FIREBASE_PROJECT_ID` | `fintree.firebase.project-id` | Firebase project ID |
| `QUARKUS_MONGODB_CONNECTION_STRING` | `quarkus.mongodb.connection-string` | MongoDB URI |
| `QUARKUS_MONGODB_DATABASE` | `quarkus.mongodb.database` | Database name |
| `QUARKUS_HTTP_CORS_ORIGINS` | `quarkus.http.cors.origins` | Allowed origins (restrict in prod) |
