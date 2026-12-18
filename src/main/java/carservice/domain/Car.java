package carservice.domain;

import carservice.exception.DomainMessages;
import carservice.exception.InvalidArgumentException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Year;

@Entity
@Table(name = "cars")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Car {

    @Id
    @Column(name = "vin", length = 64)
    private String vin;

    @Column(name = "brand", length = 100)
    private String brand;

    @Column(name = "model", length = 100)
    private String model;

    @Column(name = "year", nullable = false)
    private int year;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private Client owner;

    public Car(String vin, String brand, String model, int year, Client owner) {
        this.vin = requireVin(vin);
        this.brand = requireNonBlank(brand, "Car brand");
        this.model = requireNonBlank(model, "Car model");
        if (year < 1886 || year > Year.now().getValue()) {
            throw new InvalidArgumentException("Car year must be between 1886 and the current year");
        }
        this.year = year;
        this.owner = requireOwner(owner);
    }

    private static String requireVin(String vin) {
        return requireNonBlank(vin, "Car vin");
    }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidArgumentException(String.format(DomainMessages.FIELD_BLANK, field));
        }
        return value;
    }

    private static Client requireOwner(Client owner) {
        if (owner == null) {
            throw new InvalidArgumentException(DomainMessages.CAR_OWNER_REQUIRED);
        }
        return owner;
    }
}
