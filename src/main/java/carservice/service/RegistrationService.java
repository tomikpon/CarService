package carservice.service;

import carservice.domain.enums.Specialization;
import carservice.domain.exception.EntityAlreadyExistsException;
import carservice.domain.exception.EntityNotFoundException;
import carservice.domain.exception.InvalidArgumentException;
import carservice.domain.exception.ServiceMessages;
import carservice.domain.model.Car;
import carservice.domain.model.Client;
import carservice.domain.model.CorporateClient;
import carservice.domain.model.Mechanic;
import carservice.repository.CarRepository;
import carservice.repository.ClientRepository;
import carservice.repository.MechanicRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

@Service
@Transactional
public class RegistrationService {

    private final ClientRepository clientRepository;
    private final CarRepository carRepository;
    private final MechanicRepository mechanicRepository;

    public RegistrationService(ClientRepository clientRepository, CarRepository carRepository,
                               MechanicRepository mechanicRepository) {
        this.clientRepository = clientRepository;
        this.carRepository = carRepository;
        this.mechanicRepository = mechanicRepository;
    }

    public Client registerClient(String id, String fullName, String phone) {
        return addClient(new Client(id, fullName, phone));
    }

    public CorporateClient registerCorporateClient(String id, String fullName, String phone, String companyName,
                                                   BigDecimal laborDiscountPercent, BigDecimal partsDiscountPercent) {
        return addClient(new CorporateClient(id, fullName, phone, companyName, laborDiscountPercent, partsDiscountPercent));
    }

    private <T extends Client> T addClient(T client) {
        if (clientRepository.existsById(client.getId())) {
            throw new EntityAlreadyExistsException(String.format(ServiceMessages.CLIENT_ALREADY_REGISTERED, client.getId()));
        }
        return clientRepository.save(client);
    }

    public Car registerCar(String vin, String brand, String model, int year, String ownerId) {
        requireIdentifier(ownerId);
        Client owner = clientRepository.findById(ownerId)
                .orElseThrow(() -> new EntityNotFoundException(String.format(ServiceMessages.CLIENT_NOT_FOUND, ownerId)));
        Car car = new Car(vin, brand, model, year, owner);
        if (carRepository.existsById(vin)) {
            throw new EntityAlreadyExistsException(String.format(ServiceMessages.DUPLICATE_VIN, vin));
        }
        return carRepository.save(car);
    }

    public Mechanic registerMechanic(String id, String fullName, Specialization specialization) {
        Mechanic mechanic = new Mechanic(id, fullName, specialization);
        if (mechanicRepository.existsById(id)) {
            throw new EntityAlreadyExistsException(String.format(ServiceMessages.MECHANIC_ALREADY_REGISTERED, id));
        }
        return mechanicRepository.save(mechanic);
    }

    @Transactional(readOnly = true)
    public Optional<Client> findClient(String id) {
        requireIdentifier(id);
        return clientRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<Car> findCar(String vin) {
        requireIdentifier(vin);
        return carRepository.findById(vin);
    }

    @Transactional(readOnly = true)
    public Optional<Mechanic> findMechanic(String id) {
        requireIdentifier(id);
        return mechanicRepository.findById(id);
    }

    private static void requireIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new InvalidArgumentException(ServiceMessages.IDENTIFIER_REQUIRED);
        }
    }
}
