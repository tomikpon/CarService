package carservice.domain.model;

import carservice.domain.enums.Specialization;
import carservice.domain.exception.DomainMessages;
import carservice.domain.exception.InvalidArgumentException;
import carservice.domain.exception.InvalidStateTransitionException;
import carservice.domain.exception.MechanicAlreadyAssignedException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "mechanics")
public class Mechanic {

    @Id
    @Column(name = "id", length = 64)
    private String id;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(name = "specialization", nullable = false, length = 32)
    private Specialization specialization;

    @Column(name = "busy", nullable = false)
    private boolean busy;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    protected Mechanic() {
    }

    public Mechanic(String id, String fullName, Specialization specialization) {
        if (id == null || id.isBlank()) {
            throw new InvalidArgumentException(DomainMessages.MECHANIC_ID_BLANK);
        }
        if (fullName == null || fullName.isBlank()) {
            throw new InvalidArgumentException(DomainMessages.MECHANIC_NAME_BLANK);
        }
        if (specialization == null) {
            throw new InvalidArgumentException(DomainMessages.MECHANIC_SPECIALIZATION_REQUIRED);
        }
        this.id = id;
        this.fullName = fullName;
        this.specialization = specialization;
    }

    void assignToOrder() {
        if (busy) {
            throw new MechanicAlreadyAssignedException(String.format(DomainMessages.MECHANIC_BUSY, id));
        }
        busy = true;
    }

    void release() {
        if (!busy) {
            throw new InvalidStateTransitionException(String.format(DomainMessages.MECHANIC_NOT_BUSY, id));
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

    public Long getVersion() {
        return version;
    }
}
