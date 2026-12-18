package carservice.repository;

import carservice.domain.model.Car;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CarRepository extends JpaRepository<Car, String> {

    @Override
    @EntityGraph(attributePaths = "owner")
    Optional<Car> findById(String vin);
}
