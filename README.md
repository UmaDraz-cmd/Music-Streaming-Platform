# Music-Streaming-Platform - Spotify version
A full-stack music streaming platform developed as a Web Technologies semester project at PUCIT, featuring audio streaming, playlist management, authentication, subscription billing, banking integration, analytics and AI-powered music recommendations using Java and Spring Boot.


## Run the project

You need JDK 21 or newer and Docker Desktop, which must be running.

1. Start the app: `.\mvnw.cmd spring-boot:run` (macOS or Linux: `./mvnw spring-boot:run`). This also starts PostgreSQL in Docker.
2. Open http://localhost:8080. Until the login module is ready, sign in as `user` with the password printed in the console.
3. Run the tests: `.\mvnw.cmd test`

## Project layout

| Package | Owner |
| --- | --- |
| `com.melodia.library` | Member 1 |
| `com.melodia.player` | Member 2 |
| `com.melodia.account` | Member 3 |
| `com.melodia.admin` | Member 4 |
| `com.melodia.common` | Everyone |

Database changes go in `src/main/resources/db/migration`.
