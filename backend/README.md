\# Gontobbo Backend



Spring Boot API (Java 17) for the Gontobbo skill-verification platform.



\## Run locally



&#x20;   cd backend

&#x20;   ./mvnw spring-boot:run



The server starts on http://localhost:8080.



\## Endpoints



\- GET /api/health: health check

\- GET /api/roles: list of target roles

\- GET /api/roles/{id}/skills: skills required for a role, with importance from job ads (in progress)



\## Data



`src/main/resources/data/skills.json` is a copy of `data/skills.json`, so the backend carries its own data when deployed.



\## Tools



Java 17 (Eclipse Temurin), Spring Boot, Apache Maven, project generated with Spring Initializr.

