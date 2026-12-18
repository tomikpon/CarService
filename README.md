# Car Service (Lab 4)

Spring Boot 4.1.2 REST application for a car service: clients, cars, mechanics, repair orders and their
tasks, stored in PostgreSQL 18 through Spring Data JPA, with the schema managed by Flyway.

## Requirements

- JDK 25 or newer; the code is compiled for Java 25 (`<java.version>25</java.version>`).
- Maven (IntelliJ bundled Maven works).
- Docker Desktop (PostgreSQL for the app, Testcontainers for integration and E2E tests).

## Run

Start PostgreSQL 18 on `localhost:5432`:

```sh
docker compose up -d
```

Start the API on `http://localhost:8080`:

```sh
mvn spring-boot:run
```

`DB_URL` and `DB_USERNAME` override the database URL and user. Stop the database with
`docker compose down`; `docker compose down -v` also deletes its data.

The migrations got `IF NOT EXISTS` in Lab 4, so their checksums changed. A database created by Lab 3 has to be
recreated with `docker compose down -v` or aligned with `flyway repair`.

## HTTP collection

Open a file from `http/` in IntelliJ IDEA and press "Run all requests". Every request checks its response,
and ids are unique per run, so the files can be run repeatedly.

- `01-lifecycle.http`: registration, full order lifecycle (`390.00`), urgent price (`418.00`), corporate
  price (`337.00`), list with a status filter.
- `02-negative.http`: duplicate VIN, invalid data, missing order, empty order, start without a mechanic,
  busy mechanic, rejected batch, completed order, forbidden transitions, invalid filter.

## Tests

| Level | Package | Command | Count |
|---|---|---|---|
| Unit | `domain`, `pricing`, `service`, `api` | `mvn test` | 281 |
| Integration | `integration` (`*IT`) | `mvn verify -Pintegration` | 40 |
| E2E | `e2e` (`*E2EIT`) | `mvn verify -Pe2e` | 4 |
| All | | `mvn clean verify` | 325 |

Unit tests need no Docker.

- **Unit:** domain and pricing rules, services with Mockito repositories, Bean Validation of request DTOs,
  mappers, error mapping. Invalid data is checked with parameterized tests.
- **Integration:** `@SpringBootTest` with PostgreSQL in Testcontainers and the same Flyway migrations as the
  app. MockMvc sends the request; the test checks both the response and the database state.
- **E2E:** the application runs on a random port and the test talks to it only through HTTP
  (`RestTestClient`). No application beans or repositories are injected.

### Data isolation

- Integration tests run `sql/cleanup.sql` before each test and use a fixed `Clock`.
- E2E tests have no access to the database, so every test registers its own client, car, mechanic and orders
  with UUID-based ids and never checks global totals.
- `@Transactional` on an E2E test would not roll back the server's changes. The test transaction belongs to
  the test thread and its connection. The server handles the HTTP request on another thread, with another
  connection, and commits its own transaction before it sends the response.

## REST API

| Method | Path | Success |
|---|---|---|
| POST | `/api/clients`, `/api/clients/corporate` | 201 + `Location` |
| GET | `/api/clients/{id}` | 200 |
| POST | `/api/cars` | 201 + `Location` |
| GET | `/api/cars/{vin}` | 200 |
| POST | `/api/mechanics` | 201 + `Location` |
| GET | `/api/mechanics/{id}` | 200 |
| POST | `/api/orders` | 201 + `Location` |
| GET | `/api/orders/{id}` | 200 |
| GET | `/api/orders?status=` | 200 |
| GET | `/api/orders/{id}/price` | 200 |
| POST | `/api/orders/{id}/tasks` | 201 + `Location` |
| POST | `/api/orders/{id}/tasks/batch` | 201 |
| GET | `/api/orders/{id}/tasks/{taskId}` | 200 |
| POST | `/api/orders/{id}/tasks/{taskId}/complete` | 200 |
| POST | `/api/orders/{id}/diagnose`, `/approve`, `/assign-mechanic`, `/start`, `/complete`, `/cancel` | 200 |

Status transitions are separate actions. `PUT` and `PATCH` on an order return 405, because setting a status
directly would bypass the domain rules, like `setStatus` in Lab 1. Every successful response has a body, so
204 is not used.

### Errors

Every error is an RFC 9457 `application/problem+json` document with `status`, `title`, `detail` and
`instance`. Validation errors also have `errors`: a list of `{field, message}`.

| Error | Status |
|---|---|
| Bean Validation, unreadable JSON, unknown enum value, `InvalidArgumentException` | 400 |
| `EntityNotFoundException`, unknown route | 404 |
| Business rule, forbidden transition, duplicate id or VIN | 409 |
| Unexpected error | 500 |

A broken business rule is 409, not 422. The request itself is valid; it conflicts with the current state of
the resource, and the same request can succeed later, for example when the mechanic is free again. 422 would
mean that the content of the request can never be processed.

SQL, class names and stack traces are written only to the log.

## Structure

```text
carservice/
  api/                REST controllers
  api/dto/            request and response records, length limits
  api/mapper/         entity <-> DTO mapping
  api/error/          @RestControllerAdvice
  config/             @Bean Clock, @Bean PricingRuleEngine
  domain/             JPA entities with business rules
  domain/enumerate/   statuses, priorities, specializations
  exception/          domain exceptions and message constants
  pricing/            PricingRuleEngine
  pricing/rule/       urgent, corporate and minimum price rules
  repository/         Spring Data JPA interfaces
  service/            RegistrationService, RepairOrderService (@Transactional)
resources/db/migration/   V1 schema, V2 and V3 version columns, V4 drops them
http/                 HTTP collection
```

## Design decisions

- **Layers.** Controller -> service -> domain and repository. A controller only maps the request, calls one
  service method and builds the response.
- **Dependency injection.** Dependencies are `private final` fields and Lombok `@RequiredArgsConstructor`
  generates the constructor that Spring uses to pass the beans.
- **Lombok.** `@Getter` and a protected `@NoArgsConstructor` on entities, `@RequiredArgsConstructor` on
  components, `@UtilityClass` on constants, `@Slf4j` in the exception handler. There is no `@Data` or
  `@Setter` on entities: setters would bypass the rules, and generated `equals`/`hashCode` would touch lazy
  relations.
- **Two levels of validation.** Bean Validation rejects a malformed request and reports all fields at once.
  Domain constructors and methods keep the invariants for every caller; for example, the year range of a car
  is checked only by the domain.
- **Lazy loading.** `open-in-view` is off and repositories load what the mappers need with `@EntityGraph`.
- **Transactions.** Every service method is one transaction. `completeOrder` stores status, price and
  completion time together; a failed batch stores no task.
- **Task ids are unique across orders.** A task id that belongs to another order is rejected with 409.
  Without this check `save` would merge the new task into the existing row and move it to the new order.
