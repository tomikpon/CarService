package carservice.domain.model;

import carservice.domain.exception.DomainException;

import java.math.BigDecimal;

public class Client {

    private final String id;
    private String fullName;
    private String phone;

    public Client(String id, String fullName, String phone) {
        if (id == null || id.isBlank()) {
            throw new DomainException("Client id must not be blank");
        }
        if (fullName == null || fullName.isBlank()) {
            throw new DomainException("Client fullName must not be blank");
        }
        if (phone == null || phone.isBlank()) {
            throw new DomainException("Client phone must not be blank");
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
