# HireFlow

A job application tracker with a REST API built in **Java + Spring Boot + MongoDB**.
Each user signs up, logs their applications, moves them through a hiring pipeline, keeps notes, and sees their stats, with every user's data kept private.

**Live demo:** https://hireflow-9dbs.onrender.com · **API docs:** `/swagger-ui.html`

> Hosted on a free tier: the first request after a period of inactivity can take 30–60 seconds while the server wakes up.

<img width="959" height="475" alt="Login page" src="https://github.com/user-attachments/assets/1a833340-0ade-4499-8e4a-5b76c8901490" />
<img width="948" height="479" alt="HireFlow dashboard" src="https://github.com/user-attachments/assets/e2862aab-82a5-4043-aff7-ec9c7654772b" />
<img width="936" height="479" alt="Application details" src="https://github.com/user-attachments/assets/f0fdd194-28fb-476d-a5e3-97171dae4ae5" />

## Features

- **JWT authentication**: register and log in; passwords are hashed with BCrypt, and every API call is authenticated with a signed JWT (stateless, no server sessions).
- **Per-user data isolation**: the user is always taken from the token, never from the request. Accessing another user's application returns `404`, so nothing leaks about which ids exist.
- **Status workflow with enforced rules**: `APPLIED → INTERVIEW → OFFER → ACCEPTED`, with `REJECTED` / `CLOSED` as exits. Invalid transitions are rejected (`400`), and the API tells the client which moves are allowed next.
- **Search, filter, sort, paginate**: case-insensitive keyword search on company and job title, status filter, sorting by application date or last update, and paginated results built with dynamic `MongoTemplate` Criteria queries.
- **Notes**: notes embedded inside each application (add / delete).
- **Stats**: counts per status computed with a MongoDB **aggregation pipeline**, plus interviews coming up in the next 7 days.
- **Validation and consistent errors**: Bean Validation on all inputs, duplicate detection (`409`), date rules, and one JSON error shape for every error via a global exception handler.
- **Frontend**: lightweight HTML5 / CSS3 / vanilla JavaScript single-page app served by Spring Boot.

## Tech stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4, Spring Web MVC, Spring Security |
| Database | MongoDB (Spring Data MongoDB, MongoTemplate, aggregation) |
| Auth | JWT (jjwt), BCrypt |
| Docs | OpenAPI / Swagger UI (springdoc) |
| Testing | JUnit 5, Mockito |
| Frontend | HTML5, CSS3, vanilla JavaScript (fetch API) |
| Deployment | Docker, Render, MongoDB Atlas |

## Architecture

```
Client (browser / Postman)
   │  Authorization: Bearer <JWT>
   ▼
JwtAuthFilter ──► SecurityContext (userId)
   ▼
Controller  ──►  Service  ──►  Repository / MongoTemplate  ──►  MongoDB
 (HTTP, DTOs,     (business rules,      (queries, pagination,
  validation)      ownership checks)     aggregation)
```

- **Controllers** handle HTTP and validation, and only work with DTOs.
- **Services** hold the business logic: status transitions, ownership checks, duplicate and date rules.
- **GlobalExceptionHandler** maps exceptions to `{ status, message, timestamp }` responses.

**Indexes:** a compound index on `{userId, status}` backs the main per-user queries, and an index on `status` backs status filtering.

## API

All endpoints except `/auth/**` require `Authorization: Bearer <token>`.

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/auth/register` | Create an account → returns a JWT |
| `POST` | `/auth/login` | Log in → returns a JWT |
| `GET` | `/applications` | List your applications. Query params: `status`, `keyword`, `page`, `size`, `sortBy` (`applicationDate` / `updatedAt`), `direction` (`asc` / `desc`) |
| `POST` | `/applications` | Create an application |
| `GET` | `/applications/id/{id}` | Get one application |
| `DELETE` | `/applications/id/{id}` | Delete an application |
| `PATCH` | `/applications/id/{id}/status` | Move to a new status (only allowed transitions) |
| `POST` | `/applications/id/{id}/notes` | Add a note |
| `DELETE` | `/applications/id/{id}/notes/{noteId}` | Delete a note |
| `GET` | `/applications/stats` | Counts per status + upcoming interviews |

Interactive docs: run the app and open **`/swagger-ui.html`**. Log in via `/auth/login`, click **Authorize**, and paste the token.

## Running locally

**Requirements:** JDK 21+, Maven (or the included `mvnw`), MongoDB running on `localhost:27017`.

```bash
git clone https://github.com/SamarthKochgaway/HireFLow.git
cd HireFLow
./mvnw spring-boot:run
```

Open `http://localhost:8080/` for the app and `http://localhost:8080/swagger-ui.html` for the API docs.

### Configuration

| Environment variable | Purpose | Default (local) |
|---|---|---|
| `MONGODB_URI` | MongoDB connection string | `mongodb://localhost:27017/hireflow` |
| `JWT_SECRET` | Base64 HMAC key (≥ 256 bits) for signing tokens | dev-only value |
| `JWT_EXPIRATION_MS` | Token lifetime | `86400000` (24 h) |
| `PORT` | HTTP port | `8080` |

Generate a production secret with `openssl rand -base64 32`.

## Running with Docker

```bash
docker build -t hireflow .
docker run -p 8080:8080 \
  -e MONGODB_URI="<your connection string>" \
  -e JWT_SECRET="<your secret>" \
  hireflow
```

