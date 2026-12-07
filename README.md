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
| Docker Compose | Local database infrastructure |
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

The project uses PostgreSQL 17 as its configured relational database.

A local PostgreSQL instance is provided through Docker Compose.

The database infrastructure includes:

- PostgreSQL Docker container
- Persistent Docker volume
- Database health check
- Localhost-only port binding
- Environment-based password configuration
- Spring Data JDBC dependencies
- PostgreSQL JDBC driver
- Testcontainers-based database connectivity tests

### Current Persistence Status

The database infrastructure and Spring Data JDBC configuration are implemented.

Application repositories for users, advisor profiles and research topics currently use in-memory implementations.

Migration to database-backed repositories is still in progress.

## Getting Started

### Prerequisites

- JDK 25
- Docker
- Docker Compose
- Git
- GitHub OAuth application

The project includes the Gradle Wrapper, so a separate Gradle installation is not required.

### Clone the Repository

```bash
git clone https://github.com/amjadalsayedali/game_of_advisors.git
cd game_of_advisors
```

### Database Setup

Create a local environment file:

```bash
cp .env.example .env
```

Set a local database password in `.env`:

```dotenv
POSTGRES_PASSWORD=your-local-password
```

Start PostgreSQL:

```bash
docker compose up -d
```

Check the database container:

```bash
docker compose ps
```

The database uses the following local configuration:

| Property | Value |
|---|---|
| Host | localhost |
| Port | 5433 |
| Database | game_of_advisors |
| Username | game_of_advisors |
| Password | Configured through POSTGRES_PASSWORD |

### GitHub OAuth Configuration

Create a GitHub OAuth application with the following callback URL:

```text
http://localhost:8080/login/oauth2/code/github
```

The application requires the following environment variables:

| Variable | Description |
|---|---|
| GITHUB_CLIENT_ID | GitHub OAuth client ID |
| GITHUB_CLIENT_SECRET | GitHub OAuth client secret |
| POSTGRES_PASSWORD | PostgreSQL database password |
| ADMIN_GITHUB_IDS | Optional administrator configuration |

For Linux and macOS, set the environment variables before starting the application:

```bash
export GITHUB_CLIENT_ID="your-client-id"
export GITHUB_CLIENT_SECRET="your-client-secret"
export POSTGRES_PASSWORD="your-local-password"
```

The PostgreSQL password must match the password configured in `.env`.

The `.env` file is used by Docker Compose and is not automatically loaded by the Spring Boot application.

Never commit credentials or environment files containing secrets to the repository.

### Run the Application

Linux and macOS:

```bash
./gradlew bootRun
```

Windows:

```powershell
.\gradlew.bat bootRun
```

On Windows, configure the required environment variables in PowerShell before starting the application.

Open the application at:

http://localhost:8080

### Stop the Database

```bash
docker compose down
```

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

The PostgreSQL integration tests use Testcontainers to start an isolated PostgreSQL instance.

Docker must be running to execute the complete test suite.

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
- [ ] Relational database schema
- [ ] Database-backed repository implementations
- [ ] Persistent application data storage

## Project Status

Under active development as part of a university software engineering project.

## Contributors

Developed collaboratively by a student project team at Heinrich Heine University Düsseldorf.