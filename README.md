# LMS Academy

**Live website: [lms-academy.vercel.app](https://lms-academy.vercel.app)** (the first visit can take about 15 seconds, the free server sleeps)

An online academy: students join a class, read lessons, send homework and get a certificate that anybody can check.
Instructors write courses and grade. Admins open and close classes. The website works in English and Arabic, on phones
and laptops, in light and dark.

**Backend:** Java 21, Spring Boot 3.5, Spring Security (JWT), Oracle, Redis, Spring AI.
**Website:** React 19, Vite, React Router, plain CSS. **Delivery:** Docker Compose, nginx, GitHub Actions.

![The front page](docs/screenshots/front-page.png)

| My classes | A lesson in dark mode | On a phone, in Arabic |
|---|---|---|
| ![My classes](docs/screenshots/my-classes.png) | ![Lesson](docs/screenshots/lesson-dark.png) | <img src="docs/screenshots/phone-arabic.png" alt="Phone" width="220"> |

More: [course page](docs/screenshots/course.png), [certificate](docs/screenshots/certificate.png), [admin](docs/screenshots/admin.png).

## Features

- **Students** join a class, follow their progress, send homework, ask the AI helper about a lesson and earn a certificate.
- **Instructors** write courses and assignments, and grade the answers with optional AI drafts.
- **Admins** create instructors, open and close classes, and read reports.
- **Security:** JWT access and refresh tokens, roles, input validation, and limits on wrong passwords and AI questions.

## Architecture

```mermaid
flowchart TB
  client["Browser: React website"] -->|"JWT"| lms
  lms["lms-service<br/>all business features"]
  ai["assistant-service<br/>AI only, no database"]
  db[("Oracle")]
  redis[("Redis<br/>course details")]
  lms --> db
  lms --> redis
  lms -->|"internal key"| ai
  ai --> llm["AI provider"]
```

The AI is a separate service, so when it is down only the AI features stop.

![Database diagram](docs/erd.png)

## Run it

1. Copy `.env.example` to `.env` and fill in the values.
2. Run `docker compose up`. The first start takes a few minutes.
3. Open http://localhost:3000

The API is described in [Swagger UI](https://lms-academy.vercel.app/swagger-ui/index.html), and there is a collection
for Postman in [postman/](postman/).

## Tests

`./mvnw test` runs 75 tests: unit tests for the rules, and integration tests from registration to a verified certificate.
The integration tests need an Oracle database. GitHub Actions runs everything on every push.

## Design decisions

- **Late homework** uses the Strategy and Factory patterns: each assignment chooses its own rule.
- **The last seat:** enrolling locks the row of the class, so two students can never take it together.
- **Course details** load with one query instead of five (`@EntityGraph`) and are cached in Redis.
- **No CSRF token:** the API uses no cookies, so another website cannot send a request in the name of a student.
