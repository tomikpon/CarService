package carservice.domain.model;

import carservice.domain.exception.DomainMessages;
import carservice.domain.exception.InvalidArgumentException;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "clients")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "client_type", length = 16)
@DiscriminatorValue("PRIVATE")
public class Client {

    @Id
    @Column(name = "id", length = 64)
    private String id;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "phone", nullable = false, length = 32)
    private String phone;

    protected Client() {
    }

    public Client(String id, String fullName, String phone) {
        if (id == null || id.isBlank()) {
            throw new InvalidArgumentException(DomainMessages.CLIENT_ID_BLANK);
        }
        if (fullName == null || fullName.isBlank()) {
            throw new InvalidArgumentException(DomainMessages.CLIENT_NAME_BLANK);
        }
        if (phone == null || phone.isBlank()) {
            throw new InvalidArgumentException(DomainMessages.CLIENT_PHONE_BLANK);
        }
        this.id = id;
        this.fullName = fullName;
        this.phone = phone;
    }

    public String getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }

    public BigDecimal getLaborDiscountPercent() {
        return BigDecimal.ZERO;
    }

    public BigDecimal getPartsDiscountPercent() {
        return BigDecimal.ZERO;
    }
}
