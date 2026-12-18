package carservice.domain.model;

import carservice.domain.enums.Specialization;
import carservice.domain.enums.TaskStatus;
import carservice.domain.exception.DomainException;

import java.math.BigDecimal;

public class ServiceTask {

    private final String id;
    private final String description;
    private final BigDecimal partsCost;
    private final BigDecimal laborCost;
    private final Specialization requiredSpecialization;
    private TaskStatus status = TaskStatus.PENDING;

    public ServiceTask(String id, String description, BigDecimal partsCost, BigDecimal laborCost,
                       Specialization requiredSpecialization) {
        if (id == null || id.isBlank()) {
            throw new DomainException("Task id must not be blank");
        }
        if (description == null || description.isBlank()) {
            throw new DomainException("Task " + id + " description must not be blank");
        }
        if (partsCost == null || partsCost.signum() < 0) {
            throw new DomainException("Parts cost of task " + id + " must not be negative");
        }
        if (laborCost == null || laborCost.signum() < 0) {
            throw new DomainException("Labor cost of task " + id + " must not be negative");
        }
        if (requiredSpecialization == null) {
            throw new DomainException("Required specialization of task " + id + " must not be null");
        }
        this.id = id;
        this.description = description;
        this.partsCost = partsCost;
        this.laborCost = laborCost;
        this.requiredSpecialization = requiredSpecialization;
    }

    ServiceTask copy() {
        ServiceTask copy = new ServiceTask(id, description, partsCost, laborCost, requiredSpecialization);
        copy.status = status;
        return copy;
    }

    void complete() {
        if (status == TaskStatus.COMPLETED) {
            throw new DomainException("Task " + id + " is already completed");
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
