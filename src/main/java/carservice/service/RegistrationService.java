package carservice.service;

import carservice.domain.Car;
import carservice.domain.Client;
import carservice.domain.CorporateClient;
import carservice.domain.Mechanic;
import carservice.domain.enumerate.Specialization;
import carservice.exception.EntityAlreadyExistsException;
import carservice.exception.EntityNotFoundException;
import carservice.exception.InvalidArgumentException;
import carservice.exception.ServiceMessages;
import carservice.repository.CarRepository;
import carservice.repository.ClientRepository;
import carservice.repository.MechanicRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@Transactional
@RequiredArgsConstructor
public class RegistrationService {

    private final ClientRepository clientRepository;
    private final CarRepository carRepository;
    private final MechanicRepository mechanicRepository;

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
        Client owner = getClient(ownerId);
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
    public Client getClient(String id) {
        requireIdentifier(id);
        return clientRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(String.format(ServiceMessages.CLIENT_NOT_FOUND, id)));
    }

    @Transactional(readOnly = true)
    public Car getCar(String vin) {
        requireIdentifier(vin);
        return carRepository.findById(vin)
                .orElseThrow(() -> new EntityNotFoundException(String.format(ServiceMessages.CAR_NOT_FOUND, vin)));
    }

    @Transactional(readOnly = true)
    public Mechanic getMechanic(String id) {
        requireIdentifier(id);
        return mechanicRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(String.format(ServiceMessages.MECHANIC_NOT_FOUND, id)));
    }

    private static void requireIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new InvalidArgumentException(ServiceMessages.IDENTIFIER_REQUIRED);
        }
    }
}
