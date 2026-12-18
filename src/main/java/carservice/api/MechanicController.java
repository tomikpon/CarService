package carservice.api;

import carservice.api.dto.CreateMechanicRequestDto;
import carservice.api.dto.MechanicResponseDto;
import carservice.api.mapper.MechanicMapper;
import carservice.domain.Mechanic;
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
@RequestMapping(MechanicController.MECHANICS)
@RequiredArgsConstructor
public class MechanicController {

    static final String MECHANICS = "/api/mechanics";
    private static final String BY_ID = "/{id}";

    private final RegistrationService registrationService;
    private final MechanicMapper mechanicMapper;

    @PostMapping
    public ResponseEntity<MechanicResponseDto> registerMechanic(@Valid @RequestBody CreateMechanicRequestDto request) {
        Mechanic mechanic = registrationService.registerMechanic(request.id(), request.fullName(), request.specialization());
        return ResponseEntity.created(UriComponentsBuilder.fromPath(MECHANICS + BY_ID).build(mechanic.getId()))
                .body(mechanicMapper.toResponse(mechanic));
    }

    @GetMapping(BY_ID)
    public MechanicResponseDto getMechanic(@PathVariable String id) {
        return mechanicMapper.toResponse(registrationService.getMechanic(id));
    }
}
