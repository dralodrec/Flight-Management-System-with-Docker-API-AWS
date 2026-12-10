# SkyLink — Flight Management System | Backend

Semester 4 Final Sprint · Java / React / DevOps · December 2026

SkyLink is a team-built educational application for viewing airport arrivals and departures and managing flight-related records. The REST API is deployed on AWS and serves the React frontend with fictional demonstration data (not a live aviation feed).

## Project links

- [Deployed SkyLink website](https://chore-amplify-cloud-deployment.d2jmk986i9inik.amplifyapp.com)
- [Backend repository](https://github.com/dralodrec/Flight-Management-System-with-Docker-API-AWS)
- [Original frontend repository](https://github.com/feraszen/flight-system-frontend)
- [Frontend deployment fork](https://github.com/dralodrec/flight-system-frontend)
- [Trello sprint board](https://trello.com/b/WACY6XOu/semester-4-final-sprint-flight-management-system)
- [Swagger UI](https://d1xef1cm8smnyi.cloudfront.net/swagger-ui/index.html)
- [Backend health](https://d1xef1cm8smnyi.cloudfront.net/actuator/health)

## Team and responsibilities

| Member | Primary responsibility |
|---|---|
| Darrell Declaro | Backend, relational database design, REST API, testing, Docker, AWS infrastructure and integration |
| Feras ZEN | React/Vite frontend, user experience, frontend tests, integration and acceptance evidence |

Both members coordinated the API contract, reviewed work through pull requests, and performed integration, cloud acceptance and final smoke testing.

## Architecture

```mermaid
flowchart TD
    Browser[Browser] -->|HTTPS| Amplify[AWS Amplify: React + Vite]
    Amplify -. serves browser assets .-> Browser
    Browser -->|HTTPS /api| CF[Amazon CloudFront]
    CF -->|VPC origin / HTTP 8080| EC2[Amazon EC2: Docker / Spring Boot]
    EC2 -->|JDBC TLS identity verification| RDS[Amazon RDS: MySQL]
```

The browser runs the React application and requests the REST API through CloudFront. CloudFront forwards requests to EC2 through a VPC origin; EC2 connects to MySQL on RDS. The backend uses a layered controller/service/repository design, with DTOs, validation and centralized exception handling.

| Layer | Technology |
|---|---|
| Frontend | React, Vite, React Router |
| Backend | Java 27, Spring Boot 4.2.0, Maven, Spring Data JPA, Hibernate |
| Database | MySQL 8.4 (AWS RDS 8.4.11) |
| Authentication | Spring Security, JWT bearer tokens |
| Testing | JUnit, Mockito, Postman; frontend component and browser tests |
| DevOps | GitHub Actions, Docker, Docker Compose, AWS EC2, RDS, CloudFront, Amplify |

## Relational model

```mermaid
erDiagram
    AIRLINE ||--o{ AIRCRAFT : owns
    AIRLINE ||--o{ FLIGHT : operates
    AIRCRAFT ||--o{ FLIGHT : assigned_to
    AIRPORT ||--o{ GATE : contains
    AIRPORT ||--o{ FLIGHT : origin
    AIRPORT ||--o{ FLIGHT : destination
    GATE o|--o{ FLIGHT : departure_gate
    GATE o|--o{ FLIGHT : arrival_gate
```

| Entity | Role | Initial AWS demo records |
|---|---|---:|
| Airport | IATA code, name, location, timezone | 5 |
| Airline | Airline identity and IATA code | 5 |
| Aircraft | Registration, manufacturer, model, capacity and airline | 10 |
| Gate | Terminal/gate number and airport | 20 |
| Flight | Airline, aircraft, origin/destination, optional gates, UTC schedules, status | 30 |
| **Total** | | **70** |

Counts are the verified deployment baseline, not a promise that live counts never change. The API rejects invalid references, incompatible airport/gate and airline/aircraft assignments, invalid schedules and deletion of referenced records.

## API contract

Production API root: `https://d1xef1cm8smnyi.cloudfront.net/api`.

| Resource | Collection endpoint |
|---|---|
| Airports | `/api/airports` |
| Airlines | `/api/airlines` |
| Aircraft | `/api/aircraft` |
| Gates | `/api/gates` |
| Flights | `/api/flights` |

Each collection supports GET and POST; each `/{id}` resource supports GET, PUT and DELETE. GET/PUT normally return 200, POST 201, DELETE 204. Validation failures return 400, missing records 404, and reference/duplicate conflicts 409. Public reads do not require login. Protected writes require an administrator bearer token.

Additional flight filters: arrivals and departures by airport, and flight number/status filters. See `docs/api-contract.md` and Swagger for the actual parameter and DTO definitions.

### Administrator authentication

Send `POST /api/auth/login` with a JSON username and password. On success the API returns an access token, token type `Bearer` and an expiry of 900 seconds. Send the token as `Authorization: Bearer <token>` on protected calls. Keep credentials and tokens out of source code, documentation, screenshots and frontend environment variables. See `docs/admin-authentication.md` for the backend contract.

## Local development

Prerequisites: JDK 27, Git, Docker Engine with Compose, and a terminal. Maven Wrapper is provided. Use a dedicated local database for development, never the production RDS database for automated testing.

```bash
git clone https://github.com/dralodrec/Flight-Management-System-with-Docker-API-AWS.git
cd Flight-Management-System-with-Docker-API-AWS
cp .env.example .env
```

Edit `.env` using the repository's example as the source of truth. Set unique local database and admin passwords, and generate a separate local JWT secret with `openssl rand -base64 32`. Keep `.env` private and untracked. Check port assignments in `docker-compose.yml` before startup, especially if local MySQL is already running.

```bash
docker compose config --quiet
docker compose up -d --build
docker compose ps
```

The team's backend Docker development endpoint was `http://localhost:8081` (the standalone Spring Boot default is 8080). The frontend integration environment used MySQL host port 3308; check the Compose file for the current local mapping rather than assuming the same port on every laptop.

```bash
curl -fsS http://localhost:8081/actuator/health
./mvnw test
```

Windows users can use `mvnw.cmd test`. Stop the local services with `docker compose down` when finished; do not remove database volumes unless you intentionally want to discard local data.

### Frontend local setup

Clone the original frontend repository and select the reviewed integrated branch. Follow that repository's instructions. For the deployed Vite application both API variables were configured:

```dotenv
VITE_API_BASE_URL=https://d1xef1cm8smnyi.cloudfront.net/api
VITE_ADMIN_API_BASE_URL=https://d1xef1cm8smnyi.cloudfront.net/api
```

For local integration substitute the local API root, e.g. `http://localhost:8081/api`. Vite variables are public build-time configuration, not a location for secrets. Use the frontend lockfile and its Node version (Amplify build used Node 24), then `npm ci`, `npm run dev` or `npm run build` as appropriate.

### Final Release Verification

- Frontend deployment branch: chore/amplify-cloud-deployment
- Frontend deployment fork SHA:
  3cb084b0c7e1b266117b1e08e9e501493b699370
- Original frontend branch SHA:
  446a860a14e8d2f94f03243b59607a23f43784e5
- Backend EC2 source SHA:
  224ab90d8c8328ec4bbace30edc9f35cf039a614

Git comparison confirmed that the differences between
the frontend branches are documentation-only.

The existing AWS deployment was retained because the
application source code remained unchanged and both
cloud acceptance testing and the final joint smoke
test passed.

Amplify deployment Job #1: SUCCEED.
Amplify reports HEAD rather than an explicit commit SHA.
The backend Docker image does not contain a revision label.

## AWS deployment record

Region: Canada (Central). RDS stores the `flight_management` schema. The EC2 production Compose file is maintained on the host separately from local development Compose. The production image contains Spring Boot; no local MySQL container is needed on EC2.

| Service | Configuration |
|---|---|
| RDS | MySQL, dedicated `flight_app` account, encrypted JDBC with certificate/hostname verification |
| EC2 | Docker backend, port 8080 bound to localhost and private IP, production environment stored outside repository |
| CloudFront | EC2 VPC origin, HTTP to private backend, HTTPS for clients, caching disabled, all seven HTTP methods, AllViewerExceptHostHeader |
| Amplify | Deployment fork, `chore/amplify-cloud-deployment`, `npm run build`, `dist` output |
| CORS | Exact Amplify origin allowed by Spring Boot |
| SPA routing | HTTP 200 rewrites to `/index.html` for React routes, including `/departures`, `/admin` and `/management/*` |

Production credentials are supplied through protected environment configuration (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `APP_ADMIN_USERNAME`, `APP_ADMIN_PASSWORD`, `APP_JWT_SECRET`, `APP_CORS_ORIGINS`). Database schema validation is used in production rather than destructive schema recreation. Never publish the production environment file.

### Release provenance

- Backend EC2 checkout: `main`, `224ab90d8c8328ec4bbace30edc9f35cf039a614` (merge PR #4). The December 4 image build history supports this revision; the image has no Git revision label, so the running binary is not independently SHA-attested.
- Frontend: fork `dralodrec/flight-system-frontend`, branch `chore/amplify-cloud-deployment`, Amplify job 1, successful December 7. AWS reports commit ID `HEAD`; exact build SHA is not independently verified. Do not substitute the acceptance-document PR head for the deployed build SHA.
- [Frontend cloud acceptance PR #14](https://github.com/feraszen/flight-system-frontend/pull/14) documents testing (team-reported). Verify current individual PR review/merge records in the original repositories before submission.

## Testing and evidence

| Test level | Recorded result |
|---|---|
| Backend JUnit/Mockito/security | 50 tests passed, reported during development |
| Postman REST checks | Completed during local development |
| Frontend automated tests | Trello checkpoint records 138 unit/component tests and 20 isolated browser cases, with one optional live-read case skipped; not a cloud persistence test |
| GitHub Actions | PR-based test workflows used in both repositories; [frontend acceptance CI record](https://github.com/feraszen/flight-system-frontend/actions/runs/47858640117) |
| AWS deployment | Health HTTP 200 / UP; all 70 baseline records retrieved through API |
| Cloud acceptance (Dec 7) | Team reported admin login, CRUD on all five entities, public flight-board updates and referenced-delete protection passed |
| Final smoke test (Dec 7) | Team reported passed together |

### Manual user stories

| User story | Acceptance scenario | Recorded outcome |
|---|---|---|
| As a traveler, I can choose an airport and view arrivals/departures. | Select an airport; confirm JSON API requests succeed and boards display data. | Pass |
| As an administrator, I can sign in to manage flight data. | Use valid admin credentials; open management pages. | Pass |
| As an administrator, I can manage airports, airlines, aircraft, gates and flights. | Create, read, edit and delete disposable records for each entity. | Pass (team report) |
| As a traveler, I can see updated flight information. | Update a disposable flight's status and refresh its boards. | Pass (team report) |
| As an administrator, I cannot delete a resource required by another record. | Attempt referenced deletion; confirm the resource remains. | Pass (team report) |
| As a user, I can refresh a client route. | Open or reload departures/admin/management routes. | Pass (team report) |

Read the original frontend repository's acceptance documentation for detailed cases. Test reports and screenshots should distinguish actual cloud operations from fixture-based tests.

## Deployment challenges and lessons

- MySQL authentication error 1045 blocked EC2 startup. A direct TLS-verified MySQL client test isolated a password mismatch; synchronizing the correct application credential restored JDBC and health.
- CloudFront provided an HTTPS endpoint without a custom domain or load balancer. Private EC2 accessibility and CORS were configured and verified.
- Amplify initially could not access the teammate repository's webhooks (403). Deploying the authorized fork resolved this issue.
- React direct navigation returned 404 until explicit 200 rewrites were configured. Administrator login was restored using the existing correct production credential, without resetting passwords.

## Submission

The original repositories and Trello board are linked above. The team completed cloud acceptance and smoke testing. Add final demonstration video link to each member's individual Teams submission, and share repository, board and video access with the instructor. Retain screenshots and CI/PR links as evidence. Keep the AWS deployment available for evaluation; remove unused resources after grading to avoid ongoing charges.
