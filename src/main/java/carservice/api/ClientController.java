package carservice.api;

import carservice.api.dto.ClientResponseDto;
import carservice.api.dto.CreateClientRequestDto;
import carservice.api.dto.CreateCorporateClientRequestDto;
import carservice.api.mapper.ClientMapper;
import carservice.domain.Client;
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
@RequestMapping(ClientController.CLIENTS)
@RequiredArgsConstructor
public class ClientController {

    static final String CLIENTS = "/api/clients";
    private static final String CORPORATE = "/corporate";
    private static final String BY_ID = "/{id}";

    private final RegistrationService registrationService;
    private final ClientMapper clientMapper;

    @PostMapping
    public ResponseEntity<ClientResponseDto> registerClient(@Valid @RequestBody CreateClientRequestDto request) {
        return created(registrationService.registerClient(request.id(), request.fullName(), request.phone()));
    }

    @PostMapping(CORPORATE)
    public ResponseEntity<ClientResponseDto> registerCorporateClient(
            @Valid @RequestBody CreateCorporateClientRequestDto request) {
        return created(registrationService.registerCorporateClient(request.id(), request.fullName(), request.phone(),
                request.companyName(), request.laborDiscountPercent(), request.partsDiscountPercent()));
    }

    @GetMapping(BY_ID)
    public ClientResponseDto getClient(@PathVariable String id) {
        return clientMapper.toResponse(registrationService.getClient(id));
    }

    private ResponseEntity<ClientResponseDto> created(Client client) {
        return ResponseEntity.created(UriComponentsBuilder.fromPath(CLIENTS + BY_ID).build(client.getId()))
                .body(clientMapper.toResponse(client));
    }
}
