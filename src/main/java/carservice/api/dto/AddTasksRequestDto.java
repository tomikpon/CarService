package carservice.api.dto;

import carservice.exception.ApiMessages;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record AddTasksRequestDto(
        @NotEmpty(message = ApiMessages.TASKS_REQUIRED)
        List<@NotNull(message = ApiMessages.REQUIRED) @Valid AddTaskRequestDto> tasks) {
}
