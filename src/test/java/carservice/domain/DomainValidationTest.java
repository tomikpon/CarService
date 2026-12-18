package carservice.domain;

import carservice.domain.enumerate.Specialization;
import carservice.exception.DomainException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.Year;
import java.util.stream.IntStream;

import static carservice.Fixtures.assertAmount;
import static carservice.Fixtures.client;
import static carservice.Fixtures.mechanic;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DomainValidationTest {

    @ParameterizedTest
    @CsvSource(value = {
            "NULL, Anna, +380, Client id must not be blank",
            "'  ', Anna, +380, Client id must not be blank",
            "C-1, NULL, +380, Client fullName must not be blank",
            "C-1, '', +380, Client fullName must not be blank",
            "C-1, Anna, NULL, Client phone must not be blank",
            "C-1, Anna, ' ', Client phone must not be blank"
    }, nullValues = "NULL")
    @DisplayName("Given a blank client field When the client is created Then a domain error names that field")
    void clientRejectsBlankFields(String id, String fullName, String phone, String expectedMessage) {
        Executable creation = () -> new Client(id, fullName, phone);

        DomainException error = assertThrows(DomainException.class, creation);

        assertEquals(expectedMessage, error.getMessage());
    }

    @Test
    @DisplayName("Given a plain client When its discounts are read Then both are zero")
    void plainClientHasNoDiscounts() {
        Client client = client();

        BigDecimal labor = client.getLaborDiscountPercent();
        BigDecimal parts = client.getPartsDiscountPercent();

        assertAmount("0", labor);
        assertAmount("0", parts);
    }

    @ParameterizedTest
    @CsvSource({
            "-0.01, 0, Labor discount of client C-2 must be between 0 and 100 percent",
            "100.01, 0, Labor discount of client C-2 must be between 0 and 100 percent",
            "0, -1, Parts discount of client C-2 must be between 0 and 100 percent",
            "0, 101, Parts discount of client C-2 must be between 0 and 100 percent"
    })
    @DisplayName("Given a discount outside 0 to 100 percent When a corporate client is created Then a domain error names the discount")
    void corporateClientRejectsDiscountOutOfRange(String labor, String parts, String expectedMessage) {
        BigDecimal laborPercent = new BigDecimal(labor);
        BigDecimal partsPercent = new BigDecimal(parts);

        DomainException error = assertThrows(DomainException.class,
                () -> new CorporateClient("C-2", "Oleh", "+380", "FleetCo", laborPercent, partsPercent));

        assertEquals(expectedMessage, error.getMessage());
    }

    @ParameterizedTest
    @CsvSource({"0, 100", "100, 0"})
    @DisplayName("Given discounts exactly at 0 and 100 percent When a corporate client is created Then the boundaries are accepted")
    void corporateClientAcceptsBoundaryDiscounts(String labor, String parts) {
        BigDecimal laborPercent = new BigDecimal(labor);
        BigDecimal partsPercent = new BigDecimal(parts);

        CorporateClient client = new CorporateClient("C-2", "Oleh", "+380", "FleetCo", laborPercent, partsPercent);

        assertAmount(labor, client.getLaborDiscountPercent());
        assertAmount(parts, client.getPartsDiscountPercent());
    }

    @Test
    @DisplayName("Given a null discount When a corporate client is created Then a domain error is raised")
    void corporateClientRejectsNullDiscount() {
        Executable creation = () -> new CorporateClient("C-2", "Oleh", "+380", "FleetCo", null, BigDecimal.ZERO);

        DomainException error = assertThrows(DomainException.class, creation);

        assertEquals("Labor discount of client C-2 must be between 0 and 100 percent", error.getMessage());
    }

    @Test
    @DisplayName("Given a blank company name When a corporate client is created Then a domain error is raised")
    void corporateClientRejectsBlankCompany() {
        String company = " ";

        DomainException error = assertThrows(DomainException.class,
                () -> new CorporateClient("C-2", "Oleh", "+380", company, BigDecimal.ONE, BigDecimal.ONE));

        assertEquals("Corporate client C-2 company name must not be blank", error.getMessage());
    }

    private static IntStream yearsOutOfRange() {
        return IntStream.of(1885, Year.now().getValue() + 1);
    }

    @ParameterizedTest
    @MethodSource("yearsOutOfRange")
    @DisplayName("Given a year before 1886 or after the current year When a car is created Then a domain error is raised")
    void carRejectsYearOutOfRange(int year) {
        Client owner = client();

        DomainException error = assertThrows(DomainException.class, () -> new Car("VIN-1", "VW", "Golf", year, owner));

        assertEquals("Car year must be between 1886 and the current year", error.getMessage());
    }

    private static IntStream boundaryYears() {
        return IntStream.of(1886, Year.now().getValue());
    }

    @ParameterizedTest
    @MethodSource("boundaryYears")
    @DisplayName("Given the year 1886 or the current year When a car is created Then the car keeps that year")
    void carAcceptsBoundaryYears(int year) {
        Client owner = client();

        Car car = new Car("VIN-1", "VW", "Golf", year, owner);

        assertEquals(year, car.getYear());
    }

    @ParameterizedTest
    @CsvSource(value = {
            "' ', VW, Golf, Car vin must not be blank",
            "VIN-1, NULL, Golf, Car brand must not be blank",
            "VIN-1, VW, ' ', Car model must not be blank"
    }, nullValues = "NULL")
    @DisplayName("Given a blank VIN, brand or model When a car is created Then a domain error names the field")
    void carRejectsBlankText(String vin, String brand, String model, String expectedMessage) {
        Client owner = client();

        DomainException error = assertThrows(DomainException.class, () -> new Car(vin, brand, model, 2018, owner));

        assertEquals(expectedMessage, error.getMessage());
    }

    @Test
    @DisplayName("Given no owner When a car is created Then a domain error is raised")
    void carRejectsMissingOwner() {
        String vin = "VIN-1";

        DomainException error = assertThrows(DomainException.class, () -> new Car(vin, "VW", "Golf", 2018, null));

        assertEquals("Car owner must not be null", error.getMessage());
    }

    @ParameterizedTest
    @CsvSource(value = {
            "' ', Ivan, GENERAL, Mechanic id must not be blank",
            "M-1, NULL, GENERAL, Mechanic fullName must not be blank",
            "M-1, Ivan, NULL, Mechanic specialization must not be null"
    }, nullValues = "NULL")
    @DisplayName("Given an invalid mechanic field When the mechanic is created Then a domain error names that field")
    void mechanicRejectsInvalidFields(String id, String fullName, Specialization specialization, String expectedMessage) {
        Executable creation = () -> new Mechanic(id, fullName, specialization);

        DomainException error = assertThrows(DomainException.class, creation);

        assertEquals(expectedMessage, error.getMessage());
    }

    @Test
    @DisplayName("Given a new mechanic When its state is read Then it is free")
    void newMechanicIsFree() {
        Mechanic mechanic = mechanic("M-1", Specialization.GENERAL);

        boolean busy = mechanic.isBusy();

        assertFalse(busy);
    }

    @Test
    @DisplayName("Given a busy mechanic When it is reserved again Then a domain error is raised")
    void busyMechanicCannotBeReservedTwice() {
        Mechanic mechanic = mechanic("M-1", Specialization.GENERAL);
        mechanic.assignToOrder();

        DomainException error = assertThrows(DomainException.class, mechanic::assignToOrder);

        assertEquals("Mechanic M-1 is already busy and cannot be assigned to another order", error.getMessage());
    }

    @Test
    @DisplayName("Given a free mechanic When it is released Then a domain error is raised")
    void freeMechanicCannotBeReleased() {
        Mechanic mechanic = mechanic("M-1", Specialization.GENERAL);

        DomainException error = assertThrows(DomainException.class, mechanic::release);

        assertEquals("Mechanic M-1 is not busy, nothing to release", error.getMessage());
    }

    @ParameterizedTest
    @CsvSource(value = {
            "' ', Brakes, 1, 1, GENERAL, Task id must not be blank",
            "T-1, NULL, 1, 1, GENERAL, Task T-1 description must not be blank",
            "T-1, Brakes, -0.01, 1, GENERAL, Parts cost of task T-1 must not be negative",
            "T-1, Brakes, NULL, 1, GENERAL, Parts cost of task T-1 must not be negative",
            "T-1, Brakes, 1, -0.01, GENERAL, Labor cost of task T-1 must not be negative",
            "T-1, Brakes, 1, NULL, GENERAL, Labor cost of task T-1 must not be negative",
            "T-1, Brakes, 1, 1, NULL, Required specialization of task T-1 must not be null"
    }, nullValues = "NULL")
    @DisplayName("Given an invalid task field When the task is created Then a domain error names that field")
    void taskRejectsInvalidFields(String id, String description, BigDecimal parts, BigDecimal labor,
                                  Specialization specialization, String expectedMessage) {
        Executable creation = () -> new ServiceTask(id, description, parts, labor, specialization);

        DomainException error = assertThrows(DomainException.class, creation);

        assertEquals(expectedMessage, error.getMessage());
    }

    @Test
    @DisplayName("Given zero parts and labor costs When a task is created Then it is accepted as pending")
    void taskAcceptsZeroCosts() {
        BigDecimal zero = BigDecimal.ZERO;

        ServiceTask task = new ServiceTask("T-1", "Inspection", zero, zero, Specialization.GENERAL);

        assertFalse(task.isCompleted());
        assertAmount("0", task.getPartsCost());
    }
}
