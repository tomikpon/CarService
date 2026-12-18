package carservice.service;

import carservice.domain.Car;
import carservice.domain.Client;
import carservice.domain.CorporateClient;
import carservice.domain.Mechanic;
import carservice.domain.enumerate.Specialization;
import carservice.exception.DomainException;
import carservice.exception.EntityAlreadyExistsException;
import carservice.exception.EntityNotFoundException;
import carservice.exception.InvalidArgumentException;
import carservice.repository.CarRepository;
import carservice.repository.ClientRepository;
import carservice.repository.MechanicRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static carservice.Fixtures.assertAmount;
import static carservice.Fixtures.car;
import static carservice.Fixtures.client;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {

    @Mock
    private ClientRepository clientRepository;

    @Mock
    private CarRepository carRepository;

    @Mock
    private MechanicRepository mechanicRepository;

    private RegistrationService service;

    @BeforeEach
    void setUp() {
        service = new RegistrationService(clientRepository, carRepository, mechanicRepository);
    }

    @Test
    @DisplayName("Given a new client id When a client is registered Then the client is saved")
    void registerClientSavesNewClient() {
        when(clientRepository.save(any(Client.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Client registered = service.registerClient("C-1", "Anna Koval", "+380501112233");

        verify(clientRepository).save(registered);
        assertEquals("Anna Koval", registered.getFullName());
    }

    @Test
    @DisplayName("Given an existing client id When a client is registered again Then a domain error is raised and nothing is saved")
    void registerClientRejectsDuplicateId() {
        when(clientRepository.existsById("C-1")).thenReturn(true);

        DomainException error = assertThrows(DomainException.class,
                () -> service.registerClient("C-1", "Anna Koval", "+380501112233"));

        assertEquals("Client C-1 is already registered", error.getMessage());
        verify(clientRepository, never()).save(any());
    }

    @Test
    @DisplayName("Given corporate discounts When a corporate client is registered Then the discounts are kept on the saved client")
    void registerCorporateClientKeepsDiscounts() {
        when(clientRepository.save(any(Client.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CorporateClient registered = service.registerCorporateClient("C-2", "Oleh Bondar", "+380502223344", "FleetCo",
                new BigDecimal("20"), new BigDecimal("10"));

        assertEquals("FleetCo", registered.getCompanyName());
        assertAmount("20", registered.getLaborDiscountPercent());
        assertAmount("10", registered.getPartsDiscountPercent());
    }

    @Test
    @DisplayName("Given an invalid corporate discount When a corporate client is registered Then the repository is not touched")
    void registerCorporateClientRejectsInvalidDiscount() {
        assertThrows(DomainException.class, () -> service.registerCorporateClient("C-3", "X", "+380500000000", "BadCo",
                new BigDecimal("101"), BigDecimal.ZERO));

        verifyNoInteractions(clientRepository);
    }

    @Test
    @DisplayName("Given a stored owner and a free VIN When a car is registered Then the car is saved with that owner")
    void registerCarSavesCarWithOwner() {
        Client owner = client();
        when(clientRepository.findById("C-1")).thenReturn(Optional.of(owner));
        when(carRepository.save(any(Car.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Car car = service.registerCar("VIN-1", "Volkswagen", "Golf", 2018, "C-1");

        assertSame(owner, car.getOwner());
        verify(carRepository).save(car);
    }

    @Test
    @DisplayName("Given an unknown owner id When a car is registered Then a domain error says the client is not found")
    void registerCarRejectsUnknownOwner() {
        when(clientRepository.findById("C-9")).thenReturn(Optional.empty());

        DomainException error = assertThrows(EntityNotFoundException.class,
                () -> service.registerCar("VIN-1", "Volkswagen", "Golf", 2018, "C-9"));

        assertEquals("Client C-9 not found", error.getMessage());
        verifyNoInteractions(carRepository);
    }

    @Test
    @DisplayName("Given a registered VIN When the same VIN is registered again Then a domain error is raised and nothing is saved")
    void registerCarRejectsDuplicateVin() {
        when(clientRepository.findById("C-1")).thenReturn(Optional.of(client()));
        when(carRepository.existsById("VIN-1")).thenReturn(true);

        DomainException error = assertThrows(EntityAlreadyExistsException.class,
                () -> service.registerCar("VIN-1", "Skoda", "Octavia", 2020, "C-1"));

        assertEquals("A car with VIN 'VIN-1' is already registered.", error.getMessage());
        verify(carRepository, never()).save(any());
    }

    @Test
    @DisplayName("Given a new mechanic id When a mechanic is registered Then a free mechanic is saved")
    void registerMechanicSavesFreeMechanic() {
        when(mechanicRepository.save(any(Mechanic.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Mechanic mechanic = service.registerMechanic("M-1", "Ivan", Specialization.GENERAL);

        verify(mechanicRepository).save(mechanic);
        assertEquals(Specialization.GENERAL, mechanic.getSpecialization());
        assertFalse(mechanic.isBusy());
    }

    @Test
    @DisplayName("Given an existing mechanic id When a mechanic is registered again Then a domain error is raised and nothing is saved")
    void registerMechanicRejectsDuplicateId() {
        when(mechanicRepository.existsById("M-1")).thenReturn(true);

        DomainException error = assertThrows(DomainException.class,
                () -> service.registerMechanic("M-1", "Ivan", Specialization.GENERAL));

        assertEquals("Mechanic M-1 is already registered", error.getMessage());
        verify(mechanicRepository, never()).save(any());
    }

    @Test
    @DisplayName("Given stored data When clients, cars and mechanics are looked up Then the repositories answer")
    void findMethodsDelegateToRepositories() {
        Client owner = client();
        Car car = car("VIN-1", owner);
        Mechanic mechanic = new Mechanic("M-1", "Ivan", Specialization.GENERAL);
        when(clientRepository.findById("C-1")).thenReturn(Optional.of(owner));
        when(carRepository.findById("VIN-1")).thenReturn(Optional.of(car));
        when(mechanicRepository.findById("M-1")).thenReturn(Optional.of(mechanic));

        assertSame(owner, service.getClient("C-1"));
        assertSame(car, service.getCar("VIN-1"));
        assertSame(mechanic, service.getMechanic("M-1"));
    }

    @Test
    @DisplayName("Given nothing in the database When a client, car or mechanic is requested Then a not found error names the missing id")
    void missingEntitiesAreReported() {
        assertEquals("Client C-404 not found",
                assertThrows(EntityNotFoundException.class, () -> service.getClient("C-404")).getMessage());
        assertEquals("Car with VIN VIN-404 not found",
                assertThrows(EntityNotFoundException.class, () -> service.getCar("VIN-404")).getMessage());
        assertEquals("Mechanic M-404 not found",
                assertThrows(EntityNotFoundException.class, () -> service.getMechanic("M-404")).getMessage());
    }

    @ParameterizedTest(name = "owner id = \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    @DisplayName("Given a blank owner id When a car is registered Then an invalid argument error is raised and no repository is touched")
    void blankOwnerIdIsRejected(String ownerId) {
        assertThrows(InvalidArgumentException.class,
                () -> service.registerCar("VIN-1", "Volkswagen", "Golf", 2018, ownerId));

        verifyNoInteractions(clientRepository, carRepository);
    }
}
