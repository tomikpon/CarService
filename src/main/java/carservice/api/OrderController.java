package carservice.api;

import carservice.api.dto.AddTaskRequestDto;
import carservice.api.dto.AddTasksRequestDto;
import carservice.api.dto.AssignMechanicRequestDto;
import carservice.api.dto.CancelRequestDto;
import carservice.api.dto.CreateOrderRequestDto;
import carservice.api.dto.DiagnoseRequestDto;
import carservice.api.dto.OrderResponseDto;
import carservice.api.dto.OrderSummaryResponseDto;
import carservice.api.dto.PriceResponseDto;
import carservice.api.dto.TaskResponseDto;
import carservice.api.mapper.OrderMapper;
import carservice.domain.RepairOrder;
import carservice.domain.enumerate.OrderStatus;
import carservice.service.RepairOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;

@RestController
@RequestMapping(OrderController.ORDERS)
@RequiredArgsConstructor
public class OrderController {

    static final String ORDERS = "/api/orders";
    private static final String BY_ID = "/{id}";
    private static final String TASKS = BY_ID + "/tasks";
    private static final String TASKS_BATCH = TASKS + "/batch";
    private static final String TASK_BY_ID = TASKS + "/{taskId}";
    private static final String COMPLETE_TASK = TASK_BY_ID + "/complete";
    private static final String DIAGNOSE = BY_ID + "/diagnose";
    private static final String APPROVE = BY_ID + "/approve";
    private static final String ASSIGN_MECHANIC = BY_ID + "/assign-mechanic";
    private static final String START = BY_ID + "/start";
    private static final String COMPLETE = BY_ID + "/complete";
    private static final String CANCEL = BY_ID + "/cancel";
    private static final String PRICE = BY_ID + "/price";

    private final RepairOrderService orderService;
    private final OrderMapper orderMapper;

    @PostMapping
    public ResponseEntity<OrderResponseDto> createOrder(@Valid @RequestBody CreateOrderRequestDto request) {
        RepairOrder order = orderService.createOrder(request.id(), request.vin(), request.priority());
        return ResponseEntity.created(UriComponentsBuilder.fromPath(ORDERS + BY_ID).build(order.getId()))
                .body(orderMapper.toResponse(order));
    }

    @GetMapping(BY_ID)
    public OrderResponseDto getOrder(@PathVariable String id) {
        return orderMapper.toResponse(orderService.getOrder(id));
    }

    @GetMapping
    public List<OrderSummaryResponseDto> findOrders(@RequestParam(required = false) OrderStatus status) {
        return orderService.findOrders(status).stream().map(orderMapper::toSummary).toList();
    }

    @PostMapping(TASKS)
    public ResponseEntity<TaskResponseDto> addTask(@PathVariable String id,
                                                   @Valid @RequestBody AddTaskRequestDto request) {
        RepairOrder order = orderService.addTask(id, orderMapper.toDomain(request));
        return ResponseEntity.created(UriComponentsBuilder.fromPath(ORDERS + TASK_BY_ID).build(id, request.id()))
                .body(orderMapper.toResponse(order.getTask(request.id())));
    }

    @PostMapping(TASKS_BATCH)
    public ResponseEntity<OrderResponseDto> addTasks(@PathVariable String id,
                                                     @Valid @RequestBody AddTasksRequestDto request) {
        RepairOrder order = orderService.addTasks(id, orderMapper.toDomain(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(orderMapper.toResponse(order));
    }

    @GetMapping(TASK_BY_ID)
    public TaskResponseDto getTask(@PathVariable String id, @PathVariable String taskId) {
        return orderMapper.toResponse(orderService.getOrder(id).getTask(taskId));
    }

    @PostMapping(COMPLETE_TASK)
    public TaskResponseDto completeTask(@PathVariable String id, @PathVariable String taskId) {
        return orderMapper.toResponse(orderService.completeTask(id, taskId).getTask(taskId));
    }

    @PostMapping(DIAGNOSE)
    public OrderResponseDto diagnose(@PathVariable String id, @Valid @RequestBody DiagnoseRequestDto request) {
        return orderMapper.toResponse(orderService.diagnose(id, request.notes()));
    }

    @PostMapping(APPROVE)
    public OrderResponseDto approve(@PathVariable String id) {
        return orderMapper.toResponse(orderService.approve(id));
    }

    @PostMapping(ASSIGN_MECHANIC)
    public OrderResponseDto assignMechanic(@PathVariable String id, @Valid @RequestBody AssignMechanicRequestDto request) {
        return orderMapper.toResponse(orderService.assignMechanic(id, request.mechanicId()));
    }

    @PostMapping(START)
    public OrderResponseDto startProgress(@PathVariable String id) {
        return orderMapper.toResponse(orderService.startProgress(id));
    }

    @PostMapping(COMPLETE)
    public OrderResponseDto completeOrder(@PathVariable String id) {
        return orderMapper.toResponse(orderService.completeOrder(id));
    }

    @PostMapping(CANCEL)
    public OrderResponseDto cancel(@PathVariable String id, @Valid @RequestBody CancelRequestDto request) {
        return orderMapper.toResponse(orderService.cancel(id, request.reason()));
    }

    @GetMapping(PRICE)
    public PriceResponseDto getPrice(@PathVariable String id) {
        return orderMapper.toResponse(orderService.calculatePrice(id));
    }
}
