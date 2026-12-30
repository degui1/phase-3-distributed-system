# Hospital scheduling and clinical history

FIAP Postgraduate Java Architecture and Development · Phase 3 Tech Challenge

The goal is to let doctors and nurses manage appointments, give patients access to their own records, and send reminders when appointments change. This single-hospital exercise focuses on distributed systems, authorization and failure recovery. Use fictional data only.

**Current milestone — appointment foundation.** Appointment exposes scheduling and clinical write routes backed by Spring Data JPA. Bearer authentication is configured. The login endpoint is still pending. History and Notification currently expose health routes only. A health response confirms application liveness.

## Run locally

Run commands from the repository root. Use Docker Desktop with Linux containers or Docker Engine with Compose v2 and BuildKit. The first build needs access to the image registry and Maven Central. The full stack includes Cassandra and Kafka, so allow additional time for the first startup.

### Appointment runtime settings

Set `SECURITY_JWT_SECRET` (Base64 encoding of at least 32 random bytes) and `SECURITY_JWT_ISSUER` in your IDE run configuration or shell before starting Appointment. For Compose, supply them through the shell or a local, untracked `.env` file. Tests use separate fixture values. Keep runtime secrets out of version control.

### Option 1 — Run everything in Docker

```sh
docker compose --profile apps up -d --build
docker compose --profile apps ps
```

Wait for the databases and broker to become healthy. The three health routes are public. Check the applications using the links below or run:

```sh
curl http://localhost:8081/health
curl http://localhost:8082/health
curl http://localhost:8083/health
```

Example response from the history service:

```json
{"status":"UP","service":"history-service"}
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

Import the **root** `pom.xml` as a Maven project, select JDK 21 and run the following main classes. Start PostgreSQL before Appointment or choose the embedded profiles below.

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

### Appointment foundation and security exercise

PostgreSQL is the default. For a disposable IDE session without Docker, enable the **embedded Maven profile**, reload the project and run `AppointmentApplication` with the **embedded Spring profile** (`--spring.profiles.active=embedded`). This uses H2 in PostgreSQL compatibility mode and loses its data on shutdown. Run the same test suite without a PostgreSQL driver using:

```powershell
.\mvnw.cmd -Pembedded -pl appointment-service -am test
```

The schema and demo accounts are initialized on startup. These accounts share the classroom password `HospitalDemo21!` stored as a BCrypt hash. Use an isolated local database only.

| ID | Email | Roles |
| --- | --- | --- |
| 1 | doctor@example.test | DOCTOR |
| 2 | nurse@example.test | NURSE |
| 3 | patient@example.test | PATIENT |
| 4 | dual@example.test | DOCTOR, PATIENT |
| 5 | patient2@example.test | PATIENT |

**Follow a request.** The package structure follows the Phase 2 project. Start with the HTTP route and follow these classes in order.

1. [AppointmentController](appointment-service/src/main/java/br/com/fiap/hospital/appointment/infra/http/controllers/AppointmentController.java) reads the numeric ID from the authenticated principal and receives the request DTO.
2. [AppointmentUseCase](appointment-service/src/main/java/br/com/fiap/hospital/appointment/application/usecase/AppointmentUseCase.java) defines the operations exposed to the controller.
3. [AppointmentService](appointment-service/src/main/java/br/com/fiap/hospital/appointment/domain/services/AppointmentService.java) implements that contract. It loads the actor through [UserRepository](appointment-service/src/main/java/br/com/fiap/hospital/appointment/application/repository/UserRepository.java) and checks permissions.
4. [AppointmentPersistenceAdapter](appointment-service/src/main/java/br/com/fiap/hospital/appointment/infra/database/adapters/AppointmentPersistenceAdapter.java) implements the application repository through [AppointmentJpaRepository](appointment-service/src/main/java/br/com/fiap/hospital/appointment/infra/database/repository/AppointmentJpaRepository.java). Mappers translate between Java domain records and JPA entity classes.
5. [AppointmentResponseMapper](appointment-service/src/main/java/br/com/fiap/hospital/appointment/infra/http/mapper/AppointmentResponseMapper.java) builds the JSON response DTO.

The bearer subject must be the numeric account ID. Login by email still belongs in the authentication flow. The appointment tests exercise the security filters with test principals. They do not issue tokens.

The next exercise is to implement login for the seeded accounts and verify the difference between an unauthenticated call and a forbidden operation. Check that a patient cannot see another patient's schedule. Keep signing keys and passwords out of responses and logs.

| Method and path | Input | Result |
| --- | --- | --- |
| GET /appointments | Optional patientId query parameter | Schedule visible to the caller |
| POST /appointments | doctorId, patientId, optional nurseId, startsAt | New appointment |
| POST /appointments/{id}/reschedule | startsAt, optional doctorId | New appointment with previousId, same patient and nurse |
| POST /appointments/{id}/cancel | No body | Cancelled appointment |
| POST /appointments/{id}/no-show | No body | Absence recorded strictly after the scheduled end |
| POST /appointments/{id}/complete | diagnosis, optional prescriptions and internalNotes | Completed appointment and clinical record |
| PUT /appointments/{id}/clinical-record | Same clinical fields | Updated record, HTTP 204 |

Use ISO 8601 instants such as `2099-01-01T15:00:00Z`. A slot starts on a whole UTC hour and lasts one hour. Hibernate validates the tables defined in `schema.sql` at startup. The database enforces separate doctor and patient reservations. A conditional JPQL update allows only one transition out of SCHEDULED. A failed replacement rolls back both changes. Clinical records stay out of the schedule responses.

## Architecture and technology choices

Java 21, Spring Boot 4.1.3 and Maven form the build foundation. The root POM aggregates three executable services and a shared `grpc-contracts` library. Each service has its own Dockerfile and packages for domain, application and infrastructure (infra). The shared library is reserved for Protocol Buffers and generated gRPC types. Business rules stay in their owning service.

### Target architecture

The diagram shows the planned integration flows. Only Appointment currently uses a database. Cross-service flows are pending.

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

- **Current scope.** Login, GraphQL, gRPC, messaging, MongoDB and Cassandra adapters, reminder processing and the Postman collection are pending. H2 tests do not verify PostgreSQL concurrency behavior.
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
