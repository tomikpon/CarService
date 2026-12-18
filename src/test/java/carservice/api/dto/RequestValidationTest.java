package carservice.api.dto;

import carservice.domain.enumerate.OrderPriority;
import carservice.domain.enumerate.Specialization;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RequestValidationTest {

    private static final BigDecimal TEN = BigDecimal.TEN;

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void openFactory() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeFactory() {
        factory.close();
    }

    private static List<String> violationsOf(Object request) {
        return validator.validate(request).stream()
                .map(violation -> violation.getPropertyPath() + " " + violation.getMessage())
                .toList();
    }

    private static AddTaskRequestDto task(String id, String description, BigDecimal partsCost, BigDecimal laborCost) {
        return new AddTaskRequestDto(id, description, partsCost, laborCost, Specialization.GENERAL);
    }

    private static CreateCorporateClientRequestDto corporate(String companyName, BigDecimal labor, BigDecimal parts) {
        return new CreateCorporateClientRequestDto("C-2", "Oleh Bondar", "+380502223344", companyName, labor, parts);
    }

    static Stream<Arguments> invalidRequests() {
        return Stream.of(
                Arguments.of(new CreateClientRequestDto(null, "Anna Koval", "+380501112233"), "id must not be blank"),
                Arguments.of(new CreateClientRequestDto("C".repeat(65), "Anna Koval", "+380501112233"), "id must be at most 64 characters long"),
                Arguments.of(new CreateClientRequestDto("C-1", " ", "+380501112233"), "fullName must not be blank"),
                Arguments.of(new CreateClientRequestDto("C-1", "Anna Koval", "1".repeat(33)), "phone must be at most 32 characters long"),
                Arguments.of(corporate("", TEN, TEN), "companyName must not be blank"),
                Arguments.of(corporate("FleetCo", new BigDecimal("-0.01"), TEN), "laborDiscountPercent must be between 0 and 100"),
                Arguments.of(corporate("FleetCo", TEN, new BigDecimal("100.01")), "partsDiscountPercent must be between 0 and 100"),
                Arguments.of(new CreateCarRequestDto("", "Skoda", "Octavia", 2020, "C-1"), "vin must not be blank"),
                Arguments.of(new CreateCarRequestDto("VIN-1", " ", "Octavia", 2020, "C-1"), "brand must not be blank"),
                Arguments.of(new CreateCarRequestDto("VIN-1", "Skoda", null, 2020, "C-1"), "model must not be blank"),
                Arguments.of(new CreateCarRequestDto("VIN-1", "Skoda", "Octavia", null, "C-1"), "year is required"),
                Arguments.of(new CreateCarRequestDto("VIN-1", "Skoda", "Octavia", 2020, " "), "ownerId must not be blank"),
                Arguments.of(new CreateMechanicRequestDto("M-1", "Ivan", null), "specialization is required"),
                Arguments.of(new CreateOrderRequestDto("O-1", "VIN-1", null), "priority is required"),
                Arguments.of(task("T-1", "", TEN, TEN), "description must not be blank"),
                Arguments.of(task("T-1", "Brake pads", new BigDecimal("-0.01"), TEN), "partsCost must be zero or positive"),
                Arguments.of(task("T-1", "Brake pads", TEN, null), "laborCost is required"),
                Arguments.of(task("T-1", "Brake pads", new BigDecimal("1.001"), TEN), "partsCost must have at most 10 integer and 2 fraction digits"),
                Arguments.of(new AddTasksRequestDto(List.of()), "tasks must contain at least one task"),
                Arguments.of(new AddTasksRequestDto(null), "tasks must contain at least one task"),
                Arguments.of(new AddTasksRequestDto(Collections.singletonList(null)), "tasks[0].<list element> is required"),
                Arguments.of(new AddTasksRequestDto(List.of(task("T-1", "Brake pads", TEN, TEN), task(" ", "Oil change", TEN, TEN))), "tasks[1].id must not be blank"),
                Arguments.of(new AssignMechanicRequestDto(null), "mechanicId must not be blank"),
                Arguments.of(new DiagnoseRequestDto(" "), "notes must not be blank"),
                Arguments.of(new CancelRequestDto("r".repeat(501)), "reason must be at most 500 characters long"));
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("invalidRequests")
    @DisplayName("Given a request with one invalid field When it is validated Then only that field is reported with an English message")
    void invalidFieldIsReported(Object request, String violation) {
        assertEquals(List.of(violation), violationsOf(request));
    }

    static Stream<Object> validRequests() {
        return Stream.of(
                new CreateClientRequestDto("C".repeat(64), "Anna Koval", "+380501112233"),
                corporate("FleetCo", BigDecimal.ZERO, new BigDecimal("100.00")),
                new CreateCarRequestDto("VIN-1", "B".repeat(100), "M".repeat(100), 2020, "C-1"),
                new CreateMechanicRequestDto("M-1", "Ivan", Specialization.GENERAL),
                new CreateOrderRequestDto("O-1", "VIN-1", OrderPriority.NORMAL),
                new AddTasksRequestDto(List.of(task("T-1", "Inspection", BigDecimal.ZERO, new BigDecimal("9999999999.99")))));
    }

    @ParameterizedTest
    @MethodSource("validRequests")
    @DisplayName("Given a request on the boundary of the allowed values When it is validated Then nothing is reported")
    void validRequestIsAccepted(Object request) {
        assertEquals(List.of(), violationsOf(request));
    }
}
