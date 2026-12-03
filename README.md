# InShift Backend

Spring Boot REST API for **InShift**, an employee attendance and shift
management platform. It powers employee and admin dashboards with JWT auth,
geofenced presence checks, WebAuthn passkeys, overtime/shift workflows, device
enrollment, Firebase push notifications and AI-assisted attendance risk analysis.

## Features

- JWT authentication with access/refresh token rotation
- Role-based authorization (`ADMIN`, `HR`, `EMPLOYEE`, `SUPERVISOR`)
- Employee APIs: attendance, presence checks, corrections, shifts, overtime,
  devices, passkeys and notifications
- Admin APIs: employees, branches, attendance rules/reports/intelligence,
  presence analytics, corrections, overtime, shifts, device enrollment,
  notifications, geocoding and AI risk/pattern scanning
- Geofenced presence checks with branch radius rules
- WebAuthn passkey registration and assertion
- Device fingerprinting and trusted-device enrollment
- Firebase Cloud Messaging push notifications
- OpenRouter-backed AI risk and pattern analysis
- OpenAPI / Swagger UI

## Tech stack

- Java 21 + Spring Boot 4.0.2
- Spring Security, Spring Data JPA, Spring Validation
- MySQL
- JWT (`jjwt`)
- WebAuthn (`com.yubico:webauthn-server-core`)
- Firebase Admin SDK
- OpenRouter for AI analysis
- ModelMapper, Lombok
- springdoc OpenAPI
- Maven

## Getting started

Requirements: **Java 21**, MySQL, and the Maven wrapper (included).

1. Create the local config from the template:

```bash
cp src/main/resources/application.properties.example src/main/resources/application.properties
```

2. Edit `application.properties` and set your database, JWT, bootstrap admin
   and OpenRouter values.

3. Add the Firebase service account JSON to `src/main/resources/` using the
   filename expected by `FirebaseConfig`:

```
src/main/resources/inshift-8b9f0-firebase-adminsdk-fbsvc-17358387c2.json
```

This file is git-ignored. Never commit it.

4. Run the API:

```bash
./mvnw spring-boot:run
```

The API starts at http://localhost:8080. Swagger UI is available at
http://localhost:8080/swagger-ui/index.html.

The frontend dev server proxies `/api` to this port.

## Configuration

`src/main/resources/application.properties` is git-ignored. Use
`application.properties.example` as the reference.

| Key | Purpose |
| --- | --- |
| `spring.datasource.*` | MySQL connection |
| `jwt.secret` | Signing secret for access/refresh tokens |
| `jwt.access-expiration` / `jwt.refresh-expiration` | Token lifetimes (ms) |
| `inshift.bootstrap.*` | Optional first-run admin/shift/rules setup |
| `ai.openrouter.*` | OpenRouter API key, URL and model |

Do not commit real credentials. Keep `inshift.bootstrap.enabled=false` after the
initial admin has been created.

## API overview

| Base path | Access |
| --- | --- |
| `/api/v1/auth` | Public (`/login`, `/refresh`) |
| `/api/v1/emp/**` | `EMPLOYEE`, `HR`, `ADMIN` |
| `/api/v1/admin/**` | `ADMIN` |
| `/swagger-ui/**`, `/v3/api-docs/**` | Public |

## Project structure

```
src/main/java/edu/ijse/inshiftbackend/
  config/         # security, Firebase, bootstrap and app config
  controllers/    # employee and admin REST endpoints
  dto/            # request/response models
  entity/         # JPA entities
  exception/      # API exception handling
  repository/     # Spring Data repositories
  service/        # business logic
  util/           # JWT filter and helpers
  webauthn/       # WebAuthn credential handling
src/main/resources/
  application.properties.example
src/test/         # Spring Boot tests
```

## Tests

```bash
./mvnw test
```

## Security notes

This project previously tracked database, JWT, bootstrap-admin and OpenRouter
credentials in `application.properties`. Those values should be considered
compromised and rotated. The new repository history is scrubbed, and the real
config file plus Firebase service account JSON are git-ignored.

## Contributors

- Akarsha Fernando

## Contributing

1. Create a branch: `git checkout -b feature/my-change`
2. Commit your changes.
3. Push the branch and open a pull request against `main`.

Please run `./mvnw test` before opening a pull request.
