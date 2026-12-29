# Hospital scheduling and clinical history

FIAP Postgraduate Java Architecture and Development · Phase 3 Tech Challenge

The goal is to let doctors and nurses manage appointments, give patients access to their own records, and send reminders when appointments change. This single-hospital exercise focuses on distributed systems, authorization and failure recovery. Use fictional data only.

**Current milestone — application skeleton.** Three Spring Boot applications expose `GET /health`. The shared contracts module is empty. Compose provisions the infrastructure separately or alongside the applications. Business endpoints, authentication, database connections and messaging are still planned. A successful health response confirms that the web application responds, not that its dependencies are ready.

## Run locally

Run commands from the repository root. Use Docker Desktop with Linux containers or Docker Engine with Compose v2 and BuildKit. The first build needs access to the image registry and Maven Central. The full stack includes Cassandra and Kafka, so allow additional time for the first startup.

### Option 1 — Run everything in Docker

```sh
docker compose --profile apps up -d --build
docker compose --profile apps ps
```

Wait for the databases and broker to become healthy. Check the applications using the links below or run:

```sh
curl http://localhost:8081/health
curl http://localhost:8082/health
curl http://localhost:8083/health
```

Example response from the first service:

```json
{"status":"UP","service":"appointment-service"}
```

To inspect a startup failure or stop the stack while keeping the named volumes:

```sh
docker compose --profile apps logs --tail=100 appointment-service
docker compose --profile apps down
```

### Option 2 — Run infrastructure in Docker and applications in the IDE

Stop the full stack before launching local applications on the same ports. Install JDK 21 and set `JAVA_HOME` to the JDK directory. Maven Wrapper downloads Maven 3.9.16 on first use.

```sh
docker compose up -d
docker compose ps
```

Import the **root** `pom.xml` as a Maven project, select JDK 21 and run the following main classes. The current health endpoints can also run without infrastructure.

| Module | Main class | Local endpoint |
| --- | --- | --- |
| appointment-service | AppointmentApplication | [Health on 8081](http://localhost:8081/health) |
| history-service | HistoryApplication | [Health on 8082](http://localhost:8082/health) |
| notification-service | NotificationApplication | [Health on 8083](http://localhost:8083/health) |

### Build and test from the command line

On Windows PowerShell:

```powershell
.\mvnw.cmd test
.\mvnw.cmd clean verify
.\mvnw.cmd -pl history-service -am verify
```

On Linux or macOS, replace `.\mvnw.cmd` with `sh mvnw`. The last command builds History and its required reactor modules. The tests start each Spring web context and exercise the health endpoint through MockMvc.

After a successful full build, run each command in a separate terminal as an alternative to the IDE:

```sh
java -jar appointment-service/target/appointment-service.jar
java -jar history-service/target/history-service.jar
java -jar notification-service/target/notification-service.jar
```

## Architecture and technology choices

Java 21, Spring Boot 4.1.3 and Maven form the build foundation. The root POM aggregates three executable services and a shared `grpc-contracts` library. Each service has its own Dockerfile and packages for domain, application, adapters and infrastructure. The shared library is reserved for Protocol Buffers and generated gRPC types. Business rules stay in their owning service.

### Target architecture

The diagram shows the planned integration flows. Only the HTTP health routes are currently implemented.

```mermaid
flowchart TD
    Client -->|REST and JWT| A[Appointment]
    Client -->|GraphQL| H[History]
    A --> P[(PostgreSQL)]
    A -->|Events| K[Kafka]
    K -->|Clinical changes| H
    K -->|Schedule changes| N[Notification]
    H --> C[(Cassandra)]
    N --> M[(MongoDB)]
    H -.->|gRPC schedule and access checks| A
    N -.->|gRPC appointment check| A
    N --> L[Reminder log]
```

| Service | Planned responsibilities |
| --- | --- |
| Appointment | Authenticate seeded accounts with Spring Security and JWT. Manage schedule conflicts, clinical writes and Kafka publication. |
| History | Build a Cassandra read model from clinical events. Combine it with future appointments through GraphQL and gRPC. Enforce field-level access. |
| Notification | Persist reminders in MongoDB, handle repeated events, claim due work and validate the appointment before logging a reminder. |

Planned resilience exercises use Resilience4j for retries, circuit breaking, time limits, bulkheads and rate limits. The test plan combines JUnit, Mockito and Postman scenarios.

### Local infrastructure

| Component | Host address | Compose address |
| --- | --- | --- |
| PostgreSQL 17 | localhost:5432 | postgres:5432 |
| MongoDB 8.0 | localhost:27017 | mongo:27017 |
| Cassandra 5.0 | localhost:9042 | cassandra:9042 |
| Kafka 4.0.0 | localhost:9092 | kafka:29092 |

PostgreSQL uses database and user `hospital`. Set `POSTGRES_PASSWORD` before first startup to override the development default `hospital-local`. Compose binds published ports to loopback. MongoDB and Cassandra use local development defaults and Kafka uses plaintext. Keep this configuration on a trusted development machine.

## Known gaps and trade-offs

- **Current scope.** No login, seed accounts, scheduling API, GraphQL schema, gRPC methods, Kafka handlers, persistence adapters or Postman collection yet. The infrastructure containers do not establish application connections by themselves.
- **Event publication.** The planned PostgreSQL commit and Kafka publish are separate. Exhausted retries can leave the clinical view stale or reminders missing. A transactional outbox is deferred.
- **Authorization and availability.** If the appointment service cannot confirm a required clinical relationship, the planned behavior is to deny access. Independently authorized GraphQL fields may still return partial data.
- **Reminder delivery.** The exercise simulates delivery in logs. A crash after logging and before recording success can cause duplicates. Cancellation can still race with the final check.
- **Deployment.** Single-node infrastructure targets local evaluation. High availability, production credentials and real patient data are outside this milestone.

## Project documents

The supporting documents are in Portuguese.

- [Requirements and acceptance criteria](docs/SRS.md)
- [Architecture and service contracts](docs/architecture/architecture.md)
- [Design decisions and trade-offs](docs/architecture/decisions.md)
- [Mind map](docs/architecture/mind-map.md)
- [Implementation roadmap](docs/implementation/roadmap.md)
