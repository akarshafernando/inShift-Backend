# InShift Backend

Spring Boot REST API for **InShift** — a workforce attendance, presence-verification and shift-management platform. It serves the InShift admin and employee dashboards with JWT authentication, geofenced attendance, WebAuthn passkeys, trusted-device enrollment, overtime/correction workflows, Firebase push notifications and AI-assisted attendance-risk analysis.

---

## Contents

- [Feature highlights](#feature-highlights)
- [Tech stack](#tech-stack)
- [Architecture](#architecture)
- [Getting started](#getting-started)
- [Configuration reference](#configuration-reference)
- [Authentication and authorization](#authentication-and-authorization)
- [API overview](#api-overview)
- [Attendance, geofence and presence checks](#attendance-geofence-and-presence-checks)
- [WebAuthn and passkeys](#webauthn-and-passkeys)
- [Push notifications](#push-notifications)
- [Mobile demo over HTTPS with ngrok](#mobile-demo-over-https-with-ngrok)
- [AI risk and pattern scanning](#ai-risk-and-pattern-scanning)
- [Project structure](#project-structure)
- [Build and tests](#build-and-tests)
- [Troubleshooting](#troubleshooting)
- [Security notes](#security-notes)
- [Production checklist](#production-checklist)
- [Contributing](#contributing)

---

## Feature highlights

### Authentication and access control

- JWT access tokens (15 minutes by default) and refresh tokens (7 days).
- Stateless Spring Security filter chain.
- Role-based authorization: `ADMIN`, `HR`, `EMPLOYEE`.
- Consistent JSON error responses:
  - **401** — bad credentials, missing token, expired token.
  - **403** — authenticated but not allowed to access the resource.
- The frontend intercepts 401 responses, refreshes the access token and retries the request automatically.

### Employee features

- Profile and dashboard data (`/api/v1/emp/me`).
- Mobile and web attendance punches with branch-geofence validation.
- Presence-check responses using biometric proof and GPS.
- Attendance correction requests.
- Shift lookup and overtime accept/decline/swap-offer flows.
- Trusted-device enrollment, device-token registration and deactivation.
- WebAuthn passkey registration and assertions.

### Admin features

- Employee, branch and shift management.
- Attendance dashboards, pending approvals and daily summaries.
- Attendance rules, CSV report export and intelligence views.
- Presence-check triggering, history and employee analytics.
- Overtime assignment and correction-request decisions.
- Device-enrollment approval/rejection and device management.
- Push-notification testing.
- Reverse geocoding and place search.
- AI attendance-risk analysis and company-wide pattern scanning.

### Platform integrations

- MySQL persistence with Spring Data JPA/Hibernate.
- Firebase Cloud Messaging (FCM) push notifications.
- OpenRouter AI models for risk and pattern insights.
- OpenAPI/Swagger UI.

---

## Tech stack

| Layer | Technology |
| --- | --- |
| Language | Java 21 |
| Framework | Spring Boot 4.0.2 |
| Security | Spring Security, JWT (`jjwt` 0.11.5) |
| Persistence | Spring Data JPA, Hibernate, MySQL |
| Passkeys | Yubico `webauthn-server-core` 2.8.1 |
| Push | Firebase Admin SDK 9.8.0 |
| AI | OpenRouter chat-completions API |
| API docs | springdoc OpenAPI 3.0.1 / Swagger UI |
| Mapping | ModelMapper 3.2.4, Lombok |
| Build | Maven Wrapper |

---

## Architecture

```text
React frontend (Vite, port 5173)
        │  /api  (dev proxy or same-origin ngrok tunnel)
        ▼
Spring Boot API (port 8080)
        ├── Spring Security + JwtFilter
        ├── Controllers → Services → Repositories
        ├── MySQL (inshift)
        ├── Firebase Admin SDK → FCM
        ├── OpenRouter API → AI insights
        └── WebAuthn relying party
```

The frontend always talks to `/api`; in development Vite proxies that prefix to the backend. In the mobile demo, ngrok exposes the frontend over HTTPS and Vite proxies API calls to the local backend, so the phone talks to one origin.

---

## Getting started

### Prerequisites

- **Java 21** (`java -version`)
- **MySQL 8+**
- The Maven wrapper (`./mvnw`) — included, no global Maven needed
- Optional for AI features: an OpenRouter API key
- Optional for push: a Firebase service-account JSON for the project

### 1. Create the database

```sql
CREATE DATABASE inshift CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

The schema is created/updated by Hibernate according to `spring.jpa.hibernate.ddl-auto`.

### 2. Create the local configuration

```bash
cp src/main/resources/application.properties.example src/main/resources/application.properties
```

Edit `application.properties` and fill in:

- MySQL URL, username and password
- A long random `jwt.secret` (for example `openssl rand -base64 64`)
- Optional bootstrap admin, shift and attendance-rule settings
- Optional OpenRouter key and model

The real `application.properties` is **git-ignored**.

### 3. Add the Firebase service account

The backend loads a service-account JSON from the classpath. Place it at:

```text
src/main/resources/inshift-8b9f0-firebase-adminsdk-fbsvc-17358387c2.json
```

The filename is currently hardcoded in `FirebaseConfig`. The file is git-ignored — never commit it.

If you use a different Firebase project, update `FirebaseConfig` to read the new filename (or make the path configurable).

### 4. Run the API

```bash
./mvnw spring-boot:run
```

Normal startup logs end with:

```text
Tomcat started on port 8080
Started InshiftBackendApplication
```

### 5. Verify

- API root: <http://localhost:8080>
- Swagger UI: <http://localhost:8080/swagger-ui/index.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>

Log in with the bootstrap admin you configured:

```bash
curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@example.com","password":"YOUR_PASSWORD"}'
```

Then call a protected endpoint:

```bash
TOKEN="<accessToken from the login response>"

curl -s http://localhost:8080/api/v1/admin/employees \
  -H "Authorization: Bearer $TOKEN"
```

---

## Configuration reference

| Key | Purpose |
| --- | --- |
| `spring.datasource.url` | JDBC URL, including database name and timezone |
| `spring.datasource.username` / `password` | MySQL credentials |
| `spring.jpa.hibernate.ddl-auto` | `update` for development, `validate` in production |
| `spring.jpa.show-sql` | SQL logging (`false` recommended outside development) |
| `spring.jpa.properties.hibernate.jdbc.time_zone` | Timezone used to persist timestamps; keep aligned with MySQL |
| `jwt.secret` | HMAC secret for access and refresh tokens |
| `jwt.access-expiration` | Access-token lifetime in milliseconds (default `900000` = 15 min) |
| `jwt.refresh-expiration` | Refresh-token lifetime in milliseconds (default `604800000` = 7 days) |
| `inshift.bootstrap.enabled` | Create the first admin/shift/rules on startup |
| `inshift.bootstrap.adminEmail` / `adminPassword` | Initial admin credentials |
| `inshift.bootstrap.adminEmpCode` / `branchId` | Initial admin code and branch |
| `inshift.bootstrap.shift.*` | Initial shift definition |
| `inshift.bootstrap.rules.enabled` | Seed default attendance rules |
| `ai.openrouter.api-key` | OpenRouter API key |
| `ai.openrouter.url` | Chat-completions endpoint |
| `ai.openrouter.model` | Model name, e.g. `google/gemini-3-flash-preview` |

> Keep `inshift.bootstrap.enabled=false` after the first successful run.

---

## Authentication and authorization

### Login

```http
POST /api/v1/auth/login
Content-Type: application/json

{
  "email": "user@example.com",
  "password": "secret"
}
```

Response:

```json
{
  "status": 200,
  "message": "Login Successful",
  "data": {
    "accessToken": "…",
    "refreshToken": "…",
    "role": "EMPLOYEE",
    "passwordMustChange": false
  }
}
```

### Refresh

```http
POST /api/v1/auth/refresh
Content-Type: application/json

{ "refreshToken": "…" }
```

The refresh endpoint returns a new access token. Access tokens are sent as:

```http
Authorization: Bearer <accessToken>
```

### Error semantics

| Status | Meaning |
| --- | --- |
| `400` | Validation failure or business-rule violation |
| `401` | Invalid credentials, missing token, invalid token or expired token |
| `403` | Valid identity but insufficient role |
| `404` | Resource not found (e.g. no active presence check) |
| `500` | Unexpected server error |

When a protected request returns **401**, the frontend refreshes the session and retries. If the refresh token is invalid or expired, it clears the session and redirects to `/login`.

### Roles

| Role | Access |
| --- | --- |
| `EMPLOYEE` | `/api/v1/emp/**` |
| `HR` | `/api/v1/emp/**` |
| `ADMIN` | `/api/v1/admin/**` and `/api/v1/emp/**` |

---

## API overview

All endpoints are under `/api/v1`.

| Base path | Access | Purpose |
| --- | --- | --- |
| `/auth` | Public | Login and token refresh |
| `/emp/**` | `EMPLOYEE`, `HR`, `ADMIN` | Employee self-service APIs |
| `/admin/**` | `ADMIN` | Administrative APIs |
| `/swagger-ui/**`, `/v3/api-docs/**` | Public | API documentation |

### Employee endpoints (examples)

| Area | Paths |
| --- | --- |
| Profile | `GET /emp/me` |
| Attendance | `/emp/attendance/**`, `/emp/attendance/summary/**` |
| Presence checks | `/emp/presence-check/**` |
| Corrections | `/emp/attendance-corrections/**` |
| Overtime | `/emp/ot/**` |
| Shifts | `/emp/shifts/**` |
| Devices | `/emp/device/**`, `/emp/device-tokens/**` |
| Passkeys | `/emp/passkey/**` |

### Admin endpoints (examples)

| Area | Paths |
| --- | --- |
| Employees / branches | `/admin/employees/**`, `/admin/branches/**` |
| Attendance | `/admin/attendance/**`, `/admin/attendance-rules/**` |
| Reports | `/admin/attendance-report/**` |
| Intelligence | `/admin/intelligence/**` |
| AI | `/admin/ai-risk/**`, `/admin/ai-pattern-scanner/**` |
| Presence | `/admin/presence-check/**`, `/admin/presence-analytics/**` |
| Corrections / overtime / shifts | `/admin/attendance-corrections/**`, `/admin/ot/**`, `/admin/shifts/**` |
| Devices | `/admin/device-enrollment/**`, `/admin/devices/**` |
| Notifications | `/admin/notifications/**` |
| Geocoding | `/admin/geocode/**` |

Use Swagger UI for the full request/response contract.

---

## Attendance, geofence and presence checks

- Each branch has a latitude, longitude and radius.
- Mobile punches send `lat`/`lng`; the server rejects the punch when coordinates are missing or outside the branch radius.
- Web punches can be saved as `PENDING` for admin approval, with a required reason when the trusted-presence flow is not satisfied.
- Daily summaries track late minutes, early-leave minutes and overtime.
- Admins can trigger a presence check for an employee. The employee then:
  1. Fetches the active check.
  2. Requests biometric options for an approved device fingerprint.
  3. Responds with a WebAuthn proof token and GPS coordinates.
- Invalid or missing biometric proof is rejected.

---

## WebAuthn and passkeys

WebAuthn requires the browser origin and the relying-party ID (RP ID) to match exactly.

The current configuration hardcodes the demo tunnel:

```java
// WebAuthnConfig.java
.id("provocatively-televisional-wei.ngrok-free.dev")

.origins(Set.of("https://provocatively-televisional-wei.ngrok-free.dev"))
```

This is intentional for the phone demo, because phones need HTTPS and `localhost` is not reachable from the phone.

### Local desktop development

To test passkeys on the desktop only, change both values to:

```java
.id("localhost")
.origins(Set.of("http://localhost:5173"))
```

`http://localhost` is treated as a secure context by browsers.

### Phone demo

Use an HTTPS ngrok URL that matches the hardcoded value exactly. If the ngrok domain changes, update **both**:

1. `WebAuthnConfig.java` (`rpId` and origin).
2. `inshift-frontend/vite.config.js` (`server.allowedHosts`).

Restart the backend after changing `WebAuthnConfig`.

Passkey registration also requires a recent password login on that account.

---

## Push notifications

Push uses Firebase Cloud Messaging. There are two separate Firebase configurations:

| Side | File | Purpose |
| --- | --- | --- |
| Backend | `src/main/resources/*firebase-adminsdk*.json` | Sends messages through FCM |
| Frontend | `src/lib/firebase.js` + `public/firebase-messaging-sw.js` | Receives messages and obtains the browser token |

### Backend

- The service-account JSON must be present at the filename expected by `FirebaseConfig`.
- `POST /api/v1/admin/notifications/test` sends a test message to all active device tokens for an employee.
- FCM tokens reported as `UNREGISTERED` or `SENDER_ID_MISMATCH` are automatically marked inactive, so dead tokens stop breaking future sends.

### Frontend

- Web push requires a **secure context** (`https://` or `http://localhost`).
- The user must grant notification permission.
- The frontend registers `/firebase-messaging-sw.js` and requests an FCM token using the VAPID key.
- The token is stored through `POST /api/v1/emp/device-tokens/register`.

### Test checklist

1. Open the frontend in Chrome over HTTPS (or on `localhost`).
2. Log in as an employee.
3. Go to **Notifications → Enable Notifications** and allow the browser prompt.
4. Confirm a new active token row:

   ```sql
   SELECT id, employee_id, device_type, active, created_at
   FROM employee_device_token
   ORDER BY id DESC;
   ```

5. As admin, send a test notification to that employee.

Expected results:

| Result | Meaning |
| --- | --- |
| `200` and a browser/phone notification | Delivery works |
| `400 No active notification tokens found` | That employee has no active token — enable notifications on the device |
| `400 Failed to send test notification to all active tokens` | Every token was rejected; inspect the backend log for the FCM error code |
| `UNREGISTERED` in logs | The token was invalid; it is now deactivated, so re-enable notifications on the device |
| `SENDER_ID_MISMATCH` | Token belongs to a different Firebase project; align the frontend config and service worker with the backend project |

> The embedded/in-app browser blocks notifications and geolocation. Use a normal Chrome/Android browser for push and GPS testing.
>
> iOS web push requires iOS 16.4+ and the site added to the Home Screen.

---

## Mobile demo over HTTPS with ngrok

1. Start the backend on port `8080`.
2. Start the frontend on port `5173` (`npm run dev`).
3. Start ngrok against the frontend:

   ```bash
   ngrok http --url=provocatively-televisional-wei.ngrok-free.dev 5173
   ```

   On free ngrok plans without a reserved domain, use `ngrok http 5173` and copy the generated URL.

4. Make sure the URL matches:

   - `WebAuthnConfig.java` → `rpId` and `origins`
   - `inshift-frontend/vite.config.js` → `server.allowedHosts`

5. Open the HTTPS URL on the phone, log in and enable notifications.

nginx/ngrok termination is not required for the API: Vite proxies `/api` to `http://localhost:8080`, so the phone talks to one origin.

---

## AI risk and pattern scanning

- `AdminAiRiskServiceImpl` produces per-employee risk analysis.
- `AiPatternInsightServiceImpl` produces company-wide pattern summaries.
- Both call the OpenRouter chat-completions endpoint using `ai.openrouter.*`.
- If the AI call fails, the services fall back to deterministic local analysis, so the admin UI still responds.
- Model output is advisory only; admin decisions remain authoritative.

---

## Project structure

```text
src/main/java/edu/ijse/inshiftbackend/
  config/          # security, Firebase, WebAuthn, bootstrap
  controllers/     # REST endpoints (admin + employee)
  dto/             # request/response models
  entity/          # JPA entities and enums
  exception/       # global exception handling
  repository/      # Spring Data repositories
  service/         # interfaces and implementations
  util/            # JWT utilities, filters, API response wrapper
  webauthn/        # credential repository and helpers
src/main/resources/
  application.properties.example
  (local, git-ignored) application.properties
  (local, git-ignored) Firebase service-account JSON
src/test/          # Spring Boot context test
```

---

## Build and tests

Compile:

```bash
./mvnw -DskipTests compile
```

Run tests:

```bash
./mvnw test
```

Package:

```bash
./mvnw clean package
```

`./mvnw test` loads the Spring context, so a reachable MySQL instance and valid local configuration are required.

---

## Troubleshooting

| Symptom | Likely cause | Fix |
| --- | --- | --- |
| `401` on every protected call | Missing/expired access token, or the frontend is using an old token | Log in again; the frontend refreshes automatically on 401 |
| `403` on `/admin/**` | Logged in as `EMPLOYEE` or `HR` | Use an `ADMIN` account |
| Login works but protected calls fail | System clock is far from real time (JWT validation) | Enable NTP: `timedatectl set-ntp true` |
| `Firebase initialization failed` | Service-account JSON missing or wrong filename | Place the JSON in `src/main/resources/` |
| Push returns `400 No active notification tokens` | No browser/phone token registered | Enable notifications on the device |
| Push contains `UNREGISTERED` | Stale token | The backend deactivates it automatically; re-enable notifications |
| Passkey fails with an origin/RP-ID error | Browser origin does not match `WebAuthnConfig` | Align `rpId` and `origins` with the actual URL |
| Geolocation denied | Browser permission blocked | Allow location for the site; use HTTPS |
| AI endpoints return fallback text | Invalid key, quota or network failure | Check `ai.openrouter.*` and backend logs |
| `Duplicate entry` on `/emp/device/enroll` | Two concurrent enroll requests (old build) | Pull the latest code; enrollment is now serialized per employee |

---

## Security notes

- `src/main/resources/application.properties` is git-ignored.
- Firebase service-account JSON is git-ignored.
- The current `main` history is scrubbed of those files.
- Older branches/forks (for example `original-main` and `origin/main`) may still contain historical credentials. Treat every secret that was ever committed as compromised:

  - rotate the MySQL password,
  - rotate `jwt.secret` (all existing sessions become invalid),
  - rotate the OpenRouter key,
  - rotate the Firebase service-account key,
  - purge the old branches/history if they are public.

- Never log access/refresh tokens.
- Use a dedicated database user with only the required privileges.
- Keep Swagger UI disabled or protected in production if the API is public.

---

## Production checklist

- [ ] Set `spring.jpa.hibernate.ddl-auto=validate` (or `none`).
- [ ] Set `spring.jpa.show-sql=false`.
- [ ] Use a strong, unique `jwt.secret`.
- [ ] Disable `inshift.bootstrap.enabled` after the first run.
- [ ] Replace the ngrok WebAuthn RP ID/origin with the production domain.
- [ ] Serve the API and frontend over HTTPS.
- [ ] Configure a proper CORS policy for the deployed frontend origin.
- [ ] Move Firebase and OpenRouter credentials to a secret manager.
- [ ] Restrict database network access and take regular backups.
- [ ] Add rate limiting on `/api/v1/auth/login`.
- [ ] Review Firebase security rules for any non-messaging services.

---

## Contributing

1. Create a branch:

   ```bash
   git checkout -b feature/my-change
   ```

2. Make and test your changes:

   ```bash
   ./mvnw -DskipTests compile
   ./mvnw test
   ```

3. Commit and push, then open a pull request against `main`.

---

## Contributors

- Akarsha Fernando
