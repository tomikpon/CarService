package carservice.domain.model;

import carservice.domain.enums.Specialization;
import carservice.domain.enums.TaskStatus;
import carservice.domain.exception.DomainMessages;
import carservice.domain.exception.InvalidArgumentException;
import carservice.domain.exception.InvalidStateTransitionException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "service_tasks")
public class ServiceTask {

    @Id
    @Column(name = "id", length = 64)
    private String id;

    @Column(name = "description", nullable = false)
    private String description;

    @Column(name = "parts_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal partsCost;

    @Column(name = "labor_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal laborCost;

    @Enumerated(EnumType.STRING)
    @Column(name = "required_specialization", nullable = false, length = 32)
    private Specialization requiredSpecialization;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private TaskStatus status = TaskStatus.PENDING;

    protected ServiceTask() {
    }

    public ServiceTask(String id, String description, BigDecimal partsCost, BigDecimal laborCost,
                       Specialization requiredSpecialization) {
        if (id == null || id.isBlank()) {
            throw new InvalidArgumentException(DomainMessages.TASK_ID_BLANK);
        }
        if (description == null || description.isBlank()) {
            throw new InvalidArgumentException(String.format(DomainMessages.TASK_DESCRIPTION_BLANK, id));
        }
        if (partsCost == null || partsCost.signum() < 0) {
            throw new InvalidArgumentException(String.format(DomainMessages.PARTS_COST_NEGATIVE, id));
        }
        if (laborCost == null || laborCost.signum() < 0) {
            throw new InvalidArgumentException(String.format(DomainMessages.LABOR_COST_NEGATIVE, id));
        }
        if (requiredSpecialization == null) {
            throw new InvalidArgumentException(String.format(DomainMessages.TASK_SPECIALIZATION_REQUIRED, id));
        }
        this.id = id;
        this.description = description;
        this.partsCost = partsCost;
        this.laborCost = laborCost;
        this.requiredSpecialization = requiredSpecialization;
    }

    void complete() {
        if (status == TaskStatus.COMPLETED) {
            throw new InvalidStateTransitionException(String.format(DomainMessages.TASK_ALREADY_COMPLETED, id));
        }
        status = TaskStatus.COMPLETED;
    }

    public boolean isCompleted() {
        return status == TaskStatus.COMPLETED;
    }

    public String getId() {
        return id;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPartsCost() {
        return partsCost;
    }

    public BigDecimal getLaborCost() {
        return laborCost;
    }

    public Specialization getRequiredSpecialization() {
        return requiredSpecialization;
    }

    public TaskStatus getStatus() {
        return status;
    }
}
