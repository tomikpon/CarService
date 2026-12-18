package carservice.api;

import carservice.api.dto.CarResponseDto;
import carservice.api.dto.CreateCarRequestDto;
import carservice.api.mapper.CarMapper;
import carservice.domain.Car;
import carservice.service.RegistrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping(CarController.CARS)
@RequiredArgsConstructor
public class CarController {

    static final String CARS = "/api/cars";
    private static final String BY_VIN = "/{vin}";

    private final RegistrationService registrationService;
    private final CarMapper carMapper;

    @PostMapping
    public ResponseEntity<CarResponseDto> registerCar(@Valid @RequestBody CreateCarRequestDto request) {
        Car car = registrationService.registerCar(request.vin(), request.brand(), request.model(), request.year(),
                request.ownerId());
        return ResponseEntity.created(UriComponentsBuilder.fromPath(CARS + BY_VIN).build(car.getVin()))
                .body(carMapper.toResponse(car));
    }

    @GetMapping(BY_VIN)
    public CarResponseDto getCar(@PathVariable String vin) {
        return carMapper.toResponse(registrationService.getCar(vin));
    }
}
