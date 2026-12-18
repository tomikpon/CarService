package carservice.api.mapper;

import carservice.api.dto.CarResponseDto;
import carservice.domain.Car;
import org.springframework.stereotype.Component;

@Component
public class CarMapper {

    public CarResponseDto toResponse(Car car) {
        return new CarResponseDto(car.getVin(), car.getBrand(), car.getModel(), car.getYear(), car.getOwner().getId());
    }
}
