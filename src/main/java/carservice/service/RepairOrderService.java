package carservice.service;

import carservice.domain.enums.OrderPriority;
import carservice.domain.enums.OrderStatus;
import carservice.domain.exception.EntityAlreadyExistsException;
import carservice.domain.exception.EntityNotFoundException;
import carservice.domain.exception.InvalidArgumentException;
import carservice.domain.exception.ServiceMessages;
import carservice.domain.model.Car;
import carservice.domain.model.Mechanic;
import carservice.domain.model.RepairOrder;
import carservice.domain.model.ServiceTask;
import carservice.domain.pricing.PriceResult;
import carservice.domain.pricing.PricingRuleEngine;
import carservice.repository.CarRepository;
import carservice.repository.MechanicRepository;
import carservice.repository.RepairOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class RepairOrderService {

    private static final List<OrderStatus> CLOSED_STATUSES = List.of(OrderStatus.COMPLETED, OrderStatus.CANCELLED);

    private final RepairOrderRepository orderRepository;
    private final CarRepository carRepository;
    private final MechanicRepository mechanicRepository;
    private final PricingRuleEngine pricingEngine;
    private final Clock clock;

    public RepairOrderService(RepairOrderRepository orderRepository, CarRepository carRepository,
                              MechanicRepository mechanicRepository, PricingRuleEngine pricingEngine, Clock clock) {
        this.orderRepository = orderRepository;
        this.carRepository = carRepository;
        this.mechanicRepository = mechanicRepository;
        this.pricingEngine = pricingEngine;
        this.clock = clock;
    }

    public RepairOrder createOrder(String orderId, String vin, OrderPriority priority) {
        requireIdentifier(orderId);
        requireIdentifier(vin);
        Car car = carRepository.findById(vin)
                .orElseThrow(() -> new EntityNotFoundException(String.format(ServiceMessages.CAR_NOT_FOUND, vin)));
        if (orderRepository.existsById(orderId)) {
            throw new EntityAlreadyExistsException(String.format(ServiceMessages.ORDER_ALREADY_EXISTS, orderId));
        }
        return orderRepository.save(new RepairOrder(orderId, car, priority));
    }

    public void addTask(String orderId, ServiceTask task) {
        RepairOrder order = getOrder(orderId);
        order.addTask(task);
        orderRepository.save(order);
    }

    public void addTasks(String orderId, List<ServiceTask> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            throw new InvalidArgumentException(String.format(ServiceMessages.EMPTY_TASK_BATCH, orderId));
        }
        RepairOrder order = getOrder(orderId);
        tasks.forEach(order::addTask);
        orderRepository.save(order);
    }

    public void diagnose(String orderId, String notes) {
        RepairOrder order = getOrder(orderId);
        order.diagnose(notes);
        orderRepository.save(order);
    }

    public void approve(String orderId) {
        RepairOrder order = getOrder(orderId);
        order.approve();
        orderRepository.save(order);
    }

    public void assignMechanic(String orderId, String mechanicId) {
        requireIdentifier(mechanicId);
        Mechanic mechanic = mechanicRepository.findById(mechanicId)
                .orElseThrow(() -> new EntityNotFoundException(String.format(ServiceMessages.MECHANIC_NOT_FOUND, mechanicId)));
        RepairOrder order = getOrder(orderId);
        order.assignMechanic(mechanic);
        orderRepository.save(order);
    }

    public void startProgress(String orderId) {
        RepairOrder order = getOrder(orderId);
        order.startProgress();
        orderRepository.save(order);
    }

    public void completeTask(String orderId, String taskId) {
        RepairOrder order = getOrder(orderId);
        order.completeTask(taskId);
        orderRepository.save(order);
    }

    public RepairOrder completeOrder(String orderId) {
        RepairOrder order = getOrder(orderId);
        order.ensureCanComplete();
        BigDecimal finalPrice = pricingEngine.calculate(order).total();
        order.completeOrder(finalPrice, Instant.now(clock).truncatedTo(ChronoUnit.SECONDS));
        return orderRepository.save(order);
    }

    public void cancel(String orderId, String reason) {
        RepairOrder order = getOrder(orderId);
        order.cancel(reason);
        orderRepository.save(order);
    }

    @Transactional(readOnly = true)
    public PriceResult calculatePrice(String orderId) {
        return pricingEngine.calculate(getOrder(orderId));
    }

    @Transactional(readOnly = true)
    public RepairOrder getOrder(String orderId) {
        requireIdentifier(orderId);
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new EntityNotFoundException(String.format(ServiceMessages.ORDER_NOT_FOUND, orderId)));
    }

    @Transactional(readOnly = true)
    public Optional<RepairOrder> findOrder(String orderId) {
        requireIdentifier(orderId);
        return orderRepository.findById(orderId);
    }

    @Transactional(readOnly = true)
    public List<RepairOrder> findOrdersByStatus(OrderStatus status) {
        if (status == null) {
            throw new InvalidArgumentException(ServiceMessages.STATUS_REQUIRED);
        }
        return orderRepository.findByStatus(status);
    }

    @Transactional(readOnly = true)
    public List<RepairOrder> findOrdersByVin(String vin) {
        requireIdentifier(vin);
        return orderRepository.findByVin(vin);
    }

    @Transactional(readOnly = true)
    public List<RepairOrder> findOrdersByMechanicId(String mechanicId) {
        requireIdentifier(mechanicId);
        return orderRepository.findByMechanicIdExcludingStatuses(mechanicId, CLOSED_STATUSES);
    }

    private static void requireIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new InvalidArgumentException(ServiceMessages.IDENTIFIER_REQUIRED);
        }
    }
}
