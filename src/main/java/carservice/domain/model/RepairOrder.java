package carservice.domain.model;

import carservice.domain.enums.OrderPriority;
import carservice.domain.enums.OrderStatus;
import carservice.domain.exception.DomainMessages;
import carservice.domain.exception.EntityAlreadyExistsException;
import carservice.domain.exception.InvalidArgumentException;
import carservice.domain.exception.InvalidStateTransitionException;
import carservice.domain.exception.MechanicAlreadyAssignedException;
import carservice.domain.exception.MechanicNotCompatibleException;
import carservice.domain.exception.OrderModificationNotAllowedException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

@Entity
@Table(name = "repair_orders")
public class RepairOrder {

    private static final String EVENT_CREATED = "CREATED";
    private static final String EVENT_TASK_ADDED = "TASK_ADDED";
    private static final String EVENT_DIAGNOSED = "DIAGNOSED";
    private static final String EVENT_APPROVED = "APPROVED";
    private static final String EVENT_MECHANIC_ASSIGNED = "MECHANIC_ASSIGNED";
    private static final String EVENT_IN_PROGRESS = "IN_PROGRESS";
    private static final String EVENT_TASK_COMPLETED = "TASK_COMPLETED";
    private static final String EVENT_COMPLETED = "COMPLETED";
    private static final String EVENT_CANCELLED = "CANCELLED";
    private static final String ACTION_ADD_TASK = "add task";
    private static final String ACTION_DIAGNOSE = "diagnose";
    private static final String ACTION_APPROVE = "approve";
    private static final String ACTION_ASSIGN_MECHANIC = "assign mechanic";
    private static final String ACTION_START_WORK = "start work";
    private static final String ACTION_COMPLETE_TASK = "complete task";
    private static final String ACTION_CANCEL = "cancel";
    private static final String ORDER_CREATED_DESCRIPTION = "Order created";
    private static final String TASK_ADDED_DESCRIPTION = "Added task %s";
    private static final String ORDER_APPROVED_DESCRIPTION = "Order approved";
    private static final String MECHANIC_ASSIGNED_DESCRIPTION = "Assigned mechanic %s";
    private static final String WORK_STARTED_DESCRIPTION = "Work started, mechanic %s";
    private static final String TASK_COMPLETED_DESCRIPTION = "Completed task %s";
    private static final String ORDER_COMPLETED_DESCRIPTION = "Order completed, final price %s";

