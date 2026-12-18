package carservice.integration;

import carservice.domain.RepairOrder;
import carservice.domain.ServiceTask;
import carservice.domain.enumerate.OrderPriority;
import carservice.domain.enumerate.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OrderApiIT extends IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        registerReferenceData();
    }

    private ResultActions send(String path, String body) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String taskJson(String id) {
        return """
                {"id": "%s", "description": "Brake pads", "partsCost": 150.00, "laborCost": 40.00,
                 "requiredSpecialization": "GENERAL"}
                """.formatted(id);
    }

    private static String batchJson(String firstId, String secondId) {
        return """
                {"tasks": [%s, %s]}
                """.formatted(taskJson(firstId), taskJson(secondId));
    }

    @Test
    @DisplayName("Given a registered car When an order is created Then 201 points to it and the order is stored as CREATED")
    void orderIsCreated() throws Exception {
        send("/api/orders", """
                {"id": "O-1", "vin": "IT-VIN-001", "priority": "URGENT"}
                """)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/orders/O-1"))
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.vin").value(VIN));

        assertEquals(OrderPriority.URGENT, orderService.getOrder("O-1").getPriority());
    }

    @Test
    @DisplayName("Given a CREATED order When one task is added Then 201 points to the task and GET returns it")
    void taskIsAdded() throws Exception {
        orderService.createOrder("O-1", VIN, OrderPriority.NORMAL);

        send("/api/orders/O-1/tasks", taskJson("T-1"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/orders/O-1/tasks/T-1"))
                .andExpect(jsonPath("$.status").value("PENDING"));

        mockMvc.perform(get("/api/orders/O-1/tasks/T-1"))
                .andExpect(status().isOk())
                .andExpect(content().json(taskJson("T-1")));
    }

    @Test
    @DisplayName("Given a valid batch When it is added Then 201 returns the order and all tasks are stored in order")
    void batchIsAdded() throws Exception {
        orderService.createOrder("O-1", VIN, OrderPriority.NORMAL);

        send("/api/orders/O-1/tasks/batch", batchJson("T-1", "T-2"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tasks.length()").value(2));

        assertEquals(List.of("T-1", "T-2"), orderService.getOrder("O-1").getTasks().stream().map(ServiceTask::getId).toList());
    }

    @Test
    @DisplayName("Given a batch with a repeated task id When it is added Then 409 is returned and no task is stored")
    void invalidBatchStoresNothing() throws Exception {
        orderService.createOrder("O-1", VIN, OrderPriority.NORMAL);

        send("/api/orders/O-1/tasks/batch", batchJson("T-1", "T-1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Task T-1 is already in order O-1"));

        assertTrue(orderService.getOrder("O-1").getTasks().isEmpty());
    }

    @Test
    @DisplayName("Given a task of another order When the same task id is added Then 409 is returned and the task stays where it was")
    void taskOfAnotherOrderIsNotTaken() throws Exception {
        createApprovedOrder("O-1", VIN, OrderPriority.NORMAL);
        orderService.createOrder("O-2", VIN, OrderPriority.NORMAL);

        send("/api/orders/O-2/tasks", taskJson("O-1-T2"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Task O-1-T2 already belongs to another order"));

        assertEquals("Oil change", orderService.getOrder("O-1").getTask("O-1-T2").getDescription());
        assertTrue(orderService.getOrder("O-2").getTasks().isEmpty());
    }

    @Test
    @DisplayName("Given an in-progress order with finished tasks When it is completed Then the response and the database have status, time and price")
    void orderIsCompleted() throws Exception {
        createInProgressOrder("O-1", VIN, OrderPriority.URGENT);
        mockMvc.perform(post("/api/orders/O-1/tasks/O-1-T1/complete")).andExpect(status().isOk());
        mockMvc.perform(post("/api/orders/O-1/tasks/O-1-T2/complete"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(post("/api/orders/O-1/complete"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.finalPrice").value(418.00))
                .andExpect(jsonPath("$.completedAt").value("2026-12-02T12:00:00Z"));

        RepairOrder stored = orderService.getOrder("O-1");
        assertEquals(OrderStatus.COMPLETED, stored.getStatus());
        assertEquals(new BigDecimal("418.00"), stored.getFinalPrice());
        assertEquals(IntegrationTestConfiguration.FIXED_NOW, stored.getCompletedAt());
        assertFalse(registrationService.getMechanic("M-1").isBusy());
    }

    @Test
    @DisplayName("Given an order with a pending task When it is completed Then 409 is returned and nothing changes in the database")
    void completionWithPendingTaskChangesNothing() throws Exception {
        createInProgressOrder("O-1", VIN, OrderPriority.NORMAL);

        mockMvc.perform(post("/api/orders/O-1/complete"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Cannot complete order O-1: some tasks are not completed"));

        RepairOrder stored = orderService.getOrder("O-1");
        assertEquals(OrderStatus.IN_PROGRESS, stored.getStatus());
        assertNull(stored.getFinalPrice());
        assertTrue(registrationService.getMechanic("M-1").isBusy());
    }

    @Test
    @DisplayName("Given a task id that is not in the order When it is completed Then the response is 404")
    void unknownTaskIsNotFound() throws Exception {
        createInProgressOrder("O-1", VIN, OrderPriority.NORMAL);

        mockMvc.perform(post("/api/orders/O-1/tasks/T-404/complete"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Task T-404 does not belong to order O-1"));
    }

    @ParameterizedTest(name = "POST /{0}")
    @ValueSource(strings = {"approve", "start", "complete"})
    @DisplayName("Given an APPROVED order without a mechanic When a forbidden action is called Then 409 is returned and the order does not change")
    void forbiddenTransitionChangesNothing(String action) throws Exception {
        createApprovedOrder("O-1", VIN, OrderPriority.NORMAL);
        RepairOrder before = orderService.getOrder("O-1");

        mockMvc.perform(post("/api/orders/O-1/" + action))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Business rule violated"));

        RepairOrder after = orderService.getOrder("O-1");
        assertEquals(OrderStatus.APPROVED, after.getStatus());
        assertEquals(before.getHistory().size(), after.getHistory().size());
    }

    @ParameterizedTest
    @ValueSource(strings = {"PUT", "PATCH"})
    @DisplayName("Given an order When its status is sent through PUT or PATCH Then the method is not allowed and the status does not change")
    void statusCannotBeSetDirectly(String method) throws Exception {
        orderService.createOrder("O-1", VIN, OrderPriority.NORMAL);

        mockMvc.perform(request(HttpMethod.valueOf(method), "/api/orders/O-1").contentType(MediaType.APPLICATION_JSON).content("""
                        {"status": "COMPLETED"}
                        """))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

        assertEquals(OrderStatus.CREATED, orderService.getOrder("O-1").getStatus());
    }
}
