# Game of Advisors

> Thesis is coming!

A web application that helps students find suitable thesis supervisors and research topics based on their academic interests and completed courses.

Developed as a university software engineering team project at Heinrich Heine University Düsseldorf.

![Java](https://img.shields.io/badge/Java-25-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-4169E1?style=flat-square&logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?style=flat-square&logo=docker&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-02303A?style=flat-square&logo=gradle&logoColor=white)
![Status](https://img.shields.io/badge/Status-In_Development-orange?style=flat-square)

## Overview

Finding a suitable thesis supervisor or research topic can be challenging.

Game of Advisors aims to simplify this process by connecting students with academic advisors and research topics based on shared interests and academic requirements.

The application provides functionality for students, advisors and administrators within a modular Spring Boot application.

## Features

### Students

- Browse available research topics
- Explore advisor profiles
- Filter topics and advisors by academic interests
- Find matching research topics based on interests and completed courses
- View ranked matching results

### Advisors

- Create and manage advisor profiles
- Specify research interests and contact information
- Create and update research topics
- Define required courses and academic fields
- View and manage their own research topics
- Display associated research topics on advisor profiles

### Administration and Security

- GitHub OAuth2 authentication
- Role-based access control
- User role management
- Ownership-based authorization for topic management
- Server-side form validation

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 25 | Programming language |
| Spring Boot | Application framework |
| Spring MVC | Web layer |
| Spring Security | Authentication and authorization |
| OAuth2 | GitHub authentication |
| Thymeleaf | Server-side rendering |
| Spring Data JDBC | Database integration |
| PostgreSQL 17 | Relational database |
| Docker Compose | Local application and database infrastructure |
| Gradle | Build and dependency management |
| JUnit | Automated testing |
| Mockito | Test mocking |
| MockMvc | Web layer testing |
| ArchUnit | Architecture validation |
| Testcontainers | PostgreSQL integration testing |

## Software Architecture

The application follows a feature-based modular architecture with a separation of domain logic, application services, infrastructure and presentation.

### Modules

| Module | Responsibility |
|---|---|
| admin | Administrative functionality |
| advisor | Advisor profiles and related operations |
| matching | Matching students with advisors and research topics |
| security | Authentication and authorization |
| topic | Research topic management and queries |
| user | User management and roles |

### Architectural Layers

```mermaid
flowchart TD
    W[Web Layer] --> A[Application Layer]
    A --> D[Domain Layer]
    A --> R[Repository Interfaces]
    I[Infrastructure Layer] --> R
    I --> D
```

- **Domain:** Business entities, value objects and domain logic.
- **Application:** Application services, use cases, commands and repository interfaces.
- **Infrastructure:** Repository implementations and persistence-related components.
- **Web:** Spring MVC controllers, form handling and user interface integration.

Architectural constraints are validated using automated ArchUnit tests.

## Matching Logic

The matching service evaluates research topics and advisor profiles based on students' selected academic interests.

The matching process consists of the following steps:

1. Retrieve available research topics and advisor profiles.
2. Exclude research topics whose required courses have not been completed.
3. Calculate a matching score based on shared academic interests.
4. Exclude candidates with a matching score of zero.
5. Sort the remaining candidates by their matching scores in descending order.

The matching logic is implemented independently of the web layer and covered by automated tests.

## Database Integration

PostgreSQL 17 stores users, roles, advisor profiles and research topics. Spring Data JDBC loads and persists aggregates. Dedicated JDBC projections serve advisor and topic queries. Flyway applies pending migrations from `src/main/resources/db/migration` when Spring Boot starts.

Compose keeps PostgreSQL data in the named `postgres_data` volume. Stopping, rebuilding or recreating containers within the same Compose project preserves that volume. Avoid `docker compose down -v` if you want to keep your data. PostgreSQL uses `POSTGRES_PASSWORD` when initializing an empty database. Changing the value in `.env` does not change the password of an existing database.

## Getting Started

Use Docker with Compose v2 or newer and a GitHub OAuth app. The container build uses the Gradle Wrapper and Eclipse Temurin 25. Install JDK 25 locally for IntelliJ, Gradle tests or running the application outside Docker.

### Clone the Repository

```bash
git clone https://github.com/amjadalsayedali/game_of_advisors.git
cd game_of_advisors
```

### Environment and GitHub OAuth

From the repository root, create `.env` only if you do not already have one.

```bash
cp -n .env.example .env
```

For a local GitHub OAuth app, set the homepage to `http://localhost:8080` and the authorization callback URL to `http://localhost:8080/login/oauth2/code/github`.

| Variable | Configuration |
|---|---|
| `POSTGRES_PASSWORD` | Required for both workflows. Use the existing database password when reusing a volume. |
| `GITHUB_CLIENT_ID` | GitHub OAuth app client ID, required for the application. |
| `GITHUB_CLIENT_SECRET` | GitHub OAuth app client secret, required for the application. |
| `ADMIN_GITHUB_IDS` | Optional comma-separated numeric GitHub user IDs. Leave empty for no administrators. |
| `SPRING_DATASOURCE_URL` | Optional JDBC override. Leave empty in Compose and unset in IntelliJ to use the respective defaults below. |

Keep secrets in your local environment. Never commit `.env` or share resolved Compose output. Shell variables can override values from `.env`. Use `docker compose config --quiet` to validate configuration without printing it.

### Run the complete application with Docker Compose

Fill in the database password and both OAuth settings in `.env`, then run:

```bash
docker compose up --build -d
docker compose ps
docker compose logs -f app db
```

Compose waits for PostgreSQL to become healthy. The application connects to `jdbc:postgresql://db:5432/game_of_advisors` as `game_of_advisors`. Once Spring Boot has started, open the [login page](http://localhost:8080/login) to sign in through GitHub. Both published ports are limited to the local machine.

| Operation | Command |
|---|---|
| Rebuild after source changes | `docker compose up --build -d app` |
| Stop the application and database | `docker compose stop` |
| Start stopped containers | `docker compose start` |
| Remove containers and network while keeping data | `docker compose down` |

### Develop with IntelliJ IDEA

Only `POSTGRES_PASSWORD` is needed in `.env` to start the database. If the Compose application is running, stop it with `docker compose stop app` to free port 8080.

```bash
docker compose up -d db
docker compose logs -f db
```

1. Open the Gradle project in IntelliJ and select JDK 25 for the project and Gradle JVM.
2. Create a run configuration for `GameOfAdvisorsApplication`. Set `POSTGRES_PASSWORD`, `GITHUB_CLIENT_ID`, `GITHUB_CLIENT_SECRET` and optionally `ADMIN_GITHUB_IDS` in its environment. Spring Boot does not load Compose's `.env` automatically.
3. Leave `SPRING_DATASOURCE_URL` unset. The local default is `jdbc:postgresql://localhost:5433/game_of_advisors` with username `game_of_advisors`.
4. Run or debug the application and open the [login page](http://localhost:8080/login).

With the same environment variables set in your shell, you can also run `./gradlew bootRun` or `.\gradlew.bat bootRun` on Windows. Stop the local process before switching back to Compose. Use `docker compose stop db` when finished with the database.

## Testing

The project includes automated tests for multiple architectural layers and application components.

### Test Categories

| Category | Purpose |
|---|---|
| Unit Tests | Validate domain logic and individual components |
| Application Tests | Verify application services and use cases |
| Controller Tests | Validate web interactions and authorization |
| Security Tests | Verify authentication and role handling |
| Architecture Tests | Enforce architectural constraints |
| Integration Tests | Validate application startup and PostgreSQL connectivity |

Run the suite from the repository root with JDK 25 and Docker running. Testcontainers provides isolated PostgreSQL databases. The Compose services and real OAuth credentials are unnecessary. On Windows, use `.\gradlew.bat test`.

Run all tests:

```bash
./gradlew test
```

Build the application:

```bash
./gradlew build
```

## Roadmap

- [x] Domain models and application services
- [x] GitHub OAuth2 authentication
- [x] Role-based access control
- [x] Advisor profile management
- [x] Research topic creation and editing
- [x] Repository-based topic queries
- [x] Integration of advisor profiles and research topics
- [x] Interest-based matching
- [x] Automated unit and architecture tests
- [x] PostgreSQL infrastructure with Docker Compose
- [x] Spring Data JDBC configuration
- [x] PostgreSQL connectivity tests with Testcontainers
- [x] Relational database schema
- [x] Database-backed repository implementations
- [x] Persistent application data storage

## Project Status

Under active development as part of a university software engineering project.

## Contributors

Developed collaboratively by a student project team at Heinrich Heine University Düsseldorf.
