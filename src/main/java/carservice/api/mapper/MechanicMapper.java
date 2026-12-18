package carservice.api.mapper;

import carservice.api.dto.MechanicResponseDto;
import carservice.domain.Mechanic;
import org.springframework.stereotype.Component;

@Component
public class MechanicMapper {

    public MechanicResponseDto toResponse(Mechanic mechanic) {
        return new MechanicResponseDto(mechanic.getId(), mechanic.getFullName(), mechanic.getSpecialization(),
                mechanic.isBusy());
    }
}
