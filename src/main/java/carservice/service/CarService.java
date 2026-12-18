package carservice.service;

import carservice.domain.enums.OrderPriority;
import carservice.domain.enums.OrderStatus;
import carservice.domain.enums.Specialization;
import carservice.domain.exception.DomainException;
import carservice.domain.model.Car;
import carservice.domain.model.Client;
import carservice.domain.model.CorporateClient;
import carservice.domain.model.Mechanic;
import carservice.domain.model.RepairOrder;
import carservice.domain.model.ServiceTask;
import carservice.domain.pricing.PriceResult;
import carservice.domain.pricing.PricingRuleEngine;
import carservice.repository.RepairOrderRepository;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CarService {

    private final RepairOrderRepository repository;
    private final PricingRuleEngine pricingEngine;

    private final Map<String, Client> clients = new HashMap<>();
    private final Map<String, Car> cars = new HashMap<>();
    private final Map<String, Mechanic> mechanics = new HashMap<>();

    public CarService(RepairOrderRepository repository, PricingRuleEngine pricingEngine) {
        this.repository = repository;
        this.pricingEngine = pricingEngine;
    }

    public Client registerClient(String id, String fullName, String phone) {
        return addClient(new Client(id, fullName, phone));
    }

    public CorporateClient registerCorporateClient(String id, String fullName, String phone, String companyName,
                                                   BigDecimal laborDiscountPercent, BigDecimal partsDiscountPercent) {
        return addClient(new CorporateClient(id, fullName, phone, companyName, laborDiscountPercent, partsDiscountPercent));
    }

    private <T extends Client> T addClient(T client) {
        if (clients.containsKey(client.getId())) {
            throw new DomainException("Client " + client.getId() + " is already registered");
        }
        clients.put(client.getId(), client);
        return client;
    }

    public Car registerCar(String vin, String brand, String model, int year, Client owner) {
        Car car = new Car(vin, brand, model, year, owner);
        if (cars.containsKey(vin)) {
            throw new DomainException("A car with VIN '" + vin + "' is already registered.");
        }
        if (clients.get(owner.getId()) != owner) {
            throw new DomainException("Owner " + owner.getId() + " is not registered");
        }
        cars.put(vin, car);
        return car;
    }

    public Mechanic registerMechanic(String id, String fullName, Specialization specialization) {
        Mechanic mechanic = new Mechanic(id, fullName, specialization);
        if (mechanics.containsKey(id)) {
            throw new DomainException("Mechanic " + id + " is already registered");
        }
        mechanics.put(id, mechanic);
        return mechanic;
    }

    public RepairOrder createOrder(String orderId, String vin, OrderPriority priority) {
        Car car = cars.get(vin);
        if (car == null) {
            throw new DomainException("Car with VIN " + vin + " not found");
        }
        if (repository.existsById(orderId)) {
            throw new DomainException("Order " + orderId + " already exists");
        }
        RepairOrder order = new RepairOrder(orderId, car, priority);
        repository.save(order);
        return order.copy();
    }

    public void addTask(String orderId, ServiceTask task) {
        RepairOrder order = getOrder(orderId);
        order.addTask(task);
        repository.save(order);
    }

    public void diagnose(String orderId, String notes) {
        RepairOrder order = getOrder(orderId);
        order.diagnose(notes);
        repository.save(order);
    }

    public void approve(String orderId) {
        RepairOrder order = getOrder(orderId);
        order.approve();
        repository.save(order);
    }

    public void assignMechanic(String orderId, String mechanicId) {
        Mechanic mechanic = mechanics.get(mechanicId);
        if (mechanic == null) {
            throw new DomainException("Mechanic " + mechanicId + " not found");
        }
        RepairOrder order = getOrder(orderId);
        order.assignMechanic(mechanic);
        repository.save(order);
    }

    public void startProgress(String orderId) {
        RepairOrder order = getOrder(orderId);
        order.startProgress();
        repository.save(order);
    }

    public void completeTask(String orderId, String taskId) {
        RepairOrder order = getOrder(orderId);
        order.completeTask(taskId);
        repository.save(order);
    }

    public void completeOrder(String orderId) {
        RepairOrder order = getOrder(orderId);
        order.completeOrder();
        repository.save(order);
    }

    public void cancel(String orderId, String reason) {
        RepairOrder order = getOrder(orderId);
        order.cancel(reason);
        repository.save(order);
    }

    public PriceResult calculatePrice(String orderId) {
        return pricingEngine.calculate(getOrder(orderId));
    }

    public RepairOrder getOrder(String orderId) {
        return repository.findById(orderId)
                .orElseThrow(() -> new DomainException("Order " + orderId + " not found"));
    }

    public List<RepairOrder> findOrdersByStatus(OrderStatus status) {
        return repository.findByStatus(status);
    }

    public List<RepairOrder> findOrdersByVin(String vin) {
        return repository.findByVin(vin);
    }

    public List<RepairOrder> findOrdersByMechanicId(String mechanicId) {
        return repository.findByMechanicId(mechanicId);
    }
}
