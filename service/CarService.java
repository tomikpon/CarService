package carservice.service;

import carservice.domain.enums.OrderPriority;
import carservice.domain.enums.OrderStatus;
import carservice.domain.enums.Specialization;
import carservice.domain.exception.DomainException;
import carservice.domain.model.Car;
import carservice.domain.model.Client;
import carservice.domain.model.CorporateClient;
import carservice.domain.model.Mechanic;
import carservice.domain.model.ServiceOrder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CarService {

    private final Map<String, Car> cars = new HashMap<>();
    private List<Client> clients = new ArrayList<>();
    private final List<Mechanic> mechanics = new ArrayList<>();
    private final List<ServiceOrder> orders = new ArrayList<>();

    public Client registerClient(String id, String fullName, String phone) {
        return addClient(new Client(id, fullName, phone));
    }

    public CorporateClient registerCorporateClient(String id, String fullName, String phone, String companyName,
                                                   BigDecimal laborDiscountPercent, BigDecimal partsDiscountPercent) {
        return addClient(new CorporateClient(id, fullName, phone, companyName, laborDiscountPercent, partsDiscountPercent));
    }

    private <T extends Client> T addClient(T client) {
        if (clients.stream().anyMatch(c -> c.getId().equals(client.getId()))) {
            throw new DomainException("Client " + client.getId() + " is already registered");
        }
        clients.add(client);
        return client;
    }

    public Car registerCar(String vin, String brand, String model, int year, Client owner) {
        Car car = new Car(vin, brand, model, year, owner);
        if (cars.containsKey(vin)) {
            throw new DomainException("A car with VIN '" + vin + "' is already registered.");
        }
        if (!clients.contains(owner)) {
            throw new DomainException("Owner " + owner.getId() + " is not registered");
        }
        cars.put(vin, car);
        return car;
    }

    public Mechanic registerMechanic(String id, String fullName, Specialization specialization) {
        Mechanic mechanic = new Mechanic(id, fullName, specialization);
        if (mechanics.stream().anyMatch(m -> m.getId().equals(id))) {
            throw new DomainException("Mechanic " + id + " is already registered");
        }
        mechanics.add(mechanic);
        return mechanic;
    }

    public ServiceOrder createOrder(String orderId, String vin, OrderPriority priority) {
        Car car = cars.get(vin);
        if (car == null) {
            throw new DomainException("Car with VIN " + vin + " not found");
        }
        if (orders.stream().anyMatch(o -> o.getId().equals(orderId))) {
            throw new DomainException("Order " + orderId + " already exists");
        }
        ServiceOrder order = new ServiceOrder(orderId, car, priority);
        orders.add(order);
        return order;
    }

    public List<ServiceOrder> findOrdersByStatus(OrderStatus status) {
        return orders.stream().filter(o -> o.getStatus() == status).toList();
    }

    public List<ServiceOrder> findOrdersByCar(String vin) {
        return orders.stream().filter(o -> o.getCar().getVin().equals(vin)).toList();
    }

    public List<ServiceOrder> findOrdersByMechanic(String mechanicId) {
        return orders.stream()
                .filter(o -> o.getMechanic() != null && o.getMechanic().getId().equals(mechanicId))
                .toList();
    }
}
