package carservice.domain.model;

import carservice.domain.exception.DomainMessages;
import carservice.domain.exception.InvalidArgumentException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "cars")
public class Car {

    private static final int MIN_YEAR = 1900;
    private static final int MAX_YEAR = 2026;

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

    protected Car() {
    }

    public Car(String vin, String brand, String model, int year, Client owner) {
        if (vin == null || vin.isBlank()) {
            throw new InvalidArgumentException(DomainMessages.CAR_VIN_BLANK);
        }
        if (year < MIN_YEAR || year > MAX_YEAR) {
            throw new InvalidArgumentException(String.format(DomainMessages.CAR_YEAR_OUT_OF_RANGE, MIN_YEAR, MAX_YEAR, year));
        }
        if (owner == null) {
            throw new InvalidArgumentException(DomainMessages.CAR_OWNER_REQUIRED);
        }
        this.vin = vin;
        this.brand = brand;
        this.model = model;
        this.year = year;
        this.owner = owner;
    }

    public String getVin() {
        return vin;
    }

    public String getBrand() {
        return brand;
    }

    public String getModel() {
        return model;
    }

    public int getYear() {
        return year;
    }

    public Client getOwner() {
        return owner;
    }
}
