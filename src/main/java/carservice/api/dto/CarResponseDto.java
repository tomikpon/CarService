package carservice.api.dto;

public record CarResponseDto(
        String vin,
        String brand,
        String model,
        int year,
        String ownerId) {
}
