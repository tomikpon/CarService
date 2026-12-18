package carservice.api.mapper;

import carservice.api.dto.ClientResponseDto;
import carservice.domain.Client;
import carservice.domain.CorporateClient;
import org.springframework.stereotype.Component;

@Component
public class ClientMapper {

    public ClientResponseDto toResponse(Client client) {
        String companyName = client instanceof CorporateClient corporate ? corporate.getCompanyName() : null;
        return new ClientResponseDto(client.getId(), client.getFullName(), client.getPhone(), companyName,
                client.getLaborDiscountPercent(), client.getPartsDiscountPercent());
    }
}
