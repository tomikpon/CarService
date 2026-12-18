package carservice.integration;

import carservice.domain.enumerate.OrderPriority;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OrderListApiIT extends IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        registerReferenceData();
        orderService.createOrder("O-1", VIN, OrderPriority.NORMAL);
        orderService.createOrder("O-2", VIN, OrderPriority.URGENT);
        orderService.cancel("O-2", "Client declined");
    }

    @Test
    @DisplayName("Given two orders When the list is requested without a filter Then both are returned")
    void listReturnsAllOrders() throws Exception {
        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").value(containsInAnyOrder("O-1", "O-2")));
    }

    @Test
    @DisplayName("Given orders in different statuses When the list is filtered Then only orders in that status are returned")
    void listIsFilteredByStatus() throws Exception {
        mockMvc.perform(get("/api/orders").param("status", "CANCELLED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("O-2"))
                .andExpect(jsonPath("$[0].vin").value(VIN));
    }

    @Test
    @DisplayName("Given an unknown status When the list is requested Then the response is 400")
    void unknownStatusIsRejected() throws Exception {
        mockMvc.perform(get("/api/orders").param("status", "UNKNOWN"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }
}
