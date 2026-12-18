package carservice.domain.model;

import carservice.domain.enums.Specialization;
import carservice.domain.exception.DomainException;

public class Mechanic {

    private final String id;
    private final String fullName;
    private final Specialization specialization;
    private boolean busy;

    public Mechanic(String id, String fullName, Specialization specialization) {
        if (id == null || id.isBlank()) {
            throw new DomainException("Mechanic id must not be blank");
        }
        if (fullName == null || fullName.isBlank()) {
            throw new DomainException("Mechanic fullName must not be blank");
        }
        if (specialization == null) {
            throw new DomainException("Mechanic specialization must not be null");
        }
        this.id = id;
        this.fullName = fullName;
        this.specialization = specialization;
    }

    public void assignToOrder() {
        if (busy) {
            throw new DomainException("Mechanic " + id + " is already busy and cannot be assigned to another order");
        }
        busy = true;
    }

    public void release() {
        if (!busy) {
            throw new DomainException("Mechanic " + id + " is not busy, nothing to release");
        }
        busy = false;
    }

    public boolean isBusy() {
        return busy;
    }

    public String getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public Specialization getSpecialization() {
        return specialization;
    }
}
