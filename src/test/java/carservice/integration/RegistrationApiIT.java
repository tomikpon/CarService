package carservice.integration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RegistrationApiIT extends IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        registerReferenceData();
    }

    private int count(String table) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }

    static Stream<Arguments> newResources() {
        return Stream.of(
                Arguments.of("/api/clients", "/api/clients/C-9", "clients", """
                        {"id": "C-9", "fullName": "Iryna Melnyk", "phone": "+380503334455"}
                        """),
                Arguments.of("/api/clients/corporate", "/api/clients/C-9", "clients", """
                        {"id": "C-9", "fullName": "Iryna Melnyk", "phone": "+380503334455", "companyName": "TaxiCo",
                         "laborDiscountPercent": 15.00, "partsDiscountPercent": 5.00}
                        """),
                Arguments.of("/api/cars", "/api/cars/VIN-9", "cars", """
                        {"vin": "VIN-9", "brand": "Skoda", "model": "Octavia", "year": 2020, "ownerId": "C-1"}
                        """),
                Arguments.of("/api/mechanics", "/api/mechanics/M-9", "mechanics", """
                        {"id": "M-9", "fullName": "Petro", "specialization": "BRAKES"}
                        """));
    }

    @ParameterizedTest(name = "POST {0}")
    @MethodSource("newResources")
    @DisplayName("Given a valid body When a resource is created Then 201 points to it, it is stored and GET returns the same data")
    void resourceIsCreatedAndReturned(String collection, String location, String table, String body) throws Exception {
        int before = count(table);

        mockMvc.perform(post(collection).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", location))
                .andExpect(content().json(body));

        assertEquals(before + 1, count(table));
        mockMvc.perform(get(location)).andExpect(status().isOk()).andExpect(content().json(body));
    }

    @Test
    @DisplayName("Given a registered VIN When it is registered again Then the response is 409 and the stored car does not change")
    void duplicateVinIsConflict() throws Exception {
        mockMvc.perform(post("/api/cars").contentType(MediaType.APPLICATION_JSON).content("""
                        {"vin": "IT-VIN-001", "brand": "Skoda", "model": "Octavia", "year": 2020, "ownerId": "C-1"}
                        """))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("A car with VIN 'IT-VIN-001' is already registered."));

        assertEquals("Volkswagen", registrationService.getCar(VIN).getBrand());
        assertEquals(2, count("cars"));
    }

    @ParameterizedTest(name = "GET {0}")
    @ValueSource(strings = {"/api/clients/X-404", "/api/cars/X-404", "/api/mechanics/X-404", "/api/orders/X-404", "/api/unknown"})
    @DisplayName("Given a missing resource or route When it is requested Then the response is a 404 ProblemDetail")
    void missingResourceIsNotFound(String path) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("Given several invalid fields When a client is created Then 400 lists every field and nothing is stored")
    void invalidFieldsAreListed() throws Exception {
        mockMvc.perform(post("/api/clients").contentType(MediaType.APPLICATION_JSON).content("""
                        {"id": "C-9", "fullName": " "}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(2))
                .andExpect(jsonPath("$.errors[0].field").value("fullName"))
                .andExpect(jsonPath("$.errors[0].message").value("must not be blank"))
                .andExpect(jsonPath("$.errors[1].field").value("phone"));

        assertEquals(2, count("clients"));
    }

    @Test
    @DisplayName("Given a body that passes Bean Validation but breaks a domain invariant When a car is created Then the domain answers with 400")
    void domainInvariantStillWorks() throws Exception {
        mockMvc.perform(post("/api/cars").contentType(MediaType.APPLICATION_JSON).content("""
                        {"vin": "VIN-9", "brand": "Skoda", "model": "Octavia", "year": 1800, "ownerId": "C-1"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Car year must be between 1886 and the current year"));

        assertEquals(2, count("cars"));
    }
}
