package carservice.api.mapper;

import carservice.api.dto.AddTaskRequestDto;
import carservice.api.dto.AddTasksRequestDto;
import carservice.api.dto.OrderEventResponseDto;
import carservice.api.dto.OrderResponseDto;
import carservice.api.dto.OrderSummaryResponseDto;
import carservice.api.dto.PriceResponseDto;
import carservice.api.dto.TaskResponseDto;
import carservice.domain.OrderEvent;
import carservice.domain.RepairOrder;
import carservice.domain.ServiceTask;
import carservice.pricing.PriceResult;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OrderMapper {

    public ServiceTask toDomain(AddTaskRequestDto request) {
        return new ServiceTask(request.id(), request.description(), request.partsCost(), request.laborCost(),
                request.requiredSpecialization());
    }

    public List<ServiceTask> toDomain(AddTasksRequestDto request) {
        return request.tasks().stream().map(this::toDomain).toList();
    }

    public OrderResponseDto toResponse(RepairOrder order) {
        return new OrderResponseDto(order.getId(), order.getCar().getVin(), order.getPriority(), order.getStatus(),
                mechanicId(order), order.getTasks().stream().map(this::toResponse).toList(),
                order.getHistory().stream().map(this::toResponse).toList(), order.getFinalPrice(), order.getCompletedAt());
    }

    public OrderSummaryResponseDto toSummary(RepairOrder order) {
        return new OrderSummaryResponseDto(order.getId(), order.getCar().getVin(), order.getPriority(), order.getStatus(),
                mechanicId(order), order.getFinalPrice(), order.getCompletedAt());
    }

    public TaskResponseDto toResponse(ServiceTask task) {
        return new TaskResponseDto(task.getId(), task.getDescription(), task.getPartsCost(), task.getLaborCost(),
                task.getRequiredSpecialization(), task.getStatus());
    }

    public PriceResponseDto toResponse(PriceResult price) {
        return new PriceResponseDto(price.parts(), price.labor(), price.total());
    }

    private OrderEventResponseDto toResponse(OrderEvent event) {
        return new OrderEventResponseDto(event.getTimestamp(), event.getType(), event.getDescription());
    }

    private static String mechanicId(RepairOrder order) {
        return order.getMechanic() == null ? null : order.getMechanic().getId();
    }
}
