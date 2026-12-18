package carservice.domain.model;

import carservice.domain.exception.DomainException;

public class Car {

    private static final int MIN_YEAR = 1900;
    private static final int MAX_YEAR = 2026;

    private final String vin;
    private final String brand;
    private final String model;
    private final int year;
    private Client owner;

    public Car(String vin, String brand, String model, int year, Client owner) {
        if (vin == null || vin.isBlank()) {
            throw new DomainException("Car vin must not be blank");
        }
        if (year < MIN_YEAR || year > MAX_YEAR) {
            throw new DomainException("Car year must be between " + MIN_YEAR + " and " + MAX_YEAR + ", got " + year);
        }
        if (owner == null) {
            throw new DomainException("Car owner must not be null");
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
