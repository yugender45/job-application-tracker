# Pipeline: Job Application Tracker

A full-stack web app for tracking job applications from wishlist to offer. It has a secure REST API (Spring Boot + JWT) and a single-page board UI.

![CI](https://github.com/YOUR-USERNAME/job-application-tracker/actions/workflows/ci.yml/badge.svg)

## Features

- Register and sign in; passwords are hashed with BCrypt and sessions use stateless JWTs
- Create, edit, move and delete applications on a five-column board (Wishlist, Applied, Interview, Offer, Rejected)
- Each user only ever sees their own data (ownership enforced in the query layer)
- Pagination, status filtering and per-status statistics
- Bean Validation on every request, with consistent JSON error responses
- Integration and unit tests, a Dockerfile and a GitHub Actions CI pipeline

## Tech stack

| Layer | Technology |
|-------|-----------|
| Language / build | Java 17, Maven |
| Framework | Spring Boot 3.5 (Web, Data JPA, Validation, Security) |
| Auth | JWT (jjwt 0.12), BCrypt |
| Database | H2 (file-based; swap for PostgreSQL by changing the datasource) |
| Frontend | Vanilla HTML, CSS and JavaScript served from `static/` |
| Testing | JUnit 5, MockMvc, Spring Security Test |
| DevOps | Docker, GitHub Actions |

## Architecture

```
Browser (static UI)
   |  JSON + "Authorization: Bearer <jwt>"
   v
JwtAuthFilter -> Spring Security filter chain (stateless)
   v
Controllers (web)      request/response DTOs, @Valid
   v
Services               business rules, transactions, ownership checks
   v
Repositories (JPA)     Spring Data, indexed queries
   v
H2 database
```

Errors are translated by `GlobalExceptionHandler` into one JSON shape: `{timestamp, status, message, fieldErrors?}`.

## Run it

Requirements: JDK 17+ and Maven 3.9+.

```bash
mvn spring-boot:run
```

Open http://localhost:8080, create an account and add your first application.

Run the tests:

```bash
mvn verify
```

Run with Docker:

```bash
docker build -t job-tracker .
docker run -p 8080:8080 -e JWT_SECRET="a-long-random-string-of-32-plus-characters" job-tracker
```

Set `JWT_SECRET` to your own value for any real deployment.

## API

All `/api/applications` endpoints need `Authorization: Bearer <token>`.

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/auth/register` | Create an account, returns a token (201) |
| POST | `/api/auth/login` | Returns a token |
| GET | `/api/applications?status=&page=&size=` | Paged list, newest first |
| GET | `/api/applications/stats` | Count of applications per status |
| GET | `/api/applications/{id}` | One application |
| POST | `/api/applications` | Create (201) |
| PUT | `/api/applications/{id}` | Update |
| DELETE | `/api/applications/{id}` | Delete (204) |

Example:

```bash
TOKEN=$(curl -s -X POST localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"username":"asha","email":"asha@example.com","password":"password123"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')

curl -X POST localhost:8080/api/applications \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"company":"Capgemini","role":"Software Engineer","status":"APPLIED","appliedDate":"2026-12-20"}'
```

## Project structure

```
src/main/java/com/jobtracker
  config/      JwtService, JwtAuthFilter, SecurityConfig
  model/       AppUser, JobApplication, ApplicationStatus
  repository/  Spring Data JPA repositories
  dto/         request/response records
  service/     AuthService, ApplicationService
  web/         REST controllers
  exception/   custom exceptions + GlobalExceptionHandler
src/main/resources/static   index.html, styles.css, app.js
src/test/java               unit + API integration tests
```

## Design decisions

- **DTOs instead of exposing entities**, so the API contract is independent of the database model.
- **Ownership in the query** (`findByIdAndOwner`): another user's record returns 404, not 403, so ids cannot be probed.
- **Stateless JWT** keeps the API horizontally scalable; CSRF protection is off because no cookies are used.
- **UI built with `textContent`, never `innerHTML`**, and job links are restricted to http(s), to prevent XSS.
- **Composite index** on `(owner_id, status)` matches the main board query.

## Possible next steps

- PostgreSQL profile with Flyway migrations
- Refresh tokens and rate limiting on login
- Interview reminders and an analytics view (response rate per company)
