package carservice.api.dto;

public record FieldErrorDto(
        String field,
        String message) {
}