    @Id
    @Column(name = "id", length = 64)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "car_vin", nullable = false)
    private Car car;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 32)
    private OrderPriority priority;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "order_id", nullable = false)
    @OrderColumn(name = "position", nullable = false)
    private List<ServiceTask> tasks = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "order_events", joinColumns = @JoinColumn(name = "order_id"))
    @OrderColumn(name = "position")
    private List<OrderEvent> history = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mechanic_id")
    private Mechanic mechanic;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private OrderStatus status;

    @Column(name = "final_price", precision = 12, scale = 2)
    private BigDecimal finalPrice;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    protected RepairOrder() {
    }

    public RepairOrder(String id, Car car, OrderPriority priority) {
        if (id == null || id.isBlank()) {
            throw new InvalidArgumentException(DomainMessages.ORDER_ID_BLANK);
        }
        if (car == null) {
            throw new InvalidArgumentException(String.format(DomainMessages.ORDER_CAR_REQUIRED, id));
        }
        if (priority == null) {
            throw new InvalidArgumentException(String.format(DomainMessages.ORDER_PRIORITY_REQUIRED, id));
        }
        this.id = id;
        this.car = car;
        this.priority = priority;
        this.status = OrderStatus.CREATED;
        log(EVENT_CREATED, ORDER_CREATED_DESCRIPTION);
    }

    public void addTask(ServiceTask task) {
        requireStatus(ACTION_ADD_TASK, OrderStatus.CREATED, OrderStatus.DIAGNOSED);
        if (task == null) {
            throw new InvalidArgumentException(DomainMessages.TASK_REQUIRED);
        }
        if (tasks.stream().anyMatch(t -> t.getId().equals(task.getId()))) {
            throw new EntityAlreadyExistsException(String.format(DomainMessages.TASK_ALREADY_IN_ORDER, task.getId(), id));
        }
        if (mechanic != null && task.getRequiredSpecialization() != mechanic.getSpecialization()) {
            throw new MechanicNotCompatibleException(String.format(DomainMessages.MECHANIC_NOT_COMPATIBLE_WITH_TASK, task.getId()));
        }
        tasks.add(task);
        log(EVENT_TASK_ADDED, String.format(TASK_ADDED_DESCRIPTION, task.getId()));
    }

    public void diagnose(String notes) {
        requireStatus(ACTION_DIAGNOSE, OrderStatus.CREATED);
        requireText(notes, DomainMessages.DIAGNOSIS_NOTES_FIELD);
        status = OrderStatus.DIAGNOSED;
        log(EVENT_DIAGNOSED, notes);
    }

    public void approve() {
        requireStatus(ACTION_APPROVE, OrderStatus.DIAGNOSED);
        if (tasks.isEmpty()) {
            throw new InvalidStateTransitionException(DomainMessages.EMPTY_ORDER);
        }
        status = OrderStatus.APPROVED;
        log(EVENT_APPROVED, ORDER_APPROVED_DESCRIPTION);
    }

    public void assignMechanic(Mechanic newMechanic) {
        requireStatus(ACTION_ASSIGN_MECHANIC, OrderStatus.CREATED, OrderStatus.DIAGNOSED, OrderStatus.APPROVED);
        if (newMechanic == null) {
            throw new InvalidArgumentException(DomainMessages.MECHANIC_REQUIRED);
        }
        if (tasks.stream().anyMatch(t -> t.getRequiredSpecialization() != newMechanic.getSpecialization())) {
            throw new MechanicNotCompatibleException(DomainMessages.MECHANIC_NOT_COMPATIBLE);
        }
        if (newMechanic.isBusy()) {
            throw new MechanicAlreadyAssignedException(DomainMessages.MECHANIC_ALREADY_ASSIGNED);
        }
        if (mechanic != null) {
            mechanic.release();
        }
        newMechanic.assignToOrder();
        mechanic = newMechanic;
        log(EVENT_MECHANIC_ASSIGNED, String.format(MECHANIC_ASSIGNED_DESCRIPTION, newMechanic.getId()));
    }

    public void startProgress() {
        requireStatus(ACTION_START_WORK, OrderStatus.APPROVED);
        if (mechanic == null) {
            throw new InvalidStateTransitionException(DomainMessages.NO_MECHANIC_ASSIGNED);
        }
        status = OrderStatus.IN_PROGRESS;
        log(EVENT_IN_PROGRESS, String.format(WORK_STARTED_DESCRIPTION, mechanic.getId()));
    }

    public void completeTask(String taskId) {
        requireStatus(ACTION_COMPLETE_TASK, OrderStatus.IN_PROGRESS);
        tasks.stream()
                .filter(t -> t.getId().equals(taskId))
                .findFirst()
                .orElseThrow(() -> new InvalidArgumentException(String.format(DomainMessages.TASK_NOT_IN_ORDER, taskId, id)))
                .complete();
        log(EVENT_TASK_COMPLETED, String.format(TASK_COMPLETED_DESCRIPTION, taskId));
    }

    public void ensureCanComplete() {
        if (status != OrderStatus.IN_PROGRESS) {
            throw new InvalidStateTransitionException(DomainMessages.ONLY_IN_PROGRESS_CAN_COMPLETE);
        }
        if (tasks.stream().anyMatch(t -> !t.isCompleted())) {
            throw new InvalidStateTransitionException(String.format(DomainMessages.UNFINISHED_TASKS, id));
        }
    }

    public void completeOrder(BigDecimal finalPrice, Instant completedAt) {
        ensureCanComplete();
        if (finalPrice == null || completedAt == null) {
            throw new InvalidArgumentException(String.format(DomainMessages.COMPLETION_DETAILS_REQUIRED, id));
        }
        mechanic.release();
        status = OrderStatus.COMPLETED;
        this.finalPrice = finalPrice;
        this.completedAt = completedAt;
        log(EVENT_COMPLETED, String.format(ORDER_COMPLETED_DESCRIPTION, finalPrice));
    }

    public void cancel(String reason) {
        requireStatus(ACTION_CANCEL, OrderStatus.CREATED, OrderStatus.DIAGNOSED, OrderStatus.APPROVED);
        requireText(reason, DomainMessages.CANCELLATION_REASON_FIELD);
        if (mechanic != null) {
            mechanic.release();
        }
        status = OrderStatus.CANCELLED;
        log(EVENT_CANCELLED, reason);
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

    public BigDecimal getFinalPrice() {
        return finalPrice;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Long getVersion() {
        return version;
    }

    private void requireStatus(String action, OrderStatus... allowed) {
        if (status == OrderStatus.COMPLETED || status == OrderStatus.CANCELLED) {
            throw new OrderModificationNotAllowedException(DomainMessages.CLOSED_ORDER);
        }
        if (Arrays.stream(allowed).noneMatch(s -> s == status)) {
            throw new InvalidStateTransitionException(String.format(DomainMessages.ACTION_NOT_ALLOWED, action, status, id));
        }
    }

    private void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidArgumentException(String.format(DomainMessages.FIELD_BLANK, field));
        }
    }

    private void log(String type, String description) {
        history.add(new OrderEvent(LocalDateTime.now(), type, description));
    }
}
