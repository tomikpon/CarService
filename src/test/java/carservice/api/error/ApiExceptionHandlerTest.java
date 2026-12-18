package carservice.api.error;

import carservice.api.OrderController;
import carservice.api.mapper.OrderMapper;
import carservice.exception.EntityAlreadyExistsException;
import carservice.exception.EntityNotFoundException;
import carservice.exception.InvalidArgumentException;
import carservice.exception.InvalidStateTransitionException;
import carservice.exception.MechanicAlreadyAssignedException;
import carservice.exception.MechanicNotCompatibleException;
import carservice.exception.OrderModificationNotAllowedException;
import carservice.service.RepairOrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ApiExceptionHandlerTest {

    private static final String SQL = "insert into repair_orders";

    @Mock
    private RepairOrderService orderService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new OrderController(orderService, new OrderMapper()))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    static Stream<Arguments> domainErrors() {
        return Stream.of(
                Arguments.of(new InvalidArgumentException("Broken rule"), 400, "Invalid request"),
                Arguments.of(new EntityNotFoundException("Broken rule"), 404, "Resource not found"),
                Arguments.of(new EntityAlreadyExistsException("Broken rule"), 409, "Business rule violated"),
                Arguments.of(new InvalidStateTransitionException("Broken rule"), 409, "Business rule violated"),
                Arguments.of(new OrderModificationNotAllowedException("Broken rule"), 409, "Business rule violated"),
                Arguments.of(new MechanicNotCompatibleException("Broken rule"), 409, "Business rule violated"),
                Arguments.of(new MechanicAlreadyAssignedException("Broken rule"), 409, "Business rule violated"));
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("domainErrors")
    @DisplayName("Given a domain error When it leaves the service Then it becomes a ProblemDetail with its status, title and explanation")
    void domainErrorsAreMapped(RuntimeException error, int status, String title) throws Exception {
        when(orderService.approve("O-1")).thenThrow(error);

        mockMvc.perform(post("/api/orders/O-1/approve"))
                .andExpect(status().is(status))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.title").value(title))
                .andExpect(jsonPath("$.detail").value("Broken rule"))
                .andExpect(jsonPath("$.instance").value("/api/orders/O-1/approve"));
    }

    static Stream<Arguments> technicalErrors() {
        return Stream.of(
                Arguments.of(new DataIntegrityViolationException(SQL), 409),
                Arguments.of(new IllegalStateException(SQL), 500));
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("technicalErrors")
    @DisplayName("Given a technical error When it leaves the service Then the response hides SQL, class names and the stack trace")
    void technicalErrorsHideInternals(RuntimeException error, int status) throws Exception {
        when(orderService.approve("O-1")).thenThrow(error);

        String body = mockMvc.perform(post("/api/orders/O-1/approve"))
                .andExpect(status().is(status))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andReturn().getResponse().getContentAsString();

        assertFalse(body.contains(SQL));
        assertFalse(body.contains("Exception"));
        assertFalse(body.contains("carservice."));
    }

    @Test
    @DisplayName("Given an unknown enum value in the body When an order is created Then the response is 400 without parser details")
    void unreadableBodyIsBadRequest() throws Exception {
        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id": "O-1", "vin": "VIN-1", "priority": "LATER"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("The request body is missing, malformed or contains an unsupported value"));
    }
}
