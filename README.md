# Car Service

Console application for a car repair shop: clients, cars, mechanics and repair orders with a priced lifecycle. It started as the Lab 1 domain and was restructured in Lab 2 into layers with a repository, pricing rules and JUnit 5 + Mockito tests.

## Requirements

- JDK 27. `maven.compiler.release` in `pom.xml` is 27, so an older JDK cannot compile the project.
- Maven 3.9 or newer. IntelliJ's bundled Maven works: `<IntelliJ>/plugins/maven-plugin/lib/maven3/bin/mvn`.

If `java -version` on your PATH shows an older version, point `JAVA_HOME` at the JDK 27 directory before running Maven:

```
set JAVA_HOME=C:\Users\<you>\.jdks\openjdk-27          (Windows cmd)
$env:JAVA_HOME = "C:\Users\<you>\.jdks\openjdk-27"     (PowerShell)
export JAVA_HOME=/path/to/jdk-27                       (bash)
```

## Build and test

```
mvn clean verify
```

This compiles to `target/` and runs all tests.

## Run the demo

No extra Maven plugin is needed:

```
mvn compile
java -cp target/classes carservice.CarServiceDemo
```

Use the JDK 27 `java` (for example `%JAVA_HOME%\bin\java`) if the one on your PATH is older. You can also run `CarServiceDemo.main` from IntelliJ.

The demo prints the positive flow, the base and commercial prices (390.00 normal, 418.00 urgent, 337.00 corporate), and one `<label>: expected error - <message>` line per negative scenario. A `[FAIL]` line means a rule stopped working.

## IntelliJ

Open `pom.xml` as a project (File > Open, select `pom.xml`, choose "Open as Project"). If the project is already open, use the Maven tool window's "Reload project" action. IntelliJ then takes the source folders, dependencies and JDK level from `pom.xml`.

## Structure

| Package | Contents |
|---|---|
| `carservice.domain.model` | `RepairOrder`, `ServiceTask`, `Car`, `Client`, `CorporateClient`, `Mechanic`, `OrderEvent`. Each object enforces its own invariants. |
| `carservice.domain.pricing` | `PricingRule`, `PricingRuleEngine`, `PriceBreakdown`, `PriceResult` and the three product rules. |
| `carservice.repository` | `RepairOrderRepository` and `InMemoryRepairOrderRepository`. |
| `carservice.service` | `CarService`: the directory of clients, cars and mechanics, plus all order operations. |
| `carservice` | `CarServiceDemo`: the only place where the repository, rules, engine and service are wired together. |

## Design decisions

### Mechanic reservation

- A mechanic is reserved (busy) when it is assigned to an order, not when work starts.
- It is released when the order is completed or cancelled.
- Reassigning an order to another mechanic releases the previous one only after every check on the new mechanic passes (status, compatibility, availability). A failed reassignment keeps the previous mechanic assigned and reserved.
- Assigning the same mechanic to the same order again is rejected: the mechanic is already busy.
- `Mechanic.assignToOrder()` and `Mechanic.release()` are package-private in `carservice.domain.model`. Only `RepairOrder` calls them, from `assignMechanic`, `completeOrder` and `cancel`.
- Specialization compatibility is checked in both `addTask` and `assignMechanic`.

### Searching by mechanic

`findByMechanicId` (and `CarService.findOrdersByMechanicId`) returns only active orders: orders with that mechanic assigned whose status is neither `COMPLETED` nor `CANCELLED`. A closed order keeps its mechanic reference, so `getMechanic()` still shows who did the work.

### Repository copies

`InMemoryRepairOrderRepository` stores a copy of every saved order, and `findById`, `findAll` and every `find*` method return fresh copies (`RepairOrder.copy()`). Changing a returned order has no effect until it is saved. `CarService.createOrder` also returns a copy.

Every `CarService` operation that changes an existing order (`addTask`, `diagnose`, `approve`, `assignMechanic`, `startProgress`, `completeTask`, `completeOrder`, `cancel`) writes the same way: load a copy with `getOrder`, run one domain call, save it. A copy has its own task list (each task keeps its status) and its own history list. It shares the `Car` and the `Mechanic`, which are registry entities.

### Pricing order

`RepairOrder.getBaseParts()` and `getBaseLabor()` are plain sums over the tasks. `CarService.calculatePrice(orderId)` passes them through the rules in this order:

1. `UrgentSurchargeRule`: labor x 1.20 for `URGENT` orders. Parts are untouched.
2. `CorporateDiscountRule`: parts x (1 - parts discount %) and labor x (1 - labor discount %), taken from the car owner. A plain `Client` has zero discounts.
3. `MinimumPriceRule`: if parts + labor is below the minimum, the shortfall is added to labor. The minimum is 100.00, defined once in `MinimumPriceRule.DEFAULT_MINIMUM`.

Why the order matters:

- The surcharge and the discount only multiply, and multiplication commutes. Swapping them gives the same price.
- The minimum adds a fixed top-up, which does not commute with a multiplication. If the minimum ran before the discount, the discount would push the total back below the minimum. Example: a corporate client with 20% off labor and 10% off parts orders 30.00 parts and 50.00 labor. With the minimum last the price is 100.00. With the minimum before the discount it is 83.00, below the minimum. That is why the minimum runs last.
- The shortfall is booked as labor, so parts always show the real parts cost.

Rounding: all rules work at full precision. The engine rounds parts and labor once at the end, `HALF_UP` to 2 decimals. The total is the sum of the rounded parts and labor.

`PricingRuleEngine` copies its rule list, applies the rules in list order, and knows no concrete rule classes. It never changes the order. To add a rule, implement `PricingRule` and put it in the list in `CarServiceDemo.main`. `src/test/java/carservice/domain/pricing/FlatFeeRule.java` shows this: a rule plugged in by tests only.

## Tests

`mvn clean verify` runs **246 tests** (0 failures, 0 errors). Maven prints the total in its last `Tests run:` line.

Per-class results are in `target/surefire-reports/`:

- `carservice.<package>.<Class>.txt` contains a line such as `Tests run: 29, Failures: 0, Errors: 0, Skipped: 0`.
- `TEST-carservice.<package>.<Class>.xml` holds the same counts in the `tests`, `failures` and `errors` attributes of `<testsuite>`.

To list the per-class counts from the report files:

```
grep -h "Tests run" target/surefire-reports/*.txt
```

| Class | Tests |
|---|---|
| `RepairOrderLifecycleTest` (47 of the 48 status x action pairs; completing an in-progress order is in `RepairOrderRulesTest`) | 47 |
| `DomainValidationTest` | 35 |
| `InMemoryRepairOrderRepositoryTest` | 29 |
| `CarServiceTest` (Mockito mock of `RepairOrderRepository`) | 29 |
| `RepairOrderRulesTest` | 21 |
| `SpecializationCompatibilityTest` | 18 |
| `PricingRulesTest` | 18 |
| `PricingRuleEngineTest` | 14 |
| `MechanicReservationTest` | 13 |
| `PricingCombinationTest` | 9 |
| `RepairOrderBaseSumsTest` | 8 |
| `RepairOrderCopyTest` | 5 |

Mockito attaches its inline mock maker at runtime, so the JDK prints warnings about a dynamically loaded agent during the test run. They do not affect the results.
