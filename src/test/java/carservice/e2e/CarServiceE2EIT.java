package carservice.e2e;

import carservice.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(PostgresTestConfiguration.class)
class CarServiceE2EIT {

    @LocalServerPort
    private int port;

    private RestTestClient client;
    private String vin;
    private String mechanicId;
    private String firstOrder;
    private String secondOrder;

    @BeforeEach
    void setUp() {
        client = RestTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
        String unique = UUID.randomUUID().toString();
        String clientId = "C-" + unique;
        vin = "VIN-" + unique;
        mechanicId = "M-" + unique;
        firstOrder = "O1-" + unique;
        secondOrder = "O2-" + unique;
        create("/api/clients", Map.of("id", clientId, "fullName", "Anna Koval", "phone", "+380501112233"));
        create("/api/cars", Map.of("vin", vin, "brand", "Volkswagen", "model", "Golf", "year", 2018, "ownerId", clientId));
        create("/api/mechanics", Map.of("id", mechanicId, "fullName", "Ivan", "specialization", "GENERAL"));
    }

    private RestTestClient.ResponseSpec send(String path, Map<String, Object> body) {
        return client.post().uri(path).contentType(MediaType.APPLICATION_JSON).body(body).exchange();
    }

    private void create(String path, Map<String, Object> body) {
        send(path, body).expectStatus().isCreated();
    }

    private RestTestClient.BodyContentSpec act(String path) {
        return client.post().uri(path).exchange().expectStatus().isOk().expectBody();
    }

    private RestTestClient.BodyContentSpec read(String path) {
        return client.get().uri(path).exchange().expectStatus().isOk().expectBody();
    }

    private void createOrderWithTask(String orderId, String priority) {
        create("/api/orders", Map.of("id", orderId, "vin", vin, "priority", priority));
        create("/api/orders/" + orderId + "/tasks", task(orderId + "-T1", "Brake pads", 150.00, 40.00));
    }

    private static Map<String, Object> task(String id, String description, double partsCost, double laborCost) {
        return Map.of("id", id, "description", description, "partsCost", partsCost, "laborCost", laborCost,
                "requiredSpecialization", "GENERAL");
    }

    private void assignMechanic(String orderId) {
        send("/api/orders/" + orderId + "/assign-mechanic", Map.of("mechanicId", mechanicId)).expectStatus().isOk();
    }

    @Test
    @DisplayName("Given a registered client, car and mechanic When an urgent order goes through the whole lifecycle Then it is completed with the commercial price")
    void fullLifecycle() {
        String order = "/api/orders/" + firstOrder;
        createOrderWithTask(firstOrder, "URGENT");
        create(order + "/tasks/batch", Map.of("tasks", List.of(task(firstOrder + "-T2", "Oil change", 100.00, 100.00))));
        send(order + "/diagnose", Map.of("notes", "Worn brakes, oil due")).expectStatus().isOk();
        act(order + "/approve").jsonPath("$.status").isEqualTo("APPROVED");
        assignMechanic(firstOrder);
        act(order + "/start").jsonPath("$.status").isEqualTo("IN_PROGRESS");
        act(order + "/tasks/" + firstOrder + "-T1/complete").jsonPath("$.status").isEqualTo("COMPLETED");
        act(order + "/tasks/" + firstOrder + "-T2/complete").jsonPath("$.status").isEqualTo("COMPLETED");

        act(order + "/complete");

        read(order)
                .jsonPath("$.status").isEqualTo("COMPLETED")
                .jsonPath("$.finalPrice").isEqualTo(418.00)
                .jsonPath("$.completedAt").isNotEmpty()
                .jsonPath("$.tasks.length()").isEqualTo(2);
        read("/api/mechanics/" + mechanicId).jsonPath("$.busy").isEqualTo(false);
    }

    @Test
    @DisplayName("Given a mechanic busy with an active order When the mechanic is assigned to another order Then 409 is returned and both orders stay unchanged")
    void busyMechanicIsRejected() {
        createOrderWithTask(firstOrder, "NORMAL");
        createOrderWithTask(secondOrder, "NORMAL");
        assignMechanic(firstOrder);

        send("/api/orders/" + secondOrder + "/assign-mechanic", Map.of("mechanicId", mechanicId))
                .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.status").isEqualTo(409)
                .jsonPath("$.title").isEqualTo("Business rule violated")
                .jsonPath("$.detail").isEqualTo("The mechanic is already assigned to an order.");

        read("/api/orders/" + firstOrder)
                .jsonPath("$.status").isEqualTo("CREATED")
                .jsonPath("$.mechanicId").isEqualTo(mechanicId);
        read("/api/orders/" + secondOrder)
                .jsonPath("$.status").isEqualTo("CREATED")
                .jsonPath("$.mechanicId").isEmpty();
    }

    @Test
    @DisplayName("Given a cancelled order When it is changed Then 409 is returned and the order stays cancelled")
    void closedOrderIsNotModified() {
        createOrderWithTask(firstOrder, "NORMAL");
        send("/api/orders/" + firstOrder + "/cancel", Map.of("reason", "Client declined")).expectStatus().isOk();

        send("/api/orders/" + firstOrder + "/tasks", task(firstOrder + "-T2", "Oil change", 100.00, 100.00))
                .expectStatus().isEqualTo(HttpStatus.CONFLICT);

        read("/api/orders/" + firstOrder)
                .jsonPath("$.status").isEqualTo("CANCELLED")
                .jsonPath("$.tasks.length()").isEqualTo(1);
    }

    @Test
    @DisplayName("Given an invalid body When a task is added Then 400 lists the invalid fields and the order stays empty")
    void validationErrorsAreListed() {
        create("/api/orders", Map.of("id", firstOrder, "vin", vin, "priority", "NORMAL"));

        send("/api/orders/" + firstOrder + "/tasks", task("", "Brake pads", -1.00, 40.00))
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errors[0].field").isEqualTo("id")
                .jsonPath("$.errors[1].field").isEqualTo("partsCost");

        read("/api/orders/" + firstOrder).jsonPath("$.tasks.length()").isEqualTo(0);
    }
}
