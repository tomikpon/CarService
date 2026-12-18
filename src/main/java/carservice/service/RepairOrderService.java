package carservice.service;

import carservice.domain.Car;
import carservice.domain.Mechanic;
import carservice.domain.RepairOrder;
import carservice.domain.ServiceTask;
import carservice.domain.enumerate.OrderPriority;
import carservice.domain.enumerate.OrderStatus;
import carservice.exception.EntityAlreadyExistsException;
import carservice.exception.EntityNotFoundException;
import carservice.exception.InvalidArgumentException;
import carservice.exception.ServiceMessages;
import carservice.pricing.PriceResult;
import carservice.pricing.PricingRuleEngine;
import carservice.repository.CarRepository;
import carservice.repository.MechanicRepository;
import carservice.repository.RepairOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Service
@Transactional
@RequiredArgsConstructor
public class RepairOrderService {

    private static final List<OrderStatus> CLOSED_STATUSES = List.of(OrderStatus.COMPLETED, OrderStatus.CANCELLED);

    private final RepairOrderRepository orderRepository;
    private final CarRepository carRepository;
    private final MechanicRepository mechanicRepository;
    private final PricingRuleEngine pricingEngine;
    private final Clock clock;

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

    public RepairOrder addTask(String orderId, ServiceTask task) {
        return addToOrder(orderId, Collections.singletonList(task));
    }

    public RepairOrder addTasks(String orderId, List<ServiceTask> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            throw new InvalidArgumentException(String.format(ServiceMessages.EMPTY_TASK_BATCH, orderId));
        }
        return addToOrder(orderId, tasks);
    }

    private RepairOrder addToOrder(String orderId, List<ServiceTask> tasks) {
        RepairOrder order = getOrder(orderId);
        requireTaskIdsUnusedByOtherOrders(orderId, tasks);
        tasks.forEach(order::addTask);
        return orderRepository.save(order);
    }

    private void requireTaskIdsUnusedByOtherOrders(String orderId, List<ServiceTask> tasks) {
        List<String> taskIds = tasks.stream().filter(Objects::nonNull).map(ServiceTask::getId).toList();
        orderRepository.findTaskIdsInOtherOrders(orderId, taskIds).stream()
                .findFirst()
                .ifPresent(taskId -> {
                    throw new EntityAlreadyExistsException(String.format(ServiceMessages.TASK_IN_ANOTHER_ORDER, taskId));
                });
    }

    public RepairOrder diagnose(String orderId, String notes) {
        RepairOrder order = getOrder(orderId);
        order.diagnose(notes);
        return orderRepository.save(order);
    }

    public RepairOrder approve(String orderId) {
        RepairOrder order = getOrder(orderId);
        order.approve();
        return orderRepository.save(order);
    }

    public RepairOrder assignMechanic(String orderId, String mechanicId) {
        requireIdentifier(mechanicId);
        Mechanic mechanic = mechanicRepository.findById(mechanicId)
                .orElseThrow(() -> new EntityNotFoundException(String.format(ServiceMessages.MECHANIC_NOT_FOUND, mechanicId)));
        RepairOrder order = getOrder(orderId);
        order.assignMechanic(mechanic);
        return orderRepository.save(order);
    }

    public RepairOrder startProgress(String orderId) {
        RepairOrder order = getOrder(orderId);
        order.startProgress();
        return orderRepository.save(order);
    }

    public RepairOrder completeTask(String orderId, String taskId) {
        RepairOrder order = getOrder(orderId);
        order.completeTask(taskId);
        return orderRepository.save(order);
    }

    public RepairOrder completeOrder(String orderId) {
        RepairOrder order = getOrder(orderId);
        order.ensureCanComplete();
        BigDecimal finalPrice = pricingEngine.calculate(order).total();
        order.completeOrder(finalPrice, Instant.now(clock).truncatedTo(ChronoUnit.SECONDS));
        return orderRepository.save(order);
    }

    public RepairOrder cancel(String orderId, String reason) {
        RepairOrder order = getOrder(orderId);
        order.cancel(reason);
        return orderRepository.save(order);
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
    public List<RepairOrder> findOrders(OrderStatus status) {
        return status == null ? orderRepository.findAll() : orderRepository.findByStatus(status);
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
