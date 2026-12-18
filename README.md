# Car Service (Lab 3)

Spring Boot 4.1.2 console application for a car service: clients, cars, mechanics and repair orders,
stored in PostgreSQL through Spring Data JPA, with the schema managed by Flyway.

## Requirements

- JDK 27 (`C:\Users\vlad\.jdks\openjdk-27`); the code is compiled for Java 25 (`<java.version>25</java.version>`).
- Maven (IntelliJ bundled Maven works).
- Docker Desktop (PostgreSQL 18 for the app and Testcontainers for integration tests).

## Run

```sh
docker compose up -d
mvn spring-boot:run
```

Run `mvn spring-boot:run` three times:

1. Registers the demo data, creates order `O-1` with a batch of two tasks, moves it to `IN_PROGRESS`
   and asks to run again.
2. Loads `O-1` from the database, completes its tasks and completes the order in one transaction:
   final price `390.00`, status `COMPLETED`, completion time.
3. Loads the completed `O-1` and shows that it can no longer be modified.

Every run also prints the base price, the urgent price `418.00`, the corporate price `337.00` and the
negative scenarios (duplicate VIN, rolled-back invalid batch, invalid completion, missing order).
Each expected error is printed and the runner continues.

Start from an empty database: `docker compose down -v && docker compose up -d`.

## Tests

```sh
mvn clean test     # 232 unit tests, no Docker needed
mvn clean verify   # plus 15 integration tests on PostgreSQL via Testcontainers
```

- Domain and pricing tests from Lab 2 are kept.
- `RegistrationServiceTest`, `RepairOrderServiceTest`: Mockito mocks of the Spring Data repositories,
  fixed `Clock`.
- `RepairOrderIT`: Flyway versions, full persisted lifecycle, stored prices, batch rollback, failed
  completion rollback, duplicate VIN, queries usable outside a transaction.
- `OptimisticLockingIT`: stale update of one order by two transactions, retry after reload, two
  transactions assigning the same mechanic.

## Structure

```text
carservice/
  CarServiceApplication     @SpringBootApplication
  app/                      CarServiceDemoRunner (CommandLineRunner, profile !test)
  config/                   PricingConfiguration (@Bean Clock, @Bean PricingRuleEngine)
  domain/model/             JPA entities with business rules
  domain/pricing/           pricing rules and engine
  repository/               Spring Data JPA interfaces
  service/                  RegistrationService, RepairOrderService (@Transactional)
resources/db/migration/     V1 schema, V2 order version, V3 mechanic version
```

## Design decisions

- **Spring wiring.** Services, repositories and pricing components are Spring beans; every dependency
  comes through a constructor. The pricing rule order (urgent, corporate, minimum) is fixed in
  `PricingConfiguration`.
- **Mapping.** `Client`/`CorporateClient` use single-table inheritance with `client_type`.
  `Car.owner`, `RepairOrder.car` and `RepairOrder.mechanic` are lazy `@ManyToOne`. `RepairOrder.tasks`
  is a unidirectional `@OneToMany` with `@JoinColumn(order_id)` and `@OrderColumn(position)`.
  `OrderEvent` is an `@Embeddable` stored in `order_events` through `@ElementCollection`.
- **Keys and constraints.** Primary keys are the business ids (`VIN` for cars). Task ids are primary
  keys too, so they are unique across all orders (`O-1-T1`). Foreign keys, `NOT NULL`, enum `CHECK`s
  and non-negative cost checks are in `V1__init_schema.sql`.
- **Schema.** Flyway owns the schema; Hibernate only validates it (`ddl-auto: validate`).
- **No `final` on entity fields.** JPA requires non-final persistent fields, and names, phones or
  owners can change in real life. `final` stays only on constants and injected dependencies.
- **Lazy loading.** `open-in-view` is off, so repositories load what callers need with
  `@EntityGraph` and `join fetch` queries.
- **Transactions.** `completeOrder` loads the order, checks that it is in progress with all tasks done,
  calculates the commercial price and stores price, status and completion time in one transaction.
  `addTasks` adds the whole batch in one transaction and saves once; any runtime exception rolls back
  everything. The work is done inside the transactional method itself, because a call through `this`
  bypasses the Spring proxy.
- **Optimistic locking.** `RepairOrder.version` and `Mechanic.version` are `@Version` fields. A stale
  update affects no row (`WHERE id = ? AND version = ?`) and Spring throws
  `ObjectOptimisticLockingFailureException`. Pessimistic locking would lock the row up front and make
  other transactions wait.
- **Exceptions.** `DomainException` (unchecked) is the base class. Subclasses name the broken rule:
  `InvalidArgumentException`, `EntityNotFoundException`, `EntityAlreadyExistsException`,
  `InvalidStateTransitionException`, `OrderModificationNotAllowedException`,
  `MechanicNotCompatibleException`, `MechanicAlreadyAssignedException`. Callers can catch the base
  class or a specific case; every one of them rolls back the transaction.
- **No magic strings.** Exception texts live in `DomainMessages` and `ServiceMessages`; runner output
  formats, demo data and order event names are constants. Services reject blank identifiers before
  touching a repository. Code rules for the project are listed in `AGENTS.md`.
- **Stream API.** Every list, set and array is processed with streams; there are no loops over
  collections.
