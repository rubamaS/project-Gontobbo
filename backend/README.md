# Gontobbo Backend

Spring Boot API (Java 17) for the Gontobbo skill-verification platform.

Live: https://gontobbo-backend.onrender.com (free server, the first request can take about a minute; open /api/health first)

## Run locally

    cd backend
    ./mvnw spring-boot:run

The server starts on http://localhost:8080.

## Endpoints

- GET /api/health: health check
- GET /api/roles: list of target roles
- GET /api/roles/{id}/skills: skills required for a role, with importance calculated from real job ads
- POST /api/roles/{id}/gap: send the student's skills and quiz scores, get Strong, Partial or Missing for each required skill plus a readiness percentage
- GET /api/roles/{id}/quiz: quiz questions (answers are not sent)
- POST /api/roles/{id}/quiz/submit: send answers, get a score per skill
- POST /api/roles/{id}/roadmap: missing and partial skills ordered by importance, grouped by week, with free learning links

## How the gap analysis works

Importance of a skill = share of analysed job ads that mention it. A skill with a quiz score of 70 or more is Strong, a listed skill below 70 is Partial, and a required skill not listed is Missing. Readiness is the importance-weighted score (Strong 1, Partial 0.5, Missing 0).

## Data

Files in `src/main/resources/data/`: `skills.json` (from the job ads in `data/jobs.csv`), `quiz.json`, `resources.json`. The backend carries its own copy so it works when deployed.

## Tools

Java 17 (Eclipse Temurin), Spring Boot, Apache Maven, Spring Initializr, Docker, Render (hosting).