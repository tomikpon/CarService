package carservice.domain.model;

import carservice.domain.enums.OrderPriority;
import carservice.domain.enums.OrderStatus;
import carservice.domain.exception.DomainException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

public class RepairOrder {

    private final String id;
    private final Car car;
    private final OrderPriority priority;
    private final List<ServiceTask> tasks = new ArrayList<>();
    private final List<OrderEvent> history = new ArrayList<>();
    private Mechanic mechanic;
    private OrderStatus status;

    public RepairOrder(String id, Car car, OrderPriority priority) {
        if (id == null || id.isBlank()) {
            throw new DomainException("Order id must not be blank");
        }
        if (car == null) {
            throw new DomainException("Order " + id + " must have a car");
        }
        if (priority == null) {
            throw new DomainException("Order " + id + " must have a priority");
        }
        this.id = id;
        this.car = car;
        this.priority = priority;
        this.status = OrderStatus.CREATED;
        log("CREATED", "Order created");
    }

    private RepairOrder(RepairOrder source) {
        this.id = source.id;
        this.car = source.car;
        this.priority = source.priority;
        this.status = source.status;
        this.mechanic = source.mechanic;
        source.tasks.forEach(task -> tasks.add(task.copy()));
        history.addAll(source.history);
    }

    public void addTask(ServiceTask task) {
        requireStatus("add task", OrderStatus.CREATED, OrderStatus.DIAGNOSED);
        if (task == null) {
            throw new DomainException("Task must not be null");
        }
        if (tasks.stream().anyMatch(t -> t.getId().equals(task.getId()))) {
            throw new DomainException("Task " + task.getId() + " is already in order " + id);
        }
        if (mechanic != null && task.getRequiredSpecialization() != mechanic.getSpecialization()) {
            throw new DomainException("The assigned mechanic is not compatible with task " + task.getId() + ".");
        }
        tasks.add(task);
        log("TASK_ADDED", "Added task " + task.getId());
    }

    public void diagnose(String notes) {
        requireStatus("diagnose", OrderStatus.CREATED);
        requireText(notes, "Diagnosis notes");
        status = OrderStatus.DIAGNOSED;
        log("DIAGNOSED", notes);
    }

    public void approve() {
        requireStatus("approve", OrderStatus.DIAGNOSED);
        if (tasks.isEmpty()) {
            throw new DomainException("An order cannot be approved without service work.");
        }
        status = OrderStatus.APPROVED;
        log("APPROVED", "Order approved");
    }

    public void assignMechanic(Mechanic m) {
        requireStatus("assign mechanic", OrderStatus.CREATED, OrderStatus.DIAGNOSED, OrderStatus.APPROVED);
        if (m == null) {
            throw new DomainException("Mechanic must not be null");
        }
        if (tasks.stream().anyMatch(t -> t.getRequiredSpecialization() != m.getSpecialization())) {
            throw new DomainException("The mechanic is not compatible with all work in the order.");
        }
        if (m.isBusy()) {
            throw new DomainException("The mechanic is already assigned to an order.");
        }
        if (mechanic != null) {
            mechanic.release();
        }
        m.assignToOrder();
        mechanic = m;
        log("MECHANIC_ASSIGNED", "Assigned mechanic " + m.getId());
    }

    public void startProgress() {
        requireStatus("start work", OrderStatus.APPROVED);
        if (mechanic == null) {
            throw new DomainException("Cannot start work: no mechanic assigned");
        }
        status = OrderStatus.IN_PROGRESS;
        log("IN_PROGRESS", "Work started, mechanic " + mechanic.getId());
    }

    public void completeTask(String taskId) {
        requireStatus("complete task", OrderStatus.IN_PROGRESS);
        tasks.stream()
                .filter(t -> t.getId().equals(taskId))
                .findFirst()
                .orElseThrow(() -> new DomainException("Task " + taskId + " does not belong to order " + id))
                .complete();
        log("TASK_COMPLETED", "Completed task " + taskId);
    }

    public void completeOrder() {
        if (status != OrderStatus.IN_PROGRESS) {
            throw new DomainException("Only in-progress orders can be completed.");
        }
        if (tasks.stream().anyMatch(t -> !t.isCompleted())) {
            throw new DomainException("Cannot complete order " + id + ": some tasks are not completed");
        }
        mechanic.release();
        status = OrderStatus.COMPLETED;
        log("COMPLETED", "Order completed");
    }

    public void cancel(String reason) {
        requireStatus("cancel", OrderStatus.CREATED, OrderStatus.DIAGNOSED, OrderStatus.APPROVED);
        requireText(reason, "Cancellation reason");
        if (mechanic != null) {
            mechanic.release();
        }
        status = OrderStatus.CANCELLED;
        log("CANCELLED", reason);
    }

    public RepairOrder copy() {
        return new RepairOrder(this);
    }

    public BigDecimal getBaseParts() {
        return sum(ServiceTask::getPartsCost);
    }

    public BigDecimal getBaseLabor() {
        return sum(ServiceTask::getLaborCost);
    }

    private BigDecimal sum(Function<ServiceTask, BigDecimal> cost) {
        return tasks.stream().map(cost).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public String getId() {
        return id;
    }

    public Car getCar() {
        return car;
    }

    public OrderPriority getPriority() {
        return priority;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public Mechanic getMechanic() {
        return mechanic;
    }

    public List<ServiceTask> getTasks() {
        return Collections.unmodifiableList(tasks);
    }

    public List<OrderEvent> getHistory() {
        return Collections.unmodifiableList(history);
    }

    private void requireStatus(String action, OrderStatus... allowed) {
        if (status == OrderStatus.COMPLETED || status == OrderStatus.CANCELLED) {
            throw new DomainException("A completed or cancelled order cannot be modified.");
        }
        for (OrderStatus s : allowed) {
            if (status == s) {
                return;
            }
        }
        throw new DomainException("Action '" + action + "' is not allowed in status " + status + " (order " + id + ")");
    }

    private void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new DomainException(field + " must not be blank");
        }
    }

    private void log(String type, String description) {
        history.add(new OrderEvent(LocalDateTime.now(), type, description));
    }
}
